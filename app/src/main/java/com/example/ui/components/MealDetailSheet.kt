package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BudgetEngine
import com.example.data.DietType
import com.example.data.MealSlot
import com.example.data.NutritionEngine
import com.example.data.NutritionTargets
import com.example.data.ResolvedMeal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealDetailSheet(
    dayNumber: Int,
    slot: MealSlot,
    resolved: ResolvedMeal,
    dietType: DietType,
    onDismiss: () -> Unit,
    onToggleDiet: (DietType) -> Unit,
    onToggleCompleted: (Boolean) -> Unit,
    onOpenSwap: () -> Unit,
    onResetSwap: () -> Unit,
    nutritionTargets: NutritionTargets? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val meal = resolved.meal
    val effectiveTargets = nutritionTargets ?: NutritionEngine.computeTargets(NutritionEngine.defaultProfile)
    val macros = NutritionEngine.computeMealNutrition(meal, effectiveTargets)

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Day $dayNumber • ${slot.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                VegNonVegSegmentedToggle(
                    selectedType = dietType,
                    onSelect = onToggleDiet,
                    testTagPrefix = "detail_toggle"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DietBadge(dietType = dietType, size = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "${meal.odiaHint} • ${meal.fiberTag}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Full Nutrition Measurements Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricTile("Cost", BudgetEngine.formatInr(resolved.costInr), Modifier.weight(1f))
                    DetailMetricTile("Calories", "${macros.calories}", Modifier.weight(1f))
                    DetailMetricTile("Cook Time", "${meal.prepMinutes}m", Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailMetricTile("Protein", "${macros.proteinGrams}g", Modifier.weight(1f))
                    DetailMetricTile("Carbs", "${macros.carbsGrams}g", Modifier.weight(1f))
                    DetailMetricTile("Fat", "${macros.fatGrams}g", Modifier.weight(1f))
                    DetailMetricTile("Fiber", "${macros.fiberGrams}g", Modifier.weight(1f))
                }

                // Visual Macro Split Bar (Protein / Carbs / Fat energy share)
                val pCal = (macros.proteinGrams * 4).coerceAtLeast(1)
                val cCal = (macros.carbsGrams * 4).coerceAtLeast(1)
                val fCal = (macros.fatGrams * 9).coerceAtLeast(1)
                val totalMacroCal = (pCal + cCal + fCal).toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    Box(modifier = Modifier.weight(pCal / totalMacroCal).height(10.dp).background(Color(0xFF15803D)))
                    Box(modifier = Modifier.weight(cCal / totalMacroCal).height(10.dp).background(Color(0xFFD97706)))
                    Box(modifier = Modifier.weight(fCal / totalMacroCal).height(10.dp).background(Color(0xFF2563EB)))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Protein ${((pCal / totalMacroCal) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF166534))
                    Text("Carbs ${((cCal / totalMacroCal) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309))
                    Text("Fat ${((fCal / totalMacroCal) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1D4ED8))
                }

                // Goal Fit Portion Advice Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (macros.goalFitPositive) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${effectiveTargets.goal.label} Advice • ${macros.goalFitLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (macros.goalFitPositive) Color(0xFF166534) else Color(0xFF92400E)
                        )
                        Text(
                            text = macros.portionAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (macros.goalFitPositive) Color(0xFF14532D) else Color(0xFF78350F)
                        )
                    }
                }
            }

            if (meal.isCustomSwap) {
                TextButton(
                    onClick = onResetSwap,
                    modifier = Modifier.testTag("reset_swap_button")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore original Day $dayNumber recipe")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Ingredients
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Ingredients & Odisha Bazaar Cost",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                resolved.ingredientLines.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Cooking Steps
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Hostel / Induction Cooking Steps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                meal.steps.forEachIndexed { idx, step ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSwap,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_swap_button")
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Swap Dish")
                }

                Button(
                    onClick = {
                        onToggleCompleted(!resolved.completed)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("detail_mark_eaten_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (resolved.completed) "Unmark Eaten" else "Mark Eaten")
                }
            }
        }
    }
}

@Composable
private fun DetailMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
