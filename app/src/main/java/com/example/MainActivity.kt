package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiMealSwapService
import com.example.data.DeliveryRepository
import com.example.data.GuestOdiBiteRepository
import com.example.data.GuestOrderStore
import com.example.data.LoginRole
import com.example.data.MealSlot
import com.example.data.OdiBiteRepository
import com.example.data.RolePreferenceStore
import com.example.firebase.configureAppCheck
import com.example.firebase.signOut
import com.example.ui.components.AccountRoleQuickSheet
import com.example.ui.components.BodyNutritionSheet
import com.example.ui.components.MealDetailSheet
import com.example.ui.components.OnlinePaymentQuickSheet
import com.example.ui.components.SwapMealSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BazaarScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.HotelDashboardScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.OdiBiteTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.DeliveryViewModel
import com.example.ui.viewmodel.OdiBiteViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge rendering
        enableEdgeToEdge()

        setContent {
            OdiBiteTheme {
                OdiBiteRoot()
            }
        }
    }
}

@Composable
private fun OdiBiteRoot() {
    val context = LocalContext.current
    val roleStore = remember { RolePreferenceStore(context.applicationContext) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var activeRole by remember { mutableStateOf(roleStore.getLoginRole()) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val updateRole: (LoginRole) -> Unit = { newRole ->
        activeRole = newRole
        roleStore.setLoginRole(newRole)
    }

    val user = currentUser
    when {
        user != null && activeRole == LoginRole.HOTEL -> {
            key("${user.uid}_hotel") {
                HotelOwnerApp(
                    ownerUid = user.uid,
                    ownerName = user.displayName ?: user.email?.substringBefore('@') ?: "Partner",
                    onSwitchToStudentMode = { updateRole(LoginRole.STUDENT) }
                )
            }
        }

        user != null -> {
            key("${user.uid}_student") {
                AuthenticatedOdiBiteApp(
                    sessionKey = user.uid,
                    userName = user.displayName ?: user.email?.substringBefore('@') ?: "Student",
                    isGuestMode = false,
                    onExitGuest = {},
                    onSwitchToHotelMode = { updateRole(LoginRole.HOTEL) }
                )
            }
        }

        isGuestMode -> {
            key("guest_local") {
                AuthenticatedOdiBiteApp(
                    sessionKey = "guest_local",
                    userName = "Guest",
                    isGuestMode = true,
                    onExitGuest = { isGuestMode = false },
                    onSwitchToHotelMode = {
                        updateRole(LoginRole.HOTEL)
                        isGuestMode = false
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                selectedRole = activeRole,
                onSelectRole = updateRole,
                onAuthSuccess = { role ->
                    updateRole(role)
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    updateRole(LoginRole.STUDENT)
                    isGuestMode = true
                }
            )
        }
    }
}

@Composable
private fun HotelOwnerApp(
    ownerUid: String,
    ownerName: String,
    onSwitchToStudentMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val deliveryViewModel: DeliveryViewModel = viewModel(
        key = "hotel_$ownerUid",
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                DeliveryViewModel(
                    userUid = ownerUid,
                    isGuestMode = false,
                    isHotelMode = true,
                    deliveryRepository = DeliveryRepository(db),
                    guestOrderStore = GuestOrderStore(appContext),
                    rolePreferenceStore = RolePreferenceStore(appContext)
                )
            }
        }
    )

    val deliveryState by deliveryViewModel.uiState.collectAsStateWithLifecycle()

    HotelDashboardScreen(
        state = deliveryState,
        ownerUid = ownerUid,
        ownerDisplayName = ownerName,
        onSaveHotelProfile = deliveryViewModel::saveHotelProfile,
        onToggleOpen = deliveryViewModel::toggleHotelOpen,
        onUpdateOrderStatus = deliveryViewModel::updateHotelOrderStatus,
        onUpdatePaymentStatus = deliveryViewModel::updateOrderPaymentStatus,
        onSwitchToStudentMode = onSwitchToStudentMode,
        onSignOut = { signOut(credentialManager = credentialManager, scope = scope) },
        onConsumeSnackbar = deliveryViewModel::consumeSnackbar
    )
}

private data class NavItemSpec(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(AppTab.TODAY, Icons.Rounded.Today, Icons.Outlined.Today),
    NavItemSpec(AppTab.PLAN, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItemSpec(AppTab.DELIVERY, Icons.Rounded.DeliveryDining, Icons.Outlined.DeliveryDining),
    NavItemSpec(AppTab.BUDGET, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavItemSpec(AppTab.BAZAAR, Icons.Rounded.ShoppingBasket, Icons.Outlined.ShoppingBasket)
)

@Composable
private fun AuthenticatedOdiBiteApp(
    sessionKey: String,
    userName: String,
    isGuestMode: Boolean,
    onExitGuest: () -> Unit,
    onSwitchToHotelMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: OdiBiteViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val dataSource = if (isGuestMode) {
                    GuestOdiBiteRepository(context.applicationContext)
                } else {
                    val db = FirebaseFirestore.getInstance(
                        context.applicationContext.getString(R.string.firestore_database_id)
                    )
                    OdiBiteRepository(db)
                }
                OdiBiteViewModel(
                    repository = dataSource,
                    aiMealSwapService = AiMealSwapService()
                )
            }
        }
    )

    val deliveryViewModel: DeliveryViewModel = viewModel(
        key = "delivery_student_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val repo = if (isGuestMode) {
                    null
                } else {
                    val db = FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )
                    DeliveryRepository(db)
                }
                DeliveryViewModel(
                    userUid = sessionKey,
                    isGuestMode = isGuestMode,
                    isHotelMode = false,
                    deliveryRepository = repo,
                    guestOrderStore = GuestOrderStore(appContext),
                    rolePreferenceStore = RolePreferenceStore(appContext)
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deliveryState by deliveryViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickPaySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(deliveryState.snackbarMessage) {
        deliveryState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            deliveryViewModel.consumeSnackbar()
        }
    }

    // Back button returns from secondary tabs to Today
    BackHandler(enabled = state.activeTab != AppTab.TODAY) {
        viewModel.selectTab(AppTab.TODAY)
    }

    val onSignOutClick: () -> Unit = {
        if (isGuestMode) {
            onExitGuest()
        } else {
            signOut(credentialManager = credentialManager, scope = scope)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.tab.label
                                    )
                                },
                                label = { Text(item.tab.label) },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                        when {
                            state.activeTab == AppTab.DELIVERY -> {
                                DeliveryScreen(
                                    state = deliveryState,
                                    userName = userName,
                                    isGuestMode = isGuestMode,
                                    onPlaceOrder = deliveryViewModel::placeStudentOrder,
                                    onCancelOrder = deliveryViewModel::cancelStudentOrder,
                                    onUpdatePaymentStatus = deliveryViewModel::updateOrderPaymentStatus,
                                    onDismissConfirmation = deliveryViewModel::consumeOrderConfirmation
                                )
                            }

                            state.isLoading && state.days.isEmpty() -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator()
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = "Loading your Odisha meal plan...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            state.syncError != null && state.days.isEmpty() -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Could not load your plan",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = state.syncError!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(onClick = { viewModel.retrySync() }) {
                                        Text("Retry")
                                    }
                                }
                            }

                            else -> {
                                when (state.activeTab) {
                                    AppTab.TODAY -> TodayScreen(
                                        state = state,
                                        userName = userName,
                                        isGuestMode = isGuestMode,
                                        onShiftMonth = viewModel::shiftMonth,
                                        onSelectDay = viewModel::selectDay,
                                        onToggleDiet = viewModel::toggleMealDietType,
                                        onToggleCompleted = viewModel::toggleMealCompleted,
                                        onOpenDetail = viewModel::openMealDetail,
                                        onOpenSwap = viewModel::openSwapSheet,
                                        onJumpToTab = viewModel::selectTab,
                                        onOpenBodyProfile = viewModel::openBodyProfileSheet,
                                        onOpenQuickPay = { showQuickPaySheet = true },
                                        onOpenAccountSheet = { showAccountSheet = true }
                                    )

                                    AppTab.PLAN -> PlanScreen(
                                        state = state,
                                        onSetFilter = viewModel::setPlanFilter,
                                        onOpenDetail = viewModel::openMealDetail,
                                        onToggleDiet = viewModel::toggleMealDietType
                                    )

                                    AppTab.DELIVERY -> Unit

                                    AppTab.BUDGET -> BudgetScreen(
                                        state = state,
                                        onShiftMonth = viewModel::shiftMonth,
                                        onSaveBudget = viewModel::saveMonthlyBudget,
                                        onAddExpense = viewModel::addExpense,
                                        onDeleteExpense = viewModel::deleteExpense
                                    )

                                    AppTab.BAZAAR -> BazaarScreen(
                                        state = state,
                                        onSelectWeekFilter = viewModel::setBazaarWeekFilter,
                                        onTogglePurchased = viewModel::toggleBazaarPurchased,
                                        onUpdateCustomPrice = viewModel::updateCustomStaplePrice
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Meal Detail Sheet
    state.detailMealRef?.let { ref ->
        val day = state.days.firstOrNull { it.dayNumber == ref.dayNumber }
        if (day != null) {
            val resolved = if (ref.slot == MealSlot.LUNCH) day.lunch else day.dinner
            val dietType = if (ref.slot == MealSlot.LUNCH) day.lunchType else day.dinnerType
            MealDetailSheet(
                dayNumber = ref.dayNumber,
                slot = ref.slot,
                resolved = resolved,
                dietType = dietType,
                onDismiss = viewModel::closeMealDetail,
                onToggleDiet = { viewModel.toggleMealDietType(ref.dayNumber, ref.slot, it) },
                onToggleCompleted = { viewModel.toggleMealCompleted(ref.dayNumber, ref.slot, it) },
                onOpenSwap = { viewModel.openSwapSheet(ref.dayNumber, ref.slot) },
                onResetSwap = { viewModel.resetMealSwap(ref.dayNumber, ref.slot) },
                nutritionTargets = state.nutritionTargets
            )
        }
    }

    // Body Measurements & Nutrition Goal Sheet
    if (state.showBodyProfileSheet) {
        BodyNutritionSheet(
            initialProfile = state.bodyProfile,
            isSaving = state.isSaving,
            onDismiss = viewModel::closeBodyProfileSheet,
            onSave = viewModel::saveBodyProfile
        )
    }

    // Swap Meal Sheet (Curated + AI Smart Swap)
    state.swapMealRef?.let { ref ->
        val day = state.days.firstOrNull { it.dayNumber == ref.dayNumber }
        if (day != null) {
            val resolved = if (ref.slot == MealSlot.LUNCH) day.lunch else day.dinner
            val dietType = if (ref.slot == MealSlot.LUNCH) day.lunchType else day.dinnerType
            SwapMealSheet(
                dayNumber = ref.dayNumber,
                slot = ref.slot,
                currentMeal = resolved.meal,
                initialDietType = dietType,
                perMealAllowanceInr = state.budgetSnapshot.perMealAllowanceInr,
                customPrices = state.customPrices,
                aiState = state.aiSwapState,
                onDismiss = viewModel::closeSwapSheet,
                onSelectCurated = { meal ->
                    viewModel.applyCuratedSwap(ref.dayNumber, ref.slot, meal)
                },
                onRequestAiSwap = { type, maxInr, pantry ->
                    viewModel.requestAiBudgetSwap(ref.dayNumber, ref.slot, type, maxInr, pantry)
                },
                onApplyAiSwap = { suggestion ->
                    viewModel.applySwapSuggestion(ref.dayNumber, ref.slot, suggestion)
                }
            )
        }
    }

    // Online UPI Payment Quick Sheet
    if (showQuickPaySheet) {
        OnlinePaymentQuickSheet(
            hotels = deliveryState.hotels,
            onDismiss = { showQuickPaySheet = false }
        )
    }

    // Student / Hotel Owner Account Quick Switcher Sheet
    if (showAccountSheet) {
        AccountRoleQuickSheet(
            userName = userName,
            isGuestMode = isGuestMode,
            onSwitchToHotelMode = onSwitchToHotelMode,
            onSignOutOrExitGuest = onSignOutClick,
            onDismiss = { showAccountSheet = false }
        )
    }
}
