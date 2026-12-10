package com.example.util

import com.example.data.RoamlyCatalog
import com.example.model.ItineraryItem
import com.example.model.PackingItem
import com.example.model.Reservation
import com.example.model.Trip
import com.example.model.WeatherSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class TripDateInsights(
    val countdownLabel: String,
    val totalDays: Int,
    val isUpcoming: Boolean
)

data class TripReadiness(
    val scorePercent: Int,
    val packedPercent: Int,
    val itineraryPercent: Int,
    val reservationCount: Int
)

data class SuggestedPackItem(
    val name: String,
    val category: String,
    val quantity: Long = 1L
)

object TripPlannerUtils {

    private fun parseIsoDateMillis(dateStr: String): Long? {
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            sdf.parse(dateStr.trim())?.time
        }.getOrNull()
    }

    fun computeDateInsights(startDate: String, endDate: String): TripDateInsights {
        val startMs = parseIsoDateMillis(startDate) ?: return TripDateInsights("Flexible dates", 5, true)
        val endMs = parseIsoDateMillis(endDate) ?: startMs

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayMs = cal.timeInMillis

        val daysUntil = TimeUnit.MILLISECONDS.toDays(startMs - todayMs).toInt()
        val daysToEnd = TimeUnit.MILLISECONDS.toDays(endMs - todayMs).toInt()
        val duration = (TimeUnit.MILLISECONDS.toDays(endMs - startMs).toInt() + 1).coerceIn(1, 90)

        val label = when {
            daysUntil > 1 -> "In $daysUntil days · ${duration}d"
            daysUntil == 1 -> "Tomorrow · ${duration}d"
            daysUntil == 0 || (daysUntil < 0 && daysToEnd >= 0) -> "Active now · ${duration}d"
            else -> "Completed · ${duration}d"
        }
        return TripDateInsights(
            countdownLabel = label,
            totalDays = duration,
            isUpcoming = daysToEnd >= 0
        )
    }

    fun computeReadiness(
        itinerary: List<ItineraryItem>,
        reservations: List<Reservation>,
        packing: List<PackingItem>
    ): TripReadiness {
        val hasItinerary = if (itinerary.isNotEmpty()) 35 else 0
        val completedStopsRatio = if (itinerary.isNotEmpty()) {
            itinerary.count { it.completed }.toFloat() / itinerary.size
        } else 0f
        val hasReservations = when {
            reservations.size >= 2 -> 35
            reservations.size == 1 -> 20
            else -> 0
        }
        val packedRatio = if (packing.isNotEmpty()) {
            packing.count { it.packed }.toFloat() / packing.size
        } else 0f
        val packingPoints = if (packing.isNotEmpty()) (packedRatio * 30).roundToInt() else 0

        return TripReadiness(
            scorePercent = (hasItinerary + hasReservations + packingPoints).coerceIn(0, 100),
            packedPercent = (packedRatio * 100).roundToInt(),
            itineraryPercent = (completedStopsRatio * 100).roundToInt(),
            reservationCount = reservations.size
        )
    }

    fun parseTimeSlotMinutes(timeSlot: String): Int? {
        val clean = timeSlot.trim()
        val match = Regex("""^(\d{1,2}):(\d{2})""").find(clean) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    /**
     * Returns a map from ItineraryItem.id -> human-readable conflict warning when
     * two stops on the same day share the same time slot or transit exceeds the gap.
     */
    fun detectScheduleConflicts(items: List<ItineraryItem>): Map<String, String> {
        val warnings = mutableMapOf<String, String>()
        items.groupBy { it.dayNumber }.forEach { (_, dayItems) ->
            val timed = dayItems.mapNotNull { item ->
                parseTimeSlotMinutes(item.timeSlot)?.let { mins -> item to mins }
            }.sortedBy { it.second }

            for (i in 0 until timed.lastIndex) {
                val (curr, currMins) = timed[i]
                val (next, nextMins) = timed[i + 1]
                val gap = nextMins - currMins
                if (gap == 0) {
                    warnings[next.id] = "Same time slot as '${curr.title}'"
                } else if (curr.travelMinutes > 0 && gap < curr.travelMinutes) {
                    warnings[next.id] = "Tight transfer: ${gap}m gap vs ${curr.travelMinutes}m transit"
                }
            }
        }
        return warnings
    }

    fun suggestWeatherAwarePacking(
        trip: Trip,
        weather: WeatherSummary?,
        existing: List<PackingItem>
    ): List<SuggestedPackItem> {
        val candidates = mutableListOf(
            SuggestedPackItem("Passport & Visas", "documents"),
            SuggestedPackItem("Universal Power Adapter", "electronics"),
            SuggestedPackItem("Portable Power Bank", "electronics"),
            SuggestedPackItem("Comfortable Walking Shoes", "clothing"),
            SuggestedPackItem("First-Aid & Pain Relief Kit", "medicine"),
            SuggestedPackItem("Refillable Water Bottle", "accessories")
        )

        if (weather != null && weather.destination.equals(trip.destination, ignoreCase = true)) {
            if (weather.rainProbabilityPct >= 30 ||
                weather.dailyForecasts.any { it.rainPct >= 35 } ||
                weather.conditionLabel.contains("Rain", ignoreCase = true)
            ) {
                candidates += SuggestedPackItem("Packable Rain Shell", "clothing")
                candidates += SuggestedPackItem("Compact Travel Umbrella", "accessories")
            }
            val minTemp = weather.dailyForecasts.minOfOrNull { it.minC } ?: weather.temperatureC
            val maxTemp = weather.dailyForecasts.maxOfOrNull { it.maxC } ?: weather.temperatureC
            if (minTemp <= 12.0) {
                candidates += SuggestedPackItem("Insulated Layer / Fleece", "clothing")
                candidates += SuggestedPackItem("Warm Socks", "clothing", 3L)
            }
            if (maxTemp >= 22.0) {
                candidates += SuggestedPackItem("Sunscreen SPF 50+", "toiletries")
                candidates += SuggestedPackItem("UV Sunglasses", "accessories")
            }
        } else {
            candidates += SuggestedPackItem("All-Weather Light Jacket", "clothing")
            candidates += SuggestedPackItem("Compact Umbrella", "accessories")
        }

        if (trip.travelStyle.contains("Adventure", ignoreCase = true) ||
            trip.travelStyle.contains("Mountain", ignoreCase = true)
        ) {
            candidates += SuggestedPackItem("Daypack (20L)", "accessories")
        }

        val existingNames = existing.map { it.name.trim().lowercase() }.toSet()
        return candidates.filter { it.name.lowercase() !in existingNames }
    }

    fun buildShareableItineraryText(
        trip: Trip,
        itinerary: List<ItineraryItem>,
        reservations: List<Reservation>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("${trip.title} - ${trip.destination}, ${trip.country}")
        sb.appendLine("Dates: ${trip.startDate} to ${trip.endDate} | Budget: ${RoamlyCatalog.formatMoney(trip.budgetLimit, trip.currency)}")
        if (!trip.notes.isNullOrBlank()) {
            sb.appendLine("Notes: ${trip.notes}")
        }
        sb.appendLine()
        if (reservations.isNotEmpty()) {
            sb.appendLine("Confirmed Bookings:")
            reservations.forEach { res ->
                sb.appendLine("- [${res.type.uppercase()}] ${res.title} (${res.provider}) | Code: ${res.confirmationCode} | ${res.dateTimeLabel}")
            }
            sb.appendLine()
        }
        if (itinerary.isNotEmpty()) {
            sb.appendLine("Itinerary:")
            itinerary.groupBy { it.dayNumber }.toSortedMap().forEach { (day, stops) ->
                sb.appendLine("Day $day:")
                stops.sortedBy { it.sortOrder }.forEach { stop ->
                    val costStr = if (stop.cost > 0) " (${RoamlyCatalog.formatMoney(stop.cost, trip.currency)})" else ""
                    sb.appendLine("  ${stop.timeSlot} | ${stop.title}$costStr @ ${stop.location}")
                }
            }
        }
        return sb.toString().trim()
    }
}
