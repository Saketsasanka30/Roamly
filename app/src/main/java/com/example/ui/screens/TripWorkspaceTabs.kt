package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RoamlyCatalog
import com.example.model.ItineraryItem
import com.example.model.Reservation
import com.example.model.Trip
import com.example.model.UiState
import com.example.ui.theme.BodoniModaFontFamily
import com.example.ui.theme.RoamlyAmber
import com.example.ui.theme.RoamlyBronze
import com.example.ui.theme.RoamlyChampagne
import com.example.ui.theme.RoamlyCoral
import com.example.ui.theme.RoamlySage
import com.example.ui.theme.RoamlySlate
import com.example.ui.viewmodel.RoamlyViewModel
import com.example.util.ExternalIntents
import com.example.util.TripPlannerUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripItineraryTab(trip: Trip, viewModel: RoamlyViewModel) {
    val context = LocalContext.current
    val itineraryState by viewModel.itineraryState.collectAsStateWithLifecycle()
    val items = (itineraryState as? UiState.Success)?.data.orEmpty()
    var selectedDay by rememberSaveable { mutableStateOf(0L) }
    var showAddStop by remember { mutableStateOf(false) }
    var editingStop by remember { mutableStateOf<ItineraryItem?>(null) }

    val availableDays = remember(items) { items.map { it.dayNumber }.distinct().sorted() }
    val visibleItems = remember(items, selectedDay) {
        if (selectedDay == 0L) items else items.filter { it.dayNumber == selectedDay }
    }
    val conflicts = remember(items) { TripPlannerUtils.detectScheduleConflicts(items) }
    val totalTransitMinutes = visibleItems.sumOf { it.travelMinutes }
    val totalPlannedCost = visibleItems.sumOf { it.cost }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${visibleItems.size} stops · ${totalTransitMinutes}m transit · Est. ${RoamlyCatalog.formatMoney(totalPlannedCost, trip.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { showAddStop = true },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Stop", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (availableDays.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (selectedDay == 0L) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selectedDay == 0L) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = if (selectedDay == 0L) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable { selectedDay = 0L }
                    ) {
                        Text(
                            "All Days",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    availableDays.forEach { day ->
                        val active = selectedDay == day
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { selectedDay = day }
                        ) {
                            Text(
                                "Day $day",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No itinerary stops yet. Tap Add Stop to build your day-by-day timeline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            itemsIndexed(visibleItems, key = { _, it -> it.id }) { idx, stop ->
                ItineraryStopCard(
                    stop = stop,
                    currency = trip.currency,
                    conflictWarning = conflicts[stop.id],
                    canMoveUp = idx > 0,
                    canMoveDown = idx < visibleItems.lastIndex,
                    onToggleDone = { viewModel.toggleItineraryCompleted(trip.id, stop) },
                    onEdit = { editingStop = stop },
                    onMoveUp = { viewModel.moveItineraryItem(trip.id, visibleItems, idx, -1) },
                    onMoveDown = { viewModel.moveItineraryItem(trip.id, visibleItems, idx, 1) },
                    onNavigate = {
                        ExternalIntents.openGoogleMapsNavigation(
                            context,
                            "${stop.title} ${stop.location.ifBlank { trip.destination }}"
                        )
                    },
                    onAddCalendar = {
                        ExternalIntents.exportEventToCalendar(
                            context = context,
                            title = "${stop.title} (Day ${stop.dayNumber})",
                            location = stop.location.ifBlank { trip.destination },
                            description = stop.notes ?: "${trip.title} itinerary stop at ${stop.timeSlot}"
                        )
                    },
                    onDelete = { viewModel.deleteItineraryItem(trip.id, stop.id) }
                )
            }
        }
    }

    if (showAddStop) {
        ModalBottomSheet(
            onDismissRequest = { showAddStop = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            ItineraryStopSheet(
                initialStop = null,
                currency = trip.currency,
                defaultLocation = trip.destination,
                defaultDay = if (selectedDay > 0L) selectedDay else 1L,
                nextOrder = (items.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
                onDismiss = { showAddStop = false },
                onSave = { day, time, title, cat, loc, mins, cost, notes ->
                    showAddStop = false
                    viewModel.addItineraryItem(
                        trip.id, day, (items.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
                        time, title, cat, loc, mins, cost, notes
                    )
                }
            )
        }
    }

    val stopToEdit = editingStop
    if (stopToEdit != null) {
        ModalBottomSheet(
            onDismissRequest = { editingStop = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            ItineraryStopSheet(
                initialStop = stopToEdit,
                currency = trip.currency,
                defaultLocation = trip.destination,
                defaultDay = stopToEdit.dayNumber,
                nextOrder = stopToEdit.sortOrder,
                onDismiss = { editingStop = null },
                onSave = { day, time, title, cat, loc, mins, cost, notes ->
                    editingStop = null
                    viewModel.updateItineraryItem(
                        trip.id, stopToEdit.id, day, time, title, cat, loc, mins, cost, notes
                    )
                }
            )
        }
    }
}

@Composable
private fun ItineraryStopCard(
    stop: ItineraryItem,
    currency: String,
    conflictWarning: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onNavigate: () -> Unit,
    onAddCalendar: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleDone, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = if (stop.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = "Mark stop done",
                        tint = if (stop.completed) RoamlySage else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Day ${stop.dayNumber} · ${stop.timeSlot} · ${stop.category.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = stop.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (stop.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${stop.location} · ${stop.travelMinutes}m transit · ${RoamlyCatalog.formatMoney(stop.cost, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (conflictWarning != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = RoamlyAmber.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(start = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, null, tint = RoamlyAmber, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(conflictWarning, style = MaterialTheme.typography.labelSmall, color = RoamlyAmber)
                    }
                }
            }
            if (!stop.notes.isNullOrBlank()) {
                Text(
                    text = stop.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp, top = 4.dp, bottom = 4.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canMoveUp) {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Filled.ArrowUpward, "Move up", modifier = Modifier.size(18.dp))
                    }
                }
                if (canMoveDown) {
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Filled.ArrowDownward, "Move down", modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, "Edit stop", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onAddCalendar) {
                    Icon(Icons.Filled.CalendarMonth, "Add to Calendar", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onNavigate) {
                    Icon(Icons.Filled.Map, "Navigate in Maps", tint = RoamlySlate, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, "Delete stop", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ItineraryStopSheet(
    initialStop: ItineraryItem?,
    currency: String,
    defaultLocation: String,
    defaultDay: Long,
    nextOrder: Long,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, Long, Double, String?) -> Unit
) {
    var title by remember(initialStop) { mutableStateOf(initialStop?.title ?: "") }
    var dayText by remember(initialStop) { mutableStateOf((initialStop?.dayNumber ?: defaultDay).toString()) }
    var timeText by remember(initialStop) { mutableStateOf(initialStop?.timeSlot ?: "10:00") }
    var category by remember(initialStop) { mutableStateOf(initialStop?.category ?: "attraction") }
    var location by remember(initialStop) { mutableStateOf(initialStop?.location ?: defaultLocation) }
    var minsText by remember(initialStop) { mutableStateOf((initialStop?.travelMinutes ?: 15L).toString()) }
    var costText by remember(initialStop) { mutableStateOf((initialStop?.cost?.toInt() ?: 0).toString()) }
    var notes by remember(initialStop) { mutableStateOf(initialStop?.notes ?: "") }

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
            text = if (initialStop == null) "Add Itinerary Stop (#$nextOrder)" else "Edit Stop",
            fontFamily = BodoniModaFontFamily,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("attraction", "restaurant", "flight", "hotel", "transit", "activity").forEach { cat ->
                val active = category == cat
                Surface(
                    color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { category = cat }
                ) {
                    Text(
                        cat,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = dayText,
                onValueChange = { dayText = it },
                label = { Text("Day") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = timeText,
                onValueChange = { timeText = it },
                label = { Text("Time (HH:mm)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location / Neighborhood") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = minsText,
                onValueChange = { minsText = it },
                label = { Text("Transit (min)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text("Est. Cost ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onSave(
                        dayText.toLongOrNull() ?: 1L,
                        timeText.ifBlank { "10:00" },
                        title.ifBlank { "City Walk" },
                        category,
                        location,
                        minsText.toLongOrNull() ?: 15L,
                        costText.toDoubleOrNull() ?: 0.0,
                        notes.ifBlank { null }
                    )
                },
                shape = RoundedCornerShape(8.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text(if (initialStop == null) "Add Stop" else "Save Stop")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripBookingsTab(
    trip: Trip,
    viewModel: RoamlyViewModel,
    onNavigateToAi: () -> Unit
) {
    val context = LocalContext.current
    val resState by viewModel.reservationsState.collectAsStateWithLifecycle()
    val reservations = (resState as? UiState.Success)?.data.orEmpty()
    var navMode by rememberSaveable { mutableStateOf("d") }
    var showAddRes by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Route & Transit Mode", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple("d", "Drive", Icons.Filled.DirectionsCar),
                            Triple("w", "Walk", Icons.Filled.DirectionsWalk),
                            Triple("b", "Cycle", Icons.Filled.DirectionsBike),
                            Triple("r", "Transit", Icons.Filled.DirectionsTransit)
                        ).forEach { (code, label, icon) ->
                            val active = navMode == code
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { navMode = code }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(icon, null, modifier = Modifier.size(16.dp))
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { ExternalIntents.openGoogleMapsNavigation(context, "${trip.destination} ${trip.country}", navMode) },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Filled.Map, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Directions in Google Maps", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Reservations (${reservations.size})",
                    fontFamily = BodoniModaFontFamily,
                    fontSize = 21.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.requestAiStudioMode(3)
                            onNavigateToAi()
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Filled.ReceiptLong, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan Email", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = { showAddRes = true },
                        shape = RoundedCornerShape(8.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Text("+ Add", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (reservations.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Store flight, hotel, rail, and dining confirmation codes or extract booking details from email text in Studio.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(reservations, key = { it.id }) { res ->
                ReservationCard(
                    res = res,
                    onCopyCode = {
                        ExternalIntents.copyToClipboard(context, "Confirmation Code", res.confirmationCode)
                        viewModel.showStatus("Copied code ${res.confirmationCode}")
                    },
                    onToggleStatus = { viewModel.cycleReservationStatus(trip.id, res) },
                    onAddCalendar = {
                        ExternalIntents.exportEventToCalendar(
                            context,
                            "${res.provider}: ${res.title}",
                            res.location ?: trip.destination,
                            "Confirmation: ${res.confirmationCode} (${res.dateTimeLabel})"
                        )
                    },
                    onDelete = { viewModel.deleteReservation(trip.id, res.id) }
                )
            }
        }
    }

    if (showAddRes) {
        ModalBottomSheet(
            onDismissRequest = { showAddRes = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            AddReservationSheet(
                onDismiss = { showAddRes = false },
                onSave = { type, provider, title, code, dt, loc ->
                    showAddRes = false
                    viewModel.addReservation(trip.id, type, provider, title, code, dt, loc, null)
                }
            )
        }
    }
}

@Composable
private fun ReservationCard(
    res: Reservation,
    onCopyCode: () -> Unit,
    onToggleStatus: () -> Unit,
    onAddCalendar: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (res.status) {
        "confirmed" -> RoamlySage
        "pending" -> RoamlyAmber
        else -> RoamlyCoral
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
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
                    text = "${res.type.uppercase()} · ${res.provider}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    contentColor = statusColor,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable(onClick = onToggleStatus)
                ) {
                    Text(
                        text = res.status.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(res.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "Code: ${res.confirmationCode} · ${res.dateTimeLabel}${res.location?.let { " · $it" } ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onCopyCode) {
                    Icon(Icons.Filled.ContentCopy, "Copy confirmation code", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onAddCalendar) {
                    Icon(Icons.Filled.CalendarMonth, "Add to Calendar", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, "Delete reservation", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun AddReservationSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?) -> Unit
) {
    var type by remember { mutableStateOf("flight") }
    var provider by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var dateTime by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Add Reservation", fontFamily = BodoniModaFontFamily, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("flight", "hotel", "restaurant", "train", "activity").forEach { t ->
                val active = type == t
                Surface(
                    color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { type = t }
                ) {
                    Text(
                        t,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Airline / Hotel / Venue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Booking Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Conf. Code") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = dateTime, onValueChange = { dateTime = it }, label = { Text("Date & Time") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp)) { Text("Cancel") }
            Button(
                onClick = {
                    onSave(
                        type,
                        provider.ifBlank { "Carrier" },
                        title.ifBlank { "Reservation" },
                        code.ifBlank { "CONF-101" },
                        dateTime.ifBlank { "Upcoming" },
                        location.ifBlank { null }
                    )
                },
                shape = RoundedCornerShape(8.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f).height(46.dp)
            ) { Text("Save") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripBudgetTab(trip: Trip, viewModel: RoamlyViewModel) {
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val itineraryState by viewModel.itineraryState.collectAsStateWithLifecycle()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()
    val itinerary = (itineraryState as? UiState.Success)?.data.orEmpty()

    var displayCurrency by rememberSaveable { mutableStateOf(trip.currency) }
    var showAddExpense by remember { mutableStateOf(false) }

    val totalSpentNative = expenses.sumOf { it.amount }
    val convertedSpent = RoamlyCatalog.convert(totalSpentNative, trip.currency, displayCurrency)
    val convertedBudget = RoamlyCatalog.convert(trip.budgetLimit, trip.currency, displayCurrency)
    val convertedPlanned = RoamlyCatalog.convert(itinerary.sumOf { it.cost }, trip.currency, displayCurrency)
    val remaining = (convertedBudget - convertedSpent).coerceAtLeast(0.0)
    val ratio = if (trip.budgetLimit > 0) (totalSpentNative / trip.budgetLimit).toFloat().coerceIn(0f, 1f) else 0f
    val tripDays = remember(trip.startDate, trip.endDate) {
        TripPlannerUtils.computeDateInsights(trip.startDate, trip.endDate).totalDays
    }
    val dailyBudgetAvg = if (tripDays > 0) (convertedBudget / tripDays) else convertedBudget

    val byCategory = remember(expenses) {
        expenses.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }
    // Refined mineral & neutral palette (zero purple / neon)
    val palette = listOf(RoamlyChampagne, RoamlySlate, RoamlySage, RoamlyAmber, RoamlyCoral, RoamlyBronze)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Logged Spend", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = RoamlyCatalog.formatMoney(convertedSpent, displayCurrency),
                                fontFamily = BodoniModaFontFamily,
                                fontSize = 28.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Remaining ($tripDays d)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${RoamlyCatalog.formatMoney(remaining, displayCurrency)} / ${RoamlyCatalog.formatMoney(convertedBudget, displayCurrency)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (totalSpentNative > trip.budgetLimit) RoamlyCoral else RoamlySage
                            )
                        }
                    }

                    Text(
                        text = "Target ~${RoamlyCatalog.formatMoney(dailyBudgetAvg, displayCurrency)}/day · Itinerary est. ${RoamlyCatalog.formatMoney(convertedPlanned, displayCurrency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LinearProgressIndicator(
                        progress = { ratio },
                        color = if (totalSpentNative > trip.budgetLimit) RoamlyCoral else MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )

                    if (byCategory.isNotEmpty() && totalSpentNative > 0.0) {
                        val entries = byCategory.entries.toList()
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            var startX = 0f
                            entries.forEachIndexed { i, entry ->
                                val w = ((entry.value / totalSpentNative).toFloat()) * size.width
                                drawRoundRect(
                                    color = palette[i % palette.size],
                                    topLeft = Offset(startX, 0f),
                                    size = Size(w.coerceAtLeast(4f), size.height),
                                    cornerRadius = CornerRadius(4f, 4f)
                                )
                                startX += w
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            entries.forEachIndexed { idx, (cat, amt) ->
                                val convAmt = RoamlyCatalog.convert(amt, trip.currency, displayCurrency)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette[idx % palette.size])
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${cat.replaceFirstChar { it.uppercase() }} ${RoamlyCatalog.formatMoney(convAmt, displayCurrency)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RoamlyCatalog.currencyRatesFromUsd.keys.forEach { code ->
                            val active = displayCurrency == code
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clickable { displayCurrency = code }
                            ) {
                                Text(
                                    code,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Expenses & Splits",
                    fontFamily = BodoniModaFontFamily,
                    fontSize = 21.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { showAddExpense = true },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Expense", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        "Log flights, stays, dining, and group splits to track per-person shares in ${trip.currency}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(expenses, key = { it.id }) { exp ->
                val convertedExp = RoamlyCatalog.convert(exp.amount, exp.currency, displayCurrency)
                val perPerson = if (exp.splitCount > 1) convertedExp / exp.splitCount else convertedExp
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${exp.category.uppercase()} · Paid by ${exp.paidBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(exp.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            if (exp.splitCount > 1) {
                                Text(
                                    "Split ${exp.splitCount} ways · ${RoamlyCatalog.formatMoney(perPerson, displayCurrency)} each",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RoamlySage
                                )
                            }
                        }
                        Text(RoamlyCatalog.formatMoney(convertedExp, displayCurrency), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { viewModel.deleteExpense(trip.id, exp.id) }) {
                            Icon(Icons.Filled.Delete, "Delete expense", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddExpense) {
        ModalBottomSheet(
            onDismissRequest = { showAddExpense = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            AddExpenseSheet(
                currency = trip.currency,
                onDismiss = { showAddExpense = false },
                onSave = { title, cat, amount, split, paidBy ->
                    showAddExpense = false
                    viewModel.addExpense(trip.id, title, cat, amount, trip.currency, split, paidBy)
                }
            )
        }
    }
}

@Composable
private fun AddExpenseSheet(
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("food") }
    var amountText by remember { mutableStateOf("") }
    var splitText by remember { mutableStateOf("1") }
    var paidBy by remember { mutableStateOf("Me") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Log Expense ($currency)", fontFamily = BodoniModaFontFamily, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("flight", "hotel", "food", "transport", "activity", "shopping").forEach { cat ->
                val active = category == cat
                Surface(
                    color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clickable { category = cat }
                ) {
                    Text(
                        cat,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = splitText,
                onValueChange = { splitText = it },
                label = { Text("Split Ways") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(value = paidBy, onValueChange = { paidBy = it }, label = { Text("Paid By") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(46.dp)) { Text("Cancel") }
            Button(
                onClick = {
                    val defaultAmt = if (currency.equals("INR", true)) 1500.0 else 25.0
                    onSave(
                        title.ifBlank { "Travel Expense" },
                        category,
                        amountText.toDoubleOrNull() ?: defaultAmt,
                        splitText.toLongOrNull() ?: 1L,
                        paidBy.ifBlank { "Me" }
                    )
                },
                shape = RoundedCornerShape(8.dp),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.weight(1f).height(46.dp)
            ) { Text("Record") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripPackDocsTab(trip: Trip, viewModel: RoamlyViewModel) {
    val context = LocalContext.current
    val packState by viewModel.packingState.collectAsStateWithLifecycle()
    val docsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val packing = (packState as? UiState.Success)?.data.orEmpty()
    val docs = (docsState as? UiState.Success)?.data.orEmpty()

    var selectedCategory by rememberSaveable { mutableStateOf("all") }
    var showAddPack by remember { mutableStateOf(false) }
    var showAddDoc by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addTravelDocument(
                tripId = trip.id,
                title = "Trip Photo / Pass",
                docType = "other",
                referenceNumber = "Photo Picker",
                expiryDate = null,
                uriString = uri.toString()
            )
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addTravelDocument(
                tripId = trip.id,
                title = "Imported Travel File",
                docType = "ticket",
                referenceNumber = "Files",
                expiryDate = null,
                uriString = uri.toString()
            )
        }
    }

    val filteredPacking = remember(packing, selectedCategory) {
        val base = if (selectedCategory == "all") packing else packing.filter { it.category == selectedCategory }
        base.sortedBy { it.packed }
    }
    val packedCount = packing.count { it.packed }
    val packRatio = if (packing.isNotEmpty()) packedCount.toFloat() / packing.size else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Packing ($packedCount/${packing.size})", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.autoSuggestPacking(trip, packing) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Icon(Icons.Filled.Tune, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Suggest", style = MaterialTheme.typography.labelSmall)
                            }
                            Button(
                                onClick = { showAddPack = true },
                                shape = RoundedCornerShape(8.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text("+ Item", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { packRatio },
                        color = RoamlySage,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("all", "clothing", "documents", "electronics", "toiletries", "medicine", "accessories").forEach { cat ->
                            val active = selectedCategory == cat
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        items(filteredPacking, key = { it.id }) { item ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.togglePackingItem(trip.id, item) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (item.packed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (item.packed) RoamlySage else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${item.name} x${item.quantity}",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = if (item.packed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(item.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { viewModel.deletePackingItem(trip.id, item.id) }) {
                        Icon(Icons.Filled.Delete, "Delete item", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                "Travel Documents Vault",
                fontFamily = BodoniModaFontFamily,
                fontSize = 21.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Filled.Description, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelSmall)
                }
                Button(
                    onClick = { showAddDoc = true },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text("+ Note", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        items(docs, key = { it.id }) { doc ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(doc.docType.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text(doc.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        val meta = listOfNotNull(doc.referenceNumber, doc.expiryDate?.let { "Exp $it" }).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!doc.uriString.isNullOrBlank()) {
                        IconButton(onClick = { ExternalIntents.openUri(context, doc.uriString) }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, "Open file", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { viewModel.deleteTravelDocument(trip.id, doc.id) }) {
                        Icon(Icons.Filled.Delete, "Delete document", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showAddPack) {
        ModalBottomSheet(
            onDismissRequest = { showAddPack = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            var name by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("clothing") }
            var qty by remember { mutableStateOf("1") }
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Packing Item", fontFamily = BodoniModaFontFamily, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("clothing", "toiletries", "electronics", "documents", "medicine", "accessories").forEach { cat ->
                        val active = category == cat
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { category = cat }
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        showAddPack = false
                        viewModel.addPackingItem(trip.id, name.ifBlank { "Travel Essential" }, category, qty.toLongOrNull() ?: 1L)
                    },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) { Text("Add to Checklist") }
            }
        }
    }

    if (showAddDoc) {
        ModalBottomSheet(
            onDismissRequest = { showAddDoc = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            var title by remember { mutableStateOf("") }
            var docType by remember { mutableStateOf("passport") }
            var refNum by remember { mutableStateOf("") }
            var expiry by remember { mutableStateOf("") }
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Travel Document", fontFamily = BodoniModaFontFamily, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("passport", "visa", "ticket", "hotel", "insurance", "other").forEach { t ->
                        val active = docType == t
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { docType = t }
                        ) {
                            Text(t, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                OutlinedTextField(value = refNum, onValueChange = { refNum = it }, label = { Text("Reference / Policy Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        showAddDoc = false
                        viewModel.addTravelDocument(trip.id, title.ifBlank { "Passport" }, docType, refNum.ifBlank { null }, expiry.ifBlank { null }, null)
                    },
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) { Text("Save Document") }
            }
        }
    }
}
