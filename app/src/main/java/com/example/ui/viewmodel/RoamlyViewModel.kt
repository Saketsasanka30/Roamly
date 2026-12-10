package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTravelRepository
import com.example.data.RoamlyCatalog
import com.example.data.RoamlyRepository
import com.example.data.WeatherService
import com.example.model.AiState
import com.example.model.DestinationCatalogItem
import com.example.model.ExtractedReservation
import com.example.model.GeneratedTripPlan
import com.example.model.GroundedAiResult
import com.example.model.GroundingSource
import com.example.model.ItineraryItem
import com.example.model.PackingItem
import com.example.model.Reservation
import com.example.model.SavedItem
import com.example.model.SmartMatchReport
import com.example.model.TranslationResult
import com.example.model.TravelDocument
import com.example.model.Trip
import com.example.model.TripDecisionScore
import com.example.model.TripExpense
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WeatherSummary
import com.example.util.TripPlannerUtils
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatTurn(
    val isUser: Boolean,
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val searchEntryPointHtml: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RoamlyViewModel(
    private val repository: RoamlyRepository,
    private val aiRepository: AiTravelRepository,
    private val weatherService: WeatherService,
    val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _darkMode = MutableStateFlow(true)
    val darkMode: StateFlow<Boolean> = _darkMode.asStateFlow()

    private val _selectedTripId = MutableStateFlow<String?>(null)
    val selectedTripId: StateFlow<String?> = _selectedTripId.asStateFlow()

    private val _aiDestinationDraft = MutableStateFlow("Kyoto, Japan")
    val aiDestinationDraft: StateFlow<String> = _aiDestinationDraft.asStateFlow()

    private val _aiStudioTabRequest = MutableStateFlow<Int?>(null)
    val aiStudioTabRequest: StateFlow<Int?> = _aiStudioTabRequest.asStateFlow()

    private val _smartMatchDraft = MutableStateFlow("")
    val smartMatchDraft: StateFlow<String> = _smartMatchDraft.asStateFlow()

    private val _weatherState = MutableStateFlow<UiState<WeatherSummary>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherSummary>> = _weatherState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatTurn>>(
        listOf(
            ChatTurn(
                isUser = false,
                text = "Welcome to Roamly Studio. Ask to sequence stops, estimate daily INR budgets, or enable Google Search and Maps for live place details."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatTurn>> = _chatMessages.asStateFlow()

    private val _aiChatState = MutableStateFlow<AiState>(AiState.Idle)
    val aiChatState: StateFlow<AiState> = _aiChatState.asStateFlow()

    private val _researchState = MutableStateFlow<UiState<GroundedAiResult?>?>(null)
    val researchState: StateFlow<UiState<GroundedAiResult?>?> = _researchState.asStateFlow()

    private val _researchStreamingText = MutableStateFlow("")
    val researchStreamingText: StateFlow<String> = _researchStreamingText.asStateFlow()

    private val _generatedPlanState = MutableStateFlow<UiState<GeneratedTripPlan?>?>(null)
    val generatedPlanState: StateFlow<UiState<GeneratedTripPlan?>?> = _generatedPlanState.asStateFlow()

    private val _decisionScoreState = MutableStateFlow<UiState<TripDecisionScore?>?>(null)
    val decisionScoreState: StateFlow<UiState<TripDecisionScore?>?> = _decisionScoreState.asStateFlow()

    private val _smartMatchState = MutableStateFlow<UiState<SmartMatchReport?>?>(null)
    val smartMatchState: StateFlow<UiState<SmartMatchReport?>?> = _smartMatchState.asStateFlow()

    private val _translationState = MutableStateFlow<UiState<TranslationResult?>?>(null)
    val translationState: StateFlow<UiState<TranslationResult?>?> = _translationState.asStateFlow()

    private val _extractedReservationState = MutableStateFlow<UiState<ExtractedReservation?>?>(null)
    val extractedReservationState: StateFlow<UiState<ExtractedReservation?>?> = _extractedReservationState.asStateFlow()

    private val aiHistory = mutableListOf<Content>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, initialDisplayName)
        }
        val defaultDest = RoamlyCatalog.destinations.first()
        loadWeatherFor(defaultDest.name, defaultDest.lat, defaultDest.lng)
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val tripsState: StateFlow<UiState<List<Trip>>> =
        repository.observeTrips(currentUserId).toUiStateFlow()

    val savedItemsState: StateFlow<UiState<List<SavedItem>>> =
        repository.observeSavedItems(currentUserId).toUiStateFlow()

    val itineraryState: StateFlow<UiState<List<ItineraryItem>>> =
        _selectedTripId.flatMapLatest { tripId ->
            if (tripId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeItinerary(currentUserId, tripId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    val expensesState: StateFlow<UiState<List<TripExpense>>> =
        _selectedTripId.flatMapLatest { tripId ->
            if (tripId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeExpenses(currentUserId, tripId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    val packingState: StateFlow<UiState<List<PackingItem>>> =
        _selectedTripId.flatMapLatest { tripId ->
            if (tripId.isNullOrBlank()) flowOf(emptyList())
            else repository.observePacking(currentUserId, tripId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    val reservationsState: StateFlow<UiState<List<Reservation>>> =
        _selectedTripId.flatMapLatest { tripId ->
            if (tripId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReservations(currentUserId, tripId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    val documentsState: StateFlow<UiState<List<TravelDocument>>> =
        _selectedTripId.flatMapLatest { tripId ->
            if (tripId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDocuments(currentUserId, tripId)
        }.toUiStateFlow(UiState.Success(emptyList()))

    fun showStatus(msg: String) {
        _statusMessage.value = msg
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleTheme() {
        _darkMode.value = !_darkMode.value
    }

    fun selectTrip(tripId: String?) {
        _selectedTripId.value = tripId
    }

    fun setAiDestinationDraft(destination: String) {
        _aiDestinationDraft.value = destination
    }

    fun requestAiStudioMode(modeIndex: Int, smartMatchQuery: String? = null) {
        _aiStudioTabRequest.value = modeIndex
        if (!smartMatchQuery.isNullOrBlank()) {
            _smartMatchDraft.value = smartMatchQuery
        }
    }

    fun consumeAiStudioModeRequest() {
        _aiStudioTabRequest.value = null
    }

    fun loadWeatherFor(name: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            weatherService.fetchDestinationWeather(name, lat, lng)
                .onSuccess { _weatherState.value = UiState.Success(it) }
                .onFailure { err ->
                    _weatherState.value = UiState.Error(err.localizedMessage ?: "Weather unavailable offline")
                }
        }
    }

    fun refreshWeatherForDestinationName(name: String) {
        val matched = RoamlyCatalog.destinations.firstOrNull {
            it.name.equals(name, ignoreCase = true) ||
                name.contains(it.name, ignoreCase = true) ||
                it.country.equals(name, ignoreCase = true)
        }
        if (matched != null) {
            loadWeatherFor(matched.name, matched.lat, matched.lng)
        }
    }

    // --- Profile ---

    fun updateProfile(
        displayName: String,
        travelStyle: String,
        preferredCurrency: String,
        homeAirport: String
    ) {
        viewModelScope.launch {
            repository.updateUserProfile(
                currentUserId,
                displayName,
                travelStyle,
                preferredCurrency,
                homeAirport
            ).onSuccess {
                _statusMessage.value = "Travel preferences saved"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save preferences"
            }
        }
    }

    // --- Trips & Templates ---

    fun createTrip(
        title: String,
        destination: String,
        country: String,
        startDate: String,
        endDate: String,
        budgetLimit: Double,
        currency: String,
        travelStyle: String,
        visibility: String,
        coverKey: String,
        membersText: String?,
        notes: String?,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.createTrip(
                currentUserId, title, destination, country, startDate, endDate,
                budgetLimit, currency, travelStyle, visibility, coverKey, membersText, notes
            ).onSuccess { tripId ->
                _selectedTripId.value = tripId
                _statusMessage.value = "Trip created"
                onCreated(tripId)
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not create trip"
            }
        }
    }

    fun updateTrip(
        tripId: String,
        title: String,
        destination: String,
        country: String,
        startDate: String,
        endDate: String,
        budgetLimit: Double,
        currency: String,
        travelStyle: String,
        coverKey: String,
        membersText: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.updateTrip(
                currentUserId, tripId, title, destination, country, startDate, endDate,
                budgetLimit, currency, travelStyle, coverKey, membersText, notes
            ).onSuccess {
                _statusMessage.value = "Trip details updated"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not update trip"
            }
        }
    }

    fun createTripFromDestination(dest: DestinationCatalogItem, currency: String, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.createTripFromDestination(currentUserId, dest, currency)
                .onSuccess { tripId ->
                    _selectedTripId.value = tripId
                    _statusMessage.value = "${dest.name} trip added to Trips"
                    onCreated(tripId)
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Could not create trip"
                }
        }
    }

    fun duplicateTrip(trip: Trip) {
        viewModelScope.launch {
            repository.duplicateTrip(currentUserId, trip)
                .onSuccess { _statusMessage.value = "Trip duplicated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Duplicate failed" }
        }
    }

    fun toggleTripVisibility(trip: Trip) {
        viewModelScope.launch {
            repository.toggleTripVisibility(currentUserId, trip)
                .onSuccess {
                    val label = if (trip.visibility == "public") "Private" else "Public"
                    _statusMessage.value = "Trip visibility set to $label"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            if (_selectedTripId.value == tripId) _selectedTripId.value = null
            repository.deleteTrip(currentUserId, tripId)
                .onSuccess { _statusMessage.value = "Trip deleted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // --- Itinerary ---

    fun addItineraryItem(
        tripId: String,
        dayNumber: Long,
        sortOrder: Long,
        timeSlot: String,
        title: String,
        category: String,
        location: String,
        travelMinutes: Long,
        cost: Double,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addItineraryItem(
                currentUserId, tripId, dayNumber, sortOrder, timeSlot, title,
                category, location, travelMinutes, cost, notes
            ).onSuccess {
                _statusMessage.value = "Added to itinerary"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to add stop"
            }
        }
    }

    fun updateItineraryItem(
        tripId: String,
        itemId: String,
        dayNumber: Long,
        timeSlot: String,
        title: String,
        category: String,
        location: String,
        travelMinutes: Long,
        cost: Double,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.updateItineraryItem(
                currentUserId, tripId, itemId, dayNumber, timeSlot, title,
                category, location, travelMinutes, cost, notes
            ).onSuccess {
                _statusMessage.value = "Stop updated"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update stop"
            }
        }
    }

    fun toggleItineraryCompleted(tripId: String, item: ItineraryItem) {
        viewModelScope.launch {
            repository.toggleItineraryCompleted(currentUserId, tripId, item)
        }
    }

    fun moveItineraryItem(tripId: String, items: List<ItineraryItem>, index: Int, direction: Int) {
        val targetIndex = index + direction
        if (targetIndex !in items.indices) return
        viewModelScope.launch {
            repository.swapItineraryOrder(currentUserId, tripId, items[index], items[targetIndex])
        }
    }

    fun deleteItineraryItem(tripId: String, itemId: String) {
        viewModelScope.launch {
            repository.deleteItineraryItem(currentUserId, tripId, itemId)
        }
    }

    // --- Expenses ---

    fun addExpense(
        tripId: String,
        title: String,
        category: String,
        amount: Double,
        currency: String,
        splitCount: Long,
        paidBy: String
    ) {
        viewModelScope.launch {
            repository.addExpense(currentUserId, tripId, title, category, amount, currency, splitCount, paidBy)
                .onSuccess { _statusMessage.value = "Expense recorded" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to record expense" }
        }
    }

    fun deleteExpense(tripId: String, expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(currentUserId, tripId, expenseId)
        }
    }

    // --- Packing ---

    fun addPackingItem(tripId: String, name: String, category: String, quantity: Long) {
        viewModelScope.launch {
            repository.addPackingItem(currentUserId, tripId, name, category, quantity)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not add packing item" }
        }
    }

    fun autoSuggestPacking(trip: Trip, existing: List<PackingItem>) {
        val weather = (_weatherState.value as? UiState.Success)?.data
        val suggestions = TripPlannerUtils.suggestWeatherAwarePacking(trip, weather, existing)
        if (suggestions.isEmpty()) {
            _statusMessage.value = "Your checklist already covers all essentials"
            return
        }
        viewModelScope.launch {
            repository.addPackingItemsBatch(currentUserId, trip.id, suggestions)
                .onSuccess { count ->
                    _statusMessage.value = "Added $count packing essentials"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Could not add suggestions"
                }
        }
    }

    fun togglePackingItem(tripId: String, item: PackingItem) {
        viewModelScope.launch {
            repository.togglePackingItem(currentUserId, tripId, item)
        }
    }

    fun deletePackingItem(tripId: String, itemId: String) {
        viewModelScope.launch {
            repository.deletePackingItem(currentUserId, tripId, itemId)
        }
    }

    // --- Reservations ---

    fun addReservation(
        tripId: String,
        type: String,
        provider: String,
        title: String,
        confirmationCode: String,
        dateTimeLabel: String,
        location: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.addReservation(
                currentUserId, tripId, type, provider, title, confirmationCode, dateTimeLabel, location, notes
            ).onSuccess {
                _statusMessage.value = "Reservation added"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to add reservation"
            }
        }
    }

    fun cycleReservationStatus(tripId: String, res: Reservation) {
        val next = when (res.status) {
            "confirmed" -> "pending"
            "pending" -> "cancelled"
            else -> "confirmed"
        }
        viewModelScope.launch {
            repository.updateReservationStatus(currentUserId, tripId, res.id, next)
                .onSuccess { _statusMessage.value = "Status updated to $next" }
        }
    }

    fun deleteReservation(tripId: String, resId: String) {
        viewModelScope.launch {
            repository.deleteReservation(currentUserId, tripId, resId)
        }
    }

    // --- Documents ---

    fun addTravelDocument(
        tripId: String,
        title: String,
        docType: String,
        referenceNumber: String?,
        expiryDate: String?,
        uriString: String?
    ) {
        viewModelScope.launch {
            repository.addTravelDocument(currentUserId, tripId, title, docType, referenceNumber, expiryDate, uriString)
                .onSuccess { _statusMessage.value = "Document stored" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to store document" }
        }
    }

    fun deleteTravelDocument(tripId: String, docId: String) {
        viewModelScope.launch {
            repository.deleteTravelDocument(currentUserId, tripId, docId)
        }
    }

    // --- Saved Items ---

    fun saveItem(
        itemType: String,
        title: String,
        subtitle: String? = null,
        priceLabel: String? = null,
        folder: String = "Wishlist",
        deepLink: String? = null
    ) {
        viewModelScope.launch {
            repository.addSavedItem(currentUserId, itemType, title, subtitle, priceLabel, folder, deepLink)
                .onSuccess { _statusMessage.value = "Saved to $folder" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save failed" }
        }
    }

    fun deleteSavedItem(savedId: String) {
        viewModelScope.launch {
            repository.deleteSavedItem(currentUserId, savedId)
        }
    }

    // --- Firebase AI Logic ---

    fun sendAiChatMessage(
        userMessage: String,
        activeTripContext: String = "",
        useGoogleSearch: Boolean = false,
        useGoogleMaps: Boolean = false
    ) {
        val trimmed = userMessage.trim()
        if (trimmed.isEmpty()) return

        _chatMessages.value = _chatMessages.value + ChatTurn(isUser = true, text = trimmed)
        _aiChatState.value = AiState.Loading

        viewModelScope.launch {
            try {
                val prompt = if (activeTripContext.isNotBlank()) {
                    "Context (user's active trip): $activeTripContext\n\nTraveler question: $trimmed"
                } else trimmed

                val result = aiRepository.streamChatTurn(
                    history = aiHistory.toList(),
                    prompt = prompt,
                    useGoogleSearch = useGoogleSearch,
                    useGoogleMaps = useGoogleMaps
                ) { partial ->
                    _aiChatState.value = AiState.Streaming(partial)
                }
                if (result.text.isNotBlank()) {
                    aiHistory.add(content("user") { text(prompt) })
                    aiHistory.add(content("model") { text(result.text) })
                    _chatMessages.value = _chatMessages.value + ChatTurn(
                        isUser = false,
                        text = result.text,
                        sources = result.sources,
                        searchEntryPointHtml = result.searchEntryPointHtml
                    )
                    _aiChatState.value = AiState.Idle
                } else {
                    _aiChatState.value = AiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _aiChatState.value = AiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _aiChatState.value = AiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }

    fun runDeepTravelResearch(
        query: String,
        destination: String,
        includeSearch: Boolean,
        includeMaps: Boolean,
        currency: String
    ) {
        val cleanQuery = query.trim().ifBlank { "Best neighborhoods, seasonal weather, transit cards, and local dining" }
        val cleanDest = destination.trim().ifBlank { "Kyoto, Japan" }
        viewModelScope.launch {
            _researchStreamingText.value = ""
            _researchState.value = UiState.Loading
            try {
                val result = aiRepository.streamTravelResearch(
                    query = cleanQuery,
                    destination = cleanDest,
                    includeSearch = includeSearch,
                    includeMaps = includeMaps,
                    currency = currency
                ) { partial ->
                    _researchStreamingText.value = partial
                }
                if (result.text.isNotBlank()) {
                    _researchState.value = UiState.Success(result)
                } else {
                    _researchState.value = UiState.Error("Research returned an empty brief.")
                }
            } catch (e: TimeoutCancellationException) {
                _researchState.value = UiState.Error("Research request timed out. Try narrowing your topic.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep research failed", e)
                _researchState.value = UiState.Error(e.localizedMessage ?: "Research failed.")
            }
        }
    }

    fun generateStructuredTrip(
        destination: String,
        days: Int,
        budget: Double,
        currency: String,
        style: String,
        interests: String
    ) {
        viewModelScope.launch {
            _generatedPlanState.value = UiState.Loading
            try {
                val plan = aiRepository.generateStructuredTripPlan(
                    destination = destination.ifBlank { "Kyoto" },
                    days = days.coerceIn(1, 14),
                    budget = budget.coerceAtLeast(1000.0),
                    currency = currency,
                    style = style.ifBlank { "Culture & Food" },
                    interests = interests.ifBlank { "architecture, local dining, scenic walks" }
                )
                _generatedPlanState.value = UiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Trip generation timed out", e)
                _generatedPlanState.value = UiState.Error("Trip generation timed out. Try a shorter duration.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trip generation failed", e)
                _generatedPlanState.value = UiState.Error(e.localizedMessage ?: "Failed to generate trip.")
            }
        }
    }

    fun evaluateDecisionScore(subject: String, details: String, currency: String) {
        viewModelScope.launch {
            _decisionScoreState.value = UiState.Loading
            try {
                val score = aiRepository.scoreAndDecideTrip(subject, details, currency)
                _decisionScoreState.value = UiState.Success(score)
            } catch (e: TimeoutCancellationException) {
                _decisionScoreState.value = UiState.Error("Evaluation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Decision score failed", e)
                _decisionScoreState.value = UiState.Error(e.localizedMessage ?: "Scoring failed.")
            }
        }
    }

    fun runSmartSearchMatch(query: String, currency: String) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return
        _smartMatchDraft.value = cleanQuery

        val savedList = (savedItemsState.value as? UiState.Success)?.data.orEmpty()
        val catalogText = buildString {
            appendLine("Destinations:")
            RoamlyCatalog.destinations.forEach { d ->
                val price = RoamlyCatalog.formatFromUsd(d.priceFromUsd.toDouble(), currency)
                val daily = RoamlyCatalog.formatFromUsd(d.avgDailyBudgetUsd.toDouble(), currency)
                appendLine("- ${d.name}, ${d.country} (${d.region}) | From $price | ~$daily/day | Best: ${d.bestTime} | Tags: ${d.tags.joinToString()} | ${d.description}")
            }
            appendLine("Flights:")
            RoamlyCatalog.flights.forEach { f ->
                val price = RoamlyCatalog.formatFromUsd(f.priceUsd.toDouble(), currency)
                appendLine("- ${f.airline} ${f.route} | $price | ${f.duration} | ${f.stops} | Cheapest: ${f.cheapestMonth}")
            }
            appendLine("Hotels:")
            RoamlyCatalog.hotels.forEach { h ->
                val rate = RoamlyCatalog.formatFromUsd(h.pricePerNightUsd.toDouble(), currency)
                appendLine("- ${h.name} (${h.destination}, ${h.neighborhood}) | $rate/night | Rating ${h.rating} | ${h.amenities.joinToString()}")
            }
            if (savedList.isNotEmpty()) {
                appendLine("User Saved Shortlist:")
                savedList.forEach { s ->
                    appendLine("- ${s.title} (${s.itemType}, ${s.folder}) ${s.priceLabel.orEmpty()}")
                }
            }
        }

        viewModelScope.launch {
            _smartMatchState.value = UiState.Loading
            try {
                val report = aiRepository.smartSearchAndMatch(cleanQuery, catalogText, currency)
                _smartMatchState.value = UiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                _smartMatchState.value = UiState.Error("Smart match timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart match failed", e)
                _smartMatchState.value = UiState.Error(e.localizedMessage ?: "Matching failed.")
            }
        }
    }

    fun translateTravelPhrase(phrase: String, sourceLang: String, targetLang: String) {
        val clean = phrase.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _translationState.value = UiState.Loading
            try {
                val res = aiRepository.translatePhrase(clean, sourceLang, targetLang)
                _translationState.value = UiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                _translationState.value = UiState.Error("Translation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _translationState.value = UiState.Error(e.localizedMessage ?: "Translation failed.")
            }
        }
    }

    fun saveGeneratedPlanToTrips(plan: GeneratedTripPlan, currency: String, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveGeneratedTripPlan(currentUserId, plan, currency)
                .onSuccess { tripId ->
                    _selectedTripId.value = tripId
                    _statusMessage.value = "${plan.title} saved to your Trips"
                    onSaved(tripId)
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save AI trip"
                }
        }
    }

    fun extractReservationFromEmail(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _extractedReservationState.value = UiState.Loading
            try {
                val parsed = aiRepository.extractReservation(trimmed)
                _extractedReservationState.value = UiState.Success(parsed)
            } catch (e: TimeoutCancellationException) {
                _extractedReservationState.value = UiState.Error("Extraction timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Extraction failed", e)
                _extractedReservationState.value = UiState.Error(e.localizedMessage ?: "Failed to parse booking.")
            }
        }
    }

    fun saveExtractedReservation(tripId: String, extracted: ExtractedReservation) {
        addReservation(
            tripId = tripId,
            type = extracted.type,
            provider = extracted.provider,
            title = extracted.title,
            confirmationCode = extracted.confirmationCode,
            dateTimeLabel = extracted.dateTimeLabel,
            location = extracted.location,
            notes = extracted.notes
        )
        _extractedReservationState.value = null
    }

    companion object {
        private const val TAG = "RoamlyVM"
    }
}
