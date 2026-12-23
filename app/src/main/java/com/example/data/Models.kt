package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DietType {
    VEG,
    NON_VEG;

    companion object {
        fun safeParse(raw: String?, fallback: DietType = VEG): DietType =
            entries.firstOrNull { it.name == raw } ?: fallback
    }
}

enum class MealSlot(val label: String) {
    LUNCH("Mid-Day Meal"),
    DINNER("Evening Meal")
}

enum class DietMode(val label: String, val subtitle: String, val defaultVegDays: List<Int>) {
    BALANCED("Balanced Mix", "Veg Mon, Thu & Sat • Non-Veg other days", listOf(1, 4, 6)),
    VEG_ONLY("Veg Only", "Pure vegetarian across all 30 days", listOf(1, 2, 3, 4, 5, 6, 7)),
    NON_VEG_HEAVY("Non-Veg Plus", "Non-Veg 6 days • Veg on Thu", listOf(4));

    companion object {
        fun safeParse(raw: String?): DietMode =
            entries.firstOrNull { it.name == raw } ?: BALANCED
    }
}

enum class BudgetTier(val label: String, val rangeLabel: String, val description: String) {
    ULTRA_TIGHT(
        label = "Ultra-Tight",
        rangeLabel = "₹1,800–₹2,400/mo",
        description = "Rice, musura dal, soya badi, chana, saaga & smart egg rotations."
    ),
    BALANCED_STUDENT(
        label = "Balanced Student",
        rangeLabel = "₹2,500–₹3,500/mo",
        description = "Adds mooga dal, dalma, weekly paneer, chicken 2× & local fish."
    ),
    PROTEIN_PLUS(
        label = "Protein Plus",
        rangeLabel = "₹3,600+/mo",
        description = "Daily high-protein options with eggs, chicken, fish, curd & sprouts."
    )
}

enum class ExpenseCategory(val label: String) {
    RICE_GRAINS("Rice & Grains"),
    VEGGIES("Veggies & Saaga"),
    PROTEIN("Eggs, Meat & Dal"),
    OIL_SPICES("Oil & Spices"),
    SNACKS_OTHER("Tea & Snacks");

