package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiState {
    data object Idle : AiState
    data object Loading : AiState
    data class Streaming(val text: String) : AiState
    data class Success(val text: String) : AiState
    data class Error(val message: String) : AiState
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Traveler",
    val travelStyle: String = "Balanced Explorer",
    val preferredCurrency: String = "INR",
    val homeAirport: String = "DEL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Trip(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val destination: String = "",
    val country: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val budgetLimit: Double = 210000.0,
    val currency: String = "INR",
    val travelStyle: String = "Culture",
    val visibility: String = "private",
    val coverKey: String = "ireland",
    val membersText: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ItineraryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val dayNumber: Long = 1L,
    val sortOrder: Long = 0L,
    val timeSlot: String = "09:00",
    val title: String = "",
    val category: String = "activity",
    val location: String = "",
    val travelMinutes: Long = 15L,
    val cost: Double = 0.0,
    val notes: String? = null,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TripExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val title: String = "",
    val category: String = "food",
    val amount: Double = 0.0,
    val currency: String = "INR",
    val splitCount: Long = 1L,
    val paidBy: String = "Me",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PackingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val name: String = "",
    val category: String = "clothing",
    val quantity: Long = 1L,
    val packed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Reservation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val type: String = "flight",
    val provider: String = "",
    val title: String = "",
    val confirmationCode: String = "",
    val dateTimeLabel: String = "",
    val location: String? = null,
    val status: String = "confirmed",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TravelDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tripId: String = "",
    val title: String = "",
    val docType: String = "ticket",
    val referenceNumber: String? = null,
    val expiryDate: String? = null,
    val uriString: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "destination",
    val title: String = "",
    val subtitle: String? = null,
    val priceLabel: String? = null,
    val folder: String = "Wishlist",
    val deepLink: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Domain Catalog & Live Weather / AI Models

data class DestinationCatalogItem(
    val id: String,
    val name: String,
    val country: String,
    val region: String,
    val priceFromUsd: Int,
    val description: String,
    val curated: Boolean,
    val coverKey: String,
    val tags: List<String>,
    val bestTime: String,
    val avgDailyBudgetUsd: Int,
    val airportCode: String,
    val lat: Double,
    val lng: Double,
    val highlights: List<String>
)

data class FlightOffer(
    val id: String,
    val airline: String,
    val route: String,
    val airportFrom: String,
    val airportTo: String,
    val duration: String,
    val stops: String,
    val baggageInfo: String,
    val priceUsd: Int,
    val trendPrices: List<Int>,
    val cheapestMonth: String
)

data class HotelOffer(
    val id: String,
    val name: String,
    val destination: String,
    val rating: Double,
    val reviewCount: Int,
    val pricePerNightUsd: Int,
    val amenities: List<String>,
    val checkIn: String,
    val checkOut: String,
    val neighborhood: String
)

data class RestaurantSpot(
    val id: String,
    val name: String,
    val destination: String,
    val cuisine: String,
    val priceTier: String,
    val rating: Double,
    val hours: String,
    val highlightDish: String
)

data class WeatherSummary(
    val destination: String,
    val temperatureC: Double,
    val windKmh: Double,
    val rainProbabilityPct: Int,
    val conditionLabel: String,
    val dailyForecasts: List<DailyWeather>
)

data class DailyWeather(
    val dateLabel: String,
    val minC: Double,
    val maxC: Double,
    val rainPct: Int
)

data class GeneratedItineraryStop(
    val dayNumber: Int,
    val timeSlot: String,
    val title: String,
    val category: String,
    val location: String,
    val travelMinutes: Int,
    val estimatedCost: Double,
    val notes: String
)

data class GeneratedTripPlan(
    val title: String,
    val destination: String,
    val country: String,
    val estimatedBudget: Double,
    val travelStyle: String,
    val summary: String,
    val stops: List<GeneratedItineraryStop>,
    val packingEssentials: List<String>
)

data class ExtractedReservation(
    val type: String,
    val provider: String,
    val title: String,
    val confirmationCode: String,
    val dateTimeLabel: String,
    val location: String,
    val notes: String
)

// Grounded AI, Scoring, Smart Match, and Live Translation Models

data class GroundingSource(
    val title: String,
    val uri: String,
    val subtitle: String,
    val isGoogleMaps: Boolean
)

data class GroundedAiResult(
    val text: String,
    val webQueries: List<String> = emptyList(),
    val sources: List<GroundingSource> = emptyList(),
    val searchEntryPointHtml: String? = null
)

data class TripScoreDimension(
    val name: String,
    val score: Int,
    val note: String
)

data class TripDecisionScore(
    val subject: String,
    val overallScore: Int,
    val verdict: String,
    val summary: String,
    val dimensions: List<TripScoreDimension>,
    val actionItems: List<String>,
    val tradeoffNote: String
)

data class SmartMatchRecommendation(
    val title: String,
    val category: String,
    val matchScore: Int,
    val estimatedBudgetLabel: String,
    val reason: String
)

data class SmartMatchReport(
    val summary: String,
    val recommendations: List<SmartMatchRecommendation>
)

data class TranslationResult(
    val sourceLanguage: String,
    val targetLanguage: String,
    val translatedText: String,
    val phoneticGuide: String,
    val culturalTip: String
)
