package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local-only SharedPreferences data source for Guest mode.
 * Does NOT call Firebase Auth anonymous sign-in or access Firestore.
 */
class GuestOdiBiteRepository(context: Context) : OdiBiteDataSource {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("odibite_guest_store", Context.MODE_PRIVATE)

    private val plansFlow = MutableStateFlow<Map<String, MonthlyPlanDoc>>(emptyMap())
    private val daysFlow = MutableStateFlow<Map<String, Map<Int, DayMealSelectionDoc>>>(emptyMap())
    private val expensesFlow = MutableStateFlow<Map<String, List<BudgetExpenseDoc>>>(emptyMap())
    private val bazaarFlow = MutableStateFlow<Map<String, Map<String, Boolean>>>(emptyMap())
    private val bodyProfileFlow = MutableStateFlow(loadBodyProfile())

    private fun ensureMonthLoaded(monthId: String) {
        if (!plansFlow.value.containsKey(monthId)) {
            val loadedPlan = loadPlan(monthId)
            if (loadedPlan != null) {
                plansFlow.update { it + (monthId to loadedPlan) }
            }
        }
        if (!daysFlow.value.containsKey(monthId)) {
            daysFlow.update { it + (monthId to loadDays(monthId)) }
        }
        if (!expensesFlow.value.containsKey(monthId)) {
            expensesFlow.update { it + (monthId to loadExpenses(monthId)) }
        }
        if (!bazaarFlow.value.containsKey(monthId)) {
            bazaarFlow.update { it + (monthId to loadBazaar(monthId)) }
        }
    }

    override fun observeMonthlyPlan(monthId: String): Flow<MonthlyPlanDoc?> {
        ensureMonthLoaded(monthId)
        return plansFlow.map { it[monthId] }
    }

    override fun observeDays(monthId: String): Flow<Map<Int, DayMealSelectionDoc>> {
        ensureMonthLoaded(monthId)
        return daysFlow.map { it[monthId].orEmpty() }
    }

    override fun observeExpenses(monthId: String): Flow<List<BudgetExpenseDoc>> {
        ensureMonthLoaded(monthId)
        return expensesFlow.map { it[monthId].orEmpty() }
    }

    override fun observeBazaarChecks(monthId: String): Flow<Map<String, Boolean>> {
        ensureMonthLoaded(monthId)
        return bazaarFlow.map { it[monthId].orEmpty() }
    }

    override fun observeBodyProfile(): Flow<BodyProfileDoc?> = bodyProfileFlow

    override suspend fun saveMonthlyPlan(
        monthId: String,
        monthlyBudgetInr: Int,
        dietMode: DietMode,
        vegDayIndices: List<Int>,
        customPrices: Map<String, Double>
    ): Result<Unit> = runCatching {
        val safePrices = customPrices.entries
            .filter { it.value in 1.0..2000.0 }
            .take(80)
            .associate { it.key to it.value }
        val doc = MonthlyPlanDoc(
            id = monthId,
            userId = "guest_local",
            monthlyBudgetInr = monthlyBudgetInr.coerceIn(1000, 25000).toLong(),
            dietMode = dietMode.name,
            vegDayIndices = vegDayIndices.filter { it in 1..7 }.distinct().sorted().map { it.toLong() },
            customPrices = safePrices,
            updatedAt = Timestamp.now()
        )
        persistPlan(monthId, doc)
        plansFlow.update { it + (monthId to doc) }
    }

