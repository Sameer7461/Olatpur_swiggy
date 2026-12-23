package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object NutritionEngine {

    val defaultProfile = BodyProfileDoc(
        id = "body",
        userId = "",
        weightKg = 62.0,
        heightCm = 168.0,
        targetWeightKg = 62.0,
        ageYears = 21L,
        gender = BodyGender.MALE.name,
        activityLevel = ActivityLevel.LIGHT.name,
        nutritionGoal = NutritionGoal.MAINTAIN.name
    )

    fun computeTargets(profile: BodyProfileDoc): NutritionTargets {
        val weight = profile.weightKg.coerceIn(25.0, 250.0)
        val heightCm = profile.heightCm.coerceIn(100.0, 240.0)
        val targetWeight = profile.targetWeightKg.coerceIn(25.0, 250.0)
        val age = profile.ageYears.toInt().coerceIn(15, 90)
        val gender = BodyGender.safeParse(profile.gender)
        val activity = ActivityLevel.safeParse(profile.activityLevel)
        val goal = NutritionGoal.safeParse(profile.nutritionGoal)

        val heightM = heightCm / 100.0
        val bmi = (weight / (heightM * heightM)).coerceIn(10.0, 70.0)
        val bmiCategory = when {
            bmi < 18.5 -> "Underweight"
            bmi < 23.0 -> "Healthy (Fit)"
            bmi < 25.0 -> "Healthy Upper"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val healthyMinKg = 18.5 * heightM * heightM
        val healthyMaxKg = 24.9 * heightM * heightM

        val genderOffset = when (gender) {
            BodyGender.MALE -> 5.0
            BodyGender.FEMALE -> -161.0
            BodyGender.OTHER -> -78.0
        }
        val bmr = (10.0 * weight + 6.25 * heightCm - 5.0 * age + genderOffset).roundToInt().coerceAtLeast(1000)
        val tdee = (bmr * activity.multiplier).roundToInt().coerceAtLeast(1200)

        val safeFloor = if (gender == BodyGender.FEMALE) 1250 else 1400
        val dailyTargetCalories = (tdee + goal.calorieDelta).coerceAtLeast(safeFloor)
        // Lunch + Dinner cover ~68% of total daily intake; remaining ~32% is breakfast & hostel snacks
        val twoMealTargetCalories = (dailyTargetCalories * 0.68).roundToInt()
        val breakfastSnackCalories = (dailyTargetCalories - twoMealTargetCalories).coerceAtLeast(250)

        val proteinTarget = (weight * goal.proteinPerKg).roundToInt().coerceIn(45, 220)
        val fatTarget = ((dailyTargetCalories * goal.fatRatio) / 9.0).roundToInt().coerceIn(30, 140)
        val carbCalories = (dailyTargetCalories - (proteinTarget * 4) - (fatTarget * 4)).coerceAtLeast(200)
        val carbsTarget = (carbCalories / 4.0).roundToInt()

        val waterLiters = when (goal) {
            NutritionGoal.FAT_LOSS -> (weight * 0.040).coerceIn(2.4, 4.5)
            NutritionGoal.MAINTAIN -> (weight * 0.035).coerceIn(2.0, 4.0)
            NutritionGoal.FAT_GAIN -> (weight * 0.037).coerceIn(2.2, 4.5)
        }

        val kgDiff = abs(targetWeight - weight)
        val paceKgPerWeek = when (goal) {
            NutritionGoal.FAT_LOSS -> 0.45
            NutritionGoal.FAT_GAIN -> 0.40
            NutritionGoal.MAINTAIN -> 0.0
        }
        val estimatedWeeks = if (paceKgPerWeek == 0.0 || kgDiff < 0.5) 0
        else (kgDiff / paceKgPerWeek).roundToInt().coerceAtLeast(1)

        val snackSuggestions = when (goal) {
            NutritionGoal.FAT_LOSS -> listOf(
                "Morning: 2 boiled egg whites + 1 whole egg OR soaked kala chana (~190 kcal)",
                "Evening: Roasted chana / cucumber salad + black tea without sugar (~150 kcal)",
                "Olatpur swap: Choose dry egg bhurji + 2 roti instead of fried rice"
            )
            NutritionGoal.FAT_GAIN -> listOf(
                "Morning: Chuda + dahi + 2 ripe bananas + peanuts (~420 kcal)",
                "Evening: 4 tbsp Odia Sattu shake with jaggery/milk OR 3 boiled eggs + bread (~330 kcal)",
                "Olatpur swap: Add extra egg/curd side with your Aryan or Mamali thali"
            )
            NutritionGoal.MAINTAIN -> listOf(
                "Morning: Chuda upma / poha OR 2 boiled eggs + 2 roti (~320 kcal)",
                "Evening: Sprouts chaat OR roasted peanuts + seasonal fruit (~210 kcal)",
                "Keep lunch filling and dinner light 2 hours before sleep"
            )
        }

        val dailyActionTips = when (goal) {
            NutritionGoal.FAT_LOSS -> listOf(
                "Reduce cooked rice by ~½ katori per meal and double your dal & saaga.",
                "Hit ${proteinTarget}g protein daily (eggs, soya badi, fish, chicken, dal) to avoid muscle loss.",
                "Keep cooking oil to 1 tsp/meal; avoid sugary chai, samosa & late-night fried rice."
            )
            NutritionGoal.FAT_GAIN -> listOf(
                "Add 1–2 extra spoons of mustard oil/ghee, curd, or 2 bananas daily for easy surplus.",
                "Aim for ${dailyTargetCalories} kcal without skipping breakfast or evening tiffin.",
                "Pair ${proteinTarget}g protein with rice/roti/potatoes for clean, healthy weight gain."
            )
            NutritionGoal.MAINTAIN -> listOf(
                "Stick close to ${dailyTargetCalories} kcal and ${proteinTarget}g protein across your 2 main meals + tiffin.",
                "Keep weekly weight within ±1 kg and drink ${formatLiters(waterLiters)} L water daily.",
                "Mix 3–4 veg days with egg/fish/chicken rotations for balanced micronutrients."
            )
        }

        return NutritionTargets(
            weightKg = weight,
            heightCm = heightCm,
            targetWeightKg = targetWeight,
            ageYears = age,
            gender = gender,
            activityLevel = activity,
            goal = goal,
            bmi = bmi,
            bmiCategory = bmiCategory,
            healthyMinWeightKg = healthyMinKg,
            healthyMaxWeightKg = healthyMaxKg,
            bmrCalories = bmr,
            tdeeCalories = tdee,
            dailyTargetCalories = dailyTargetCalories,
            twoMealTargetCalories = twoMealTargetCalories,
            proteinTargetGrams = proteinTarget,
            carbsTargetGrams = carbsTarget,
            fatTargetGrams = fatTarget,
            fiberTargetGrams = goal.fiberGrams,
            waterTargetLiters = waterLiters,
            estimatedWeeksToGoal = estimatedWeeks,
            breakfastAndSnackCalories = breakfastSnackCalories,
            snackSuggestions = snackSuggestions,
            dailyActionTips = dailyActionTips
        )
    }

    fun computeMealNutrition(
        meal: MealOption,
        targets: NutritionTargets
    ): MealNutrition {
        val calories = meal.calories.coerceAtLeast(50)
        val protein = meal.proteinGrams.coerceAtLeast(0)
        val carbs = meal.carbsGrams.coerceAtLeast(5)
        val remainingCals = calories - (protein * 4) - (carbs * 4)
        val fat = (remainingCals / 9.0).roundToInt().coerceIn(4, 55)

        val tagLower = meal.fiberTag.lowercase()
        val fiber = when {
            "high fiber" in tagLower || "saaga" in tagLower || "dalma" in tagLower || "chana" in tagLower || "greens" in tagLower -> 9
            "fiber" in tagLower || "sprout" in tagLower || "roti" in tagLower -> 7
            "balanced" in tagLower -> 6
            else -> 4
        }

        val perMealTargetKcal = (targets.twoMealTargetCalories / 2.0).roundToInt()
        val perMealProteinTarget = (targets.proteinTargetGrams / 2.5).roundToInt()

        val (fitLabel, positive, advice) = when (targets.goal) {
            NutritionGoal.FAT_LOSS -> when {
                calories <= perMealTargetKcal + 40 && protein >= perMealProteinTarget - 4 ->
                    Triple("Fat Loss Fit", true, "Great lean ratio! Pair with raw cucumber/onion & skip extra rice.")
                calories <= perMealTargetKcal + 70 ->
                    Triple("Light Portion", true, "Within your fat-loss budget. Use 1 tsp oil & add extra saaga/dal.")
                else ->
                    Triple("Cut Rice ½", false, "Slightly calorie-dense for fat loss — take 30% less rice, keep all protein.")
            }
            NutritionGoal.FAT_GAIN -> when {
                calories >= perMealTargetKcal - 40 && protein >= perMealProteinTarget - 6 ->
                    Triple("Gain Fuel", true, "Solid surplus meal! Add 1 cup curd or a banana afterward if still hungry.")
                protein >= 22 ->
                    Triple("Add Carbs/Ghee", true, "Great protein — add 1 extra katori rice/roti or 1 tsp ghee for surplus.")
                else ->
                    Triple("Boost Calories", false, "Too light for gain alone — add 2 boiled eggs, peanut chikki or sattu drink.")
            }
            NutritionGoal.MAINTAIN -> when {
                protein >= 18 ->
                    Triple("Balanced Plate", true, "Well-rounded meal for daily hostel energy and steady weight.")
                else ->
                    Triple("Add Protein", false, "Pair with 1 boiled egg, curd, or roasted chana to balance macros.")
            }
        }

        return MealNutrition(
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatGrams = fat,
            fiberGrams = fiber,
            goalFitLabel = fitLabel,
            goalFitPositive = positive,
            portionAdvice = advice
        )
    }

    fun formatCmToFeetInches(heightCm: Double): String {
        val totalInches = (heightCm / 2.54).roundToInt()
        val feet = totalInches / 12
        val inches = totalInches % 12
        return "$feet'$inches\""
    }

    fun formatBmi(bmi: Double): String = String.format(Locale.US, "%.1f", bmi)

    fun formatWeight(kg: Double): String {
        val rounded = (kg * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()} kg" else String.format(Locale.US, "%.1f kg", rounded)
    }

    fun formatLiters(liters: Double): String = String.format(Locale.US, "%.1f", liters)
}
