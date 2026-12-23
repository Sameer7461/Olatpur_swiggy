package com.example.data

object CuratedOdishaMenu {
    val days: List<DayCatalogEntry> = odishaDays1To15 + odishaDays16To30

    val allMeals: List<MealOption> by lazy {
        days.flatMap { listOf(it.lunchVeg, it.lunchNonVeg, it.dinnerVeg, it.dinnerNonVeg) }
    }

    fun getDay(dayNumber: Int): DayCatalogEntry {
        val clamped = dayNumber.coerceIn(1, 30)
        return days[clamped - 1]
    }

    /**
     * Returns curated Odisha swap alternatives sorted closest to (and preferably under) the target meal cost.
     */
    fun getSwapCandidates(
        dietType: DietType,
        currentMealId: String,
        targetCostInr: Int,
        customPrices: Map<String, Double>,
        limit: Int = 6
    ): List<Pair<MealOption, Int>> {
        return allMeals
            .asSequence()
            .filter { it.dietType == dietType && it.id != currentMealId }
            .distinctBy { it.title }
            .map { it to OdishaStaples.calculateMealCost(it, customPrices) }
            .sortedWith(
                compareBy<Pair<MealOption, Int>> { if (it.second <= targetCostInr + 2) 0 else 1 }
                    .thenBy { kotlin.math.abs(it.second - targetCostInr) }
                    .thenByDescending { it.first.proteinGrams }
            )
            .take(limit)
            .toList()
    }
}
