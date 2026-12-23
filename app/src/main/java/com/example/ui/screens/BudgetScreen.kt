package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BudgetEngine
import com.example.data.DietMode
import com.example.data.ExpenseCategory
import com.example.ui.components.MonthSelectorPill
import com.example.ui.viewmodel.OdiBiteUiState

private val WEEKDAY_LABELS = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")
private val BUDGET_PRESETS = listOf(2000, 2800, 3500, 4500)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetScreen(
    state: OdiBiteUiState,
    onShiftMonth: (Int) -> Unit,
    onSaveBudget: (Int, DietMode, List<Int>) -> Unit,
    onAddExpense: (String, ExpenseCategory, Int) -> Unit,
    onDeleteExpense: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var budgetText by remember(state.monthId) { mutableStateOf(state.monthlyBudgetInr.toString()) }
    var draftDietMode by remember(state.monthId) { mutableStateOf(state.dietMode) }
    var draftVegDays by remember(state.monthId) { mutableStateOf(state.vegDayIndices) }
    var budgetError by remember { mutableStateOf<String?>(null) }

    // Sync local draft when server value arrives
    LaunchedEffect(state.monthlyBudgetInr, state.dietMode, state.vegDayIndices) {
        budgetText = state.monthlyBudgetInr.toString()
        draftDietMode = state.dietMode
        draftVegDays = state.vegDayIndices
    }

    var expenseTitle by remember { mutableStateOf("") }
    var expenseAmountText by remember { mutableStateOf("") }
    var expenseCategory by remember { mutableStateOf(ExpenseCategory.VEGGIES) }
    var expenseError by remember { mutableStateOf<String?>(null) }

    val draftBudgetInt = budgetText.toIntOrNull()?.coerceIn(1000, 25000) ?: state.monthlyBudgetInr
    val draftTier = BudgetEngine.classifyTier(draftBudgetInt)
    val snapshot = state.budgetSnapshot
    val projectedRatio = (snapshot.projectedMonthCostInr.toFloat() / snapshot.monthlyBudgetInr.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1.3f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly Budget",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Set your allowance & diet balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MonthSelectorPill(
                    monthLabel = state.monthDisplayLabel,
                    onPrevious = { onShiftMonth(-1) },
                    onNext = { onShiftMonth(1) }
                )
            }
        }

        // Monthly Budget Input Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Budget for ${state.monthDisplayLabel}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = draftTier.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { input ->
                            budgetText = input.filter { it.isDigit() }.take(5)
                            budgetError = null
                        },
                        label = { Text("Monthly food budget (₹1,000 – ₹25,000)") },
                        leadingIcon = {
                            Icon(Icons.Rounded.CurrencyRupee, contentDescription = null)
                        },
                        isError = budgetError != null,
                        supportingText = {
                            Text(budgetError ?: draftTier.description)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monthly_budget_input")
                    )

                    Slider(
                        value = draftBudgetInt.coerceIn(1500, 6000).toFloat(),
                        onValueChange = {
                            val snapped = ((it / 100f).toInt() * 100)
                            budgetText = snapped.toString()
                            budgetError = null
                        },
                        valueRange = 1500f..6000f
                    )

                    // Quick Preset Chips
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BUDGET_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = draftBudgetInt == preset,
                                onClick = {
                                    budgetText = preset.toString()
                                    budgetError = null
                                },
                                label = { Text(BudgetEngine.formatInr(preset)) },
                                modifier = Modifier.testTag("budget_preset_$preset")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Diet Mode selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Default Monthly Diet Mode",
                            style = MaterialTheme.typography.titleSmall
                        )
                        DietMode.entries.forEach { mode ->
                            val selected = draftDietMode == mode
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        draftDietMode = mode
                                        draftVegDays = mode.defaultVegDays
                                    }
                                    .testTag("diet_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = mode.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (draftDietMode != DietMode.VEG_ONLY) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Default Veg Days (tap to toggle)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                WEEKDAY_LABELS.forEach { (idx, letter) ->
                                    val isVeg = idx in draftVegDays
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isVeg) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clickable {
                                                draftVegDays = if (isVeg) {
                                                    draftVegDays - idx
                                                } else {
                                                    (draftVegDays + idx).sorted()
                                                }
                                            }
                                            .testTag("veg_weekday_$idx")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = letter,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isVeg) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live Calculation Summary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CalcCol("Per Day", BudgetEngine.formatInr(draftBudgetInt / 30))
                            CalcCol("Per Meal", BudgetEngine.formatInr(draftBudgetInt / 60))
                            CalcCol("Projected", BudgetEngine.formatInr(snapshot.projectedMonthCostInr))
                        }
                    }

                    Button(
                        onClick = {
                            val parsed = budgetText.toIntOrNull()
                            if (parsed == null || parsed !in 1000..25000) {
                                budgetError = "Enter a valid budget between ₹1,000 and ₹25,000."
                            } else {
                                budgetError = null
                                onSaveBudget(parsed, draftDietMode, draftVegDays)
                            }
                        },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_budget_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isSaving) "Saving..." else "Save Monthly Budget")
                    }
                }
            }
        }

        // Projected vs Target Health Bar
        item {
            val isOver = snapshot.projectedMonthCostInr > snapshot.monthlyBudgetInr
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("30-Day Plan vs Budget", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isOver) {
                                "+${BudgetEngine.formatInr(snapshot.projectedMonthCostInr - snapshot.monthlyBudgetInr)} over"
                            } else {
                                "${BudgetEngine.formatInr(snapshot.monthlyBudgetInr - snapshot.projectedMonthCostInr)} cushion"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { projectedRatio.coerceIn(0f, 1f) },
                        color = if (isOver) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = "Eaten meals: ${BudgetEngine.formatInr(snapshot.eatenMealsCostInr)} • Extra spend: ${BudgetEngine.formatInr(snapshot.extraExpensesInr)} • ${snapshot.overTargetMealCount} meals above target",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Market Expense Log
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Log Extra Market Spend",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = expenseTitle,
                        onValueChange = {
                            expenseTitle = it.take(80)
                            expenseError = null
                        },
                        label = { Text("Item (e.g. 5kg rice, mustard oil, tea)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_title_input")
                    )
                    OutlinedTextField(
                        value = expenseAmountText,
                        onValueChange = {
                            expenseAmountText = it.filter { ch -> ch.isDigit() }.take(5)
                            expenseError = null
                        },
                        label = { Text("Amount (₹)") },
                        leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_amount_input")
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = expenseCategory == cat,
                                onClick = { expenseCategory = cat },
                                label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (expenseError != null) {
                        Text(
                            text = expenseError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = {
                            val amt = expenseAmountText.toIntOrNull()
                            when {
                                expenseTitle.isBlank() -> expenseError = "Enter an item name."
                                amt == null || amt !in 1..15000 -> expenseError = "Enter amount between ₹1 and ₹15,000."
                                else -> {
                                    onAddExpense(expenseTitle.trim(), expenseCategory, amt)
                                    expenseTitle = ""
                                    expenseAmountText = ""
                                    expenseError = null
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Expense")
                    }
                }
            }
        }

        if (state.expenses.isNotEmpty()) {
            item {
                Text(
                    text = "Logged Expenses (${state.expenses.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(state.expenses, key = { it.id }) { exp ->
                val cat = ExpenseCategory.safeParse(exp.category)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = BudgetEngine.formatInr(exp.amountInr.toInt()),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        IconButton(onClick = { onDeleteExpense(exp.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete expense",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun CalcCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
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
