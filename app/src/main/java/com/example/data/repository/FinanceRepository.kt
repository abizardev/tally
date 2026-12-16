package com.example.data.repository

import android.content.Context
import com.example.data.local.PreferencesManager
import com.example.data.local.TallyDatabase
import com.example.data.local.toEntity
import com.example.data.model.AppPreferences
import com.example.data.model.AssetEntry
import com.example.data.model.AuthMode
import com.example.data.model.Bill
import com.example.data.model.Category
import com.example.data.model.DemoSeedData
import com.example.data.model.Goal
import com.example.data.model.Holding
import com.example.data.model.PartnerSnapshot
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.example.data.model.defaultBuiltInCategories
import com.example.data.remote.FirestoreSyncRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class DemoState(
    val enabled: Boolean = false,
    val wallets: List<Wallet> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val bills: List<Bill> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val holdings: List<Holding> = emptyList(),
    val assets: List<AssetEntry> = emptyList(),
    val monthlyBudget: Double = 1605.0,
    val dailySpendLimit: Double = 160.0
)

class FinanceRepository(
    context: Context,
    private val database: TallyDatabase = TallyDatabase.getInstance(context),
    val prefs: PreferencesManager = PreferencesManager(context),
    private val firestoreSync: FirestoreSyncRepository = FirestoreSyncRepository(context)
) {
    private val walletDao = database.walletDao()
    private val categoryDao = database.categoryDao()
    private val transactionDao = database.transactionDao()
    private val billDao = database.billDao()
    private val goalDao = database.goalDao()
    private val holdingDao = database.holdingDao()
    private val assetDao = database.assetDao()

    private val _demoState = MutableStateFlow(DemoState())
    val isDemoMode: Flow<Boolean> = _demoState.map { it.enabled }

    val preferences: Flow<AppPreferences> = combine(
        prefs.preferencesFlow,
        _demoState
    ) { stored, demo ->
        if (demo.enabled) {
            stored.copy(
                displayName = "Personal Ledger",
                monthlyBudget = demo.monthlyBudget,
                dailySpendLimit = demo.dailySpendLimit,
                onboardingCompleted = true
            )
        } else {
            stored
        }
    }

    val wallets: Flow<List<Wallet>> = combine(
        walletDao.observeWallets().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.wallets else real }

    val categories: Flow<List<Category>> = combine(
        categoryDao.observeCategories().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.categories else real }

    val transactions: Flow<List<Transaction>> = combine(
        transactionDao.observeTransactions().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.transactions else real }

    val bills: Flow<List<Bill>> = combine(
        billDao.observeBills().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.bills else real }

    val goals: Flow<List<Goal>> = combine(
        goalDao.observeGoals().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.goals else real }

    val holdings: Flow<List<Holding>> = combine(
        holdingDao.observeHoldings().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.holdings else real }

    val assets: Flow<List<AssetEntry>> = combine(
        assetDao.observeAssets().map { list -> list.map { it.toDomain() } },
        _demoState
    ) { real, demo -> if (demo.enabled) demo.assets else real }

    private fun isCloudSyncActive(): Boolean = Firebase.auth.currentUser != null

    fun setDemoMode(enabled: Boolean) {
        if (enabled) {
            val seed = DemoSeedData.build()
            _demoState.value = DemoState(
                enabled = true,
                wallets = seed.wallets,
                categories = seed.categories,
                transactions = seed.transactions,
                bills = seed.bills,
                goals = seed.goals,
                holdings = seed.holdings,
                assets = seed.assets,
                monthlyBudget = seed.monthlyBudget,
                dailySpendLimit = seed.dailySpendLimit
            )
        } else {
            _demoState.value = DemoState(enabled = false)
        }
    }

    suspend fun ensureDefaultCategoriesSeeded() {
        if (categoryDao.getCategoriesOnce().isEmpty()) {
            val defaults = defaultBuiltInCategories()
            categoryDao.upsertAll(defaults.map { it.toEntity() })
            if (isCloudSyncActive()) {
                defaults.forEach { firestoreSync.upsertCategory(it) }
            }
        }
    }

    suspend fun setAuthMode(mode: AuthMode) {
        prefs.setAuthMode(mode)
        prefs.setOnboardingCompleted(true)
        prefs.ensurePartnerCode()
        ensureDefaultCategoriesSeeded()
    }

    suspend fun toggleHideBalances(hidden: Boolean) {
        prefs.setHideBalances(hidden)
    }

    suspend fun toggleVirtualCardActive(active: Boolean) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                wallets = _demoState.value.wallets.map {
                    if (it.virtualCard) it.copy(active = active) else it
                }
            )
            return
        }
        prefs.setVirtualCardActive(active)
        val virtuals = walletDao.getWalletsOnce().map { it.toDomain() }.filter { it.virtualCard }
        virtuals.forEach { wallet ->
            val updated = wallet.copy(active = active, updatedAtMillis = System.currentTimeMillis())
            walletDao.upsertWallet(updated.toEntity())
            if (isCloudSyncActive()) firestoreSync.upsertWallet(updated)
        }
    }

    suspend fun upsertWallet(wallet: Wallet) {
        val updated = wallet.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.wallets.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(0, updated)
            _demoState.value = _demoState.value.copy(wallets = current)
            return
        }
        walletDao.upsertWallet(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertWallet(updated)
    }

    suspend fun deleteWallet(walletId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                wallets = _demoState.value.wallets.filterNot { it.id == walletId }
            )
            return
        }
        walletDao.deleteById(walletId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("wallets", walletId)
    }

    suspend fun upsertCategory(category: Category) {
        val updated = category.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.categories.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(updated)
            _demoState.value = _demoState.value.copy(categories = current)
            return
        }
        categoryDao.upsertCategory(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertCategory(updated)
    }

    suspend fun deleteCategory(categoryId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                categories = _demoState.value.categories.filterNot { it.id == categoryId }
            )
            return
        }
        categoryDao.deleteById(categoryId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("categories", categoryId)
    }

    suspend fun saveTransaction(tx: Transaction, existingTx: Transaction? = null) {
        val updated = tx.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val currentTxs = _demoState.value.transactions.toMutableList()
            var currentWallets = _demoState.value.wallets
            if (existingTx != null) {
                currentWallets = applyBalanceDelta(currentWallets, existingTx, reverse = true)
            }
            currentWallets = applyBalanceDelta(currentWallets, updated, reverse = false)
            val idx = currentTxs.indexOfFirst { it.id == updated.id }
            if (idx >= 0) currentTxs[idx] = updated else currentTxs.add(0, updated)
            _demoState.value = _demoState.value.copy(
                transactions = currentTxs.sortedByDescending { it.timestampMillis },
                wallets = currentWallets
            )
            return
        }

        // Real Room + optional Firestore
        if (existingTx != null) {
            reverseOrApplyInRoom(existingTx, reverse = true)
        }
        reverseOrApplyInRoom(updated, reverse = false)
        transactionDao.upsertTransaction(updated.toEntity())
        if (isCloudSyncActive()) {
            firestoreSync.upsertTransaction(updated)
        }
    }

    suspend fun deleteTransaction(tx: Transaction) {
        if (_demoState.value.enabled) {
            val currentWallets = applyBalanceDelta(_demoState.value.wallets, tx, reverse = true)
            _demoState.value = _demoState.value.copy(
                transactions = _demoState.value.transactions.filterNot { it.id == tx.id },
                wallets = currentWallets
            )
            return
        }
        reverseOrApplyInRoom(tx, reverse = true)
        transactionDao.deleteById(tx.id)
        if (isCloudSyncActive()) {
            firestoreSync.deleteSubDoc("transactions", tx.id)
        }
    }

    private suspend fun reverseOrApplyInRoom(tx: Transaction, reverse: Boolean) {
        val sign = if (reverse) -1.0 else 1.0
        val source = walletDao.getWalletById(tx.walletId)?.toDomain()
        if (source != null) {
            val delta = when (tx.txType) {
                TxType.EXPENSE, TxType.REIMBURSEMENT -> -(tx.amount + tx.adminFee) * sign
                TxType.INCOME -> (tx.amount - tx.adminFee) * sign
                TxType.TRANSFER -> -(tx.amount + tx.adminFee) * sign
            }
            val updatedSource = source.copy(
                balance = source.balance + delta,
                updatedAtMillis = System.currentTimeMillis()
            )
            walletDao.upsertWallet(updatedSource.toEntity())
            if (isCloudSyncActive()) firestoreSync.upsertWallet(updatedSource)
        }
        if (tx.txType == TxType.TRANSFER && !tx.targetWalletId.isNullOrBlank()) {
            val target = walletDao.getWalletById(tx.targetWalletId)?.toDomain()
            if (target != null) {
                val updatedTarget = target.copy(
                    balance = target.balance + (tx.amount * sign),
                    updatedAtMillis = System.currentTimeMillis()
                )
                walletDao.upsertWallet(updatedTarget.toEntity())
                if (isCloudSyncActive()) firestoreSync.upsertWallet(updatedTarget)
            }
        }
    }

    private fun applyBalanceDelta(
        wallets: List<Wallet>,
        tx: Transaction,
        reverse: Boolean
    ): List<Wallet> {
        val sign = if (reverse) -1.0 else 1.0
        return wallets.map { wallet ->
            when (wallet.id) {
                tx.walletId -> {
                    val delta = when (tx.txType) {
                        TxType.EXPENSE, TxType.REIMBURSEMENT -> -(tx.amount + tx.adminFee) * sign
                        TxType.INCOME -> (tx.amount - tx.adminFee) * sign
                        TxType.TRANSFER -> -(tx.amount + tx.adminFee) * sign
                    }
                    wallet.copy(balance = wallet.balance + delta)
                }
                tx.targetWalletId -> {
                    if (tx.txType == TxType.TRANSFER) {
                        wallet.copy(balance = wallet.balance + (tx.amount * sign))
                    } else wallet
                }
                else -> wallet
            }
        }
    }

    suspend fun upsertBill(bill: Bill) {
        val updated = bill.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.bills.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(updated)
            _demoState.value = _demoState.value.copy(bills = current.sortedBy { it.dueDay })
            return
        }
        billDao.upsertBill(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertBill(updated)
    }

    suspend fun markBillPaid(bill: Bill, epochMonth: Int) {
        val updatedBill = bill.copy(
            lastPaidEpochMonth = epochMonth,
            updatedAtMillis = System.currentTimeMillis()
        )
        upsertBill(updatedBill)
        val paymentTx = Transaction(
            title = bill.name,
            txType = TxType.EXPENSE,
            amount = bill.amount,
            adminFee = 0.0,
            categoryName = bill.categoryName,
            walletId = bill.walletId,
            note = "Recurring bill payment",
            timestampMillis = System.currentTimeMillis()
        )
        saveTransaction(paymentTx)
    }

    suspend fun deleteBill(billId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                bills = _demoState.value.bills.filterNot { it.id == billId }
            )
            return
        }
        billDao.deleteById(billId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("bills", billId)
    }

    suspend fun upsertGoal(goal: Goal) {
        val updated = goal.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.goals.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(0, updated)
            _demoState.value = _demoState.value.copy(goals = current)
            return
        }
        goalDao.upsertGoal(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertGoal(updated)
    }

    suspend fun deleteGoal(goalId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                goals = _demoState.value.goals.filterNot { it.id == goalId }
            )
            return
        }
        goalDao.deleteById(goalId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("goals", goalId)
    }

    suspend fun upsertHolding(holding: Holding) {
        val updated = holding.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.holdings.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(updated)
            _demoState.value = _demoState.value.copy(holdings = current)
            return
        }
        holdingDao.upsertHolding(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertHolding(updated)
    }

    suspend fun deleteHolding(holdingId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                holdings = _demoState.value.holdings.filterNot { it.id == holdingId }
            )
            return
        }
        holdingDao.deleteById(holdingId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("holdings", holdingId)
    }

    suspend fun upsertAsset(asset: AssetEntry) {
        val updated = asset.copy(updatedAtMillis = System.currentTimeMillis())
        if (_demoState.value.enabled) {
            val current = _demoState.value.assets.toMutableList()
            val idx = current.indexOfFirst { it.id == updated.id }
            if (idx >= 0) current[idx] = updated else current.add(updated)
            _demoState.value = _demoState.value.copy(assets = current)
            return
        }
        assetDao.upsertAsset(updated.toEntity())
        if (isCloudSyncActive()) firestoreSync.upsertAsset(updated)
    }

    suspend fun deleteAsset(assetId: String) {
        if (_demoState.value.enabled) {
            _demoState.value = _demoState.value.copy(
                assets = _demoState.value.assets.filterNot { it.id == assetId }
            )
            return
        }
        assetDao.deleteById(assetId)
        if (isCloudSyncActive()) firestoreSync.deleteSubDoc("assets", assetId)
    }

    suspend fun syncCloudProfileAndPartner(
        prefsSnapshot: AppPreferences,
        monthlySpent: Double,
        monthlyIncome: Double,
        netWorth: Double
    ) {
        if (!isCloudSyncActive() || _demoState.value.enabled) return
        firestoreSync.syncUserProfile(prefsSnapshot)
        if (prefsSnapshot.partnerCode.isNotBlank()) {
            firestoreSync.publishPartnerSnapshot(
                PartnerSnapshot(
                    ownerUid = Firebase.auth.currentUser?.uid.orEmpty(),
                    partnerCode = prefsSnapshot.partnerCode,
                    displayName = prefsSnapshot.displayName,
                    currencyCode = prefsSnapshot.currencyCode,
                    monthlySpent = monthlySpent,
                    monthlyIncome = monthlyIncome,
                    netWorth = netWorth
                )
            )
        }
    }

    suspend fun lookupPartnerCode(code: String): Result<PartnerSnapshot?> {
        if (!isCloudSyncActive()) {
            return Result.failure(IllegalStateException("Sign in with Google to sync partner codes across devices."))
        }
        return firestoreSync.fetchPartnerSnapshot(code)
    }

    suspend fun syncBidirectionalOnSignIn(uid: String) {
        if (!isCloudSyncActive() || Firebase.auth.currentUser?.uid != uid || _demoState.value.enabled) return
        ensureDefaultCategoriesSeeded()

        val remoteProfile = firestoreSync.fetchUserProfile(uid).getOrNull()
        val localPrefs = prefs.preferencesFlow.first()
        if (remoteProfile != null && remoteProfile.onboardingCompleted && !localPrefs.onboardingCompleted) {
            prefs.updateProfile(remoteProfile.displayName, remoteProfile.currencyCode)
            prefs.updateBudgets(remoteProfile.monthlyBudget, remoteProfile.dailySpendLimit)
            prefs.setVirtualCardActive(remoteProfile.virtualCardActive)
            prefs.setOnboardingCompleted(true)
            if (remoteProfile.linkedPartnerCode.isNotBlank() && localPrefs.linkedPartnerCode.isBlank()) {
                prefs.setLinkedPartnerCode(remoteProfile.linkedPartnerCode)
            }
        }

        suspend fun <T> mergeCollection(
            localItems: List<T>,
            remoteFlow: Flow<List<T>>,
            idSelector: (T) -> String,
            updatedSelector: (T) -> Long,
            saveLocalBatch: suspend (List<T>) -> Unit,
            pushRemote: suspend (T) -> Unit
        ) {
            val remoteItems = runCatching { remoteFlow.first() }.getOrElse { emptyList() }
            val localById = localItems.associateBy(idSelector)
            val remoteById = remoteItems.associateBy(idSelector)

            val toSaveLocal = remoteItems.filter { remote ->
                val local = localById[idSelector(remote)]
                local == null || updatedSelector(remote) > updatedSelector(local)
            }
            if (toSaveLocal.isNotEmpty()) {
                saveLocalBatch(toSaveLocal)
            }

            val toPushRemote = localItems.filter { local ->
                val remote = remoteById[idSelector(local)]
                remote == null || updatedSelector(local) > updatedSelector(remote)
            }
            toPushRemote.forEach { pushRemote(it) }
        }

        mergeCollection(
            localItems = walletDao.getWalletsOnce().map { it.toDomain() },
            remoteFlow = firestoreSync.observeWallets(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> walletDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertWallet(it) }
        )
        mergeCollection(
            localItems = categoryDao.getCategoriesOnce().map { it.toDomain() },
            remoteFlow = firestoreSync.observeCategories(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> categoryDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertCategory(it) }
        )
        mergeCollection(
            localItems = transactionDao.observeTransactions().first().map { it.toDomain() },
            remoteFlow = firestoreSync.observeTransactions(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> transactionDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertTransaction(it) }
        )
        mergeCollection(
            localItems = billDao.observeBills().first().map { it.toDomain() },
            remoteFlow = firestoreSync.observeBills(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> billDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertBill(it) }
        )
        mergeCollection(
            localItems = goalDao.observeGoals().first().map { it.toDomain() },
            remoteFlow = firestoreSync.observeGoals(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> goalDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertGoal(it) }
        )
        mergeCollection(
            localItems = holdingDao.observeHoldings().first().map { it.toDomain() },
            remoteFlow = firestoreSync.observeHoldings(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> holdingDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertHolding(it) }
        )
        mergeCollection(
            localItems = assetDao.observeAssets().first().map { it.toDomain() },
            remoteFlow = firestoreSync.observeAssets(uid),
            idSelector = { it.id },
            updatedSelector = { it.updatedAtMillis },
            saveLocalBatch = { items -> assetDao.upsertAll(items.map { it.toEntity() }) },
            pushRemote = { firestoreSync.upsertAsset(it) }
        )
    }

    suspend fun deleteAllLocalDataViaRoom() {
        _demoState.value = DemoState(enabled = false)
        walletDao.clearAll()
        categoryDao.clearAll()
        transactionDao.clearAll()
        billDao.clearAll()
        goalDao.clearAll()
        holdingDao.clearAll()
        assetDao.clearAll()
        prefs.resetAllPreferences()
        ensureDefaultCategoriesSeeded()
    }

    companion object {
        fun currentEpochMonth(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        }
    }
}
