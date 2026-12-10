package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.DestinationCatalogItem
import com.example.model.GeneratedTripPlan
import com.example.model.ItineraryItem
import com.example.model.PackingItem
import com.example.model.Reservation
import com.example.model.SavedItem
import com.example.model.TravelDocument
import com.example.model.Trip
import com.example.model.TripExpense
import com.example.model.UserProfile
import com.example.util.SuggestedPackItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RoamlyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.handleFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun ensureUserProfile(userId: String, defaultName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultName.trim().ifBlank { "Traveler" }.take(80)
                docRef.set(
                    mapOf(
                        "userId" to userId,
                        "displayName" to safeName,
                        "travelStyle" to "Balanced Explorer",
                        "preferredCurrency" to "INR",
                        "homeAirport" to "DEL",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        travelStyle: String,
        preferredCurrency: String,
        homeAirport: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeCurrency = preferredCurrency.trim().uppercase().take(6).let {
                if (it.length >= 3) it else "INR"
            }
            val safeAirport = homeAirport.trim().uppercase().take(10).let {
                if (it.length >= 2) it else "DEL"
            }
            db.collection("users").document(userId).update(
                mapOf(
                    "displayName" to displayName.trim().ifBlank { "Traveler" }.take(80),
                    "travelStyle" to travelStyle.trim().ifBlank { "Balanced Explorer" }.take(40),
                    "preferredCurrency" to safeCurrency,
                    "homeAirport" to safeAirport,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Trips ---

    fun observeTrips(userId: String): Flow<List<Trip>> = flow {
        val path = "users/$userId/trips"
        emitAll(
            db.collection("users").document(userId).collection("trips")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Trip::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createTrip(
        userId: String,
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
        membersText: String? = null,
        notes: String? = null
    ): Result<String> {
        var path = "users/$userId/trips"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("trips").document()
            path = docRef.path
            val safeCurrency = currency.trim().uppercase().take(6).let { if (it.length >= 3) it else "INR" }
            val payload = mapOf(
                "userId" to userId,
                "title" to title.trim().ifBlank { "$destination Escape" }.take(120),
                "destination" to destination.trim().ifBlank { "Kyoto" }.take(120),
                "country" to country.trim().ifBlank { "Japan" }.take(80),
                "startDate" to startDate.trim().ifBlank { "2026-12-15" }.take(30),
                "endDate" to endDate.trim().ifBlank { "2026-12-21" }.take(30),
                "budgetLimit" to budgetLimit.coerceIn(0.0, 10_000_000.0),
                "currency" to safeCurrency,
                "travelStyle" to travelStyle.trim().ifBlank { "Culture" }.take(40),
                "visibility" to if (visibility == "public") "public" else "private",
                "coverKey" to coverKey.trim().ifBlank { "ireland" }.take(40),
                "membersText" to membersText?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTrip(
        userId: String,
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
    ): Result<Unit> {
        val path = "users/$userId/trips/$tripId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeCurrency = currency.trim().uppercase().take(6).let { if (it.length >= 3) it else "INR" }
            val updates = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "$destination Escape" }.take(120),
                "destination" to destination.trim().ifBlank { "Kyoto" }.take(120),
                "country" to country.trim().ifBlank { "Japan" }.take(80),
                "startDate" to startDate.trim().ifBlank { "2026-12-15" }.take(30),
                "endDate" to endDate.trim().ifBlank { "2026-12-21" }.take(30),
                "budgetLimit" to budgetLimit.coerceIn(0.0, 10_000_000.0),
                "currency" to safeCurrency,
                "travelStyle" to travelStyle.trim().ifBlank { "Culture" }.take(40),
                "coverKey" to coverKey.trim().ifBlank { "ireland" }.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanMembers = membersText?.trim()?.take(300)
            updates["membersText"] = if (!cleanMembers.isNullOrEmpty()) cleanMembers else FieldValue.delete()
            val cleanNotes = notes?.trim()?.take(1000)
            updates["notes"] = if (!cleanNotes.isNullOrEmpty()) cleanNotes else FieldValue.delete()

            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createTripFromDestination(
        userId: String,
        dest: DestinationCatalogItem,
        currency: String
    ): Result<String> {
        val convertedBudget = RoamlyCatalog.convertFromUsd(dest.priceFromUsd.toDouble(), currency)
        val convertedStopCost = RoamlyCatalog.convertFromUsd(35.0, currency)
        val created = createTrip(
            userId = userId,
            title = "${dest.name} Discovery",
            destination = dest.name,
            country = dest.country,
            startDate = "2026-12-18",
            endDate = "2026-12-23",
            budgetLimit = convertedBudget,
            currency = currency,
            travelStyle = dest.tags.firstOrNull() ?: "Curated",
            visibility = "private",
            coverKey = dest.coverKey,
            notes = dest.description
        )
        val tripId = created.getOrNull() ?: return created
        dest.highlights.forEachIndexed { idx, spot ->
            addItineraryItem(
                userId = userId,
                tripId = tripId,
                dayNumber = (idx / 2 + 1).toLong(),
                sortOrder = idx.toLong(),
                timeSlot = if (idx % 2 == 0) "09:30" else "14:30",
                title = spot,
                category = "attraction",
                location = "${dest.name}, ${dest.country}",
                travelMinutes = 20L,
                cost = convertedStopCost,
                notes = "Curated highlight in ${dest.name}"
            )
        }
        addPackingItem(userId, tripId, "Passport & Boarding Pass", "documents", 1L)
        addPackingItem(userId, tripId, "Universal Travel Adapter", "electronics", 1L)
        addPackingItem(userId, tripId, "All-Weather Layer Jacket", "clothing", 1L)
        return Result.success(tripId)
    }

    suspend fun saveGeneratedTripPlan(
        userId: String,
        plan: GeneratedTripPlan,
        currency: String
    ): Result<String> {
        val cover = when {
            plan.country.contains("Japan", ignoreCase = true) -> "japan"
            plan.country.contains("Norway", ignoreCase = true) -> "norway"
            plan.country.contains("Ireland", ignoreCase = true) -> "ireland"
            else -> "iceland"
        }
        val created = createTrip(
            userId = userId,
            title = plan.title,
            destination = plan.destination,
            country = plan.country,
            startDate = "2026-12-20",
            endDate = "2026-12-26",
            budgetLimit = plan.estimatedBudget,
            currency = currency,
            travelStyle = plan.travelStyle,
            visibility = "private",
            coverKey = cover,
            notes = plan.summary
        )
        val tripId = created.getOrNull() ?: return created
        plan.stops.forEachIndexed { idx, stop ->
            val safeCategory = stop.category.lowercase().let {
                if (it in setOf("flight", "hotel", "restaurant", "attraction", "transit", "activity")) it else "activity"
            }
            addItineraryItem(
                userId = userId,
                tripId = tripId,
                dayNumber = stop.dayNumber.coerceIn(1, 60).toLong(),
                sortOrder = idx.toLong(),
                timeSlot = stop.timeSlot.ifBlank { "10:00" }.take(30),
                title = stop.title,
                category = safeCategory,
                location = stop.location,
                travelMinutes = stop.travelMinutes.coerceIn(0, 1440).toLong(),
                cost = stop.estimatedCost.coerceAtLeast(0.0),
                notes = stop.notes
            )
        }
        plan.packingEssentials.take(12).forEach { itemName ->
            addPackingItem(userId, tripId, itemName, "clothing", 1L)
        }
        return Result.success(tripId)
    }

    suspend fun duplicateTrip(userId: String, source: Trip): Result<String> {
        return createTrip(
            userId = userId,
            title = "${source.title} (Copy)".take(120),
            destination = source.destination,
            country = source.country,
            startDate = source.startDate,
            endDate = source.endDate,
            budgetLimit = source.budgetLimit,
            currency = source.currency,
            travelStyle = source.travelStyle,
            visibility = "private",
            coverKey = source.coverKey,
            membersText = source.membersText,
            notes = source.notes
        )
    }

    suspend fun toggleTripVisibility(userId: String, trip: Trip): Result<Unit> {
        val path = "users/$userId/trips/${trip.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val next = if (trip.visibility == "public") "private" else "public"
            db.collection("users").document(userId).collection("trips").document(trip.id)
                .update(mapOf("visibility" to next, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTrip(userId: String, tripId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(userId).collection("trips").document(tripId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Itinerary ---

    fun observeItinerary(userId: String, tripId: String): Flow<List<ItineraryItem>> = flow {
        val path = "users/$userId/trips/$tripId/itinerary"
        emitAll(
            db.collection("users").document(userId).collection("trips").document(tripId)
                .collection("itinerary")
                .orderBy("dayNumber", Query.Direction.ASCENDING)
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(ItineraryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addItineraryItem(
        userId: String,
        tripId: String,
        dayNumber: Long,
        sortOrder: Long,
        timeSlot: String,
        title: String,
        category: String,
        location: String,
        travelMinutes: Long,
        cost: Double,
        notes: String? = null
    ): Result<Unit> {
        var path = "users/$userId/trips/$tripId/itinerary"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
                .collection("trips").document(tripId)
                .collection("itinerary").document()
            path = docRef.path
            val safeCategory = category.lowercase().let {
                if (it in setOf("flight", "hotel", "restaurant", "attraction", "transit", "activity")) it else "activity"
            }
            val payload = mapOf(
                "userId" to userId,
                "tripId" to tripId,
                "dayNumber" to dayNumber.coerceIn(1L, 60L),
                "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                "timeSlot" to timeSlot.trim().ifBlank { "10:00" }.take(30),
                "title" to title.trim().ifBlank { "Stop" }.take(140),
                "category" to safeCategory,
                "location" to location.trim().take(160),
                "travelMinutes" to travelMinutes.coerceIn(0L, 1440L),
                "cost" to cost.coerceIn(0.0, 1_000_000.0),
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateItineraryItem(
        userId: String,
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
    ): Result<Unit> {
        val path = "users/$userId/trips/$tripId/itinerary/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeCategory = category.lowercase().let {
                if (it in setOf("flight", "hotel", "restaurant", "attraction", "transit", "activity")) it else "activity"
            }
            val updates = mutableMapOf<String, Any>(
                "dayNumber" to dayNumber.coerceIn(1L, 60L),
                "timeSlot" to timeSlot.trim().ifBlank { "10:00" }.take(30),
                "title" to title.trim().ifBlank { "Stop" }.take(140),
                "category" to safeCategory,
                "location" to location.trim().take(160),
                "travelMinutes" to travelMinutes.coerceIn(0L, 1440L),
                "cost" to cost.coerceIn(0.0, 1_000_000.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanNotes = notes?.trim()?.take(500)
            updates["notes"] = if (!cleanNotes.isNullOrEmpty()) cleanNotes else FieldValue.delete()
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleItineraryCompleted(userId: String, tripId: String, item: ItineraryItem): Result<Unit> {
        val path = "users/$userId/trips/$tripId/itinerary/${item.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.document(path).update(
                mapOf(
                    "completed" to !item.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun swapItineraryOrder(
        userId: String,
        tripId: String,
        first: ItineraryItem,
        second: ItineraryItem
    ): Result<Unit> {
        val path = "users/$userId/trips/$tripId/itinerary"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val col = db.collection("users").document(userId).collection("trips").document(tripId).collection("itinerary")
            val batch = db.batch()
            batch.update(col.document(first.id), mapOf("sortOrder" to second.sortOrder, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(col.document(second.id), mapOf("sortOrder" to first.sortOrder, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteItineraryItem(userId: String, tripId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId/itinerary/$itemId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Expenses ---

    fun observeExpenses(userId: String, tripId: String): Flow<List<TripExpense>> = flow {
        val path = "users/$userId/trips/$tripId/expenses"
        emitAll(
            db.collection("users").document(userId).collection("trips").document(tripId)
                .collection("expenses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TripExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addExpense(
        userId: String,
        tripId: String,
        title: String,
        category: String,
        amount: Double,
        currency: String,
        splitCount: Long,
        paidBy: String
    ): Result<Unit> {
        var path = "users/$userId/trips/$tripId/expenses"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
                .collection("trips").document(tripId)
                .collection("expenses").document()
            path = docRef.path
            val safeCategory = category.lowercase().let {
                if (it in setOf("flight", "hotel", "food", "transport", "activity", "shopping")) it else "food"
            }
            val safeCurrency = currency.trim().uppercase().take(6).let { if (it.length >= 3) it else "INR" }
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "tripId" to tripId,
                    "title" to title.trim().ifBlank { "Expense" }.take(120),
                    "category" to safeCategory,
                    "amount" to amount.coerceIn(0.0, 10_000_000.0),
                    "currency" to safeCurrency,
                    "splitCount" to splitCount.coerceIn(1L, 50L),
                    "paidBy" to paidBy.trim().ifBlank { "Me" }.take(60),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, tripId: String, expenseId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId/expenses/$expenseId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Packing List ---

    fun observePacking(userId: String, tripId: String): Flow<List<PackingItem>> = flow {
        val path = "users/$userId/trips/$tripId/packing"
        emitAll(
            db.collection("users").document(userId).collection("trips").document(tripId)
                .collection("packing")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { it.toObjects(PackingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addPackingItem(
        userId: String,
        tripId: String,
        name: String,
        category: String,
        quantity: Long
    ): Result<Unit> {
        var path = "users/$userId/trips/$tripId/packing"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
                .collection("trips").document(tripId)
                .collection("packing").document()
            path = docRef.path
            val safeCategory = category.lowercase().let {
                if (it in setOf("clothing", "toiletries", "electronics", "documents", "medicine", "accessories")) it else "clothing"
            }
            docRef.set(
                mapOf(
                    "userId" to userId,
                    "tripId" to tripId,
                    "name" to name.trim().ifBlank { "Item" }.take(100),
                    "category" to safeCategory,
                    "quantity" to quantity.coerceIn(1L, 99L),
                    "packed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPackingItemsBatch(
        userId: String,
        tripId: String,
        suggestions: List<SuggestedPackItem>
    ): Result<Int> {
        val path = "users/$userId/trips/$tripId/packing"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (suggestions.isEmpty()) return Result.success(0)
            val col = db.collection("users").document(userId).collection("trips").document(tripId).collection("packing")
            val batch = db.batch()
            suggestions.take(20).forEach { s ->
                val safeCategory = s.category.lowercase().let {
                    if (it in setOf("clothing", "toiletries", "electronics", "documents", "medicine", "accessories")) it else "clothing"
                }
                val docRef = col.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to userId,
                        "tripId" to tripId,
                        "name" to s.name.trim().ifBlank { "Item" }.take(100),
                        "category" to safeCategory,
                        "quantity" to s.quantity.coerceIn(1L, 99L),
                        "packed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(suggestions.size.coerceAtMost(20))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePackingItem(userId: String, tripId: String, item: PackingItem): Result<Unit> {
        val path = "users/$userId/trips/$tripId/packing/${item.id}"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf("packed" to !item.packed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePackingItem(userId: String, tripId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId/packing/$itemId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Reservations ---

    fun observeReservations(userId: String, tripId: String): Flow<List<Reservation>> = flow {
        val path = "users/$userId/trips/$tripId/reservations"
        emitAll(
            db.collection("users").document(userId).collection("trips").document(tripId)
                .collection("reservations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(Reservation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addReservation(
        userId: String,
        tripId: String,
        type: String,
        provider: String,
        title: String,
        confirmationCode: String,
        dateTimeLabel: String,
        location: String? = null,
        notes: String? = null
    ): Result<Unit> {
        var path = "users/$userId/trips/$tripId/reservations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
                .collection("trips").document(tripId)
                .collection("reservations").document()
            path = docRef.path
            val safeType = type.lowercase().let {
                if (it in setOf("flight", "hotel", "restaurant", "train", "activity")) it else "flight"
            }
            val payload = mapOf(
                "userId" to userId,
                "tripId" to tripId,
                "type" to safeType,
                "provider" to provider.trim().ifBlank { "Booking" }.take(100),
                "title" to title.trim().ifBlank { "Reservation" }.take(140),
                "confirmationCode" to confirmationCode.trim().ifBlank { "PENDING" }.take(60),
                "dateTimeLabel" to dateTimeLabel.trim().ifBlank { "Upcoming" }.take(60),
                "location" to location?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "status" to "confirmed",
                "notes" to notes?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReservationStatus(
        userId: String,
        tripId: String,
        resId: String,
        nextStatus: String
    ): Result<Unit> {
        val path = "users/$userId/trips/$tripId/reservations/$resId"
        return try {
            requireUserId()
            val safeStatus = if (nextStatus in setOf("confirmed", "pending", "cancelled")) nextStatus else "confirmed"
            db.document(path).update(
                mapOf("status" to safeStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReservation(userId: String, tripId: String, resId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId/reservations/$resId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Travel Documents ---

    fun observeDocuments(userId: String, tripId: String): Flow<List<TravelDocument>> = flow {
        val path = "users/$userId/trips/$tripId/documents"
        emitAll(
            db.collection("users").document(userId).collection("trips").document(tripId)
                .collection("documents")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(TravelDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addTravelDocument(
        userId: String,
        tripId: String,
        title: String,
        docType: String,
        referenceNumber: String? = null,
        expiryDate: String? = null,
        uriString: String? = null
    ): Result<Unit> {
        var path = "users/$userId/trips/$tripId/documents"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId)
                .collection("trips").document(tripId)
                .collection("documents").document()
            path = docRef.path
            val safeDocType = docType.lowercase().let {
                if (it in setOf("passport", "visa", "ticket", "hotel", "insurance", "other")) it else "other"
            }
            val payload = mapOf(
                "userId" to userId,
                "tripId" to tripId,
                "title" to title.trim().ifBlank { "Document" }.take(120),
                "docType" to safeDocType,
                "referenceNumber" to referenceNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
                "expiryDate" to expiryDate?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "uriString" to uriString?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTravelDocument(userId: String, tripId: String, docId: String): Result<Unit> {
        val path = "users/$userId/trips/$tripId/documents/$docId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Saved Items ---

    fun observeSavedItems(userId: String): Flow<List<SavedItem>> = flow {
        val path = "users/$userId/saved"
        emitAll(
            db.collection("users").document(userId).collection("saved")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(SavedItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addSavedItem(
        userId: String,
        itemType: String,
        title: String,
        subtitle: String? = null,
        priceLabel: String? = null,
        folder: String = "Wishlist",
        deepLink: String? = null
    ): Result<Unit> {
        var path = "users/$userId/saved"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(userId).collection("saved").document()
            path = docRef.path
            val safeType = itemType.lowercase().let {
                if (it in setOf("destination", "flight", "hotel", "restaurant")) it else "destination"
            }
            val payload = mapOf(
                "userId" to userId,
                "itemType" to safeType,
                "title" to title.trim().ifBlank { "Saved" }.take(140),
                "subtitle" to subtitle?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                "priceLabel" to priceLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
                "folder" to folder.trim().ifBlank { "Wishlist" }.take(60),
                "deepLink" to deepLink?.trim()?.takeIf { it.isNotEmpty() }?.take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedItem(userId: String, savedId: String): Result<Unit> {
        val path = "users/$userId/saved/$savedId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
