package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.RoamlyCatalog
import com.example.model.DestinationCatalogItem
import com.example.model.FlightOffer
import com.example.model.HotelOffer
import com.example.model.RestaurantSpot
import com.example.model.SavedItem
import com.example.model.Trip
import com.example.model.UiState
import com.example.model.WeatherSummary
import com.example.ui.components.SkeletonBlock
import com.example.ui.theme.BodoniModaFontFamily
import com.example.ui.theme.DmSansFontFamily
import com.example.ui.theme.RoamlyAlabaster
import com.example.ui.theme.RoamlyAmber
import com.example.ui.theme.RoamlyChampagne
import com.example.ui.theme.RoamlyInk
import com.example.ui.theme.RoamlyObsidian
import com.example.ui.theme.RoamlySage
import com.example.ui.viewmodel.RoamlyViewModel
import com.example.util.ExternalIntents
import kotlin.math.roundToInt

private val EXPLORE_FILTERS = listOf(
    "Top Picks", "Quick Escapes", "Europe", "Asia", "South America",
    "Budget", "Luxury", "Adventure", "Solo", "Hidden Gems"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: RoamlyViewModel,
    onNavigateToTrips: (String) -> Unit,
    onNavigateToAi: () -> Unit
) {
    val context = LocalContext.current
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val tripsState by viewModel.tripsState.collectAsStateWithLifecycle()
    val savedState by viewModel.savedItemsState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName ?: "Explorer"
    val currency = profile?.preferredCurrency ?: "INR"
    val savedItems = (savedState as? UiState.Success)?.data.orEmpty()
    val userTrips = (tripsState as? UiState.Success)?.data.orEmpty()
    val latestTrip = userTrips.firstOrNull()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf("Top Picks") }
    var discoverySegment by rememberSaveable { mutableStateOf(0) } // 0=Flights, 1=Stays, 2=Dining
    var flightTripMode by rememberSaveable { mutableStateOf("Round-trip") }

    var activeDestination by remember { mutableStateOf<DestinationCatalogItem?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var showAllDestinations by rememberSaveable { mutableStateOf(false) }

    val filteredDestinations = remember(searchQuery, selectedFilter, showAllDestinations) {
        RoamlyCatalog.destinations.filter { dest ->
            val matchesSearch = searchQuery.isBlank() ||
                dest.name.contains(searchQuery, ignoreCase = true) ||
                dest.country.contains(searchQuery, ignoreCase = true) ||
                dest.description.contains(searchQuery, ignoreCase = true)
            val matchesFilter = showAllDestinations || searchQuery.isNotBlank() ||
                dest.tags.any { it.equals(selectedFilter, ignoreCase = true) } ||
                dest.region.equals(selectedFilter, ignoreCase = true)
            matchesSearch && matchesFilter
        }
    }

    val filteredFlights = remember(searchQuery) {
        RoamlyCatalog.flights.filter {
            searchQuery.isBlank() ||
                it.route.contains(searchQuery, ignoreCase = true) ||
                it.airline.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredHotels = remember(searchQuery) {
        RoamlyCatalog.hotels.filter {
            searchQuery.isBlank() ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.destination.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredRestaurants = remember(searchQuery) {
        RoamlyCatalog.restaurants.filter {
            searchQuery.isBlank() ||
                it.name.contains(searchQuery, ignoreCase = true) ||
                it.cuisine.contains(searchQuery, ignoreCase = true) ||
                it.destination.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("explore_screen"),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // 1. Minimal Editorial Top Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.firstOrNull()?.uppercase() ?: "R",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.welcome_back),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = displayName,
                            fontFamily = BodoniModaFontFamily,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showSavedSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("saved_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "Saved collection",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = { showNotificationsSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_button")
                    ) {
                        Icon(
                            imageVector = if (userTrips.isNotEmpty()) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                            contentDescription = "Travel alerts",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // 2. Clean Search Bar + Smart Match Entry
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = DmSansFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("universal_search_input"),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable {
                                val q = searchQuery.ifBlank { "Scenic 5-day trip under ₹2,00,000" }
                                viewModel.requestAiStudioMode(2, q)
                                viewModel.runSmartSearchMatch(q, currency)
                                onNavigateToAi()
                            }
                            .testTag("explore_smart_match_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Tune, null, modifier = Modifier.size(13.dp))
                            Text("AI Match", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 3. Minimal Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EXPLORE_FILTERS.forEach { label ->
                    val selected = selectedFilter == label && !showAllDestinations
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(36.dp)
                            .clickable {
                                showAllDestinations = false
                                selectedFilter = label
                            }
                            .testTag("filter_chip_${label.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // 4. Destinations Carousel
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.destinations_title),
                    fontFamily = BodoniModaFontFamily,
                    fontSize = 23.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { showAllDestinations = !showAllDestinations },
                    modifier = Modifier.testTag("view_all_destinations")
                ) {
                    Text(
                        text = if (showAllDestinations) "Filtered" else stringResource(R.string.view_all),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (filteredDestinations.isEmpty()) {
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
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No matching destinations",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Use Roamly Studio to match preferences or generate a custom itinerary.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (searchQuery.isNotBlank()) {
                                    viewModel.setAiDestinationDraft(searchQuery)
                                }
                                onNavigateToAi()
                            },
                            shape = RoundedCornerShape(8.dp),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Filled.Route, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Studio")
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredDestinations, key = { it.id }) { dest ->
                        val isSaved = savedItems.any { it.title == dest.name && it.itemType == "destination" }
                        val formattedPrice = RoamlyCatalog.formatFromUsd(dest.priceFromUsd.toDouble(), currency)
                        DestinationEditorialCard(
                            dest = dest,
                            priceLabel = "From $formattedPrice",
                            isSaved = isSaved,
                            onClick = {
                                activeDestination = dest
                                viewModel.loadWeatherFor(dest.name, dest.lat, dest.lng)
                            },
                            onToggleSave = {
                                val existing = savedItems.firstOrNull { it.title == dest.name && it.itemType == "destination" }
                                if (existing != null) {
                                    viewModel.deleteSavedItem(existing.id)
                                } else {
                                    viewModel.saveItem(
                                        itemType = "destination",
                                        title = dest.name,
                                        subtitle = "${dest.region} · ${dest.bestTime}",
                                        priceLabel = "From $formattedPrice",
                                        folder = "Destinations"
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 5. Planner Discovery Hub (Flights / Stays / Dining)
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Flights, Stays & Dining",
                        fontFamily = BodoniModaFontFamily,
                        fontSize = 21.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onNavigateToAi) {
                        Text(
                            text = "Research",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(
                            Triple(0, "Flights", Icons.Filled.Flight),
                            Triple(1, "Stays", Icons.Filled.Hotel),
                            Triple(2, "Dining", Icons.Filled.Restaurant)
                        ).forEach { (idx, label, icon) ->
                            val selected = discoverySegment == idx
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clickable { discoverySegment = idx }
                                    .testTag("discover_tab_${label.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        when (discoverySegment) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Round-trip", "One-way", "Multi-city").forEach { mode ->
                            val active = flightTripMode == mode
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable { flightTripMode = mode }
                            ) {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                items(filteredFlights, key = { it.id }) { flight ->
                    val multiplier = if (flightTripMode == "One-way") 0.6 else if (flightTripMode == "Multi-city") 1.25 else 1.0
                    val priceLabel = RoamlyCatalog.formatFromUsd(flight.priceUsd * multiplier, currency)
                    FlightDiscoveryCard(
                        flight = flight,
                        priceLabel = priceLabel,
                        activeTrip = latestTrip,
                        onSave = {
                            viewModel.saveItem(
                                itemType = "flight",
                                title = "${flight.airline} · ${flight.route}",
                                subtitle = "$flightTripMode · ${flight.duration} · ${flight.stops}",
                                priceLabel = priceLabel,
                                folder = "Flights"
                            )
                        },
                        onAddToTrip = { trip ->
                            viewModel.addReservation(
                                tripId = trip.id,
                                type = "flight",
                                provider = flight.airline,
                                title = "${flight.route} ($flightTripMode)",
                                confirmationCode = "PLANNED",
                                dateTimeLabel = "Best in ${flight.cheapestMonth}",
                                location = flight.airportFrom,
                                notes = flight.baggageInfo
                            )
                        },
                        onBook = { ExternalIntents.openFlightBooking(context, flight.route) }
                    )
                }
            }
            1 -> {
                items(filteredHotels, key = { it.id }) { hotel ->
                    val rateLabel = RoamlyCatalog.formatFromUsd(hotel.pricePerNightUsd.toDouble(), currency)
                    HotelDiscoveryCard(
                        hotel = hotel,
                        rateLabel = rateLabel,
                        activeTrip = latestTrip,
                        onSave = {
                            viewModel.saveItem(
                                itemType = "hotel",
                                title = hotel.name,
                                subtitle = "${hotel.destination} · ${hotel.neighborhood}",
                                priceLabel = "$rateLabel/night",
                                folder = "Stays"
                            )
                        },
                        onAddToTrip = { trip ->
                            viewModel.addReservation(
                                tripId = trip.id,
                                type = "hotel",
                                provider = hotel.name,
                                title = "Stay in ${hotel.neighborhood}",
                                confirmationCode = "PLANNED",
                                dateTimeLabel = "Check-in ${hotel.checkIn}",
                                location = hotel.destination,
                                notes = hotel.amenities.joinToString(", ")
                            )
                        },
                        onCompare = { ExternalIntents.openHotelBooking(context, hotel.name, hotel.destination) }
                    )
                }
            }
            else -> {
                items(filteredRestaurants, key = { it.id }) { spot ->
                    val estMealCost = RoamlyCatalog.convertFromUsd(45.0, currency)
                    RestaurantDiscoveryCard(
                        spot = spot,
                        activeTrip = latestTrip,
                        onSave = {
                            viewModel.saveItem(
                                itemType = "restaurant",
                                title = spot.name,
                                subtitle = "${spot.cuisine} · ${spot.destination}",
                                priceLabel = spot.priceTier,
                                folder = "Dining"
                            )
                        },
                        onAddToTrip = { trip ->
                            viewModel.addItineraryItem(
                                tripId = trip.id,
                                dayNumber = 1L,
                                sortOrder = 99L,
                                timeSlot = "19:00",
                                title = spot.name,
                                category = "restaurant",
                                location = spot.destination,
                                travelMinutes = 15L,
                                cost = estMealCost,
                                notes = "${spot.cuisine} · ${spot.highlightDish}"
                            )
                        },
                        onOpenMaps = { ExternalIntents.openGoogleMapsPlace(context, "${spot.name} ${spot.destination}") }
                    )
                }
            }
        }
    }

    val destSheetItem = activeDestination
    if (destSheetItem != null) {
        ModalBottomSheet(
            onDismissRequest = { activeDestination = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            DestinationDetailSheet(
                dest = destSheetItem,
                currency = currency,
                weatherState = weatherState,
                onPlanTrip = {
                    activeDestination = null
                    viewModel.createTripFromDestination(destSheetItem, currency) { newTripId ->
                        onNavigateToTrips(newTripId)
                    }
                },
                onCustomizeWithAi = {
                    activeDestination = null
                    viewModel.setAiDestinationDraft("${destSheetItem.name}, ${destSheetItem.country}")
                    viewModel.requestAiStudioMode(2)
                    onNavigateToAi()
                },
                onOpenMaps = { ExternalIntents.openGoogleMapsPlace(context, "${destSheetItem.name} ${destSheetItem.country}") }
            )
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            AlertsSheetContent(trips = userTrips, weatherState = weatherState)
        }
    }

    if (showSavedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavedSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            SavedCollectionSheetContent(
                items = savedItems,
                onDelete = { viewModel.deleteSavedItem(it) }
            )
        }
    }
}

@Composable
private fun DestinationEditorialCard(
    dest: DestinationCatalogItem,
    priceLabel: String,
    isSaved: Boolean,
    onClick: () -> Unit,
    onToggleSave: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(228.dp)
            .height(288.dp)
            .clickable(onClick = onClick)
            .testTag("dest_card_${dest.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = RoamlyCatalog.coverDrawableForKey(dest.coverKey)),
                contentDescription = dest.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Clean solid bottom band for guaranteed contrast without multi-stop harsh gradients
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .align(Alignment.BottomCenter)
                    .background(RoamlyObsidian.copy(alpha = 0.78f))
            )

            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from saved" else "Save destination",
                    tint = if (isSaved) RoamlyChampagne else RoamlyAlabaster
                )
            }

            if (dest.curated) {
                Surface(
                    color = RoamlyAlabaster.copy(alpha = 0.94f),
                    contentColor = RoamlyInk,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = RoamlyInk,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.curated_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = RoamlyInk
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = dest.name,
                    fontFamily = BodoniModaFontFamily,
                    fontSize = 21.sp,
                    color = RoamlyAlabaster
                )
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = RoamlyChampagne
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dest.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoamlyAlabaster.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FlightDiscoveryCard(
    flight: FlightOffer,
    priceLabel: String,
    activeTrip: Trip?,
    onSave: () -> Unit,
    onAddToTrip: (Trip) -> Unit,
    onBook: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = flight.route,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${flight.airline} · ${flight.duration} · ${flight.stops}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lowest fare: ${flight.cheapestMonth} · ${flight.airportFrom}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = flight.baggageInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = RoamlySage
                    )
                }
                val barColor = MaterialTheme.colorScheme.secondary
                val minColor = RoamlySage
                Canvas(modifier = Modifier.width(80.dp).height(24.dp)) {
                    val maxP = (flight.trendPrices.maxOrNull() ?: 1).toFloat()
                    val minP = (flight.trendPrices.minOrNull() ?: 0)
                    val barW = size.width / (flight.trendPrices.size * 1.5f)
                    flight.trendPrices.forEachIndexed { idx, p ->
                        val ratio = (p / maxP).coerceIn(0.2f, 1f)
                        val barH = size.height * ratio
                        drawRoundRect(
                            color = if (p == minP) minColor else barColor.copy(alpha = 0.50f),
                            topLeft = Offset(idx * barW * 1.5f, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onSave,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text("Save", style = MaterialTheme.typography.labelSmall)
                }
                if (activeTrip != null) {
                    OutlinedButton(
                        onClick = { onAddToTrip(activeTrip) },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Filled.Add, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("To Trip", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = onBook,
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text("Book", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun HotelDiscoveryCard(
    hotel: HotelOffer,
    rateLabel: String,
    activeTrip: Trip?,
    onSave: () -> Unit,
    onAddToTrip: (Trip) -> Unit,
    onCompare: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(hotel.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "${hotel.destination} · ${hotel.neighborhood}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${hotel.rating} (${hotel.reviewCount})", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                hotel.amenities.forEach { amenity ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = amenity,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "$rateLabel / night · Check-in ${hotel.checkIn}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSave, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(40.dp)) {
                    Text("Save", style = MaterialTheme.typography.labelSmall)
                }
                if (activeTrip != null) {
                    OutlinedButton(onClick = { onAddToTrip(activeTrip) }, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(40.dp)) {
                        Text("+ Trip", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = onCompare,
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Text("Rates", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun RestaurantDiscoveryCard(
    spot: RestaurantSpot,
    activeTrip: Trip?,
    onSave: () -> Unit,
    onAddToTrip: (Trip) -> Unit,
    onOpenMaps: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 5.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(spot.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = "${spot.cuisine} · ${spot.destination} · ${spot.priceTier}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${spot.rating}", style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Signature: ${spot.highlightDish} · ${spot.hours}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onSave, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(40.dp)) {
                    Text("Save", style = MaterialTheme.typography.labelSmall)
                }
                if (activeTrip != null) {
                    OutlinedButton(onClick = { onAddToTrip(activeTrip) }, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(40.dp)) {
                        Text("+ Itinerary", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = onOpenMaps,
                    shape = RoundedCornerShape(8.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Icon(Icons.Filled.Map, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Map", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun DestinationDetailSheet(
    dest: DestinationCatalogItem,
    currency: String,
    weatherState: UiState<WeatherSummary>,
    onPlanTrip: () -> Unit,
    onCustomizeWithAi: () -> Unit,
    onOpenMaps: () -> Unit
) {
    val dailyLabel = RoamlyCatalog.formatFromUsd(dest.avgDailyBudgetUsd.toDouble(), currency)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "${dest.name}, ${dest.country}",
            fontFamily = BodoniModaFontFamily,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = dest.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Best: ${dest.bestTime}",
                "~$dailyLabel/day",
                "Airport: ${dest.airportCode}"
            ).forEach { badge ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.secondary,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WbSunny, null, tint = RoamlyAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Live Weather · ${dest.name}", style = MaterialTheme.typography.titleMedium)
                }
                when (weatherState) {
                    UiState.Loading -> {
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(0.75f), height = 14.dp)
                        SkeletonBlock(modifier = Modifier.fillMaxWidth(), height = 34.dp)
                    }
                    is UiState.Error -> Text(
                        text = "Live forecast unavailable right now (${weatherState.message}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    is UiState.Success -> {
                        val w = weatherState.data
                        Text(
                            text = "${w.temperatureC.roundToInt()}°C · ${w.conditionLabel} · Rain ${w.rainProbabilityPct}% · Wind ${w.windKmh.roundToInt()} km/h",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (w.dailyForecasts.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                w.dailyForecasts.take(5).forEach { day ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(day.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${day.maxC.roundToInt()}°", style = MaterialTheme.typography.labelMedium)
                                        Text("${day.rainPct}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Text("Must-Visit Highlights", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            dest.highlights.forEach { spot ->
                Text("- $spot", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onCustomizeWithAi, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(44.dp)) {
                Icon(Icons.Filled.Route, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Studio Plan", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = onOpenMaps, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).height(44.dp)) {
                Icon(Icons.Filled.Map, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open Maps", style = MaterialTheme.typography.labelSmall)
            }
        }

        Button(
            onClick = onPlanTrip,
            shape = RoundedCornerShape(8.dp),
            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("plan_trip_here_button")
        ) {
            Text(
                text = "Create Trip from ${dest.name} Template",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun AlertsSheetContent(
    trips: List<Trip>,
    weatherState: UiState<WeatherSummary>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Travel Alerts & Reminders",
            fontFamily = BodoniModaFontFamily,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (trips.isEmpty()) {
            Text(
                "Create a trip to receive check-in reminders, weather advisories, and itinerary updates.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            trips.take(3).forEach { trip ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("Upcoming: ${trip.title}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${trip.destination} · ${trip.startDate} to ${trip.endDate}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (weatherState is UiState.Success) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.WbSunny, null, tint = RoamlyAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "${weatherState.data.destination}: ${weatherState.data.conditionLabel}, ${weatherState.data.temperatureC.roundToInt()}°C",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedCollectionSheetContent(
    items: List<SavedItem>,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Saved Shortlist (${items.size})",
            fontFamily = BodoniModaFontFamily,
            fontSize = 24.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (items.isEmpty()) {
            Text(
                "Tap the heart or Save button on any destination, flight, stay, or restaurant to organize your shortlist.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            items.forEach { item ->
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
                            Text("${item.folder.uppercase()} · ${item.title}", style = MaterialTheme.typography.titleMedium)
                            item.subtitle?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        item.priceLabel?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove saved item", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
