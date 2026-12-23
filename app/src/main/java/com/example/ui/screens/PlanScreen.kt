package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetEngine
import com.example.data.DietType
import com.example.data.MealSlot
import com.example.data.NutritionEngine
import com.example.data.ResolvedDayPlan
import com.example.data.ResolvedMeal
import com.example.ui.components.DietBadge
import com.example.ui.viewmodel.OdiBiteUiState
import com.example.ui.viewmodel.PlanFilter

@Composable
fun PlanScreen(
    state: OdiBiteUiState,
    onSetFilter: (PlanFilter) -> Unit,
    onOpenDetail: (Int, MealSlot) -> Unit,
    onToggleDiet: (Int, MealSlot, DietType) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedWeek by remember { mutableIntStateOf(0) } // 0 = All 30 days, 1..4 = specific week
    val perMealAllowance = state.budgetSnapshot.perMealAllowanceInr
    val targets = state.nutritionTargets

    val filteredDays = remember(state.days, selectedWeek, state.planFilter, perMealAllowance, targets) {
        state.days
            .filter { selectedWeek == 0 || it.weekNumber == selectedWeek }
            .filter { day ->
                when (state.planFilter) {
                    PlanFilter.ALL -> true
                    PlanFilter.GOAL_FIT -> {
                        val lFit = NutritionEngine.computeMealNutrition(day.lunch.meal, targets).goalFitPositive
                        val dFit = NutritionEngine.computeMealNutrition(day.dinner.meal, targets).goalFitPositive
                        lFit || dFit
                    }
                    PlanFilter.VEG -> day.lunchType == DietType.VEG || day.dinnerType == DietType.VEG
                    PlanFilter.NON_VEG -> day.lunchType == DietType.NON_VEG || day.dinnerType == DietType.NON_VEG
                    PlanFilter.HIGH_PROTEIN -> day.lunch.meal.proteinGrams >= 25 || day.dinner.meal.proteinGrams >= 25
                    PlanFilter.UNDER_TARGET -> day.lunch.costInr <= perMealAllowance + 2 || day.dinner.costInr <= perMealAllowance + 2
                }
            }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "30-Day Odisha Plan",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "60 meals • ${state.budgetSnapshot.vegMealsCount} Veg, ${state.budgetSnapshot.nonVegMealsCount} Non-Veg • Est. ${BudgetEngine.formatInr(state.budgetSnapshot.projectedMonthCostInr)}/mo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Nutrition Goal Summary Strip
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Goal: ${targets.goal.label} • ${targets.dailyTargetCalories} kcal/day",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Target macros: ${targets.proteinTargetGrams}g P • ${targets.carbsTargetGrams}g C • ${targets.fatTargetGrams}g F • ${targets.fiberTargetGrams}g Fiber",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Week selector tabs
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val weeks = listOf(0 to "All 30d", 1 to "Wk 1", 2 to "Wk 2", 3 to "Wk 3", 4 to "Wk 4")
                items(weeks) { (weekNum, label) ->
                    FilterChip(
                        selected = selectedWeek == weekNum,
                        onClick = { selectedWeek = weekNum },
                        label = { Text(label) },
                        modifier = Modifier.testTag("plan_week_$weekNum")
                    )
                }
            }
        }

        // Dietary & budget filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlanFilter.entries) { filter ->
                    FilterChip(
                        selected = state.planFilter == filter,
                        onClick = { onSetFilter(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("plan_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredDays.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No meals match this filter",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Try switching back to 'All' or adjusting your monthly budget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredDays, key = { it.dayNumber }) { day ->
                DayOverviewCard(
                    day = day,
                    onOpenDetail = onOpenDetail,
                    onToggleDiet = onToggleDiet
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DayOverviewCard(
    day: ResolvedDayPlan,
    onOpenDetail: (Int, MealSlot) -> Unit,
    onToggleDiet: (Int, MealSlot, DietType) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_day_${day.dayNumber}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Day ${day.dayNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "Week ${day.weekNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${BudgetEngine.formatInr(day.totalCostInr)} • ${day.totalCalories} kcal",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Macros (2 meals): ${day.totalProteinGrams}g P • ${day.totalCarbsGrams}g C • ${day.totalFatGrams}g F • ${day.totalFiberGrams}g Fiber",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            CompactMealRow(
                slotLabel = "Mid-Day",
                resolved = day.lunch,
                dietType = day.lunchType,
                onClick = { onOpenDetail(day.dayNumber, MealSlot.LUNCH) },
                onQuickFlip = {
                    val next = if (day.lunchType == DietType.VEG) DietType.NON_VEG else DietType.VEG
                    onToggleDiet(day.dayNumber, MealSlot.LUNCH, next)
                }
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            CompactMealRow(
                slotLabel = "Evening",
                resolved = day.dinner,
                dietType = day.dinnerType,
                onClick = { onOpenDetail(day.dayNumber, MealSlot.DINNER) },
                onQuickFlip = {
                    val next = if (day.dinnerType == DietType.VEG) DietType.NON_VEG else DietType.VEG
                    onToggleDiet(day.dayNumber, MealSlot.DINNER, next)
                }
            )
        }
    }
}

@Composable
private fun CompactMealRow(
    slotLabel: String,
    resolved: ResolvedMeal,
    dietType: DietType,
    onClick: () -> Unit,
    onQuickFlip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onQuickFlip() }
            ) {
                DietBadge(dietType = dietType, size = 18.dp)
            }
            Spacer(Modifier.width(2.dp))
            Column {
                Text(
                    text = "$slotLabel • ${resolved.meal.prepMinutes}m • ${resolved.meal.proteinGrams}g P",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = resolved.meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (resolved.completed) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Eaten",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = BudgetEngine.formatInr(resolved.costInr),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (resolved.exceedsTarget) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
