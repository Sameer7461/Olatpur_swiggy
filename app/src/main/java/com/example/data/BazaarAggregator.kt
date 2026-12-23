package com.example.data

import kotlin.math.roundToInt

object BazaarAggregator {
    /**
     * Aggregates staple quantities from the active 30-day plan (full month or a selected week).
     */
    fun aggregate(
        days: List<ResolvedDayPlan>,
        weekFilter: Int?, // null = Full Month, 1..4 = specific week
        customPrices: Map<String, Double>,
        purchasedMap: Map<String, Boolean>
    ): List<BazaarSummaryItem> {
        val filteredDays = if (weekFilter == null) days else days.filter { it.weekNumber == weekFilter }
        val totals = mutableMapOf<String, Double>()

        filteredDays.forEach { day ->
            listOf(day.lunch.meal, day.dinner.meal).forEach { meal ->
                if (!meal.isCustomSwap) {
                    meal.ingredients.forEach { ref ->
                        totals[ref.stapleKey] = (totals[ref.stapleKey] ?: 0.0) + ref.quantity
                    }
                }
            }
        }

        return totals.entries.mapNotNull { (key, qty) ->
            val staple = OdishaStaples.byKey[key] ?: return@mapNotNull null
            val unitPrice = OdishaStaples.effectiveUnitPrice(key, customPrices)
            val cost = (unitPrice * qty).roundToInt().coerceAtLeast(1)
            BazaarSummaryItem(
                staple = staple,
                totalQuantity = qty,
                effectiveUnitPrice = unitPrice,
                estimatedCostInr = cost,
                purchased = purchasedMap[key] ?: false,
                hasCustomPrice = customPrices.containsKey(key)
            )
        }.sortedWith(compareBy({ it.staple.category.ordinal }, { -it.estimatedCostInr }))
    }
}
