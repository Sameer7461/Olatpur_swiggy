package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.BodyGender
import com.example.data.BodyProfileDoc
import com.example.data.NutritionEngine
import com.example.data.NutritionGoal
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BodyNutritionSheet(
    initialProfile: BodyProfileDoc,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (BodyProfileDoc) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var weightKg by remember(initialProfile) { mutableDoubleStateOf(initialProfile.weightKg.coerceIn(30.0, 180.0)) }
    var heightCm by remember(initialProfile) { mutableDoubleStateOf(initialProfile.heightCm.coerceIn(130.0, 220.0)) }
    var targetWeightKg by remember(initialProfile) { mutableDoubleStateOf(initialProfile.targetWeightKg.coerceIn(30.0, 180.0)) }
    var ageYears by remember(initialProfile) { mutableIntStateOf(initialProfile.ageYears.toInt().coerceIn(16, 80)) }
    var gender by remember(initialProfile) { mutableStateOf(BodyGender.safeParse(initialProfile.gender)) }
    var activity by remember(initialProfile) { mutableStateOf(ActivityLevel.safeParse(initialProfile.activityLevel)) }
    var goal by remember(initialProfile) { mutableStateOf(NutritionGoal.safeParse(initialProfile.nutritionGoal)) }

    val draftProfile = remember(weightKg, heightCm, targetWeightKg, ageYears, gender, activity, goal) {
        BodyProfileDoc(
            id = "body",
            userId = initialProfile.userId,
            weightKg = (weightKg * 10.0).roundToInt() / 10.0,
            heightCm = heightCm.roundToInt().toDouble(),
            targetWeightKg = (targetWeightKg * 10.0).roundToInt() / 10.0,
            ageYears = ageYears.toLong(),
            gender = gender.name,
            activityLevel = activity.name,
            nutritionGoal = goal.name
        )
    }
    val targets = remember(draftProfile) { NutritionEngine.computeTargets(draftProfile) }

    val bmiColor = when {
        targets.bmi < 18.5 -> Color(0xFFB45309)
        targets.bmi < 25.0 -> Color(0xFF15803D)
        targets.bmi < 30.0 -> Color(0xFFD97706)
        else -> Color(0xFFB91C1C)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Body Measurements & Goal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter your weight, height & goal to personalize every calorie, macro & meal tip.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Goal Selector: Fat Loss vs Maintain vs Fat Gain
            Text(
                text = "What do you need?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutritionGoal.entries.forEach { option ->
                    val selected = goal == option
                    val icon = when (option) {
                        NutritionGoal.FAT_LOSS -> Icons.AutoMirrored.Rounded.TrendingDown
                        NutritionGoal.MAINTAIN -> Icons.Rounded.Balance
                        NutritionGoal.FAT_GAIN -> Icons.AutoMirrored.Rounded.TrendingUp
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (selected) 0.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 76.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                goal = option
                                targetWeightKg = when (option) {
                                    NutritionGoal.FAT_LOSS -> (weightKg - 5.0).coerceAtLeast(35.0)
                                    NutritionGoal.FAT_GAIN -> (weightKg + 5.0).coerceAtMost(150.0)
                                    NutritionGoal.MAINTAIN -> weightKg
                                }
                            }
                            .testTag("goal_${option.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = option.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = option.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. Weight & Height Steppers + Sliders
            MeasurementSliderCard(
                label = "Current Weight",
                valueText = NutritionEngine.formatWeight(weightKg),
                subText = "Healthy for height: ${NutritionEngine.formatWeight(targets.healthyMinWeightKg)} – ${NutritionEngine.formatWeight(targets.healthyMaxWeightKg)}",
                value = weightKg.toFloat(),
                range = 35f..150f,
                onValueChange = { weightKg = (it * 2).roundToInt() / 2.0 },
                onMinus = { weightKg = (weightKg - 0.5).coerceAtLeast(35.0) },
                onPlus = { weightKg = (weightKg + 0.5).coerceAtMost(150.0) },
                testTagBase = "weight"
            )

            MeasurementSliderCard(
                label = "Height",
                valueText = "${heightCm.roundToInt()} cm",
                subText = "Approx. ${NutritionEngine.formatCmToFeetInches(heightCm)}",
                value = heightCm.toFloat(),
                range = 135f..210f,
                onValueChange = { heightCm = it.roundToInt().toDouble() },
                onMinus = { heightCm = (heightCm - 1.0).coerceAtLeast(135.0) },
                onPlus = { heightCm = (heightCm + 1.0).coerceAtMost(210.0) },
                testTagBase = "height"
            )

            if (goal != NutritionGoal.MAINTAIN) {
                MeasurementSliderCard(
                    label = "Target Weight",
                    valueText = NutritionEngine.formatWeight(targetWeightKg),
                    subText = if (targets.estimatedWeeksToGoal > 0) {
                        "Pace: ${goal.weeklyPaceLabel} (~${targets.estimatedWeeksToGoal} weeks)"
                    } else {
                        "Right on your target weight!"
                    },
                    value = targetWeightKg.toFloat(),
                    range = 35f..150f,
                    onValueChange = { targetWeightKg = (it * 2).roundToInt() / 2.0 },
                    onMinus = { targetWeightKg = (targetWeightKg - 0.5).coerceAtLeast(35.0) },
                    onPlus = { targetWeightKg = (targetWeightKg + 0.5).coerceAtMost(150.0) },
                    testTagBase = "target_weight"
                )
            }

            // 3. Age & Gender
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { ageYears = (ageYears - 1).coerceAtLeast(16) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease age")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$ageYears yrs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Age", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { ageYears = (ageYears + 1).coerceAtMost(80) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase age")
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BodyGender.entries.forEach { g ->
                    FilterChip(
                        selected = gender == g,
                        onClick = { gender = g },
                        label = { Text(g.label) },
                        modifier = Modifier.testTag("gender_${g.name.lowercase()}")
                    )
                }
            }

            // 4. Activity Level
            Text(
                text = "Daily Activity Level",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ActivityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = activity == level,
                        onClick = { activity = level },
                        label = { Text(level.label) },
                        modifier = Modifier.testTag("activity_${level.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider()

            // 5. Live Personalized Nutrition Plan Preview
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "YOUR ${goal.label.uppercase()} DATA",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${targets.dailyTargetCalories} kcal / day",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(shape = RoundedCornerShape(50), color = bmiColor.copy(alpha = 0.16f)) {
                            Text(
                                text = "BMI ${NutritionEngine.formatBmi(targets.bmi)} • ${targets.bmiCategory}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = bmiColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MacroPillTile("Protein", "${targets.proteinTargetGrams}g", Modifier.weight(1f))
                        MacroPillTile("Carbs", "${targets.carbsTargetGrams}g", Modifier.weight(1f))
                        MacroPillTile("Fat", "${targets.fatTargetGrams}g", Modifier.weight(1f))
                        MacroPillTile("Fiber", "${targets.fiberTargetGrams}g", Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "BMR: ${targets.bmrCalories} • Maintenance: ${targets.tdeeCalories} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(Icons.Rounded.WaterDrop, null, tint = Color(0xFF0284C7), modifier = Modifier.size(13.dp))
                            Text(
                                text = "${NutritionEngine.formatLiters(targets.waterTargetLiters)} L water",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0369A1)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Recommended for ${goal.label}:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        targets.dailyActionTips.forEach { tip ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(tip, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(draftProfile) },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_body_profile_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSaving) "Saving..." else "Save ${goal.shortLabel} Nutrition Plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MeasurementSliderCard(
    label: String,
    valueText: String,
    subText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    testTagBase: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(subText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMinus,
                        modifier = Modifier.testTag("${testTagBase}_minus")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
                    }
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onPlus,
                        modifier = Modifier.testTag("${testTagBase}_plus")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
                    }
                }
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                modifier = Modifier.testTag("${testTagBase}_slider")
            )
        }
    }
}

@Composable
private fun MacroPillTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
