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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BudgetEngine
import com.example.data.DietType
import com.example.data.MealSlot
import com.example.data.NutritionEngine
import com.example.ui.components.BudgetArcRing
import com.example.ui.components.MealCard
import com.example.ui.components.MonthSelectorPill
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.OdiBiteUiState

@Composable
fun TodayScreen(
    state: OdiBiteUiState,
    userName: String,
    isGuestMode: Boolean,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onToggleDiet: (Int, MealSlot, DietType) -> Unit,
    onToggleCompleted: (Int, MealSlot, Boolean) -> Unit,
    onOpenDetail: (Int, MealSlot) -> Unit,
    onOpenSwap: (Int, MealSlot) -> Unit,
    onJumpToTab: (AppTab) -> Unit,
    onOpenBodyProfile: () -> Unit,
    onOpenQuickPay: () -> Unit,
    onOpenAccountSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.budgetSnapshot
    val dayPlan = state.selectedDay
    val targets = state.nutritionTargets
    val spentRatio = if (snapshot.monthlyBudgetInr > 0) {
        (snapshot.remainingInr.toFloat() / snapshot.monthlyBudgetInr.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuestMode) "Namaskar, Guest"
                        else "Namaskar, ${userName.substringBefore(' ').ifBlank { "Friend" }}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "SVNIRTAR Olatpur • ${targets.goal.shortLabel} • ${NutritionEngine.formatWeight(targets.weightKg)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenAccountSheet,
                    modifier = Modifier.testTag("open_account_role_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Student & Hotel owner login options",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // Compact Month + Budget Hero
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonthSelectorPill(
                    monthLabel = state.monthDisplayLabel,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .clickable { onJumpToTab(AppTab.BUDGET) }
                        .testTag("edit_budget_chip")
                ) {
                    Text(
                        text = "Budget: ${BudgetEngine.formatInr(snapshot.monthlyBudgetInr)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primary,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary, Color(0xFF1A4633))
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "REMAINING BUDGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = BudgetEngine.formatInr(snapshot.remainingInr),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "₹${snapshot.perMealAllowanceInr}/meal • ${snapshot.mealsCompletedCount}/60 eaten",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                            )
                        }
                        BudgetArcRing(
                            progress = spentRatio,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            indicatorColor = if (snapshot.remainingInr >= 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            centerValue = "₹${BudgetEngine.suggestedAllowanceRangeDaysLeft(snapshot.remainingInr, snapshot.mealsCompletedCount)}",
                            centerCaption = "left/meal",
                            modifier = Modifier.size(84.dp)
                        )
                    }
                }
            }
        }

        // Single-Row 4-Icon Quick Hub (keeps app short & clutter-free!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickIconTile(
                    icon = Icons.Rounded.MonitorWeight,
                    label = "Nutrition",
                    badge = if (state.hasSavedBodyProfile) targets.goal.shortLabel else "Set",
                    onClick = onOpenBodyProfile,
                    modifier = Modifier.weight(1f).testTag("hub_icon_nutrition")
                )
                QuickIconTile(
                    icon = Icons.Rounded.DeliveryDining,
                    label = "Delivery",
                    badge = "5 Hotels",
                    onClick = { onJumpToTab(AppTab.DELIVERY) },
                    modifier = Modifier.weight(1f).testTag("hub_icon_delivery")
                )
                QuickIconTile(
                    icon = Icons.Rounded.Payment,
                    label = "Pay UPI",
                    badge = "Online",
                    onClick = onOpenQuickPay,
                    modifier = Modifier.weight(1f).testTag("hub_icon_pay")
                )
                QuickIconTile(
                    icon = Icons.Rounded.Storefront,
                    label = "Login",
                    badge = "S / Hotel",
                    onClick = onOpenAccountSheet,
                    modifier = Modifier.weight(1f).testTag("hub_icon_login")
                )
            }
        }

        // Day Selector Strip (1..30)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Day ${state.selectedDayNumber} of 30",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (dayPlan != null) {
                        Text(
                            text = "${dayPlan.totalCalories}/${targets.dailyTargetCalories} kcal • ${dayPlan.totalProteinGrams}g P",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items((1..30).toList(), key = { it }) { dayNum ->
                        val isSelected = dayNum == state.selectedDayNumber
                        val d = state.days.firstOrNull { it.dayNumber == dayNum }
                        val bothDone = d != null && d.lunch.completed && d.dinner.completed
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                bothDone -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(width = 48.dp, height = 48.dp)
                                .clickable { onSelectDay(dayNum) }
                                .testTag("day_chip_$dayNum")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        bothDone -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Day's 2 Meals (Lunch & Dinner)
        if (dayPlan != null) {
            item {
                MealCard(
                    dayNumber = dayPlan.dayNumber,
                    slot = MealSlot.LUNCH,
                    resolved = dayPlan.lunch,
                    dietType = dayPlan.lunchType,
                    perMealAllowance = snapshot.perMealAllowanceInr,
                    onToggleDiet = { onToggleDiet(dayPlan.dayNumber, MealSlot.LUNCH, it) },
                    onToggleCompleted = { onToggleCompleted(dayPlan.dayNumber, MealSlot.LUNCH, it) },
                    onOpenDetail = { onOpenDetail(dayPlan.dayNumber, MealSlot.LUNCH) },
                    onOpenSwap = { onOpenSwap(dayPlan.dayNumber, MealSlot.LUNCH) },
                    nutritionTargets = targets
                )
            }
            item {
                MealCard(
                    dayNumber = dayPlan.dayNumber,
                    slot = MealSlot.DINNER,
                    resolved = dayPlan.dinner,
                    dietType = dayPlan.dinnerType,
                    perMealAllowance = snapshot.perMealAllowanceInr,
                    onToggleDiet = { onToggleDiet(dayPlan.dayNumber, MealSlot.DINNER, it) },
                    onToggleCompleted = { onToggleCompleted(dayPlan.dayNumber, MealSlot.DINNER, it) },
                    onOpenDetail = { onOpenDetail(dayPlan.dayNumber, MealSlot.DINNER) },
                    onOpenSwap = { onOpenSwap(dayPlan.dayNumber, MealSlot.DINNER) },
                    nutritionTargets = targets
                )
            }
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun QuickIconTile(
    icon: ImageVector,
    label: String,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
