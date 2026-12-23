package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiMealSwapService
import com.example.data.AiSwapSuggestion
import com.example.data.BazaarAggregator
import com.example.data.BazaarSummaryItem
import com.example.data.BodyProfileDoc
import com.example.data.BudgetEngine
import com.example.data.BudgetExpenseDoc
import com.example.data.BudgetSnapshot
import com.example.data.CuratedOdishaMenu
import com.example.data.DayMealSelectionDoc
import com.example.data.DietMode
import com.example.data.DietType
import com.example.data.ExpenseCategory
import com.example.data.MealOption
import com.example.data.MealSlot
import com.example.data.MonthlyPlanDoc
import com.example.data.NutritionEngine
import com.example.data.NutritionTargets
import com.example.data.OdiBiteDataSource
import com.example.data.OdishaStaples
import com.example.data.ResolvedDayPlan
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AppTab(val label: String) {
    TODAY("Today"),
    PLAN("30-Day"),
    DELIVERY("Order"),
    BUDGET("Budget"),
    BAZAAR("Bazaar")
}

enum class PlanFilter(val label: String) {
    ALL("All"),
    GOAL_FIT("Goal Fit"),
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    HIGH_PROTEIN("25g+ Protein"),
    UNDER_TARGET("Budget Fit")
}

sealed interface AiSwapUiState {
    data object Idle : AiSwapUiState
    data object Loading : AiSwapUiState
    data class Success(val suggestion: AiSwapSuggestion) : AiSwapUiState
    data class Error(val message: String) : AiSwapUiState
}

data class ActiveMealRef(
    val dayNumber: Int,
    val slot: MealSlot
)

data class OdiBiteUiState(
    val monthId: String = currentMonthId(),
    val monthDisplayLabel: String = formatMonthLabel(currentMonthId()),
    val isLoading: Boolean = true,
    val syncError: String? = null,
    val isSaving: Boolean = false,
    val snackbarMessage: String? = null,
    val selectedDayNumber: Int = todayDayOf30(),
    val activeTab: AppTab = AppTab.TODAY,
    val planFilter: PlanFilter = PlanFilter.ALL,
    val bazaarWeekFilter: Int? = null, // null = full month
    val monthlyBudgetInr: Int = 2800,
    val hasSavedPlan: Boolean = false,
    val dietMode: DietMode = DietMode.BALANCED,
    val vegDayIndices: List<Int> = DietMode.BALANCED.defaultVegDays,
    val customPrices: Map<String, Double> = emptyMap(),
    val days: List<ResolvedDayPlan> = emptyList(),
    val expenses: List<BudgetExpenseDoc> = emptyList(),
    val bazaarItems: List<BazaarSummaryItem> = emptyList(),
    val budgetSnapshot: BudgetSnapshot = BudgetEngine.computeBudgetSnapshot(2800, emptyList(), emptyList()),
    val detailMealRef: ActiveMealRef? = null,
    val swapMealRef: ActiveMealRef? = null,
    val showBodyProfileSheet: Boolean = false,
    val bodyProfile: BodyProfileDoc = NutritionEngine.defaultProfile,
    val hasSavedBodyProfile: Boolean = false,
    val nutritionTargets: NutritionTargets = NutritionEngine.computeTargets(NutritionEngine.defaultProfile),
    val aiSwapState: AiSwapUiState = AiSwapUiState.Idle
) {
    val selectedDay: ResolvedDayPlan?
        get() = days.firstOrNull { it.dayNumber == selectedDayNumber } ?: days.firstOrNull()

    val bazaarTotalCostInr: Int get() = bazaarItems.sumOf { it.estimatedCostInr }
    val bazaarPurchasedCount: Int get() = bazaarItems.count { it.purchased }
    val bazaarPurchasedCostInr: Int get() = bazaarItems.filter { it.purchased }.sumOf { it.estimatedCostInr }
}

private data class MonthBundle(
    val monthId: String,
    val plan: MonthlyPlanDoc?,
    val dayDocs: Map<Int, DayMealSelectionDoc>,
    val expenses: List<BudgetExpenseDoc>,
    val bazaarChecks: Map<String, Boolean>,
    val error: String? = null
)

