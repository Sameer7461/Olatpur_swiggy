package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BodyGender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    companion object {
        fun safeParse(raw: String?): BodyGender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class ActivityLevel(
    val label: String,
    val subtitle: String,
    val multiplier: Double
) {
    SEDENTARY("Hostel / Desk", "Mostly classes & study", 1.2),
    LIGHT("Light Active", "Walking / 1–3x workout", 1.375),
    MODERATE("Moderate", "Gym or sports 3–5x/wk", 1.55),
    ACTIVE("Very Active", "Daily intense training", 1.725);

    companion object {
        fun safeParse(raw: String?): ActivityLevel =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class NutritionGoal(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val calorieDelta: Int,
    val proteinPerKg: Double,
    val fatRatio: Double,
    val fiberGrams: Int,
    val weeklyPaceLabel: String
) {
    FAT_LOSS(
        label = "Fat Loss",
        shortLabel = "Fat Loss",
        subtitle = "Lean calorie deficit • high protein to protect muscle",
        calorieDelta = -450,
        proteinPerKg = 1.6,
        fatRatio = 0.25,
        fiberGrams = 32,
        weeklyPaceLabel = "-0.4 to -0.5 kg/week"
    ),
    MAINTAIN(
        label = "Maintain & Tone",
        shortLabel = "Maintain",
        subtitle = "Balanced energy for daily campus & hostel stamina",
        calorieDelta = 0,
        proteinPerKg = 1.3,
        fatRatio = 0.27,
        fiberGrams = 28,
        weeklyPaceLabel = "Steady healthy weight"
    ),
    FAT_GAIN(
        label = "Fat & Weight Gain",
        shortLabel = "Fat Gain",
        subtitle = "Healthy calorie surplus • build weight & muscle cleanly",
        calorieDelta = 400,
        proteinPerKg = 1.5,
        fatRatio = 0.28,
        fiberGrams = 28,
        weeklyPaceLabel = "+0.35 to +0.45 kg/week"
    );

    companion object {
        fun safeParse(raw: String?): NutritionGoal =
            entries.firstOrNull { it.name == raw } ?: MAINTAIN
    }
}

data class MealNutrition(
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val fiberGrams: Int,
    val goalFitLabel: String,
    val goalFitPositive: Boolean,
    val portionAdvice: String
)

data class NutritionTargets(
    val weightKg: Double,
    val heightCm: Double,
    val targetWeightKg: Double,
    val ageYears: Int,
    val gender: BodyGender,
    val activityLevel: ActivityLevel,
    val goal: NutritionGoal,
    val bmi: Double,
    val bmiCategory: String,
    val healthyMinWeightKg: Double,
    val healthyMaxWeightKg: Double,
    val bmrCalories: Int,
    val tdeeCalories: Int,
    val dailyTargetCalories: Int,
    val twoMealTargetCalories: Int,
    val proteinTargetGrams: Int,
    val carbsTargetGrams: Int,
    val fatTargetGrams: Int,
    val fiberTargetGrams: Int,
    val waterTargetLiters: Double,
    val estimatedWeeksToGoal: Int,
    val breakfastAndSnackCalories: Int,
    val snackSuggestions: List<String>,
    val dailyActionTips: List<String>
)

@Keep
@IgnoreExtraProperties
data class BodyProfileDoc(
    @DocumentId val id: String = "body",
    val userId: String = "",
    val weightKg: Double = 62.0,
    val heightCm: Double = 168.0,
    val targetWeightKg: Double = 62.0,
    val ageYears: Long = 21L,
    val gender: String = BodyGender.MALE.name,
    val activityLevel: String = ActivityLevel.LIGHT.name,
    val nutritionGoal: String = NutritionGoal.MAINTAIN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
