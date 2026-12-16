package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AuthMode
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.configureAppCheck
import com.example.ui.components.TallyBottomTab
import com.example.ui.components.TallyBrandWordmark
import com.example.ui.components.TallyFloatingBottomBar
import com.example.ui.screens.AiQuickLogBottomSheet
import com.example.ui.screens.AnalyticsOverviewScreen
import com.example.ui.screens.BillsCalendarScreen
import com.example.ui.screens.HistoryHeatmapScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HubAndSettingsScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.TransactionFormSheet
import com.example.ui.screens.WalletsScreen
import com.example.ui.screens.WealthNetWorthScreen
import com.example.ui.screens.WelcomeAuthScreen
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallySignalOrange
import com.example.ui.theme.TallyTheme
import com.example.ui.viewmodel.TallyUiState
import com.example.ui.viewmodel.TallyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private const val ROUTE_HISTORY = "history"
private const val ROUTE_BILLS = "bills"
private const val ROUTE_WEALTH = "wealth"

private data class TxModalConfig(
    val existingTx: Transaction? = null,
    val initialType: TxType = TxType.EXPENSE,
    val aiDraft: ParsedTransactionDraft? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            TallyTheme {
                val viewModel: TallyViewModel = viewModel(
                    factory = TallyViewModel.Factory(applicationContext)
                )
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val aiState by viewModel.aiState.collectAsStateWithLifecycle()
                val partnerLookupState by viewModel.partnerLookupState.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
                val currentUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(statusBanner) {
                    val msg = statusBanner
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearStatusBanner()
                    }
                }

                val credentialManager = remember(this) { CredentialManager.create(this) }
                val scope = rememberCoroutineScope()
                var autoSignInAttempted by remember { mutableStateOf(false) }

                LaunchedEffect(uiState.isLoaded, uiState.prefs.authMode, uiState.isDemoMode) {
                    if (uiState.isLoaded &&
                        !autoSignInAttempted &&
                        !uiState.isDemoMode &&
                        uiState.prefs.authMode != AuthMode.ACCOUNT_FREE
                    ) {
                        autoSignInAttempted = true
                        attemptAutoSignIn(
                            context = this@MainActivity,
                            credentialManager = credentialManager,
                            onAuthSuccess = { user ->
                                if (user != null) {
                                    viewModel.onGoogleAuthenticated()
                                }
                            },
                            onUnauthenticated = {},
                            scope = scope
                        )
                    }
                }

                when {
                    !uiState.isLoaded -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(TallyCanvasBg),
                            contentAlignment = Alignment.Center
                        ) {
                            TallyBrandWordmark()
                        }
                    }

                    uiState.prefs.pinEnabled && !uiState.isPinUnlocked && !uiState.isDemoMode -> {
                        PinLockScreen(
                            onVerifyPin = viewModel::verifyPin
                        )
                    }

                    uiState.prefs.authMode == AuthMode.UNDECIDED && currentUser == null && !uiState.isDemoMode -> {
                        WelcomeAuthScreen(
                            onContinueAccountFree = { viewModel.chooseAccountFreeMode() },
                            onGoogleAuthSuccess = { viewModel.onGoogleAuthenticated() },
                            onTryDemoMode = { viewModel.setDemoMode(true) }
                        )
                    }

                    else -> {
                        TallyMainScaffold(
                            uiState = uiState,
                            viewModel = viewModel,
                            aiState = aiState,
                            partnerLookupState = partnerLookupState,
                            snackbarHostState = snackbarHostState
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TallyMainScaffold(
    uiState: TallyUiState,
    viewModel: TallyViewModel,
    aiState: com.example.ui.viewmodel.AiDraftUiState,
    partnerLookupState: Result<com.example.data.model.PartnerSnapshot?>?,
    snackbarHostState: SnackbarHostState
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TallyBottomTab.HOME.route

    var txModal by remember { mutableStateOf<TxModalConfig?>(null) }
    var aiSheetInitialTab by remember { mutableStateOf<Int?>(null) }

    val topLevelRoutes = remember {
        setOf(
            TallyBottomTab.HOME.route,
            TallyBottomTab.ANALYTICS.route,
            TallyBottomTab.WALLETS.route,
            TallyBottomTab.HUB.route
        )
    }
    val isTopLevel = currentRoute in topLevelRoutes

    fun navigateTopTab(tab: TallyBottomTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 840.dp && isTopLevel

        Scaffold(
            containerColor = TallyCanvasBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (isTopLevel && !useNavigationRail) 88.dp else 16.dp)
                )
            },
            bottomBar = {
                if (isTopLevel && !useNavigationRail) {
                    TallyFloatingBottomBar(
                        currentRoute = currentRoute,
                        onSelectTab = ::navigateTopTab,
                        onCenterAction = { aiSheetInitialTab = 1 }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = TallyCardDark,
                        contentColor = TallyInkOnDark,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        FloatingActionButton(
                            onClick = { aiSheetInitialTab = 1 },
                            shape = CircleShape,
                            containerColor = TallySignalOrange,
                            contentColor = TallyInkOnDark,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_solar_scanner),
                                contentDescription = "AI Quick Log or Scan Receipt",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))

                        val railIcons = listOf(
                            TallyBottomTab.HOME to R.drawable.ic_solar_home,
                            TallyBottomTab.ANALYTICS to R.drawable.ic_solar_chart,
                            TallyBottomTab.WALLETS to R.drawable.ic_solar_wallet,
                            TallyBottomTab.HUB to R.drawable.ic_solar_widget
                        )
                        railIcons.forEach { (tab, iconRes) ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab) },
                                icon = {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TallyInkPrimary,
                                    selectedTextColor = TallyInkOnDark,
                                    indicatorColor = TallySignalOrange,
                                    unselectedIconColor = TallyInkOnDarkMuted,
                                    unselectedTextColor = TallyInkOnDarkMuted
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = TallyBottomTab.HOME.route,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(TallyBottomTab.HOME.route) {
                        HomeDashboardScreen(
                            uiState = uiState,
                            onToggleHideBalances = { viewModel.toggleHideBalances() },
                            onSelectCurrency = { viewModel.updateCurrency(it) },
                            onToggleVirtualCard = { viewModel.toggleVirtualCardActive(it) },
                            onRecordTransaction = { txType ->
                                txModal = TxModalConfig(initialType = txType)
                            },
                            onOpenChatLog = { aiSheetInitialTab = 0 },
                            onOpenScanReceipt = { aiSheetInitialTab = 1 },
                            onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                            onOpenBills = { navController.navigate(ROUTE_BILLS) },
                            onOpenWealth = { navController.navigate(ROUTE_WEALTH) },
                            onOpenSettings = { navigateTopTab(TallyBottomTab.HUB) },
                            onEditTransaction = { tx ->
                                txModal = TxModalConfig(existingTx = tx, initialType = tx.txType)
                            },
                            onExitDemoMode = { viewModel.setDemoMode(false) }
                        )
                    }

                    composable(TallyBottomTab.ANALYTICS.route) {
                        AnalyticsOverviewScreen(
                            uiState = uiState,
                            onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                            onOpenSettings = { navigateTopTab(TallyBottomTab.HUB) }
                        )
                    }

                    composable(TallyBottomTab.WALLETS.route) {
                        WalletsScreen(
                            uiState = uiState,
                            onToggleHideBalances = { viewModel.toggleHideBalances() },
                            onSaveWallet = { viewModel.saveWallet(it) },
                            onDeleteWallet = { viewModel.deleteWallet(it) }
                        )
                    }

                    composable(TallyBottomTab.HUB.route) {
                        HubAndSettingsScreen(
                            uiState = uiState,
                            partnerLookupState = partnerLookupState,
                            onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                            onOpenBills = { navController.navigate(ROUTE_BILLS) },
                            onOpenWealth = { navController.navigate(ROUTE_WEALTH) },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSetPin = { viewModel.setPin(it) },
                            onDisablePin = { viewModel.disablePin() },
                            onLockNow = { viewModel.lockAppIfEnabled() },
                            onSaveProfile = { name, currency, budget, daily ->
                                viewModel.updateProfileAndCurrency(name, currency, budget, daily)
                            },
                            onLinkPartnerCode = { viewModel.linkPartnerCode(it) },
                            onRefreshPartner = { viewModel.refreshLinkedPartner() },
                            onGoogleAuthSuccess = { viewModel.onGoogleAuthenticated() },
                            onSignedOut = { viewModel.onSignedOut() },
                            onDeleteLocalData = { viewModel.deleteAllLocalData() },
                            onAddCategory = { viewModel.addCustomCategory(it) },
                            onDeleteCategory = { viewModel.deleteCategory(it) }
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        HistoryHeatmapScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSelectTransaction = { tx ->
                                txModal = TxModalConfig(existingTx = tx, initialType = tx.txType)
                            }
                        )
                    }

                    composable(ROUTE_BILLS) {
                        BillsCalendarScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveBill = { viewModel.saveBill(it) },
                            onMarkPaid = { viewModel.markBillPaid(it) },
                            onDeleteBill = { viewModel.deleteBill(it) }
                        )
                    }

                    composable(ROUTE_WEALTH) {
                        WealthNetWorthScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveAsset = { viewModel.saveAsset(it) },
                            onDeleteAsset = { viewModel.deleteAsset(it) },
                            onSaveHolding = { viewModel.saveHolding(it) },
                            onDeleteHolding = { viewModel.deleteHolding(it) },
                            onSaveGoal = { viewModel.saveGoal(it) },
                            onDeleteGoal = { viewModel.deleteGoal(it) }
                        )
                    }
                }
            }
        }

        val activeAiTab = aiSheetInitialTab
        if (activeAiTab != null) {
            AiQuickLogBottomSheet(
                initialTab = activeAiTab,
                currencyCode = uiState.prefs.currencyCode,
                aiState = aiState,
                onDismiss = {
                    viewModel.resetAiState()
                    aiSheetInitialTab = null
                },
                onSubmitChat = { viewModel.parseChatTransaction(it) },
                onScanReceiptBitmap = { viewModel.scanReceiptBitmap(it) },
                onReviewAndSaveDraft = { draft ->
                    aiSheetInitialTab = null
                    txModal = TxModalConfig(
                        initialType = draft.txType,
                        aiDraft = draft
                    )
                },
                onResetAi = { viewModel.resetAiState() }
            )
        }

        val currentModal = txModal
        if (currentModal != null) {
            TransactionFormSheet(
                existingTx = currentModal.existingTx,
                initialType = currentModal.initialType,
                aiDraft = currentModal.aiDraft,
                wallets = uiState.wallets,
                categories = uiState.categories,
                currencyCode = uiState.prefs.currencyCode,
                onDismiss = { txModal = null },
                onSave = { newTx, oldTx ->
                    viewModel.saveTransaction(newTx, oldTx)
                    txModal = null
                    if (currentModal.aiDraft != null) {
                        viewModel.resetAiState()
                    }
                },
                onDelete = currentModal.existingTx?.let { existing ->
                    {
                        viewModel.deleteTransaction(existing)
                        txModal = null
                    }
                },
                onAddCategory = { viewModel.addCustomCategory(it) },
                onDeleteCategory = { viewModel.deleteCategory(it) }
            )
        }
    }
}
