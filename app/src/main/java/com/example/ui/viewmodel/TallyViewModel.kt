package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SecurityPinHelper
import com.example.data.model.AppPreferences
import com.example.data.model.AssetEntry
import com.example.data.model.AssetEntryType
import com.example.data.model.AuthMode
import com.example.data.model.Bill
import com.example.data.model.Category
import com.example.data.model.Goal
import com.example.data.model.Holding
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.PartnerSnapshot
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.example.data.remote.AiFinanceService
import com.example.data.repository.FinanceRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AiDraftUiState {
    data object Idle : AiDraftUiState
    data object Loading : AiDraftUiState
    data class Ready(val draft: ParsedTransactionDraft, val sourceLabel: String) : AiDraftUiState
    data class Error(val message: String) : AiDraftUiState
}

data class DashboardMetrics(
    val totalLiquidBalance: Double = 0.0,
    val totalSpentThisMonth: Double = 0.0,
    val totalIncomeThisMonth: Double = 0.0,
    val totalSpentThisWeek: Double = 0.0,
    val totalSpentLastWeek: Double = 0.0,
    val weeklyChangePercent: Double = 0.0,
    val monthlyChangePercent: Double = 0.0,
    val budgetUsedRatio: Float = 0f,
    val remainingDailyAllowance: Double = 0.0,
    val savingsRatePercent: Double = 0.0,
    val projectedEndOfMonthBalance: Double = 0.0,
    val netWorth: Double = 0.0,
    val totalAssetsValue: Double = 0.0,
    val totalLiabilitiesValue: Double = 0.0,
    val portfolioMarketValue: Double = 0.0
)

data class TallyUiState(
    val prefs: AppPreferences = AppPreferences(),
    val isDemoMode: Boolean = false,
    val wallets: List<Wallet> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val holdings: List<Holding> = emptyList(),
    val assets: List<AssetEntry> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val isPinUnlocked: Boolean = true,
    val isLoaded: Boolean = false
)

