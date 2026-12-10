package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RoamlyCatalog
import com.example.model.Trip
import com.example.model.UiState
import com.example.ui.components.CompactSkeletonCard
import com.example.ui.theme.BodoniModaFontFamily
import com.example.ui.theme.RoamlyAmber
import com.example.ui.theme.RoamlyCoral
import com.example.ui.theme.RoamlyObsidian
import com.example.ui.theme.RoamlySage
import com.example.ui.viewmodel.RoamlyViewModel
import com.example.util.ExternalIntents
import java.util.Locale

private val TRANSLATOR_LANGUAGES = listOf(
    "English" to "en-US",
    "Japanese" to "ja-JP",
    "Hindi" to "hi-IN",
    "French" to "fr-FR",
    "Spanish" to "es-ES",
    "Norwegian" to "nb-NO",
    "Italian" to "it-IT"
)

@Composable
fun AiPlanAndMatchMode(
    viewModel: RoamlyViewModel,
    currency: String,
    activeTrip: Trip?,
    onOpenTrip: (String) -> Unit
) {
    val smartMatchDraft by viewModel.smartMatchDraft.collectAsStateWithLifecycle()
    // 0=Trip Builder, 1=Smart Match, 2=Score & Decide
    var subMode by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(smartMatchDraft) {
        if (smartMatchDraft.isNotBlank()) {
            subMode = 1
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Trip Builder", "Smart Match", "Score & Decide").forEachIndexed { idx, title ->
                val selected = subMode == idx
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clickable { subMode = idx }
                        .testTag("plan_submode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        when (subMode) {
            0 -> AiTripBuilderContent(viewModel, currency, onOpenTrip)
            1 -> AiSmartMatchContent(viewModel, currency) { matchedTitle ->
                viewModel.setAiDestinationDraft(matchedTitle)
                subMode = 0
            }
            else -> AiScoreAndDecideContent(viewModel, currency, activeTrip)
        }
    }
}

@Composable
private fun AiTripBuilderContent(
    viewModel: RoamlyViewModel,
    currency: String,
    onOpenTrip: (String) -> Unit
) {
    val planState by viewModel.generatedPlanState.collectAsStateWithLifecycle()
    val draftDestination by viewModel.aiDestinationDraft.collectAsStateWithLifecycle()

    val defaultBudget = if (currency.equals("INR", ignoreCase = true)) "210000" else "2500"
    var destination by rememberSaveable { mutableStateOf(draftDestination) }
    var daysText by rememberSaveable { mutableStateOf("4") }
    var budgetText by rememberSaveable(currency) { mutableStateOf(defaultBudget) }
    var style by rememberSaveable { mutableStateOf("Culture & Food") }
    var interests by rememberSaveable { mutableStateOf("architecture, local cafes, transit walks") }

    LaunchedEffect(draftDestination) {
        if (draftDestination.isNotBlank()) {
            destination = draftDestination
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = destination,
                        onValueChange = { destination = it },
                        label = { Text("Destination") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_dest_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = daysText,
                            onValueChange = { daysText = it },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = { budgetText = it },
                            label = { Text("Budget ($currency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = style,
                        onValueChange = { style = it },
                        label = { Text("Travel Style") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = interests,
                        onValueChange = { interests = it },
                        label = { Text("Interests") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.generateStructuredTrip(
                                destination = destination,
                                days = daysText.toIntOrNull() ?: 4,
                                budget = budgetText.toDoubleOrNull() ?: if (currency == "INR") 210000.0 else 2500.0,
                                currency = currency,
                                style = style,
                                interests = interests
                            )
                        },
                        enabled = planState !is UiState.Loading,
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_ai_trip_button")
                    ) {
                        Icon(Icons.Filled.Route, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Full Itinerary", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (val state = planState) {
            UiState.Loading -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSkeletonCard()
                        CompactSkeletonCard()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = RoamlyCoral.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoamlyCoral.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val plan = state.data
                if (plan != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(plan.title, fontFamily = BodoniModaFontFamily, fontSize = 22.sp)
                                Text(
                                    "${plan.destination}, ${plan.country} · Est. ${RoamlyCatalog.formatMoney(plan.estimatedBudget, currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(plan.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(
                                    onClick = { viewModel.saveGeneratedPlanToTrips(plan, currency, onOpenTrip) },
                                    shape = RoundedCornerShape(8.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoamlySage,
                                        contentColor = RoamlyObsidian
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("save_ai_trip_button")
                                ) {
                                    Icon(Icons.Filled.BookmarkAdded, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save Trip & Itinerary", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    items(plan.stops) { stop ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    "Day ${stop.dayNumber} · ${stop.timeSlot} · ${stop.category.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(stop.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${stop.location} · ${stop.travelMinutes}m transit · ~${RoamlyCatalog.formatMoney(stop.estimatedCost, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (stop.notes.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(stop.notes, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    if (plan.packingEssentials.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Recommended Packing Essentials", style = MaterialTheme.typography.titleMedium)
                                    plan.packingEssentials.forEachIndexed { idx, pack ->
                                        Text(
                                            text = "${idx + 1}. $pack",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun AiSmartMatchContent(
    viewModel: RoamlyViewModel,
    currency: String,
    onUseMatchedDestination: (String) -> Unit
) {
    val matchState by viewModel.smartMatchState.collectAsStateWithLifecycle()
    val draftQuery by viewModel.smartMatchDraft.collectAsStateWithLifecycle()
    var query by rememberSaveable {
        mutableStateOf(
            draftQuery.ifBlank { "5-day coastal or mountain escape from DEL under Rs 2,50,000" }
        )
    }

    LaunchedEffect(draftQuery) {
        if (draftQuery.isNotBlank()) {
            query = draftQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Smart Search & Match", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Matches Roamly destinations, flights, stays, and your saved shortlist against your budget and preferences in $currency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Describe your ideal trip") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Japan food & shrines under 3L INR",
                            "Best flight + hotel for Europe",
                            "Quiet scenic adventure under 2.5L INR"
                        ).forEach { preset ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { query = preset }
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = { viewModel.runSmartSearchMatch(query, currency) },
                        enabled = matchState !is UiState.Loading && query.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_smart_match_button")
                    ) {
                        Icon(Icons.Filled.Search, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Find Best Matches", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (val state = matchState) {
            UiState.Loading -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSkeletonCard()
                        CompactSkeletonCard()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is UiState.Success -> {
                val report = state.data
                if (report != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    items(report.recommendations) { rec ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${rec.category.uppercase()} · ${rec.estimatedBudgetLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Surface(
                                        color = RoamlySage.copy(alpha = 0.16f),
                                        contentColor = RoamlySage,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${rec.matchScore}% match",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(rec.title, style = MaterialTheme.typography.titleMedium)
                                Text(rec.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(
                                    onClick = { onUseMatchedDestination(rec.title) },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Text("Build Itinerary", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun AiScoreAndDecideContent(
    viewModel: RoamlyViewModel,
    currency: String,
    activeTrip: Trip?
) {
    val scoreState by viewModel.decisionScoreState.collectAsStateWithLifecycle()
    var subject by rememberSaveable {
        mutableStateOf(activeTrip?.let { "${it.title} (${it.destination})" } ?: "Kyoto vs. Galway in December")
    }
    var details by rememberSaveable {
        mutableStateOf(
            activeTrip?.let {
                "Dates ${it.startDate} to ${it.endDate}, budget ${RoamlyCatalog.formatMoney(it.budgetLimit, it.currency)}, style ${it.travelStyle}"
            } ?: "6 days, budget ${RoamlyCatalog.formatMoney(220000.0, currency)}, prioritizing walkability, food, and low transit fatigue."
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Sort, Score & Decide", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Audits budget fit, seasonal weather, transit pacing, and safety to output a scored Go / Adjust / Hold recommendation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeTrip != null) {
                        OutlinedButton(
                            onClick = {
                                subject = "${activeTrip.title} (${activeTrip.destination}, ${activeTrip.country})"
                                details = "Dates ${activeTrip.startDate} to ${activeTrip.endDate}, budget ${RoamlyCatalog.formatMoney(activeTrip.budgetLimit, activeTrip.currency)}, style ${activeTrip.travelStyle}. Notes: ${activeTrip.notes.orEmpty()}"
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Text("Load Active Trip: ${activeTrip.title}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Trip or Comparison") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Budget, Dates & Priorities") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.evaluateDecisionScore(subject, details, currency) },
                        enabled = scoreState !is UiState.Loading && subject.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("run_decision_score_button")
                    ) {
                        Icon(Icons.Filled.Analytics, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Evaluate Decision Score", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (val state = scoreState) {
            UiState.Loading -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSkeletonCard()
                        CompactSkeletonCard()
                    }
                }
            }
            is UiState.Error -> {
                item { Text(state.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                val score = state.data
                if (score != null) {
                    item {
                        val verdictColor = when (score.verdict) {
                            "Go" -> RoamlySage
                            "Hold" -> RoamlyCoral
                            else -> RoamlyAmber
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${score.overallScore} / 100",
                                        fontFamily = BodoniModaFontFamily,
                                        fontSize = 28.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Surface(
                                        color = verdictColor.copy(alpha = 0.16f),
                                        contentColor = verdictColor,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "Verdict: ${score.verdict}",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                Text(score.summary, style = MaterialTheme.typography.bodyMedium)

                                score.dimensions.forEach { dim ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(dim.name, style = MaterialTheme.typography.labelMedium)
                                            Text("${dim.score}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        LinearProgressIndicator(
                                            progress = { dim.score / 100f },
                                            color = MaterialTheme.colorScheme.secondary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(dim.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                if (score.tradeoffNote.isNotBlank()) {
                                    Text(
                                        text = "Trade-off: ${score.tradeoffNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoamlyAmber
                                    )
                                }

                                if (score.actionItems.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text("Recommended Next Steps", style = MaterialTheme.typography.titleMedium)
                                    score.actionItems.forEachIndexed { idx, action ->
                                        Text(
                                            text = "${idx + 1}. $action",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
fun AiTranslateAndScanMode(
    viewModel: RoamlyViewModel,
    trips: List<Trip>,
    preferredTripId: String?
) {
    // 0=Live Translator, 1=Booking Scan
    var subMode by rememberSaveable { mutableStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Live Translator", "Booking Scan").forEachIndexed { idx, title ->
                val selected = subMode == idx
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clickable { subMode = idx }
                        .testTag("translate_submode_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (subMode == 0) {
            AiLiveTranslatorContent(viewModel)
        } else {
            AiBookingScanContent(viewModel, trips, preferredTripId)
        }
    }
}

@Composable
private fun AiLiveTranslatorContent(viewModel: RoamlyViewModel) {
    val context = LocalContext.current
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()

    var sourceIndex by rememberSaveable { mutableStateOf(0) }
    var targetIndex by rememberSaveable { mutableStateOf(1) }
    var phrase by rememberSaveable { mutableStateOf("Excuse me, which platform goes to Kyoto Station?") }
    var isListening by remember { mutableStateOf(false) }

    val sourceLang = TRANSLATOR_LANGUAGES[sourceIndex].first
    val targetLang = TRANSLATOR_LANGUAGES[targetIndex].first
    val targetLocaleTag = TRANSLATOR_LANGUAGES[targetIndex].second
    val sourceLocaleTag = TRANSLATOR_LANGUAGES[sourceIndex].second

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }

    val speechAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    val speechRecognizer = remember {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
            speechRecognizer?.destroy()
        }
    }

    fun startVoiceListening() {
        val recognizer = speechRecognizer
        if (recognizer == null) {
            viewModel.showStatus("Speech recognition is not available on this device")
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                viewModel.showStatus("Could not capture audio. Try typing or speaking clearly.")
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    phrase = spoken
                    viewModel.translateTravelPhrase(spoken, sourceLang, targetLang)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, sourceLocaleTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            isListening = false
            viewModel.showStatus("Unable to start microphone input")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            viewModel.showStatus("Microphone permission is optional; you can type phrases anytime")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Translate, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Live Travel Translator", style = MaterialTheme.typography.titleMedium)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("From: $sourceLang", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(
                            onClick = {
                                val temp = sourceIndex
                                sourceIndex = targetIndex
                                targetIndex = temp
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap languages", tint = MaterialTheme.colorScheme.secondary)
                        }
                        Text("To: $targetLang", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }

                    Text("Target Language", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TRANSLATOR_LANGUAGES.forEachIndexed { idx, (langName, _) ->
                            val selected = idx == targetIndex
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { targetIndex = idx }
                            ) {
                                Text(
                                    text = langName,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = phrase,
                        onValueChange = { phrase = it },
                        label = { Text("Phrase or question") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "No nuts or shellfish, please",
                            "How much is this in total?",
                            "Check-in for two nights"
                        ).forEach { quick ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.clickable { phrase = quick }
                            ) {
                                Text(
                                    text = quick,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (isListening) {
                                    speechRecognizer?.stopListening()
                                    isListening = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        startVoiceListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (isListening) "Stop listening" else "Speak phrase",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isListening) "Listening" else "Speak")
                        }

                        Button(
                            onClick = { viewModel.translateTravelPhrase(phrase, sourceLang, targetLang) },
                            enabled = translationState !is UiState.Loading && phrase.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("translate_phrase_button")
                        ) {
                            Text("Translate", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        when (val state = translationState) {
            UiState.Loading -> {
                item { CompactSkeletonCard() }
            }
            is UiState.Error -> {
                item { Text(state.message, color = MaterialTheme.colorScheme.error) }
            }
            is UiState.Success -> {
                val res = state.data
                if (res != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${res.sourceLanguage} to ${res.targetLanguage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = res.translatedText,
                                    fontFamily = BodoniModaFontFamily,
                                    fontSize = 24.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (res.phoneticGuide.isNotBlank()) {
                                    Text(
                                        text = "Pronunciation: ${res.phoneticGuide}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (res.culturalTip.isNotBlank()) {
                                    Text(
                                        text = "Etiquette: ${res.culturalTip}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            if (ttsReady) {
                                                tts.language = Locale.forLanguageTag(targetLocaleTag)
                                                tts.speak(res.translatedText, TextToSpeech.QUEUE_FLUSH, null, "roamly_tts")
                                            } else {
                                                viewModel.showStatus("Audio playback initializing")
                                            }
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Listen", style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ExternalIntents.copyToClipboard(context, "Translation", res.translatedText)
                                            viewModel.showStatus("Copied translation")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).height(42.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun AiBookingScanContent(
    viewModel: RoamlyViewModel,
    trips: List<Trip>,
    preferredTripId: String?
) {
    val extractState by viewModel.extractedReservationState.collectAsStateWithLifecycle()
    var rawEmail by remember { mutableStateOf("") }
    var targetTripId by remember(trips, preferredTripId) {
        mutableStateOf(preferredTripId ?: trips.firstOrNull()?.id.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Email, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Booking Confirmation Extractor", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Paste flight, hotel, train, or restaurant confirmation text to store structured details inside your trip.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rawEmail,
                        onValueChange = { rawEmail = it },
                        label = { Text("Confirmation email or SMS text") },
                        placeholder = { Text("e.g. ANA Flight NH828 DEL to NRT, Confirmation #ANA994X, Dec 20 20:30") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.extractReservationFromEmail(rawEmail) },
                        enabled = extractState !is UiState.Loading && rawEmail.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Extract Booking", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (val state = extractState) {
            UiState.Loading -> item { CompactSkeletonCard() }
            is UiState.Error -> item { Text(state.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                val parsed = state.data
                if (parsed != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${parsed.type.uppercase()} · ${parsed.provider}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(parsed.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Code: ${parsed.confirmationCode} · ${parsed.dateTimeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (trips.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        trips.forEach { trip ->
                                            val active = targetTripId == trip.id
                                            Surface(
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.clickable { targetTripId = trip.id }
                                            ) {
                                                Text(
                                                    text = trip.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = { viewModel.saveExtractedReservation(targetTripId, parsed) },
                                        shape = RoundedCornerShape(8.dp),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RoamlySage,
                                            contentColor = RoamlyObsidian
                                        ),
                                        modifier = Modifier.fillMaxWidth().height(46.dp)
                                    ) {
                                        Text("Save to Trip Reservations", style = MaterialTheme.typography.labelLarge)
                                    }
                                } else {
                                    Text(
                                        text = "Create a trip first to save this reservation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}