    override suspend fun updateDaySelection(
        monthId: String,
        dayNumber: Int,
        defaultDietType: DietType,
        lunchType: DietType?,
        dinnerType: DietType?,
        lunchDone: Boolean?,
        dinnerDone: Boolean?
    ): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val currentMap = daysFlow.value[monthId].orEmpty().toMutableMap()
        val existing = currentMap[dayNumber] ?: DayMealSelectionDoc(
            id = "day_$dayNumber",
            userId = "guest_local",
            dayNumber = dayNumber.toLong(),
            lunchType = defaultDietType.name,
            dinnerType = defaultDietType.name
        )
        val updated = existing.copy(
            lunchType = lunchType?.name ?: existing.lunchType,
            dinnerType = dinnerType?.name ?: existing.dinnerType,
            lunchDone = lunchDone ?: existing.lunchDone,
            dinnerDone = dinnerDone ?: existing.dinnerDone,
            updatedAt = Timestamp.now()
        )
        currentMap[dayNumber] = updated
        persistDays(monthId, currentMap)
        daysFlow.update { it + (monthId to currentMap) }
    }

    override suspend fun applyMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot,
        defaultDietType: DietType,
        suggestion: AiSwapSuggestion
    ): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val currentMap = daysFlow.value[monthId].orEmpty().toMutableMap()
        val existing = currentMap[dayNumber] ?: DayMealSelectionDoc(
            id = "day_$dayNumber",
            userId = "guest_local",
            dayNumber = dayNumber.toLong(),
            lunchType = defaultDietType.name,
            dinnerType = defaultDietType.name
        )
        val updated = if (slot == MealSlot.LUNCH) {
            existing.copy(
                lunchType = suggestion.dietType.name,
                lunchSwapTitle = suggestion.title.trim().take(120),
                lunchSwapCost = suggestion.estimatedCostInr.coerceIn(5, 500).toLong(),
                lunchSwapProtein = suggestion.proteinGrams.coerceIn(0, 150).toLong(),
                lunchSwapCalories = suggestion.calories.coerceIn(50, 2500).toLong(),
                lunchSwapPrepMin = suggestion.prepMinutes.coerceIn(1, 180).toLong(),
                lunchSwapIngredients = suggestion.ingredients,
                lunchSwapSteps = suggestion.steps,
                updatedAt = Timestamp.now()
            )
        } else {
            existing.copy(
                dinnerType = suggestion.dietType.name,
                dinnerSwapTitle = suggestion.title.trim().take(120),
                dinnerSwapCost = suggestion.estimatedCostInr.coerceIn(5, 500).toLong(),
                dinnerSwapProtein = suggestion.proteinGrams.coerceIn(0, 150).toLong(),
                dinnerSwapCalories = suggestion.calories.coerceIn(50, 2500).toLong(),
                dinnerSwapPrepMin = suggestion.prepMinutes.coerceIn(1, 180).toLong(),
                dinnerSwapIngredients = suggestion.ingredients,
                dinnerSwapSteps = suggestion.steps,
                updatedAt = Timestamp.now()
            )
        }
        currentMap[dayNumber] = updated
        persistDays(monthId, currentMap)
        daysFlow.update { it + (monthId to currentMap) }
    }

    override suspend fun clearMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot
    ): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val currentMap = daysFlow.value[monthId].orEmpty().toMutableMap()
        val existing = currentMap[dayNumber] ?: return@runCatching
        val updated = if (slot == MealSlot.LUNCH) {
            existing.copy(
                lunchSwapTitle = null,
                lunchSwapCost = null,
                lunchSwapProtein = null,
                lunchSwapCalories = null,
                lunchSwapPrepMin = null,
                lunchSwapIngredients = null,
                lunchSwapSteps = null,
                updatedAt = Timestamp.now()
            )
        } else {
            existing.copy(
                dinnerSwapTitle = null,
                dinnerSwapCost = null,
                dinnerSwapProtein = null,
                dinnerSwapCalories = null,
                dinnerSwapPrepMin = null,
                dinnerSwapIngredients = null,
                dinnerSwapSteps = null,
                updatedAt = Timestamp.now()
            )
        }
        currentMap[dayNumber] = updated
        persistDays(monthId, currentMap)
        daysFlow.update { it + (monthId to currentMap) }
    }

    override suspend fun addExpense(
        monthId: String,
        title: String,
        category: ExpenseCategory,
        amountInr: Int
    ): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val cleanTitle = title.trim().take(80)
        require(cleanTitle.isNotEmpty()) { "Expense title cannot be empty" }
        val newItem = BudgetExpenseDoc(
            id = UUID.randomUUID().toString(),
            userId = "guest_local",
            title = cleanTitle,
            category = category.name,
            amountInr = amountInr.coerceIn(1, 15000).toLong(),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = listOf(newItem) + expensesFlow.value[monthId].orEmpty()
        persistExpenses(monthId, updated)
        expensesFlow.update { it + (monthId to updated) }
    }

    override suspend fun deleteExpense(monthId: String, expenseId: String): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val updated = expensesFlow.value[monthId].orEmpty().filterNot { it.id == expenseId }
        persistExpenses(monthId, updated)
        expensesFlow.update { it + (monthId to updated) }
    }

    override suspend fun toggleBazaarItem(
        monthId: String,
        itemKey: String,
        purchased: Boolean
    ): Result<Unit> = runCatching {
        ensureMonthLoaded(monthId)
        val updated = bazaarFlow.value[monthId].orEmpty().toMutableMap().apply {
            this[itemKey] = purchased
        }
        persistBazaar(monthId, updated)
        bazaarFlow.update { it + (monthId to updated) }
    }

    override suspend fun saveBodyProfile(profile: BodyProfileDoc): Result<Unit> = runCatching {
        val clean = profile.copy(
            id = "body",
            userId = "guest_local",
            weightKg = profile.weightKg.coerceIn(25.0, 250.0),
            heightCm = profile.heightCm.coerceIn(100.0, 240.0),
            targetWeightKg = profile.targetWeightKg.coerceIn(25.0, 250.0),
            ageYears = profile.ageYears.coerceIn(15L, 90L),
            gender = BodyGender.safeParse(profile.gender).name,
            activityLevel = ActivityLevel.safeParse(profile.activityLevel).name,
            nutritionGoal = NutritionGoal.safeParse(profile.nutritionGoal).name,
            updatedAt = Timestamp.now()
        )
        persistBodyProfile(clean)
        bodyProfileFlow.value = clean
    }

    // ---------------- JSON Persistence Helpers ----------------

    private fun persistPlan(monthId: String, doc: MonthlyPlanDoc) {
        val obj = JSONObject().apply {
            put("monthlyBudgetInr", doc.monthlyBudgetInr)
            put("dietMode", doc.dietMode)
            put("vegDayIndices", JSONArray(doc.vegDayIndices))
            val pricesObj = JSONObject()
            doc.customPrices.forEach { (k, v) -> pricesObj.put(k, v) }
            put("customPrices", pricesObj)
        }
        prefs.edit().putString("plan_$monthId", obj.toString()).apply()
    }

    private fun loadPlan(monthId: String): MonthlyPlanDoc? {
        val raw = prefs.getString("plan_$monthId", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val vegArr = obj.optJSONArray("vegDayIndices")
            val vegDays = if (vegArr != null) {
                (0 until vegArr.length()).map { vegArr.getLong(it) }
            } else listOf(1L, 4L, 6L)
            val pricesObj = obj.optJSONObject("customPrices")
            val prices = mutableMapOf<String, Double>()
            if (pricesObj != null) {
                pricesObj.keys().forEach { key ->
                    prices[key] = pricesObj.optDouble(key, 0.0)
                }
            }
            MonthlyPlanDoc(
                id = monthId,
                userId = "guest_local",
                monthlyBudgetInr = obj.optLong("monthlyBudgetInr", 2800L),
                dietMode = obj.optString("dietMode", DietMode.BALANCED.name),
                vegDayIndices = vegDays,
                customPrices = prices
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun persistDays(monthId: String, map: Map<Int, DayMealSelectionDoc>) {
        val root = JSONObject()
        map.forEach { (dayNum, d) ->
            val obj = JSONObject().apply {
                put("dayNumber", d.dayNumber)
                put("lunchType", d.lunchType)
                put("dinnerType", d.dinnerType)
                put("lunchDone", d.lunchDone)
                put("dinnerDone", d.dinnerDone)
                d.lunchSwapTitle?.let { put("lunchSwapTitle", it) }
                d.lunchSwapCost?.let { put("lunchSwapCost", it) }
                d.lunchSwapProtein?.let { put("lunchSwapProtein", it) }
                d.lunchSwapCalories?.let { put("lunchSwapCalories", it) }
                d.lunchSwapPrepMin?.let { put("lunchSwapPrepMin", it) }
                d.lunchSwapIngredients?.let { put("lunchSwapIngredients", JSONArray(it)) }
                d.lunchSwapSteps?.let { put("lunchSwapSteps", JSONArray(it)) }
                d.dinnerSwapTitle?.let { put("dinnerSwapTitle", it) }
                d.dinnerSwapCost?.let { put("dinnerSwapCost", it) }
                d.dinnerSwapProtein?.let { put("dinnerSwapProtein", it) }
                d.dinnerSwapCalories?.let { put("dinnerSwapCalories", it) }
                d.dinnerSwapPrepMin?.let { put("dinnerSwapPrepMin", it) }
                d.dinnerSwapIngredients?.let { put("dinnerSwapIngredients", JSONArray(it)) }
                d.dinnerSwapSteps?.let { put("dinnerSwapSteps", JSONArray(it)) }
            }
            root.put(dayNum.toString(), obj)
        }
        prefs.edit().putString("days_$monthId", root.toString()).apply()
    }

    private fun loadDays(monthId: String): Map<Int, DayMealSelectionDoc> {
        val raw = prefs.getString("days_$monthId", null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<Int, DayMealSelectionDoc>()
            root.keys().forEach { key ->
                val obj = root.getJSONObject(key)
                val dayNum = obj.optLong("dayNumber", key.toLongOrNull() ?: 1L)
                result[dayNum.toInt()] = DayMealSelectionDoc(
                    id = "day_$dayNum",
                    userId = "guest_local",
                    dayNumber = dayNum,
                    lunchType = obj.optString("lunchType", DietType.VEG.name),
                    dinnerType = obj.optString("dinnerType", DietType.VEG.name),
                    lunchDone = obj.optBoolean("lunchDone", false),
                    dinnerDone = obj.optBoolean("dinnerDone", false),
                    lunchSwapTitle = obj.optStringOrNull("lunchSwapTitle"),
                    lunchSwapCost = obj.optLongOrNull("lunchSwapCost"),
                    lunchSwapProtein = obj.optLongOrNull("lunchSwapProtein"),
                    lunchSwapCalories = obj.optLongOrNull("lunchSwapCalories"),
                    lunchSwapPrepMin = obj.optLongOrNull("lunchSwapPrepMin"),
                    lunchSwapIngredients = obj.optStringList("lunchSwapIngredients"),
                    lunchSwapSteps = obj.optStringList("lunchSwapSteps"),
                    dinnerSwapTitle = obj.optStringOrNull("dinnerSwapTitle"),
                    dinnerSwapCost = obj.optLongOrNull("dinnerSwapCost"),
                    dinnerSwapProtein = obj.optLongOrNull("dinnerSwapProtein"),
                    dinnerSwapCalories = obj.optLongOrNull("dinnerSwapCalories"),
                    dinnerSwapPrepMin = obj.optLongOrNull("dinnerSwapPrepMin"),
                    dinnerSwapIngredients = obj.optStringList("dinnerSwapIngredients"),
                    dinnerSwapSteps = obj.optStringList("dinnerSwapSteps")
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistExpenses(monthId: String, list: List<BudgetExpenseDoc>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("category", e.category)
                    put("amountInr", e.amountInr)
                }
            )
        }
        prefs.edit().putString("expenses_$monthId", arr.toString()).apply()
    }

    private fun loadExpenses(monthId: String): List<BudgetExpenseDoc> {
        val raw = prefs.getString("expenses_$monthId", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                BudgetExpenseDoc(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    userId = "guest_local",
                    title = obj.optString("title", "Expense"),
                    category = obj.optString("category", ExpenseCategory.SNACKS_OTHER.name),
                    amountInr = obj.optLong("amountInr", 0L)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistBazaar(monthId: String, map: Map<String, Boolean>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("bazaar_$monthId", obj.toString()).apply()
    }

    private fun loadBazaar(monthId: String): Map<String, Boolean> {
        val raw = prefs.getString("bazaar_$monthId", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, Boolean>()
            obj.keys().forEach { key -> map[key] = obj.optBoolean(key, false) }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun persistBodyProfile(profile: BodyProfileDoc) {
        val obj = JSONObject().apply {
            put("weightKg", profile.weightKg)
            put("heightCm", profile.heightCm)
            put("targetWeightKg", profile.targetWeightKg)
            put("ageYears", profile.ageYears)
            put("gender", profile.gender)
            put("activityLevel", profile.activityLevel)
            put("nutritionGoal", profile.nutritionGoal)
        }
        prefs.edit().putString("body_profile_json", obj.toString()).apply()
    }

    private fun loadBodyProfile(): BodyProfileDoc? {
        val raw = prefs.getString("body_profile_json", null) ?: return null
        return try {
            val obj = JSONObject(raw)
            BodyProfileDoc(
                id = "body",
                userId = "guest_local",
                weightKg = obj.optDouble("weightKg", 62.0),
                heightCm = obj.optDouble("heightCm", 168.0),
                targetWeightKg = obj.optDouble("targetWeightKg", 62.0),
                ageYears = obj.optLong("ageYears", 21L),
                gender = obj.optString("gender", BodyGender.MALE.name),
                activityLevel = obj.optString("activityLevel", ActivityLevel.LIGHT.name),
                nutritionGoal = obj.optString("nutritionGoal", NutritionGoal.MAINTAIN.name)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null

    private fun JSONObject.optStringList(key: String): List<String>? {
        val arr = optJSONArray(key) ?: return null
        return (0 until arr.length()).map { arr.optString(it) }
    }
}