private fun currentMonthId(): String {
    val cal = Calendar.getInstance()
    return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private fun todayDayOf30(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.DAY_OF_MONTH).coerceIn(1, 30)
}

fun formatMonthLabel(monthId: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val date = parser.parse(monthId) ?: return monthId
        SimpleDateFormat("MMMM yyyy", Locale.US).format(date)
    } catch (_: Exception) {
        monthId
    }
}

fun shiftMonthId(monthId: String, deltaMonths: Int): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = parser.parse(monthId) ?: cal.time
        cal.add(Calendar.MONTH, deltaMonths)
        String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    } catch (_: Exception) {
        monthId
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class OdiBiteViewModel(
    private val repository: OdiBiteDataSource,
    private val aiMealSwapService: AiMealSwapService
) : ViewModel() {

    private val _monthId = MutableStateFlow(currentMonthId())
    private val _uiState = MutableStateFlow(OdiBiteUiState())
    val uiState: StateFlow<OdiBiteUiState> = _uiState.asStateFlow()

    private val _rawDayDocs = MutableStateFlow<Map<Int, DayMealSelectionDoc>>(emptyMap())
    private val _rawBazaarChecks = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val _retryTrigger = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(_monthId, _retryTrigger) { month, _ -> month }
                .flatMapLatest { month ->
                    _uiState.update {
                        it.copy(
                            monthId = month,
                            monthDisplayLabel = formatMonthLabel(month),
                            isLoading = true,
                            syncError = null
                        )
                    }
                    combine(
                        repository.observeMonthlyPlan(month),
                        repository.observeDays(month),
                        repository.observeExpenses(month),
                        repository.observeBazaarChecks(month)
                    ) { plan, dayDocs, expenses, checks ->
                        MonthBundle(
                            monthId = month,
                            plan = plan,
                            dayDocs = dayDocs,
                            expenses = expenses,
                            bazaarChecks = checks
                        )
                    }.catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        emit(
                            MonthBundle(
                                monthId = month,
                                plan = null,
                                dayDocs = emptyMap(),
                                expenses = emptyList(),
                                bazaarChecks = emptyMap(),
                                error = rootError.message ?: "Could not sync monthly diet data."
                            )
                        )
                    }
                }
                .collect { bundle ->
                    if (bundle.error != null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                syncError = bundle.error
                            )
                        }
                    } else {
                        _rawDayDocs.value = bundle.dayDocs
                        _rawBazaarChecks.value = bundle.bazaarChecks

                        val budgetInr = bundle.plan?.monthlyBudgetInr?.toInt()?.coerceIn(1000, 25000) ?: 2800
                        val dietMode = DietMode.safeParse(bundle.plan?.dietMode)
                        val vegDays = bundle.plan?.vegDayIndices?.map { it.toInt() }?.filter { it in 1..7 }
                            ?: dietMode.defaultVegDays
                        val customPrices = bundle.plan?.customPrices ?: emptyMap()

                        recomputeAndEmit(
                            monthId = bundle.monthId,
                            hasSavedPlan = bundle.plan != null,
                            budgetInr = budgetInr,
                            dietMode = dietMode,
                            vegDays = vegDays,
                            customPrices = customPrices,
                            dayDocs = bundle.dayDocs,
                            expenses = bundle.expenses,
                            bazaarChecks = bundle.bazaarChecks
                        )
                    }
                }
        }

        // Observe student body measurements & nutrition goal separately from month switcher
        viewModelScope.launch {
            repository.observeBodyProfile()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { profile ->
                    val effective = profile ?: NutritionEngine.defaultProfile
                    _uiState.update {
                        it.copy(
                            bodyProfile = effective,
                            hasSavedBodyProfile = profile != null,
                            nutritionTargets = NutritionEngine.computeTargets(effective)
                        )
                    }
                }
        }
    }

    private fun recomputeAndEmit(
        monthId: String,
        hasSavedPlan: Boolean,
        budgetInr: Int,
        dietMode: DietMode,
        vegDays: List<Int>,
        customPrices: Map<String, Double>,
        dayDocs: Map<Int, DayMealSelectionDoc>,
        expenses: List<BudgetExpenseDoc>,
        bazaarChecks: Map<String, Boolean>
    ) {
        val perMealAllowance = (budgetInr / BudgetEngine.TOTAL_MEALS).coerceAtLeast(1)
        val resolvedDays = CuratedOdishaMenu.days.map { entry ->
            BudgetEngine.resolveDayPlan(
                entry = entry,
                selection = dayDocs[entry.dayNumber],
                dietMode = dietMode,
                vegDayIndices = vegDays,
                customPrices = customPrices,
                perMealAllowance = perMealAllowance
            )
        }
        val snapshot = BudgetEngine.computeBudgetSnapshot(budgetInr, resolvedDays, expenses)
        val currentWeekFilter = _uiState.value.bazaarWeekFilter
        val bazaarItems = BazaarAggregator.aggregate(
            days = resolvedDays,
            weekFilter = currentWeekFilter,
            customPrices = customPrices,
            purchasedMap = bazaarChecks
        )

        _uiState.update {
            it.copy(
                monthId = monthId,
                monthDisplayLabel = formatMonthLabel(monthId),
                isLoading = false,
                syncError = null,
                hasSavedPlan = hasSavedPlan,
                monthlyBudgetInr = budgetInr,
                dietMode = dietMode,
                vegDayIndices = vegDays,
                customPrices = customPrices,
                days = resolvedDays,
                expenses = expenses,
                bazaarItems = bazaarItems,
                budgetSnapshot = snapshot
            )
        }
    }

    fun retrySync() {
        _retryTrigger.update { it + 1 }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun shiftMonth(delta: Int) {
        _monthId.value = shiftMonthId(_monthId.value, delta)
    }

    fun selectDay(dayNumber: Int) {
        _uiState.update { it.copy(selectedDayNumber = dayNumber.coerceIn(1, 30)) }
    }

    fun setPlanFilter(filter: PlanFilter) {
        _uiState.update { it.copy(planFilter = filter) }
    }

    fun setBazaarWeekFilter(week: Int?) {
        _uiState.update { state ->
            val updatedItems = BazaarAggregator.aggregate(
                days = state.days,
                weekFilter = week,
                customPrices = state.customPrices,
                purchasedMap = _rawBazaarChecks.value
            )
            state.copy(bazaarWeekFilter = week, bazaarItems = updatedItems)
        }
    }

    fun openMealDetail(dayNumber: Int, slot: MealSlot) {
        _uiState.update { it.copy(detailMealRef = ActiveMealRef(dayNumber, slot)) }
    }

    fun closeMealDetail() {
        _uiState.update { it.copy(detailMealRef = null) }
    }

    fun openSwapSheet(dayNumber: Int, slot: MealSlot) {
        _uiState.update {
            it.copy(
                detailMealRef = null,
                swapMealRef = ActiveMealRef(dayNumber, slot),
                aiSwapState = AiSwapUiState.Idle
            )
        }
    }

    fun closeSwapSheet() {
        _uiState.update { it.copy(swapMealRef = null, aiSwapState = AiSwapUiState.Idle) }
    }

    fun openBodyProfileSheet() {
        _uiState.update { it.copy(showBodyProfileSheet = true) }
    }

    fun closeBodyProfileSheet() {
        _uiState.update { it.copy(showBodyProfileSheet = false) }
    }

    fun saveBodyProfile(profile: BodyProfileDoc) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.saveBodyProfile(profile)
            val targets = NutritionEngine.computeTargets(profile)
            _uiState.update {
                it.copy(
                    isSaving = false,
                    bodyProfile = profile,
                    hasSavedBodyProfile = true,
                    nutritionTargets = targets,
                    showBodyProfileSheet = if (result.isSuccess) false else it.showBodyProfileSheet,
                    snackbarMessage = if (result.isSuccess) {
                        "Saved ${targets.goal.label} plan • ${targets.dailyTargetCalories} kcal & ${targets.proteinTargetGrams}g protein/day"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not save body profile."
                    }
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun saveMonthlyBudget(
        budgetInr: Int,
        dietMode: DietMode,
        vegDayIndices: List<Int>
    ) {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val result = repository.saveMonthlyPlan(
                monthId = state.monthId,
                monthlyBudgetInr = budgetInr,
                dietMode = dietMode,
                vegDayIndices = vegDayIndices,
                customPrices = state.customPrices
            )
            _uiState.update {
                it.copy(
                    isSaving = false,
                    snackbarMessage = if (result.isSuccess) {
                        "Saved ${BudgetEngine.formatInr(budgetInr.coerceIn(1000, 25000))} budget for ${state.monthDisplayLabel}"
                    } else {
                        result.exceptionOrNull()?.message ?: "Failed to save monthly budget."
                    }
                )
            }
        }
    }

    fun updateCustomStaplePrice(stapleKey: String, newPriceInr: Double?) {
        val state = _uiState.value
        val updatedPrices = state.customPrices.toMutableMap()
        if (newPriceInr == null || newPriceInr <= 0.0) {
            updatedPrices.remove(stapleKey)
        } else {
            updatedPrices[stapleKey] = newPriceInr.coerceIn(1.0, 2000.0)
        }
        viewModelScope.launch {
            val result = repository.saveMonthlyPlan(
                monthId = state.monthId,
                monthlyBudgetInr = state.monthlyBudgetInr,
                dietMode = state.dietMode,
                vegDayIndices = state.vegDayIndices,
                customPrices = updatedPrices
            )
            val stapleName = OdishaStaples.byKey[stapleKey]?.name ?: "Item"
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) {
                        if (newPriceInr == null) "Reset $stapleName to Odisha baseline rate"
                        else "Updated $stapleName price to ₹${String.format(Locale.US, "%.1f", newPriceInr).removeSuffix(".0")}"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not update local price."
                    }
                )
            }
        }
    }

    fun toggleMealDietType(dayNumber: Int, slot: MealSlot, targetType: DietType) {
        val state = _uiState.value
        val defaultType = BudgetEngine.defaultDietTypeForDay(dayNumber, state.dietMode, state.vegDayIndices)
        viewModelScope.launch {
            val result = repository.updateDaySelection(
                monthId = state.monthId,
                dayNumber = dayNumber,
                defaultDietType = defaultType,
                lunchType = if (slot == MealSlot.LUNCH) targetType else null,
                dinnerType = if (slot == MealSlot.DINNER) targetType else null
            )
            if (result.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "Could not switch meal option.")
                }
            }
        }
    }

    fun toggleMealCompleted(dayNumber: Int, slot: MealSlot, completed: Boolean) {
        val state = _uiState.value
        val defaultType = BudgetEngine.defaultDietTypeForDay(dayNumber, state.dietMode, state.vegDayIndices)
        viewModelScope.launch {
            val result = repository.updateDaySelection(
                monthId = state.monthId,
                dayNumber = dayNumber,
                defaultDietType = defaultType,
                lunchDone = if (slot == MealSlot.LUNCH) completed else null,
                dinnerDone = if (slot == MealSlot.DINNER) completed else null
            )
            _uiState.update {
                it.copy(
                    snackbarMessage = when {
                        result.isFailure -> result.exceptionOrNull()?.message ?: "Failed to update meal log."
                        completed -> "Meal logged — remaining budget updated!"
                        else -> "Meal unmarked."
                    }
                )
            }
        }
    }

    fun applyCuratedSwap(dayNumber: Int, slot: MealSlot, meal: MealOption) {
        val state = _uiState.value
        val cost = OdishaStaples.calculateMealCost(meal, state.customPrices)
        val ingLines = meal.ingredients.mapNotNull { ref ->
            val st = OdishaStaples.byKey[ref.stapleKey] ?: return@mapNotNull null
            "${st.name} • ${OdishaStaples.formatQuantity(ref.quantity, st.unit)}"
        }
        val suggestion = AiSwapSuggestion(
            title = meal.title,
            odiaHint = meal.odiaHint,
            estimatedCostInr = cost,
            proteinGrams = meal.proteinGrams,
            calories = meal.calories,
            prepMinutes = meal.prepMinutes,
            ingredients = ingLines,
            steps = meal.steps,
            dietType = meal.dietType
        )
        applySwapSuggestion(dayNumber, slot, suggestion)
    }

    fun applySwapSuggestion(dayNumber: Int, slot: MealSlot, suggestion: AiSwapSuggestion) {
        val state = _uiState.value
        val defaultType = BudgetEngine.defaultDietTypeForDay(dayNumber, state.dietMode, state.vegDayIndices)
        viewModelScope.launch {
            val result = repository.applyMealSwap(
                monthId = state.monthId,
                dayNumber = dayNumber,
                slot = slot,
                defaultDietType = defaultType,
                suggestion = suggestion
            )
            _uiState.update {
                it.copy(
                    swapMealRef = if (result.isSuccess) null else it.swapMealRef,
                    aiSwapState = AiSwapUiState.Idle,
                    snackbarMessage = if (result.isSuccess) {
                        "Swapped in ${suggestion.title} (₹${suggestion.estimatedCostInr})"
                    } else {
                        result.exceptionOrNull()?.message ?: "Could not apply meal swap."
                    }
                )
            }
        }
    }

    fun resetMealSwap(dayNumber: Int, slot: MealSlot) {
        val state = _uiState.value
        viewModelScope.launch {
            val result = repository.clearMealSwap(state.monthId, dayNumber, slot)
            _uiState.update {
                it.copy(
                    detailMealRef = null,
                    snackbarMessage = if (result.isSuccess) "Restored original Day $dayNumber meal"
                    else result.exceptionOrNull()?.message ?: "Could not restore meal."
                )
            }
        }
    }

    fun requestAiBudgetSwap(
        dayNumber: Int,
        slot: MealSlot,
        dietType: DietType,
        maxBudgetInr: Int,
        pantryHint: String
    ) {
        val currentDish = _uiState.value.days.firstOrNull { it.dayNumber == dayNumber }
            ?.let { if (slot == MealSlot.LUNCH) it.lunch.meal.title else it.dinner.meal.title }
            .orEmpty()

        val currentTargets = _uiState.value.nutritionTargets
        val targetMealKcal = (currentTargets.twoMealTargetCalories / 2).coerceIn(300, 1100)
        val targetMealProtein = (currentTargets.proteinTargetGrams / 2.5).toInt().coerceIn(14, 65)

        viewModelScope.launch {
            _uiState.update { it.copy(aiSwapState = AiSwapUiState.Loading) }
            val result = aiMealSwapService.suggestBudgetSwap(
                slot = slot,
                dietType = dietType,
                maxBudgetInr = maxBudgetInr,
                pantryHint = pantryHint,
                avoidDishTitle = currentDish,
                nutritionGoal = currentTargets.goal,
                targetMealCalories = targetMealKcal,
                targetMealProteinGrams = targetMealProtein
            )
            _uiState.update {
                it.copy(
                    aiSwapState = result.fold(
                        onSuccess = { suggestion -> AiSwapUiState.Success(suggestion) },
                        onFailure = { err ->
                            AiSwapUiState.Error(
                                err.localizedMessage ?: "Smart AI swap failed. Check internet and retry."
                            )
                        }
                    )
                )
            }
        }
    }

    fun addExpense(title: String, category: ExpenseCategory, amountInr: Int) {
        val month = _uiState.value.monthId
        viewModelScope.launch {
            val result = repository.addExpense(month, title, category, amountInr)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) "Logged ₹$amountInr for $title"
                    else result.exceptionOrNull()?.message ?: "Could not add expense."
                )
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        val month = _uiState.value.monthId
        viewModelScope.launch {
            val result = repository.deleteExpense(month, expenseId)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "Could not delete expense.")
                }
            }
        }
    }

    fun toggleBazaarPurchased(itemKey: String, purchased: Boolean) {
        val month = _uiState.value.monthId
        viewModelScope.launch {
            val result = repository.toggleBazaarItem(month, itemKey, purchased)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(snackbarMessage = result.exceptionOrNull()?.message ?: "Could not update checklist.")
                }
            }
        }
    }
}