class TallyViewModel(
    private val repository: FinanceRepository,
    private val aiService: AiFinanceService = AiFinanceService()
) : ViewModel() {

    private val _pinUnlocked = MutableStateFlow(false)
    private val _pinInitialized = MutableStateFlow(false)

    private val baseDataFlow = combine(
        repository.preferences,
        repository.isDemoMode,
        repository.wallets,
        repository.categories,
        repository.transactions
    ) { prefs, demo, wallets, cats, txs ->
        Tuple5(prefs, demo, wallets, cats, txs)
    }

    private val secondaryDataFlow = combine(
        repository.bills,
        repository.goals,
        repository.holdings,
        repository.assets,
        _pinUnlocked
    ) { bills, goals, holdings, assets, unlocked ->
        Tuple5(bills, goals, holdings, assets, unlocked)
    }

    val uiState: StateFlow<TallyUiState> = combine(
        baseDataFlow,
        secondaryDataFlow
    ) { base, sec ->
        val (prefs, demo, wallets, categories, txs) = base
        val (bills, goals, holdings, assets, unlocked) = sec

        if (!_pinInitialized.value && (prefs.pinHash.isNotBlank() || !prefs.pinEnabled)) {
            _pinInitialized.value = true
            _pinUnlocked.value = !prefs.pinEnabled
        }

        val metrics = computeMetrics(prefs, wallets, txs, bills, holdings, assets)
        val effectiveUnlocked = if (!prefs.pinEnabled || demo) true else unlocked

        TallyUiState(
            prefs = prefs,
            isDemoMode = demo,
            wallets = wallets,
            categories = categories,
            transactions = txs,
            bills = bills,
            goals = goals,
            holdings = holdings,
            assets = assets,
            metrics = metrics,
            isPinUnlocked = effectiveUnlocked,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = TallyUiState()
    )

    private val _aiState = MutableStateFlow<AiDraftUiState>(AiDraftUiState.Idle)
    val aiState: StateFlow<AiDraftUiState> = _aiState.asStateFlow()

    private val _partnerLookupState = MutableStateFlow<Result<PartnerSnapshot?>?>(null)
    val partnerLookupState: StateFlow<Result<PartnerSnapshot?>?> = _partnerLookupState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategoriesSeeded()
            repository.prefs.ensurePartnerCode()
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun verifyPin(inputPin: String): Boolean {
        val prefs = uiState.value.prefs
        val valid = SecurityPinHelper.verifyPin(inputPin, prefs.pinSalt, prefs.pinHash)
        if (valid) {
            _pinUnlocked.value = true
        }
        return valid
    }

    fun lockAppIfEnabled() {
        if (uiState.value.prefs.pinEnabled) {
            _pinUnlocked.value = false
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            repository.prefs.setPin(pin)
            _pinUnlocked.value = true
            _statusBanner.value = "PIN lock enabled"
        }
    }

    fun disablePin() {
        viewModelScope.launch {
            repository.prefs.clearPin()
            _pinUnlocked.value = true
            _statusBanner.value = "PIN lock disabled"
        }
    }

    fun chooseAccountFreeMode() {
        viewModelScope.launch {
            repository.setAuthMode(AuthMode.ACCOUNT_FREE)
        }
    }

    fun onGoogleAuthenticated() {
        viewModelScope.launch {
            repository.setAuthMode(AuthMode.GOOGLE_AUTHENTICATED)
            val uid = Firebase.auth.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                repository.syncBidirectionalOnSignIn(uid)
            } else {
                repository.ensureDefaultCategoriesSeeded()
            }
            syncSnapshotToCloud()
            _statusBanner.value = "Google Cloud Sync active"
        }
    }

    fun onSignedOut() {
        viewModelScope.launch {
            repository.setAuthMode(AuthMode.ACCOUNT_FREE)
            _statusBanner.value = "Signed out — Account-Free Room mode active"
        }
    }

    fun setDemoMode(enabled: Boolean) {
        repository.setDemoMode(enabled)
        _statusBanner.value = if (enabled) "Demo Mode active — your real data is safe" else "Exited Demo Mode"
    }

    fun toggleHideBalances() {
        viewModelScope.launch {
            repository.toggleHideBalances(!uiState.value.prefs.hideBalances)
        }
    }

    fun toggleVirtualCardActive(active: Boolean) {
        viewModelScope.launch {
            repository.toggleVirtualCardActive(active)
        }
    }

    fun updateCurrency(currencyCode: String) {
        viewModelScope.launch {
            val currentName = uiState.value.prefs.displayName
            repository.prefs.updateProfile(currentName, currencyCode)
            syncSnapshotToCloud()
            _statusBanner.value = "Currency changed to $currencyCode"
        }
    }

    fun updateProfileAndCurrency(displayName: String, currencyCode: String, monthlyBudget: Double, dailyLimit: Double) {
        viewModelScope.launch {
            repository.prefs.updateProfile(displayName, currencyCode)
            repository.prefs.updateBudgets(monthlyBudget, dailyLimit)
            syncSnapshotToCloud()
            _statusBanner.value = "Settings saved"
        }
    }

    fun setBillReminders(enabled: Boolean) {
        viewModelScope.launch {
            repository.prefs.setBillRemindersEnabled(enabled)
        }
    }

    fun saveWallet(wallet: Wallet) {
        viewModelScope.launch {
            repository.upsertWallet(wallet)
            syncSnapshotToCloud()
        }
    }

    fun deleteWallet(walletId: String) {
        viewModelScope.launch {
            repository.deleteWallet(walletId)
        }
    }

    fun addCustomCategory(category: Category) {
        viewModelScope.launch {
            repository.upsertCategory(category)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
        }
    }

    fun saveTransaction(tx: Transaction, existingTx: Transaction? = null) {
        viewModelScope.launch {
            repository.saveTransaction(tx, existingTx)
            syncSnapshotToCloud()
            _statusBanner.value = if (existingTx == null) "Transaction recorded" else "Transaction updated"
        }
    }

    fun deleteTransaction(tx: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            syncSnapshotToCloud()
            _statusBanner.value = "Transaction deleted"
        }
    }

    fun saveBill(bill: Bill) {
        viewModelScope.launch {
            repository.upsertBill(bill)
        }
    }

    fun markBillPaid(bill: Bill) {
        viewModelScope.launch {
            repository.markBillPaid(bill, FinanceRepository.currentEpochMonth())
            syncSnapshotToCloud()
            _statusBanner.value = "${bill.name} marked as paid"
        }
    }

    fun deleteBill(billId: String) {
        viewModelScope.launch {
            repository.deleteBill(billId)
        }
    }

    fun saveGoal(goal: Goal) {
        viewModelScope.launch {
            repository.upsertGoal(goal)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun saveHolding(holding: Holding) {
        viewModelScope.launch {
            repository.upsertHolding(holding)
            syncSnapshotToCloud()
        }
    }

    fun deleteHolding(holdingId: String) {
        viewModelScope.launch {
            repository.deleteHolding(holdingId)
        }
    }

    fun saveAsset(asset: AssetEntry) {
        viewModelScope.launch {
            repository.upsertAsset(asset)
            syncSnapshotToCloud()
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            repository.deleteAsset(assetId)
        }
    }

    fun parseChatTransaction(message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            _aiState.value = AiDraftUiState.Loading
            try {
                val state = uiState.value
                val cats = state.categories.map { it.name }.ifEmpty { listOf("Food & Drink", "Groceries", "Bills") }
                val wallets = state.wallets.map { it.name }
                val result = aiService.parseChatTransaction(
                    userText = message,
                    availableCategories = cats,
                    availableWallets = wallets,
                    currencyCode = state.prefs.currencyCode
                )
                result.fold(
                    onSuccess = { draft ->
                        _aiState.value = AiDraftUiState.Ready(draft, "AI Chat Log")
                    },
                    onFailure = { err ->
                        _aiState.value = AiDraftUiState.Error(err.localizedMessage ?: "Failed to parse transaction")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TallyVM", "Chat AI parse error", e)
                _aiState.value = AiDraftUiState.Error(e.localizedMessage ?: "AI parsing failed")
            }
        }
    }

    fun scanReceiptBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _aiState.value = AiDraftUiState.Loading
            try {
                val state = uiState.value
                val cats = state.categories.map { it.name }.ifEmpty { listOf("Groceries", "Food & Drink", "Shopping") }
                val wallets = state.wallets.map { it.name }
                val result = aiService.scanReceiptBitmap(
                    bitmap = bitmap,
                    availableCategories = cats,
                    availableWallets = wallets,
                    currencyCode = state.prefs.currencyCode
                )
                result.fold(
                    onSuccess = { draft ->
                        _aiState.value = AiDraftUiState.Ready(draft, "AI Receipt Scan")
                    },
                    onFailure = { err ->
                        _aiState.value = AiDraftUiState.Error(err.localizedMessage ?: "Failed to scan receipt")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TallyVM", "Receipt scan error", e)
                _aiState.value = AiDraftUiState.Error(e.localizedMessage ?: "Receipt scan failed")
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiDraftUiState.Idle
    }

    fun linkPartnerCode(code: String) {
        viewModelScope.launch {
            val clean = code.trim().uppercase()
            repository.prefs.setLinkedPartnerCode(clean)
            if (clean.isNotBlank()) {
                _partnerLookupState.value = repository.lookupPartnerCode(clean)
            }
        }
    }

    fun refreshLinkedPartner() {
        val linked = uiState.value.prefs.linkedPartnerCode
        if (linked.isBlank()) return
        viewModelScope.launch {
            _partnerLookupState.value = repository.lookupPartnerCode(linked)
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch {
            _partnerLookupState.value = null
            repository.deleteAllLocalDataViaRoom()
            _statusBanner.value = "Local Room database cleared"
        }
    }

    private fun syncSnapshotToCloud() {
        viewModelScope.launch {
            val state = uiState.value
            val prefs = repository.preferences.first()
            repository.syncCloudProfileAndPartner(
                prefsSnapshot = prefs,
                monthlySpent = state.metrics.totalSpentThisMonth,
                monthlyIncome = state.metrics.totalIncomeThisMonth,
                netWorth = state.metrics.netWorth
            )
        }
    }

    private fun computeMetrics(
        prefs: AppPreferences,
        wallets: List<Wallet>,
        txs: List<Transaction>,
        bills: List<Bill>,
        holdings: List<Holding>,
        assets: List<AssetEntry>
    ): DashboardMetrics {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val monthStartMs = cal.timeInMillis

        val weekMs = 7L * 86_400_000L
        val weekStartMs = now - weekMs
        val prevWeekStartMs = now - 2 * weekMs

        val totalBalance = wallets.filter { !it.hiddenInTotal }.sumOf { it.balance }
        val monthExpenses = txs.filter {
            it.timestampMillis >= monthStartMs && (it.txType == TxType.EXPENSE || it.txType == TxType.REIMBURSEMENT)
        }.sumOf { it.amount + it.adminFee }
        val monthIncome = txs.filter {
            it.timestampMillis >= monthStartMs && it.txType == TxType.INCOME
        }.sumOf { it.amount - it.adminFee }

        val weekSpent = txs.filter {
            it.timestampMillis in weekStartMs..now && (it.txType == TxType.EXPENSE || it.txType == TxType.REIMBURSEMENT)
        }.sumOf { it.amount + it.adminFee }
        val prevWeekSpent = txs.filter {
            it.timestampMillis in prevWeekStartMs until weekStartMs && (it.txType == TxType.EXPENSE || it.txType == TxType.REIMBURSEMENT)
        }.sumOf { it.amount + it.adminFee }

        val weekDeltaPct = if (prevWeekSpent > 0.0) {
            ((weekSpent - prevWeekSpent) / prevWeekSpent) * 100.0
        } else 0.0

        val budget = prefs.monthlyBudget.coerceAtLeast(1.0)
        val budgetRatio = (monthExpenses / budget).toFloat().coerceIn(0f, 1.5f)
        val remainingDays = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
        val remainingBudget = (budget - monthExpenses).coerceAtLeast(0.0)
        val dailyAllowance = remainingBudget / remainingDays

        val savingsRate = if (monthIncome > 0.0) {
            ((monthIncome - monthExpenses) / monthIncome) * 100.0
        } else 0.0

        val currentEpochMonth = FinanceRepository.currentEpochMonth()
        val upcomingUnpaidBills = bills.filter { it.lastPaidEpochMonth < currentEpochMonth }.sumOf { it.amount }
        val dailyBurn = monthExpenses / dayOfMonth
        val projectedSpendRemaining = dailyBurn * (daysInMonth - dayOfMonth)
        val projectedBalance = totalBalance - projectedSpendRemaining - upcomingUnpaidBills

        val positiveWalletAssets = wallets.filter { it.balance > 0 }.sumOf { it.balance }
        val walletDebt = wallets.filter { it.balance < 0 }.sumOf { kotlin.math.abs(it.balance) }
        val portfolioVal = holdings.sumOf { it.marketValue }
        val manualAssets = assets.filter { it.entryType == AssetEntryType.ASSET }.sumOf { it.amount }
        val manualLiabilities = assets.filter { it.entryType == AssetEntryType.LIABILITY }.sumOf { it.amount }

        val totalAssets = positiveWalletAssets + portfolioVal + manualAssets
        val totalLiabilities = walletDebt + manualLiabilities
        val netWorth = totalAssets - totalLiabilities

        return DashboardMetrics(
            totalLiquidBalance = totalBalance,
            totalSpentThisMonth = monthExpenses,
            totalIncomeThisMonth = monthIncome,
            totalSpentThisWeek = weekSpent,
            totalSpentLastWeek = prevWeekSpent,
            weeklyChangePercent = weekDeltaPct,
            monthlyChangePercent = if (monthIncome > 0) ((monthIncome - monthExpenses) / monthIncome * 100.0) else 0.0,
            budgetUsedRatio = budgetRatio,
            remainingDailyAllowance = dailyAllowance,
            savingsRatePercent = savingsRate,
            projectedEndOfMonthBalance = projectedBalance,
            netWorth = netWorth,
            totalAssetsValue = totalAssets,
            totalLiabilitiesValue = totalLiabilities,
            portfolioMarketValue = portfolioVal
        )
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TallyViewModel(FinanceRepository(context.applicationContext)) as T
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
