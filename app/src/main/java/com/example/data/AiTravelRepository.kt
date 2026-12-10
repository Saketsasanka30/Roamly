package com.example.data

import android.util.Log
import com.example.model.ExtractedReservation
import com.example.model.GeneratedItineraryStop
import com.example.model.GeneratedTripPlan
import com.example.model.GroundedAiResult
import com.example.model.GroundingSource
import com.example.model.SmartMatchRecommendation
import com.example.model.SmartMatchReport
import com.example.model.TranslationResult
import com.example.model.TripDecisionScore
import com.example.model.TripScoreDimension
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiTravelRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiTravelRepository {

    private val systemPrompt = content {
        text(
            "You are Roamly AI, a calm, ultra-practical travel planner. " +
                "Give concise, accurate, actionable travel recommendations tailored to budget (default INR), " +
                "weather, walking flow, transit reality, and local gems. Avoid hype and avoid em dashes."
        )
    }

    private fun buildToolsList(useSearch: Boolean, useMaps: Boolean): List<Tool>? {
        val list = buildList {
            if (useSearch) add(Tool.googleSearch())
            if (useMaps) add(Tool.googleMaps())
        }
        return list.ifEmpty { null }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        useSearch: Boolean = false,
        useMaps: Boolean = false
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        tools = buildToolsList(useSearch, useMaps),
        systemInstruction = systemPrompt
    )

    private val primaryChatPlain by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackChatPlain by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryChatSearch by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, useSearch = true) }
    private val fallbackChatSearch by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, useSearch = true) }

    private val primaryChatMaps by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW, useMaps = true) }
    private val fallbackChatMaps by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, useMaps = true) }

    private val primaryResearchBoth by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, useSearch = true, useMaps = true)
    }
    private val fallbackResearchSearch by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, useSearch = true, useMaps = false)
    }

    // Structured Trip Plan Schema
    private val tripPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise evocative trip title"),
            "destination" to Schema.string(description = "Primary city or region"),
            "country" to Schema.string(description = "Country name"),
            "estimatedBudget" to Schema.double(description = "Total estimated budget in requested currency"),
            "travelStyle" to Schema.string(description = "Travel style label"),
            "summary" to Schema.string(description = "2-sentence overview of the trip pacing"),
            "stops" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer(description = "Day index starting at 1"),
                        "timeSlot" to Schema.string(description = "Time like 09:00"),
                        "title" to Schema.string(description = "Short activity or place title"),
                        "category" to Schema.enumeration(
                            values = listOf("flight", "hotel", "restaurant", "attraction", "transit", "activity"),
                            description = "Stop category"
                        ),
                        "location" to Schema.string(description = "Neighborhood or street"),
                        "travelMinutes" to Schema.integer(description = "Transit minutes from previous stop"),
                        "estimatedCost" to Schema.double(description = "Estimated cost in requested currency"),
                        "notes" to Schema.string(description = "Practical insider tip")
                    )
                ),
                description = "Ordered itinerary stops across the days"
            ),
            "packingEssentials" to Schema.array(
                items = Schema.string(),
                description = "8 practical weather-aware packing items"
            )
        )
    )

    private fun tripPlanConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = tripPlanSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryTripModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = tripPlanConfig(ThinkingLevel.LOW))
    }
    private val fallbackTripModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = tripPlanConfig(ThinkingLevel.MINIMAL))
    }

    // Reservation Extractor Schema
    private val reservationSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(listOf("flight", "hotel", "restaurant", "train", "activity")),
            "provider" to Schema.string(description = "Airline, hotel, or restaurant name"),
            "title" to Schema.string(description = "Booking summary title"),
            "confirmationCode" to Schema.string(description = "Confirmation or PNR code"),
            "dateTimeLabel" to Schema.string(description = "Date and time string"),
            "location" to Schema.string(description = "City, airport, or address"),
            "notes" to Schema.string(description = "Terminal, check-in, or seat notes")
        )
    )

    private fun reservationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reservationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryReservationModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = reservationConfig(ThinkingLevel.LOW))
    }
    private val fallbackReservationModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = reservationConfig(ThinkingLevel.MINIMAL))
    }

    // Sort, Score & Decide Schema
    private val decisionScoreSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Name of trip or decision evaluated"),
            "overallScore" to Schema.integer(description = "Score from 0 to 100"),
            "verdict" to Schema.enumeration(listOf("Go", "Adjust", "Hold"), description = "Decision recommendation"),
            "summary" to Schema.string(description = "Concise 2-sentence assessment"),
            "dimensions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Criterion name like Budget Fit, Logistics, Seasonality, Pacing"),
                        "score" to Schema.integer(description = "Score 0 to 100"),
                        "note" to Schema.string(description = "Brief 1-sentence reason")
                    )
                ),
                description = "4 scored decision criteria"
            ),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "3 concrete prioritized next actions"
            ),
            "tradeoffNote" to Schema.string(description = "Key trade-off or risk to watch")
        )
    )

    private fun decisionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = decisionScoreSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDecisionModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = decisionConfig(ThinkingLevel.LOW))
    }
    private val fallbackDecisionModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = decisionConfig(ThinkingLevel.MINIMAL))
    }

    // Smart Search & Match Schema
    private val smartMatchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "1-sentence match overview"),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Matched destination, flight, hotel, or spot name"),
                        "category" to Schema.enumeration(listOf("Destination", "Flight", "Stay", "Dining", "Saved")),
                        "matchScore" to Schema.integer(description = "Match percentage 1 to 100"),
                        "estimatedBudgetLabel" to Schema.string(description = "Estimated price in requested currency"),
                        "reason" to Schema.string(description = "Why this matches the traveler query")
                    )
                ),
                description = "Top 4 ranked matches sorted by relevance"
            )
        )
    )

    private val fastMatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = smartMatchSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    // Live Translation Schema
    private val translationSchema = Schema.obj(
        properties = mapOf(
            "sourceLanguage" to Schema.string(description = "Detected or source language name"),
            "targetLanguage" to Schema.string(description = "Target language name"),
            "translatedText" to Schema.string(description = "Natural local translation"),
            "phoneticGuide" to Schema.string(description = "Clear pronunciation guide in Latin script"),
            "culturalTip" to Schema.string(description = "Brief polite etiquette note for travelers")
        )
    )

    private val fastTranslationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatPlain,
        fallback: GenerativeModel = fallbackChatPlain,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun extractGroundingFromChunk(
        chunk: GenerateContentResponse,
        webQueriesOut: LinkedHashSet<String>,
        sourcesOut: LinkedHashMap<String, GroundingSource>,
        entryPointOut: StringBuilder
    ) {
        val meta = chunk.candidates.firstOrNull()?.groundingMetadata ?: return
        meta.webSearchQueries.forEach { q ->
            if (q.isNotBlank()) webQueriesOut.add(q)
        }
        val rendered = meta.searchEntryPoint?.renderedContent
        if (!rendered.isNullOrBlank() && entryPointOut.isEmpty()) {
            entryPointOut.append(rendered)
        }
        meta.groundingChunks.forEach { gChunk ->
            gChunk.web?.let { web ->
                val uri = web.uri.orEmpty()
                if (uri.isNotBlank() && !sourcesOut.containsKey(uri)) {
                    sourcesOut[uri] = GroundingSource(
                        title = web.title?.ifBlank { web.domain ?: "Web Source" } ?: (web.domain ?: "Web Source"),
                        uri = uri,
                        subtitle = web.domain ?: "Google Search",
                        isGoogleMaps = false
                    )
                }
            }
            gChunk.maps?.let { maps ->
                val uri = maps.uri.orEmpty()
                val title = maps.title.orEmpty()
                val key = uri.ifBlank { title }
                if (key.isNotBlank() && !sourcesOut.containsKey(key)) {
                    sourcesOut[key] = GroundingSource(
                        title = title.ifBlank { "Location" },
                        uri = uri,
                        subtitle = "Google Maps",
                        isGoogleMaps = true
                    )
                }
            }
        }
    }

    suspend fun streamChatTurn(
        history: List<Content>,
        prompt: String,
        useGoogleSearch: Boolean = false,
        useGoogleMaps: Boolean = false,
        onChunk: (String) -> Unit
    ): GroundedAiResult {
        val (primary, fallback) = when {
            useGoogleSearch && useGoogleMaps -> primaryResearchBoth to fallbackResearchSearch
            useGoogleSearch -> primaryChatSearch to fallbackChatSearch
            useGoogleMaps -> primaryChatMaps to fallbackChatMaps
            else -> primaryChatPlain to fallbackChatPlain
        }
        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            val queries = LinkedHashSet<String>()
            val sources = LinkedHashMap<String, GroundingSource>()
            val entryHtml = StringBuilder()

            chat.sendMessageStream(prompt).collect { chunk ->
                extractGroundingFromChunk(chunk, queries, sources, entryHtml)
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            GroundedAiResult(
                text = accumulated.toString(),
                webQueries = queries.toList(),
                sources = sources.values.toList(),
                searchEntryPointHtml = entryHtml.toString().ifBlank { null }
            )
        }
    }

    suspend fun streamTravelResearch(
        query: String,
        destination: String,
        includeSearch: Boolean,
        includeMaps: Boolean,
        currency: String,
        onChunk: (String) -> Unit
    ): GroundedAiResult {
        val (primary, fallback) = when {
            includeSearch && includeMaps -> primaryResearchBoth to fallbackResearchSearch
            includeMaps -> primaryChatMaps to fallbackChatMaps
            else -> primaryChatSearch to fallbackChatSearch
        }

        val prompt = """
            Conduct deep, current travel research on "$query" for destination "$destination".
            All estimated costs should be expressed in $currency.
            Organize cleanly with short headings:
            1. Executive Summary
            2. Live Seasonality & Logistics
            3. Cost Breakdown ($currency)
            4. Recommended Places & Transit Notes
            5. Key Advisories
            Keep each bullet practical and concise. Avoid em dashes.
        """.trimIndent()

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            val queries = LinkedHashSet<String>()
            val sources = LinkedHashMap<String, GroundingSource>()
            val entryHtml = StringBuilder()

            model.generateContentStream(prompt).collect { chunk ->
                extractGroundingFromChunk(chunk, queries, sources, entryHtml)
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            GroundedAiResult(
                text = accumulated.toString(),
                webQueries = queries.toList(),
                sources = sources.values.toList(),
                searchEntryPointHtml = entryHtml.toString().ifBlank { null }
            )
        }
    }

    suspend fun generateStructuredTripPlan(
        destination: String,
        days: Int,
        budget: Double,
        currency: String,
        style: String,
        interests: String
    ): GeneratedTripPlan {
        val prompt = """
            Build a realistic $days-day travel itinerary for $destination with an estimated total budget around $budget $currency.
            Every cost value MUST be denominated in $currency.
            Travel style: $style. Traveler interests: $interests.
            Include 2 to 3 well-paced stops per day with realistic transit times and local dining or hidden gems.
        """.trimIndent()

        val jsonString = runWithFallback(primaryTripModel, fallbackTripModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val stopsArr = json.getJSONArray("stops")
        val stops = (0 until stopsArr.length()).map { i ->
            val item = stopsArr.getJSONObject(i)
            GeneratedItineraryStop(
                dayNumber = item.optInt("dayNumber", 1),
                timeSlot = item.optString("timeSlot", "10:00"),
                title = item.optString("title", "Explore"),
                category = item.optString("category", "activity"),
                location = item.optString("location", destination),
                travelMinutes = item.optInt("travelMinutes", 15),
                estimatedCost = item.optDouble("estimatedCost", 0.0),
                notes = item.optString("notes", "")
            )
        }
        val packArr = json.getJSONArray("packingEssentials")
        val packing = (0 until packArr.length()).map { packArr.getString(it) }

        return GeneratedTripPlan(
            title = json.optString("title", "$destination Journey"),
            destination = json.optString("destination", destination),
            country = json.optString("country", destination),
            estimatedBudget = json.optDouble("estimatedBudget", budget),
            travelStyle = json.optString("travelStyle", style),
            summary = json.optString("summary", ""),
            stops = stops,
            packingEssentials = packing
        )
    }

    suspend fun scoreAndDecideTrip(
        subject: String,
        details: String,
        currency: String
    ): TripDecisionScore {
        val prompt = """
            Evaluate and score this travel option or active trip using a calibrated rubric (budget in $currency, seasonality, route efficiency, and booking readiness).
            Subject: $subject
            Details: $details
            Score strictly from 0 to 100 across 4 criteria, choose verdict Go (>=75), Adjust (50-74), or Hold (<50), and provide 3 concrete action items.
        """.trimIndent()

        val jsonString = runWithFallback(primaryDecisionModel, fallbackDecisionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val dimsArr = json.optJSONArray("dimensions")
        val dimensions = buildList {
            if (dimsArr != null) {
                for (i in 0 until dimsArr.length()) {
                    val obj = dimsArr.getJSONObject(i)
                    add(
                        TripScoreDimension(
                            name = obj.optString("name", "Criterion"),
                            score = obj.optInt("score", 70).coerceIn(0, 100),
                            note = obj.optString("note", "")
                        )
                    )
                }
            }
        }
        val actionsArr = json.optJSONArray("actionItems")
        val actions = buildList {
            if (actionsArr != null) {
                for (i in 0 until actionsArr.length()) {
                    add(actionsArr.getString(i))
                }
            }
        }
        return TripDecisionScore(
            subject = json.optString("subject", subject),
            overallScore = json.optInt("overallScore", 72).coerceIn(0, 100),
            verdict = json.optString("verdict", "Adjust"),
            summary = json.optString("summary", ""),
            dimensions = dimensions,
            actionItems = actions,
            tradeoffNote = json.optString("tradeoffNote", "")
        )
    }

    suspend fun smartSearchAndMatch(
        query: String,
        catalogContext: String,
        currency: String
    ): SmartMatchReport {
        val prompt = """
            Match the traveler's request against the available destinations, flights, stays, dining, and saved shortlist below.
            Traveler criteria: "$query"
            Display estimated costs in $currency.
            Catalog & Saved Data:
            $catalogContext
            Return the top 4 ranked recommendations sorted highest matchScore first.
        """.trimIndent()

        val jsonString = withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            fastMatchModel.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val recsArr = json.optJSONArray("recommendations")
        val recs = buildList {
            if (recsArr != null) {
                for (i in 0 until recsArr.length()) {
                    val obj = recsArr.getJSONObject(i)
                    add(
                        SmartMatchRecommendation(
                            title = obj.optString("title", "Match"),
                            category = obj.optString("category", "Destination"),
                            matchScore = obj.optInt("matchScore", 80).coerceIn(1, 100),
                            estimatedBudgetLabel = obj.optString("estimatedBudgetLabel", ""),
                            reason = obj.optString("reason", "")
                        )
                    )
                }
            }
        }
        return SmartMatchReport(
            summary = json.optString("summary", "Ranked matches for your preferences."),
            recommendations = recs.sortedByDescending { it.matchScore }
        )
    }

    suspend fun translatePhrase(
        phrase: String,
        sourceLang: String,
        targetLang: String
    ): TranslationResult {
        val prompt = """
            Translate this travel phrase naturally from $sourceLang into $targetLang, include clear Latin phonetic pronunciation, and a brief polite etiquette tip.
            Phrase: "$phrase"
        """.trimIndent()

        val jsonString = withTimeout(FALLBACK_TIMEOUT_MS) {
            val buffer = StringBuilder()
            fastTranslationModel.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        return TranslationResult(
            sourceLanguage = json.optString("sourceLanguage", sourceLang),
            targetLanguage = json.optString("targetLanguage", targetLang),
            translatedText = json.optString("translatedText", ""),
            phoneticGuide = json.optString("phoneticGuide", ""),
            culturalTip = json.optString("culturalTip", "")
        )
    }

    suspend fun extractReservation(rawText: String): ExtractedReservation {
        val prompt = "Extract structured travel reservation details from this confirmation text:\n\n$rawText"
        val jsonString = runWithFallback(primaryReservationModel, fallbackReservationModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return ExtractedReservation(
            type = json.optString("type", "flight"),
            provider = json.optString("provider", "Provider"),
            title = json.optString("title", "Reservation"),
            confirmationCode = json.optString("confirmationCode", "CONF-001"),
            dateTimeLabel = json.optString("dateTimeLabel", "Upcoming"),
            location = json.optString("location", ""),
            notes = json.optString("notes", "")
        )
    }
}
