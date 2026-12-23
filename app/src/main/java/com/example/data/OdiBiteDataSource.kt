package com.example.data

import kotlinx.coroutines.flow.Flow

interface OdiBiteDataSource {
    fun observeMonthlyPlan(monthId: String): Flow<MonthlyPlanDoc?>
    fun observeDays(monthId: String): Flow<Map<Int, DayMealSelectionDoc>>
    fun observeExpenses(monthId: String): Flow<List<BudgetExpenseDoc>>
    fun observeBazaarChecks(monthId: String): Flow<Map<String, Boolean>>
    fun observeBodyProfile(): Flow<BodyProfileDoc?>

    suspend fun saveMonthlyPlan(
        monthId: String,
        monthlyBudgetInr: Int,
        dietMode: DietMode,
        vegDayIndices: List<Int>,
        customPrices: Map<String, Double>
    ): Result<Unit>

    suspend fun updateDaySelection(
        monthId: String,
        dayNumber: Int,
        defaultDietType: DietType,
        lunchType: DietType? = null,
        dinnerType: DietType? = null,
        lunchDone: Boolean? = null,
        dinnerDone: Boolean? = null
    ): Result<Unit>

    suspend fun applyMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot,
        defaultDietType: DietType,
        suggestion: AiSwapSuggestion
    ): Result<Unit>

    suspend fun clearMealSwap(
        monthId: String,
        dayNumber: Int,
        slot: MealSlot
    ): Result<Unit>

    suspend fun addExpense(
        monthId: String,
        title: String,
        category: ExpenseCategory,
        amountInr: Int
    ): Result<Unit>

    suspend fun deleteExpense(
        monthId: String,
        expenseId: String
    ): Result<Unit>

    suspend fun toggleBazaarItem(
        monthId: String,
        itemKey: String,
        purchased: Boolean
    ): Result<Unit>

    suspend fun saveBodyProfile(
        profile: BodyProfileDoc
    ): Result<Unit>
}
