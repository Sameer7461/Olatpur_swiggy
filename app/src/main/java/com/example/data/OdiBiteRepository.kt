package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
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

class OdiBiteRepository(private val db: FirebaseFirestore) : OdiBiteDataSource {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before accessing OdiBite cloud data.")
    }

    private fun monthDocRef(uid: String, monthId: String) =
        db.collection("users").document(uid).collection("months").document(monthId)

    private fun daysColRef(uid: String, monthId: String) =
        monthDocRef(uid, monthId).collection("days")

    private fun expensesColRef(uid: String, monthId: String) =
        monthDocRef(uid, monthId).collection("expenses")

    private fun bazaarColRef(uid: String, monthId: String) =
        monthDocRef(uid, monthId).collection("bazaar")

    private fun bodyProfileDocRef(uid: String) =
        db.collection("users").document(uid).collection("profile").document("body")

    override fun observeMonthlyPlan(monthId: String): Flow<MonthlyPlanDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/months/$monthId"
        emitAll(
            monthDocRef(uid, monthId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        MonthlyPlanDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    override fun observeDays(monthId: String): Flow<Map<Int, DayMealSelectionDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/months/$monthId/days"
        emitAll(
            daysColRef(uid, monthId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            DayMealSelectionDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.associateBy { it.dayNumber.toInt() }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeExpenses(monthId: String): Flow<List<BudgetExpenseDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/months/$monthId/expenses"
        emitAll(
            expensesColRef(uid, monthId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BudgetExpenseDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeBazaarChecks(monthId: String): Flow<Map<String, Boolean>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/months/$monthId/bazaar"
        emitAll(
            bazaarColRef(uid, monthId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            BazaarCheckDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.associate { it.itemKey to it.purchased }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, uid) }
        )
    }

    override fun observeBodyProfile(): Flow<BodyProfileDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid/profile/body"
        emitAll(
            bodyProfileDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        BodyProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, uid) }
        )
    }

    override suspend fun saveMonthlyPlan(
        monthId: String,
        monthlyBudgetInr: Int,
        dietMode: DietMode,
        vegDayIndices: List<Int>,
        customPrices: Map<String, Double>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId"
        return try {
            val uid = requireUserId()
            val clampedBudget = monthlyBudgetInr.coerceIn(1000, 25000)
            val safeVegDays = vegDayIndices.filter { it in 1..7 }.distinct().sorted().map { it.toLong() }
            val safePrices = customPrices.entries
                .filter { it.value in 1.0..2000.0 }
                .take(80)
                .associate { it.key to it.value }

            val ref = monthDocRef(uid, monthId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "monthlyBudgetInr" to clampedBudget.toLong(),
                        "dietMode" to dietMode.name,
                        "vegDayIndices" to safeVegDays,
                        "customPrices" to safePrices,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "monthlyBudgetInr" to clampedBudget.toLong(),
                        "dietMode" to dietMode.name,
                        "vegDayIndices" to safeVegDays,
                        "customPrices" to safePrices,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateDaySelection(
        monthId: String,
        dayNumber: Int,
        defaultDietType: DietType,
        lunchType: DietType?,
        dinnerType: DietType?,
        lunchDone: Boolean?,
        dinnerDone: Boolean?
    ): Result<Unit> {
        val dayId = "day_$dayNumber"
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/days/$dayId"
        return try {
            val uid = requireUserId()
            require(dayNumber in 1..30) { "Day number must be 1..30" }
            val ref = daysColRef(uid, monthId).document(dayId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "lunchType" to lunchType?.name,
                    "dinnerType" to dinnerType?.name,
                    "lunchDone" to lunchDone,
                    "dinnerDone" to dinnerDone,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "dayNumber" to dayNumber.toLong(),
                    "lunchType" to (lunchType ?: defaultDietType).name,
                    "dinnerType" to (dinnerType ?: defaultDietType).name,
                    "lunchDone" to (lunchDone ?: false),
                    "dinnerDone" to (dinnerDone ?: false),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun applyMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot,
        defaultDietType: DietType,
        suggestion: AiSwapSuggestion
    ): Result<Unit> {
        val dayId = "day_$dayNumber"
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/days/$dayId"
        return try {
            val uid = requireUserId()
            require(dayNumber in 1..30) { "Day number must be 1..30" }
            val ref = daysColRef(uid, monthId).document(dayId)
            docPath = ref.path
            val prefix = if (slot == MealSlot.LUNCH) "lunchSwap" else "dinnerSwap"
            val typeKey = if (slot == MealSlot.LUNCH) "lunchType" else "dinnerType"

            val safeTitle = suggestion.title.trim().take(120).ifBlank { "Custom Odisha Meal" }
            val safeCost = suggestion.estimatedCostInr.coerceIn(5, 500).toLong()
            val safeProtein = suggestion.proteinGrams.coerceIn(0, 150).toLong()
            val safeCalories = suggestion.calories.coerceIn(50, 2500).toLong()
            val safePrep = suggestion.prepMinutes.coerceIn(1, 180).toLong()
            val safeIngs = suggestion.ingredients.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(25)
            val safeSteps = suggestion.steps.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(20)

            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        typeKey to suggestion.dietType.name,
                        "${prefix}Title" to safeTitle,
                        "${prefix}Cost" to safeCost,
                        "${prefix}Protein" to safeProtein,
                        "${prefix}Calories" to safeCalories,
                        "${prefix}PrepMin" to safePrep,
                        "${prefix}Ingredients" to safeIngs,
                        "${prefix}Steps" to safeSteps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val base = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "dayNumber" to dayNumber.toLong(),
                    "lunchType" to (if (slot == MealSlot.LUNCH) suggestion.dietType else defaultDietType).name,
                    "dinnerType" to (if (slot == MealSlot.DINNER) suggestion.dietType else defaultDietType).name,
                    "lunchDone" to false,
                    "dinnerDone" to false,
                    "${prefix}Title" to safeTitle,
                    "${prefix}Cost" to safeCost,
                    "${prefix}Protein" to safeProtein,
                    "${prefix}Calories" to safeCalories,
                    "${prefix}PrepMin" to safePrep,
                    "${prefix}Ingredients" to safeIngs,
                    "${prefix}Steps" to safeSteps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun clearMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot
    ): Result<Unit> {
        val dayId = "day_$dayNumber"
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/days/$dayId"
        return try {
            val uid = requireUserId()
            val ref = daysColRef(uid, monthId).document(dayId)
            docPath = ref.path
            val prefix = if (slot == MealSlot.LUNCH) "lunchSwap" else "dinnerSwap"
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "${prefix}Title" to FieldValue.delete(),
                        "${prefix}Cost" to FieldValue.delete(),
                        "${prefix}Protein" to FieldValue.delete(),
                        "${prefix}Calories" to FieldValue.delete(),
                        "${prefix}PrepMin" to FieldValue.delete(),
                        "${prefix}Ingredients" to FieldValue.delete(),
                        "${prefix}Steps" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addExpense(
        monthId: String,
        title: String,
        category: ExpenseCategory,
        amountInr: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/expenses"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Expense title cannot be empty" }
            val cleanAmount = amountInr.coerceIn(1, 15000)
            val ref = expensesColRef(uid, monthId).document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "category" to category.name,
                    "amountInr" to cleanAmount.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteExpense(monthId: String, expenseId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/expenses/$expenseId"
        return try {
            val uid = requireUserId()
            require(expenseId.isNotBlank()) { "Expense ID must not be blank" }
            val ref = expensesColRef(uid, monthId).document(expenseId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleBazaarItem(
        monthId: String,
        itemKey: String,
        purchased: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/months/$monthId/bazaar/$itemKey"
        return try {
            val uid = requireUserId()
            val ref = bazaarColRef(uid, monthId).document(itemKey)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "purchased" to purchased,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "itemKey" to itemKey,
                        "purchased" to purchased,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveBodyProfile(profile: BodyProfileDoc): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/profile/body"
        return try {
            val uid = requireUserId()
            val ref = bodyProfileDocRef(uid)
            docPath = ref.path
            val safeWeight = profile.weightKg.coerceIn(25.0, 250.0)
            val safeHeight = profile.heightCm.coerceIn(100.0, 240.0)
            val safeTarget = profile.targetWeightKg.coerceIn(25.0, 250.0)
            val safeAge = profile.ageYears.coerceIn(15L, 90L)
            val safeGender = BodyGender.safeParse(profile.gender).name
            val safeActivity = ActivityLevel.safeParse(profile.activityLevel).name
            val safeGoal = NutritionGoal.safeParse(profile.nutritionGoal).name

            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "targetWeightKg" to safeTarget,
                        "ageYears" to safeAge,
                        "gender" to safeGender,
                        "activityLevel" to safeActivity,
                        "nutritionGoal" to safeGoal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "weightKg" to safeWeight,
                        "heightCm" to safeHeight,
                        "targetWeightKg" to safeTarget,
                        "ageYears" to safeAge,
                        "gender" to safeGender,
                        "activityLevel" to safeActivity,
                        "nutritionGoal" to safeGoal,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun logAndRethrow(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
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
}
