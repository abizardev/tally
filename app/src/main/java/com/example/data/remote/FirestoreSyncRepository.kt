package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntry
import com.example.data.model.AssetEntryType
import com.example.data.model.Bill
import com.example.data.model.BillFrequency
import com.example.data.model.Category
import com.example.data.model.CategoryKind
import com.example.data.model.Goal
import com.example.data.model.Holding
import com.example.data.model.PartnerSnapshot
import com.example.data.model.ReimbursementStatus
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(128).ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun observeWallets(uid: String): Flow<List<Wallet>> = observeCollection(uid, "wallets") { doc ->
        val data = doc.data ?: return@observeCollection null
        Wallet(
            id = doc.id,
            name = data["name"] as? String ?: "",
            walletType = enumValues<WalletType>().firstOrNull { it.name == (data["walletType"] as? String) }
                ?: WalletType.DEBIT,
            lastFour = data["lastFour"] as? String ?: "",
            balance = (data["balance"] as? Number)?.toDouble() ?: 0.0,
            creditLimit = (data["creditLimit"] as? Number)?.toDouble() ?: 0.0,
            cardArtId = data["cardArtId"] as? String ?: "",
            virtualCard = data["virtualCard"] as? Boolean ?: false,
            active = data["active"] as? Boolean ?: true,
            hiddenInTotal = data["hiddenInTotal"] as? Boolean ?: false,
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeCategories(uid: String): Flow<List<Category>> = observeCollection(uid, "categories") { doc ->
        val data = doc.data ?: return@observeCollection null
        Category(
            id = doc.id,
            name = data["name"] as? String ?: "",
            kind = enumValues<CategoryKind>().firstOrNull { it.name == (data["kind"] as? String) }
                ?: CategoryKind.EXPENSE,
            iconKey = data["iconKey"] as? String ?: "category",
            monthlyLimit = (data["monthlyLimit"] as? Number)?.toDouble() ?: 0.0,
            builtIn = data["builtIn"] as? Boolean ?: false,
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeTransactions(uid: String): Flow<List<Transaction>> = observeCollection(uid, "transactions") { doc ->
        val data = doc.data ?: return@observeCollection null
        Transaction(
            id = doc.id,
            title = data["title"] as? String ?: "",
            txType = enumValues<TxType>().firstOrNull { it.name == (data["txType"] as? String) }
                ?: TxType.EXPENSE,
            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
            adminFee = (data["adminFee"] as? Number)?.toDouble() ?: 0.0,
            categoryName = data["categoryName"] as? String ?: "Other",
            walletId = data["walletId"] as? String ?: "",
            targetWalletId = data["targetWalletId"] as? String,
            note = data["note"] as? String ?: "",
            timestampMillis = (data["timestampMillis"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            reimbursementStatus = enumValues<ReimbursementStatus>().firstOrNull {
                it.name == (data["reimbursementStatus"] as? String)
            } ?: ReimbursementStatus.NONE,
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeBills(uid: String): Flow<List<Bill>> = observeCollection(uid, "bills") { doc ->
        val data = doc.data ?: return@observeCollection null
        Bill(
            id = doc.id,
            name = data["name"] as? String ?: "",
            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
            dueDay = (data["dueDay"] as? Number)?.toInt() ?: 1,
            frequency = enumValues<BillFrequency>().firstOrNull { it.name == (data["frequency"] as? String) }
                ?: BillFrequency.MONTHLY,
            categoryName = data["categoryName"] as? String ?: "Bills",
            walletId = data["walletId"] as? String ?: "",
            reminderEnabled = data["reminderEnabled"] as? Boolean ?: true,
            autopay = data["autopay"] as? Boolean ?: false,
            lastPaidEpochMonth = (data["lastPaidEpochMonth"] as? Number)?.toInt() ?: 0,
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeGoals(uid: String): Flow<List<Goal>> = observeCollection(uid, "goals") { doc ->
        val data = doc.data ?: return@observeCollection null
        Goal(
            id = doc.id,
            name = data["name"] as? String ?: "",
            targetAmount = (data["targetAmount"] as? Number)?.toDouble() ?: 0.0,
            savedAmount = (data["savedAmount"] as? Number)?.toDouble() ?: 0.0,
            targetDateLabel = data["targetDateLabel"] as? String ?: "",
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeHoldings(uid: String): Flow<List<Holding>> = observeCollection(uid, "holdings") { doc ->
        val data = doc.data ?: return@observeCollection null
        Holding(
            id = doc.id,
            symbol = data["symbol"] as? String ?: "",
            name = data["name"] as? String ?: "",
            assetClass = enumValues<AssetClass>().firstOrNull { it.name == (data["assetClass"] as? String) }
                ?: AssetClass.STOCK,
            quantity = (data["quantity"] as? Number)?.toDouble() ?: 0.0,
            avgBuyPrice = (data["avgBuyPrice"] as? Number)?.toDouble() ?: 0.0,
            currentPrice = (data["currentPrice"] as? Number)?.toDouble() ?: 0.0,
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    fun observeAssets(uid: String): Flow<List<AssetEntry>> = observeCollection(uid, "assets") { doc ->
        val data = doc.data ?: return@observeCollection null
        AssetEntry(
            id = doc.id,
            name = data["name"] as? String ?: "",
            entryType = enumValues<AssetEntryType>().firstOrNull { it.name == (data["entryType"] as? String) }
                ?: AssetEntryType.ASSET,
            category = data["category"] as? String ?: "Other",
            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
            note = data["note"] as? String ?: "",
            updatedAtMillis = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: System.currentTimeMillis()
        )
    }

    private fun <T> observeCollection(
        uid: String,
        collection: String,
        mapper: (DocumentSnapshot) -> T?
    ): Flow<List<T>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/$collection"
        emitAll(
            db.collection("users").document(uid).collection(collection)
                .snapshots()
                .map { querySnapshot -> querySnapshot.documents.mapNotNull(mapper) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncUserProfile(prefs: AppPreferences): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = sanitizeId(requireUserId())
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            val mutableFields = mutableMapOf<String, Any?>(
                "displayName" to prefs.displayName.take(60).ifBlank { "Tally User" },
                "currencyCode" to prefs.currencyCode.take(5).ifBlank { "USD" },
                "partnerCode" to prefs.partnerCode.take(16).ifBlank { null },
                "linkedPartnerCode" to prefs.linkedPartnerCode.take(16).ifBlank { null },
                "monthlyBudget" to prefs.monthlyBudget.coerceAtLeast(0.0),
                "dailySpendLimit" to prefs.dailySpendLimit.coerceAtLeast(0.0),
                "onboardingCompleted" to prefs.onboardingCompleted,
                "virtualCardActive" to prefs.virtualCardActive,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            if (!exists) {
                val createFields = mutableFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createFields).await()
            } else {
                docRef.update(mutableFields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchUserProfile(uid: String): Result<AppPreferences?> {
        val safeUid = sanitizeId(uid)
        val docRef = db.collection("users").document(safeUid)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                val data = snap.data ?: emptyMap()
                Result.success(
                    AppPreferences(
                        authMode = com.example.data.model.AuthMode.GOOGLE_AUTHENTICATED,
                        onboardingCompleted = data["onboardingCompleted"] as? Boolean ?: true,
                        displayName = data["displayName"] as? String ?: "Personal Ledger",
                        currencyCode = data["currencyCode"] as? String ?: "USD",
                        monthlyBudget = (data["monthlyBudget"] as? Number)?.toDouble() ?: 2500.0,
                        dailySpendLimit = (data["dailySpendLimit"] as? Number)?.toDouble() ?: 100.0,
                        virtualCardActive = data["virtualCardActive"] as? Boolean ?: true,
                        partnerCode = data["partnerCode"] as? String ?: "",
                        linkedPartnerCode = data["linkedPartnerCode"] as? String ?: ""
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upsertWallet(wallet: Wallet): Result<Unit> = upsertSubDoc(
        collection = "wallets",
        docId = wallet.id,
        mutableFields = { _ ->
            mapOf(
                "name" to wallet.name.take(60).ifBlank { "Wallet" },
                "walletType" to wallet.walletType.name,
                "lastFour" to wallet.lastFour.take(8),
                "balance" to wallet.balance,
                "creditLimit" to wallet.creditLimit.coerceAtLeast(0.0),
                "cardArtId" to wallet.cardArtId.take(64),
                "virtualCard" to wallet.virtualCard,
                "active" to wallet.active,
                "hiddenInTotal" to wallet.hiddenInTotal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    )

    suspend fun upsertCategory(category: Category): Result<Unit> = upsertSubDoc(
        collection = "categories",
        docId = category.id,
        mutableFields = { _ ->
            mapOf(
                "name" to category.name.take(40).ifBlank { "Category" },
                "kind" to category.kind.name,
                "iconKey" to category.iconKey.take(40).ifBlank { "category" },
                "monthlyLimit" to category.monthlyLimit.coerceAtLeast(0.0),
                "builtIn" to category.builtIn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    )

    suspend fun upsertTransaction(tx: Transaction): Result<Unit> = upsertSubDoc(
        collection = "transactions",
        docId = tx.id,
        mutableFields = { _ ->
            mapOf<String, Any?>(
                "title" to tx.title.take(100).ifBlank { "Transaction" },
                "txType" to tx.txType.name,
                "amount" to tx.amount.coerceAtLeast(0.01),
                "adminFee" to tx.adminFee.coerceAtLeast(0.0),
                "categoryName" to tx.categoryName.take(40).ifBlank { "Other" },
                "walletId" to sanitizeId(tx.walletId),
                "targetWalletId" to tx.targetWalletId?.takeIf { it.isNotBlank() }?.let(::sanitizeId),
                "note" to tx.note.take(500).ifBlank { null },
                "timestampMillis" to tx.timestampMillis.coerceAtLeast(1L),
                "reimbursementStatus" to tx.reimbursementStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }
    )

    suspend fun upsertBill(bill: Bill): Result<Unit> = upsertSubDoc(
        collection = "bills",
        docId = bill.id,
        mutableFields = { _ ->
            mapOf(
                "name" to bill.name.take(80).ifBlank { "Bill" },
                "amount" to bill.amount.coerceAtLeast(0.01),
                "dueDay" to bill.dueDay.coerceIn(1, 31),
                "frequency" to bill.frequency.name,
                "categoryName" to bill.categoryName.take(40).ifBlank { "Bills" },
                "walletId" to sanitizeId(bill.walletId),
                "reminderEnabled" to bill.reminderEnabled,
                "autopay" to bill.autopay,
                "lastPaidEpochMonth" to bill.lastPaidEpochMonth.coerceAtLeast(0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    )

    suspend fun upsertGoal(goal: Goal): Result<Unit> = upsertSubDoc(
        collection = "goals",
        docId = goal.id,
        mutableFields = { _ ->
            mapOf(
                "name" to goal.name.take(60).ifBlank { "Goal" },
                "targetAmount" to goal.targetAmount.coerceAtLeast(0.01),
                "savedAmount" to goal.savedAmount.coerceAtLeast(0.0),
                "targetDateLabel" to goal.targetDateLabel.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    )

    suspend fun upsertHolding(holding: Holding): Result<Unit> = upsertSubDoc(
        collection = "holdings",
        docId = holding.id,
        mutableFields = { _ ->
            mapOf(
                "symbol" to holding.symbol.take(20).ifBlank { "ASSET" },
                "name" to holding.name.take(60).ifBlank { "Holding" },
                "assetClass" to holding.assetClass.name,
                "quantity" to holding.quantity.coerceAtLeast(0.0001),
                "avgBuyPrice" to holding.avgBuyPrice.coerceAtLeast(0.0),
                "currentPrice" to holding.currentPrice.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    )

    suspend fun upsertAsset(asset: AssetEntry): Result<Unit> = upsertSubDoc(
        collection = "assets",
        docId = asset.id,
        mutableFields = { _ ->
            mapOf<String, Any?>(
                "name" to asset.name.take(60).ifBlank { "Asset" },
                "entryType" to asset.entryType.name,
                "category" to asset.category.take(40).ifBlank { "Other" },
                "amount" to asset.amount.coerceAtLeast(0.0),
                "note" to asset.note.take(300).ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
        }
    )

    suspend fun deleteSubDoc(collection: String, docId: String): Result<Unit> {
        val safeId = sanitizeId(docId)
        var docPath = "users/unauthenticated/$collection/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection(collection).document(safeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishPartnerSnapshot(snapshot: PartnerSnapshot): Result<Unit> {
        val code = snapshot.partnerCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length < 4 || code.length > 16) {
            return Result.failure(IllegalArgumentException("Invalid partner code"))
        }
        val docRef = db.collection("partnerLinks").document(code)
        return try {
            val uid = requireUserId()
            val exists = docRef.get().await().exists()
            val mutable = mapOf(
                "displayName" to snapshot.displayName.take(60).ifBlank { "Partner" },
                "currencyCode" to snapshot.currencyCode.take(5).ifBlank { "USD" },
                "monthlySpent" to snapshot.monthlySpent.coerceAtLeast(0.0),
                "monthlyIncome" to snapshot.monthlyIncome.coerceAtLeast(0.0),
                "netWorth" to snapshot.netWorth,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!exists) {
                docRef.set(
                    mutable + mapOf(
                        "ownerUid" to uid,
                        "partnerCode" to code,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(mutable).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun fetchPartnerSnapshot(partnerCode: String): Result<PartnerSnapshot?> {
        val code = partnerCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (code.length < 4 || code.length > 16) {
            return Result.failure(IllegalArgumentException("Partner code must be 4-16 alphanumeric characters"))
        }
        val docRef = db.collection("partnerLinks").document(code)
        return try {
            requireUserId()
            val doc = docRef.get().await()
            if (!doc.exists()) {
                Result.success(null)
            } else {
                val data = doc.data ?: emptyMap()
                Result.success(
                    PartnerSnapshot(
                        ownerUid = data["ownerUid"] as? String ?: "",
                        partnerCode = data["partnerCode"] as? String ?: code,
                        displayName = data["displayName"] as? String ?: "Partner",
                        currencyCode = data["currencyCode"] as? String ?: "USD",
                        monthlySpent = (data["monthlySpent"] as? Number)?.toDouble() ?: 0.0,
                        monthlyIncome = (data["monthlyIncome"] as? Number)?.toDouble() ?: 0.0,
                        netWorth = (data["netWorth"] as? Number)?.toDouble() ?: 0.0
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun upsertSubDoc(
        collection: String,
        docId: String,
        mutableFields: (String) -> Map<String, Any>
    ): Result<Unit> {
        val safeId = sanitizeId(docId)
        var docPath = "users/unauthenticated/$collection/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection(collection).document(safeId)
            docPath = docRef.path
            val exists = docRef.get().await().exists()
            val base = mutableFields(uid)
            if (!exists) {
                docRef.set(
                    base + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
