package com.example.data

import kotlin.math.ceil

object BudgetEngine {
    const val DAYS_IN_MONTH = 30
    const val MEALS_PER_DAY = 2
    const val TOTAL_MEALS = DAYS_IN_MONTH * MEALS_PER_DAY

    fun classifyTier(monthlyBudgetInr: Int): BudgetTier = when {
        monthlyBudgetInr <= 2400 -> BudgetTier.ULTRA_TIGHT
        monthlyBudgetInr <= 3500 -> BudgetTier.BALANCED_STUDENT
        else -> BudgetTier.PROTEIN_PLUS
    }

    /**
     * Converts ISO-like weekday index (1=Mon..7=Sun) for a 30-day cycle to decide default Veg day.
     */
    fun defaultDietTypeForDay(dayNumber: Int, dietMode: DietMode, vegDayIndices: List<Int>): DietType {
        if (dietMode == DietMode.VEG_ONLY) return DietType.VEG
        val weekday = ((dayNumber - 1) % 7) + 1
        return if (weekday in vegDayIndices) DietType.VEG else DietType.NON_VEG
    }

    fun resolveDayPlan(
        entry: DayCatalogEntry,
        selection: DayMealSelectionDoc?,
        dietMode: DietMode,
        vegDayIndices: List<Int>,
        customPrices: Map<String, Double>,
        perMealAllowance: Int
    ): ResolvedDayPlan {
        val defaultType = defaultDietTypeForDay(entry.dayNumber, dietMode, vegDayIndices)
        val lunchType = DietType.safeParse(selection?.lunchType, defaultType)
        val dinnerType = DietType.safeParse(selection?.dinnerType, defaultType)

        val baseLunch = if (lunchType == DietType.VEG) entry.lunchVeg else entry.lunchNonVeg
        val baseDinner = if (dinnerType == DietType.VEG) entry.dinnerVeg else entry.dinnerNonVeg

        val lunchMeal = applySwapOverride(
            base = baseLunch,
            swapTitle = selection?.lunchSwapTitle,
            swapCost = selection?.lunchSwapCost?.toInt(),
            swapProtein = selection?.lunchSwapProtein?.toInt(),
            swapCalories = selection?.lunchSwapCalories?.toInt(),
            swapPrepMin = selection?.lunchSwapPrepMin?.toInt(),
            swapIngredients = selection?.lunchSwapIngredients,
            swapSteps = selection?.lunchSwapSteps
        )

        val dinnerMeal = applySwapOverride(
            base = baseDinner,
            swapTitle = selection?.dinnerSwapTitle,
            swapCost = selection?.dinnerSwapCost?.toInt(),
            swapProtein = selection?.dinnerSwapProtein?.toInt(),
            swapCalories = selection?.dinnerSwapCalories?.toInt(),
            swapPrepMin = selection?.dinnerSwapPrepMin?.toInt(),
            swapIngredients = selection?.dinnerSwapIngredients,
            swapSteps = selection?.dinnerSwapSteps
        )

        val lunchCost = OdishaStaples.calculateMealCost(lunchMeal, customPrices)
        val dinnerCost = OdishaStaples.calculateMealCost(dinnerMeal, customPrices)

        return ResolvedDayPlan(
            dayNumber = entry.dayNumber,
            weekNumber = entry.weekNumber,
            lunchType = lunchType,
            dinnerType = dinnerType,
            lunch = ResolvedMeal(
                meal = lunchMeal,
                costInr = lunchCost,
                completed = selection?.lunchDone ?: false,
                exceedsTarget = lunchCost > perMealAllowance + 4,
                ingredientLines = buildIngredientLines(lunchMeal, customPrices)
            ),
            dinner = ResolvedMeal(
                meal = dinnerMeal,
                costInr = dinnerCost,
                completed = selection?.dinnerDone ?: false,
                exceedsTarget = dinnerCost > perMealAllowance + 4,
                ingredientLines = buildIngredientLines(dinnerMeal, customPrices)
            )
        )
    }