    companion object {
        fun safeParse(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: SNACKS_OTHER
    }
}

enum class StapleCategory(val label: String) {
    GRAINS("Rice & Grains"),
    VEG_PROTEIN("Dal & Veg Protein"),
    NON_VEG("Eggs, Chicken & Fish"),
    VEGGIES("Greens & Veggies"),
    PANTRY("Oil & Spices")
}

data class StapleItem(
    val key: String,
    val name: String,
    val odiaName: String,
    val unit: String,
    val defaultUnitPriceInr: Double,
    val category: StapleCategory
)

data class MealIngredientRef(
    val stapleKey: String,
    val quantity: Double,
    val note: String = ""
)

data class MealOption(
    val id: String,
    val title: String,
    val odiaHint: String,
    val dietType: DietType,
    val slot: MealSlot,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fiberTag: String,
    val prepMinutes: Int,
    val ingredients: List<MealIngredientRef>,
    val steps: List<String>,
    val isCustomSwap: Boolean = false,
    val customCostOverride: Int? = null,
    val customIngredientLabels: List<String> = emptyList()
)

data class DayCatalogEntry(
    val dayNumber: Int,
    val weekNumber: Int,
    val lunchVeg: MealOption,
    val lunchNonVeg: MealOption,
    val dinnerVeg: MealOption,
    val dinnerNonVeg: MealOption
)

data class ResolvedMeal(
    val meal: MealOption,
    val costInr: Int,
    val completed: Boolean,
    val exceedsTarget: Boolean,
    val ingredientLines: List<String>
)

data class ResolvedDayPlan(
    val dayNumber: Int,
    val weekNumber: Int,
    val lunchType: DietType,
    val dinnerType: DietType,
    val lunch: ResolvedMeal,
    val dinner: ResolvedMeal
) {
    val totalCostInr: Int get() = lunch.costInr + dinner.costInr
    val totalProteinGrams: Int get() = lunch.meal.proteinGrams + dinner.meal.proteinGrams
    val totalCalories: Int get() = lunch.meal.calories + dinner.meal.calories
    val totalCarbsGrams: Int get() = lunch.meal.carbsGrams + dinner.meal.carbsGrams
    val totalFatGrams: Int
        get() {
            val lFat = ((lunch.meal.calories - lunch.meal.proteinGrams * 4 - lunch.meal.carbsGrams * 4) / 9).coerceIn(4, 55)
            val dFat = ((dinner.meal.calories - dinner.meal.proteinGrams * 4 - dinner.meal.carbsGrams * 4) / 9).coerceIn(4, 55)
            return lFat + dFat
        }
    val totalFiberGrams: Int
        get() {
            fun estFiber(tag: String): Int {
                val t = tag.lowercase()
                return when {
                    "high fiber" in t || "saaga" in t || "dalma" in t || "chana" in t || "greens" in t -> 9
                    "fiber" in t || "sprout" in t || "roti" in t -> 7
                    "balanced" in t -> 6
                    else -> 4
                }
            }
            return estFiber(lunch.meal.fiberTag) + estFiber(dinner.meal.fiberTag)
        }
}

data class BazaarSummaryItem(
    val staple: StapleItem,
    val totalQuantity: Double,
    val effectiveUnitPrice: Double,
    val estimatedCostInr: Int,
    val purchased: Boolean,
    val hasCustomPrice: Boolean
)

data class AiSwapSuggestion(
    val title: String,
    val odiaHint: String,
    val estimatedCostInr: Int,
    val proteinGrams: Int,
    val calories: Int,
    val prepMinutes: Int,
    val ingredients: List<String>,
    val steps: List<String>,
    val dietType: DietType
)

data class BudgetSnapshot(
    val monthlyBudgetInr: Int,
    val tier: BudgetTier,
    val perDayAllowanceInr: Int,
    val perMealAllowanceInr: Int,
    val projectedMonthCostInr: Int,
    val eatenMealsCostInr: Int,
    val extraExpensesInr: Int,
    val totalSpentInr: Int,
    val remainingInr: Int,
    val mealsCompletedCount: Int,
    val vegMealsCount: Int,
    val nonVegMealsCount: Int,
    val overTargetMealCount: Int
)

// ---------------- Firestore Documents (1:1 parity with firestore.rules) ----------------

@Keep
@IgnoreExtraProperties
data class MonthlyPlanDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthlyBudgetInr: Long = 2800L,
    val dietMode: String = DietMode.BALANCED.name,
    val vegDayIndices: List<Long> = listOf(1L, 4L, 6L),
    val customPrices: Map<String, Double> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DayMealSelectionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayNumber: Long = 1L,
    val lunchType: String = DietType.VEG.name,
    val dinnerType: String = DietType.VEG.name,
    val lunchDone: Boolean = false,
    val dinnerDone: Boolean = false,
    val lunchSwapTitle: String? = null,
    val lunchSwapCost: Long? = null,
    val lunchSwapProtein: Long? = null,
    val lunchSwapCalories: Long? = null,
    val lunchSwapPrepMin: Long? = null,
    val lunchSwapIngredients: List<String>? = null,
    val lunchSwapSteps: List<String>? = null,
    val dinnerSwapTitle: String? = null,
    val dinnerSwapCost: Long? = null,
    val dinnerSwapProtein: Long? = null,
    val dinnerSwapCalories: Long? = null,
    val dinnerSwapPrepMin: Long? = null,
    val dinnerSwapIngredients: List<String>? = null,
    val dinnerSwapSteps: List<String>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetExpenseDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.SNACKS_OTHER.name,
    val amountInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BazaarCheckDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemKey: String = "",
    val purchased: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
