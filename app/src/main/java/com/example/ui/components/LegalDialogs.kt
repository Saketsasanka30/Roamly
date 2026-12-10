package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class LegalDocumentType(val title: String) {
    TERMS_OF_SERVICE("Terms of Service"),
    PRIVACY_POLICY("Privacy Policy")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    documentType: LegalDocumentType,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = documentType.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Effective Date: December 2026 · Roamly Travel Planner",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val sections = if (documentType == LegalDocumentType.TERMS_OF_SERVICE) {
                listOf(
                    "1. Service Scope" to "Roamly provides itinerary organization, reservation tracking, INR and multi-currency expense logging, packing checklists, live weather forecasts, and Gemini AI travel planning.",
                    "2. Travel & Pricing Estimates" to "Estimated fares, hotel rates, and AI-generated itineraries are planning guides. Always verify final pricing, visa rules, and schedules directly with airlines, properties, or local operators.",
                    "3. Account & User Content" to "You retain ownership of trips, expenses, notes, and travel documents saved to your account. You are responsible for keeping booking codes and personal travel records accurate.",
                    "4. Grounded Search & Maps" to "Live research and place links returned through Google Search and Google Maps remain subject to Google terms of service and local availability."
                )
            } else {
                listOf(
                    "1. Information Collected" to "Roamly uses Google Sign-In solely to authenticate your profile and scope your private Firestore trip workspace (trips, itinerary stops, expenses, packing lists, saved items, and document references).",
                    "2. AI & Translation Processing" to "Prompts, booking confirmation snippets, or translation phrases you submit in AI Studio are sent securely via Firebase AI Logic and App Check solely to generate your requested travel output.",
                    "3. Permissions" to "Optional microphone access is requested only if you tap voice input in the Live Translator. Document and photo attachments use the system Photo Picker or document picker without broad storage permissions.",
                    "4. Data Control & Deletion" to "You can delete any trip, reservation, saved item, or document at any time inside the workspace, or sign out to clear active session access on this device."
                )
            }

            sections.forEach { (heading, body) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Close", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
