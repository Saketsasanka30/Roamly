package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RoamlyCatalog
import com.example.model.Trip
import com.example.model.TripDecisionScore
import com.example.model.UiState
import com.example.ui.components.CompactSkeletonCard
import com.example.ui.components.TripsSkeletonList
import com.example.ui.theme.BodoniModaFontFamily
import com.example.ui.theme.RoamlyAlabaster
import com.example.ui.theme.RoamlyAmber
import com.example.ui.theme.RoamlyChampagne
import com.example.ui.theme.RoamlyCoral
import com.example.ui.theme.RoamlyObsidian
import com.example.ui.theme.RoamlySage
import com.example.ui.viewmodel.RoamlyViewModel
import com.example.util.ExternalIntents
import com.example.util.TripPlannerUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripsScreen(
    viewModel: RoamlyViewModel,
    onNavigateToAi: () -> Unit
) {
    val context = LocalContext.current
    val tripsState by viewModel.tripsState.collectAsStateWithLifecycle()
    val selectedTripId by viewModel.selectedTripId.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()

    val preferredCurrency = (profileState as? UiState.Success)?.data?.preferredCurrency ?: "INR"
    val trips = (tripsState as? UiState.Success)?.data.orEmpty()
    val selectedTrip = trips.firstOrNull { it.id == selectedTripId }

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingTrip by remember { mutableStateOf<Trip?>(null) }

    if (selectedTrip != null) {
        TripWorkspaceScreen(
            trip = selectedTrip,
            viewModel = viewModel,
            onBack = { viewModel.selectTrip(null) },
            onEditTrip = { editingTrip = selectedTrip },
            onNavigateToAi = onNavigateToAi
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("trips_list_screen"),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Travel Planner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Your Journeys",
                            fontFamily = BodoniModaFontFamily,
                            fontSize = 26.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Button(
                        onClick = { showCreateSheet = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("new_trip_button")
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Trip", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            when (tripsState) {
                UiState.Loading -> {
                    item {
                        TripsSkeletonList()
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.error,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                        ) {
                            Text(
                                text = (tripsState as UiState.Error).message,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (trips.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Luggage,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Text(
                                        text = "No trips planned yet",
                                        fontFamily = BodoniModaFontFamily,
                                        fontSize = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Start from a destination template, create a trip manually, or build an itinerary in Studio.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = { showCreateSheet = true },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).height(42.dp)
                                        ) {
                                            Text("Manual")
                                        }
                                        Button(
                                            onClick = onNavigateToAi,
                                            shape = RoundedCornerShape(8.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier.weight(1f).height(42.dp)
                                        ) {
                                            Icon(Icons.Filled.Route, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Studio Plan")
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                        }

                        item {
                            Text(
                                text = "Quick Templates",
                                fontFamily = BodoniModaFontFamily,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RoamlyCatalog.destinations.take(4).forEach { dest ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.clickable {
                                            viewModel.createTripFromDestination(dest, preferredCurrency)
                                        }
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp).width(156.dp)) {
                                            Text(dest.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${dest.highlights.size} stops · ${dest.bestTime}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text("Use Template", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(trips, key = { it.id }) { trip ->
                            TripOverviewCard(
                                trip = trip,
                                onOpen = { viewModel.selectTrip(trip.id) },
                                onEdit = { editingTrip = trip },
                                onToggleVisibility = { viewModel.toggleTripVisibility(trip) },
                                onDuplicate = { viewModel.duplicateTrip(trip) },
                                onShare = {
                                    ExternalIntents.shareText(
                                        context,
                                        "Roamly Trip: ${trip.title}",
                                        "Trip: ${trip.title}\nDestination: ${trip.destination}, ${trip.country}\nDates: ${trip.startDate} to ${trip.endDate}\nStyle: ${trip.travelStyle}"
                                    )
                                },
                                onDelete = { viewModel.deleteTrip(trip.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            TripEditorSheet(
                initialTrip = null,
                defaultCurrency = preferredCurrency,
                onDismiss = { showCreateSheet = false },
                onSave = { title, dest, country, start, end, budget, style, members, notes ->
                    showCreateSheet = false
                    val coverKey = when {
                        country.contains("Japan", true) || dest.contains("Kyoto", true) -> "japan"
                        country.contains("Norway", true) -> "norway"
                        else -> "ireland"
                    }
                    viewModel.createTrip(
                        title = title,
                        destination = dest,
                        country = country,
                        startDate = start,
                        endDate = end,
                        budgetLimit = budget,
                        currency = preferredCurrency,
                        travelStyle = style,
                        visibility = "private",
                        coverKey = coverKey,
                        membersText = members,
                        notes = notes
                    )
                }
            )
        }
    }

    val tripToEdit = editingTrip
    if (tripToEdit != null) {
        ModalBottomSheet(
            onDismissRequest = { editingTrip = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            TripEditorSheet(
                initialTrip = tripToEdit,
                defaultCurrency = tripToEdit.currency,
                onDismiss = { editingTrip = null },
                onSave = { title, dest, country, start, end, budget, style, members, notes ->
                    editingTrip = null
                    val coverKey = when {
                        country.contains("Japan", true) || dest.contains("Kyoto", true) -> "japan"
                        country.contains("Norway", true) -> "norway"
                        else -> tripToEdit.coverKey
                    }
                    viewModel.updateTrip(
                        tripId = tripToEdit.id,
                        title = title,
                        destination = dest,
                        country = country,
                        startDate = start,
                        endDate = end,
                        budgetLimit = budget,
                        currency = tripToEdit.currency,
                        travelStyle = style,
                        coverKey = coverKey,
                        membersText = members,
                        notes = notes
                    )
                }
            )
        }
    }
}

@Composable
private fun TripOverviewCard(
    trip: Trip,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onToggleVisibility: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val budgetFormatted = RoamlyCatalog.formatMoney(trip.budgetLimit, trip.currency)
    val dateInsights = remember(trip.startDate, trip.endDate) {
        TripPlannerUtils.computeDateInsights(trip.startDate, trip.endDate)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clickable(onClick = onOpen)
            .testTag("trip_card_${trip.id}")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(128.dp)) {
                Image(
                    painter = painterResource(id = RoamlyCatalog.coverDrawableForKey(trip.coverKey)),
                    contentDescription = trip.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .align(Alignment.BottomCenter)
                        .background(RoamlyObsidian.copy(alpha = 0.78f))
                )
                Surface(
                    color = RoamlyObsidian.copy(alpha = 0.78f),
                    contentColor = RoamlyAlabaster,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = dateInsights.countdownLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoamlyChampagne,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    color = RoamlyObsidian.copy(alpha = 0.78f),
                    contentColor = RoamlyAlabaster,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clickable(onClick = onToggleVisibility)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (trip.visibility == "public") Icons.Filled.Public else Icons.Filled.Lock,
                            contentDescription = "Toggle visibility",
                            tint = RoamlyChampagne,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = trip.visibility.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamlyAlabaster
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = trip.title,
                        fontFamily = BodoniModaFontFamily,
                        fontSize = 21.sp,
                        color = RoamlyAlabaster,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${trip.destination}, ${trip.country} · ${trip.startDate} to ${trip.endDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamlyAlabaster.copy(alpha = 0.85f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Budget $budgetFormatted · ${trip.travelStyle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (!trip.membersText.isNullOrBlank()) {
                        Text(
                            text = "Travelers: ${trip.membersText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Edit, "Edit trip", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.ContentCopy, "Duplicate trip", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onShare, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Share, "Share trip", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Delete, "Delete trip", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripWorkspaceScreen(
    trip: Trip,
    viewModel: RoamlyViewModel,
    onBack: () -> Unit,
    onEditTrip: () -> Unit,
    onNavigateToAi: () -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by rememberSaveable { mutableStateOf(0) } // 0=Itinerary, 1=Bookings, 2=Budget, 3=Pack&Docs
    var showDecisionSheet by remember { mutableStateOf(false) }

    val itineraryState by viewModel.itineraryState.collectAsStateWithLifecycle()
    val reservationsState by viewModel.reservationsState.collectAsStateWithLifecycle()
    val packingState by viewModel.packingState.collectAsStateWithLifecycle()
    val decisionScoreState by viewModel.decisionScoreState.collectAsStateWithLifecycle()

    val itinerary = (itineraryState as? UiState.Success)?.data.orEmpty()
    val reservations = (reservationsState as? UiState.Success)?.data.orEmpty()
    val packing = (packingState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(trip.destination) {
        viewModel.refreshWeatherForDestinationName(trip.destination)
    }

    val readiness = remember(itinerary, reservations, packing) {
        TripPlannerUtils.computeReadiness(itinerary, reservations, packing)
    }
    val conflicts = remember(itinerary) {
        TripPlannerUtils.detectScheduleConflicts(itinerary)
    }
    val dateInsights = remember(trip.startDate, trip.endDate) {
        TripPlannerUtils.computeDateInsights(trip.startDate, trip.endDate)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("trip_workspace_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("trip_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to trips")
                }
                Column {
                    Text(
                        text = trip.title,
                        fontFamily = BodoniModaFontFamily,
                        fontSize = 21.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${trip.destination} · ${dateInsights.countdownLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row {
                IconButton(onClick = onEditTrip, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit trip", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(
                    onClick = {
                        ExternalIntents.exportEventToCalendar(
                            context = context,
                            title = trip.title,
                            location = "${trip.destination}, ${trip.country}",
                            description = trip.notes ?: "Planned with Roamly"
                        )
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Export to Calendar", tint = MaterialTheme.colorScheme.secondary)
                }
                IconButton(
                    onClick = {
                        val export = TripPlannerUtils.buildShareableItineraryText(trip, itinerary, reservations)
                        ExternalIntents.shareText(context, trip.title, export)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share itinerary")
                }
            }
        }

        // Compact Trip Readiness & AI Score Strip
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Readiness ${readiness.scorePercent}% · ${itinerary.size} stops · ${reservations.size} bookings",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (conflicts.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
                            Icon(Icons.Filled.Warning, null, tint = RoamlyAmber, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${conflicts.size} conflict",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoamlyAmber
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .clickable {
                                showDecisionSheet = true
                                val summaryDetails = "${trip.title} in ${trip.destination}, ${trip.country}. " +
                                    "Dates: ${trip.startDate} to ${trip.endDate}. Budget: ${RoamlyCatalog.formatMoney(trip.budgetLimit, trip.currency)}. " +
                                    "Style: ${trip.travelStyle}. Stops planned: ${itinerary.size}, Bookings: ${reservations.size}, Packed items: ${packing.count { it.packed }}/${packing.size}, Schedule conflicts: ${conflicts.size}."
                                viewModel.evaluateDecisionScore(trip.title, summaryDetails, trip.currency)
                            }
                            .testTag("trip_ai_score_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Analytics, null, modifier = Modifier.size(13.dp))
                            Text("AI Score", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { readiness.scorePercent / 100f },
                    color = if (readiness.scorePercent >= 75) RoamlySage else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // 4 Crisp Sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Itinerary", "Bookings", "Budget", "Pack & Docs").forEachIndexed { idx, label ->
                val selected = activeSubTab == idx
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .height(36.dp)
                        .clickable { activeSubTab = idx }
                        .testTag("trip_subtab_$idx")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        when (activeSubTab) {
            0 -> TripItineraryTab(trip = trip, viewModel = viewModel)
            1 -> TripBookingsTab(trip = trip, viewModel = viewModel, onNavigateToAi = onNavigateToAi)
            2 -> TripBudgetTab(trip = trip, viewModel = viewModel)
            else -> TripPackDocsTab(trip = trip, viewModel = viewModel)
        }
    }

    if (showDecisionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDecisionSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            TripDecisionScoreSheet(
                state = decisionScoreState,
                onClose = { showDecisionSheet = false }
            )
        }
    }
}

@Composable
fun TripDecisionScoreSheet(
    state: UiState<TripDecisionScore?>?,
    onClose: () -> Unit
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
            text = "Trip Score & Decision Audit",
            fontFamily = BodoniModaFontFamily,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        when (state) {
            UiState.Loading, null -> {
                CompactSkeletonCard()
                CompactSkeletonCard()
            }
            is UiState.Error -> {
                Surface(
                    color = RoamlyCoral.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is UiState.Success -> {
                val score = state.data
                if (score != null) {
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        }
                    }

                    score.dimensions.forEach { dim ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(dim.name, style = MaterialTheme.typography.titleMedium)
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
                        Text("Next Actions", style = MaterialTheme.typography.titleMedium)
                        score.actionItems.forEachIndexed { idx, action ->
                            Text("${idx + 1}. $action", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Button(
            onClick = onClose,
            shape = RoundedCornerShape(8.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text("Done")
        }
    }
}

@Composable
private fun TripEditorSheet(
    initialTrip: Trip?,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Double, String, String?, String?) -> Unit
) {
    val defaultBudget = if (initialTrip != null) {
        initialTrip.budgetLimit.toInt().toString()
    } else if (defaultCurrency.equals("INR", ignoreCase = true)) {
        "210000"
    } else {
        "2500"
    }
    var title by remember(initialTrip) { mutableStateOf(initialTrip?.title ?: "") }
    var destination by remember(initialTrip) { mutableStateOf(initialTrip?.destination ?: "") }
    var country by remember(initialTrip) { mutableStateOf(initialTrip?.country ?: "") }
    var startDate by remember(initialTrip) { mutableStateOf(initialTrip?.startDate ?: "2026-12-18") }
    var endDate by remember(initialTrip) { mutableStateOf(initialTrip?.endDate ?: "2026-12-24") }
    var budgetText by remember(initialTrip) { mutableStateOf(defaultBudget) }
    var style by remember(initialTrip) { mutableStateOf(initialTrip?.travelStyle ?: "Culture") }
    var members by remember(initialTrip) { mutableStateOf(initialTrip?.membersText ?: "") }
    var notes by remember(initialTrip) { mutableStateOf(initialTrip?.notes ?: "") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (initialTrip == null) "Plan a New Journey" else "Edit Trip Details",
            fontFamily = BodoniModaFontFamily,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Trip Title") },
            placeholder = { Text("Kyoto Winter Retreat") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("create_trip_title")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = destination,
                onValueChange = { destination = it },
                label = { Text("City / Region") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("create_trip_destination")
            )
            OutlinedTextField(
                value = country,
                onValueChange = { country = it },
                label = { Text("Country") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text("Start (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = endDate,
                onValueChange = { endDate = it },
                label = { Text("End (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = budgetText,
                onValueChange = { budgetText = it },
                label = { Text("Budget ($defaultCurrency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = style,
                onValueChange = { style = it },
                label = { Text("Style") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = members,
            onValueChange = { members = it },
            label = { Text("Travelers (optional)") },
            placeholder = { Text("Aarav, Diya") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Trip Notes (optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    val safeDest = destination.ifBlank { "Kyoto" }
                    val safeCountry = country.ifBlank { "Japan" }
                    val safeTitle = title.ifBlank { "$safeDest Trip" }
                    onSave(
                        safeTitle,
                        safeDest,
                        safeCountry,
                        startDate,
                        endDate,
                        budgetText.toDoubleOrNull() ?: 210000.0,
                        style,
                        members.ifBlank { null },
                        notes.ifBlank { null }
                    )
                },
                shape = RoundedCornerShape(8.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f).height(46.dp).testTag("confirm_create_trip")
            ) {
                Text(if (initialTrip == null) "Create Trip" else "Save Changes")
            }
        }
    }
}