    private fun applySwapOverride(
        base: MealOption,
        swapTitle: String?,
        swapCost: Int?,
        swapProtein: Int?,
        swapCalories: Int?,
        swapPrepMin: Int?,
        swapIngredients: List<String>?,
        swapSteps: List<String>?
    ): MealOption {
        if (swapTitle.isNullOrBlank() || swapCost == null) return base
        return base.copy(
            id = "${base.id}_swap",
            title = swapTitle,
            odiaHint = "Custom Swap",
            calories = swapCalories ?: base.calories,
            proteinGrams = swapProtein ?: base.proteinGrams,
            prepMinutes = swapPrepMin ?: base.prepMinutes,
            steps = if (!swapSteps.isNullOrEmpty()) swapSteps else base.steps,
            isCustomSwap = true,
            customCostOverride = swapCost,
            customIngredientLabels = swapIngredients ?: emptyList()
        )
    }

    private fun buildIngredientLines(meal: MealOption, customPrices: Map<String, Double>): List<String> {
        if (meal.isCustomSwap && meal.customIngredientLabels.isNotEmpty()) {
            return meal.customIngredientLabels
        }
        return meal.ingredients.mapNotNull { ref ->
            val staple = OdishaStaples.byKey[ref.stapleKey] ?: return@mapNotNull null
            val qtyStr = OdishaStaples.formatQuantity(ref.quantity, staple.unit)
            val cost = (OdishaStaples.effectiveUnitPrice(ref.stapleKey, customPrices) * ref.quantity).toInt()
            val noteSuffix = if (ref.note.isNotBlank()) " (${ref.note})" else ""
            "${staple.name} • $qtyStr$noteSuffix — ₹${cost.coerceAtLeast(1)}"
        }
    }

    fun computeBudgetSnapshot(
        monthlyBudgetInr: Int,
        days: List<ResolvedDayPlan>,
        expenses: List<BudgetExpenseDoc>
    ): BudgetSnapshot {
        val perDay = (monthlyBudgetInr / DAYS_IN_MONTH).coerceAtLeast(1)
        val perMeal = (monthlyBudgetInr / TOTAL_MEALS).coerceAtLeast(1)
        val projected = days.sumOf { it.totalCostInr }
        val eatenCost = days.sumOf { day ->
            (if (day.lunch.completed) day.lunch.costInr else 0) +
                (if (day.dinner.completed) day.dinner.costInr else 0)
        }
        val extraExpenses = expenses.sumOf { it.amountInr.toInt() }
        val totalSpent = eatenCost + extraExpenses
        val completedCount = days.sumOf { day ->
            (if (day.lunch.completed) 1 else 0) + (if (day.dinner.completed) 1 else 0)
        }
        val vegCount = days.sumOf { day ->
            (if (day.lunchType == DietType.VEG) 1 else 0) + (if (day.dinnerType == DietType.VEG) 1 else 0)
        }
        val nonVegCount = TOTAL_MEALS - vegCount
        val overCount = days.sumOf { day ->
            (if (day.lunch.exceedsTarget) 1 else 0) + (if (day.dinner.exceedsTarget) 1 else 0)
        }

        return BudgetSnapshot(
            monthlyBudgetInr = monthlyBudgetInr,
            tier = classifyTier(monthlyBudgetInr),
            perDayAllowanceInr = perDay,
            perMealAllowanceInr = perMeal,
            projectedMonthCostInr = projected,
            eatenMealsCostInr = eatenCost,
            extraExpensesInr = extraExpenses,
            totalSpentInr = totalSpent,
            remainingInr = monthlyBudgetInr - totalSpent,
            mealsCompletedCount = completedCount,
            vegMealsCount = vegCount,
            nonVegMealsCount = nonVegCount,
            overTargetMealCount = overCount
        )
    }

    fun formatInr(amount: Int): String {
        val absVal = kotlin.math.abs(amount)
        val s = absVal.toString()
        val formatted = if (s.length <= 3) {
            s
        } else {
            val last3 = s.takeLast(3)
            val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
            "$rest,$last3"
        }
        return if (amount < 0) "-₹$formatted" else "₹$formatted"
    }

    fun suggestedAllowanceRangeDaysLeft(remainingInr: Int, mealsCompleted: Int): Int {
        val remainingMeals = (TOTAL_MEALS - mealsCompleted).coerceAtLeast(1)
        return ceil(remainingInr.toDouble() / remainingMeals.toDouble()).toInt().coerceAtLeast(0)
    }
}
