package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntry
import com.example.data.model.AssetEntryType
import com.example.data.model.Bill
import com.example.data.model.BillFrequency
import com.example.data.model.Category
import com.example.data.model.CategoryKind
import com.example.data.model.Goal
import com.example.data.model.Holding
import com.example.data.model.ReimbursementStatus
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val walletType: String,
    val lastFour: String,
    val balance: Double,
    val creditLimit: Double,
    val cardArtId: String = "",
    val virtualCard: Boolean,
    val active: Boolean,
    val hiddenInTotal: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain() = Wallet(
        id = id,
        name = name,
        walletType = enumValues<WalletType>().firstOrNull { it.name == walletType } ?: WalletType.DEBIT,
        lastFour = lastFour,
        balance = balance,
        creditLimit = creditLimit,
        cardArtId = cardArtId,
        virtualCard = virtualCard,
        active = active,
        hiddenInTotal = hiddenInTotal,
        updatedAtMillis = updatedAtMillis
    )
}

fun Wallet.toEntity() = WalletEntity(
    id = id,
    name = name,
    walletType = walletType.name,
    lastFour = lastFour,
    balance = balance,
    creditLimit = creditLimit,
    cardArtId = cardArtId,
    virtualCard = virtualCard,
    active = active,
    hiddenInTotal = hiddenInTotal,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String,
    val iconKey: String,
    val monthlyLimit: Double,
    val builtIn: Boolean,
    val updatedAtMillis: Long
) {
    fun toDomain() = Category(
        id = id,
        name = name,
        kind = enumValues<CategoryKind>().firstOrNull { it.name == kind } ?: CategoryKind.EXPENSE,
        iconKey = iconKey,
        monthlyLimit = monthlyLimit,
        builtIn = builtIn,
        updatedAtMillis = updatedAtMillis
    )
}

fun Category.toEntity() = CategoryEntity(
    id = id,
    name = name,
    kind = kind.name,
    iconKey = iconKey,
    monthlyLimit = monthlyLimit,
    builtIn = builtIn,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val txType: String,
    val amount: Double,
    val adminFee: Double,
    val categoryName: String,
    val walletId: String,
    val targetWalletId: String?,
    val note: String,
    val timestampMillis: Long,
    val reimbursementStatus: String,
    val updatedAtMillis: Long
) {
    fun toDomain() = Transaction(
        id = id,
        title = title,
        txType = enumValues<TxType>().firstOrNull { it.name == txType } ?: TxType.EXPENSE,
        amount = amount,
        adminFee = adminFee,
        categoryName = categoryName,
        walletId = walletId,
        targetWalletId = targetWalletId,
        note = note,
        timestampMillis = timestampMillis,
        reimbursementStatus = enumValues<ReimbursementStatus>().firstOrNull { it.name == reimbursementStatus }
            ?: ReimbursementStatus.NONE,
        updatedAtMillis = updatedAtMillis
    )
}

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    title = title,
    txType = txType.name,
    amount = amount,
    adminFee = adminFee,
    categoryName = categoryName,
    walletId = walletId,
    targetWalletId = targetWalletId,
    note = note,
    timestampMillis = timestampMillis,
    reimbursementStatus = reimbursementStatus.name,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amount: Double,
    val dueDay: Int,
    val frequency: String,
    val categoryName: String,
    val walletId: String,
    val reminderEnabled: Boolean,
    val autopay: Boolean,
    val lastPaidEpochMonth: Int,
    val updatedAtMillis: Long
) {
    fun toDomain() = Bill(
        id = id,
        name = name,
        amount = amount,
        dueDay = dueDay,
        frequency = enumValues<BillFrequency>().firstOrNull { it.name == frequency } ?: BillFrequency.MONTHLY,
        categoryName = categoryName,
        walletId = walletId,
        reminderEnabled = reminderEnabled,
        autopay = autopay,
        lastPaidEpochMonth = lastPaidEpochMonth,
        updatedAtMillis = updatedAtMillis
    )
}

fun Bill.toEntity() = BillEntity(
    id = id,
    name = name,
    amount = amount,
    dueDay = dueDay,
    frequency = frequency.name,
    categoryName = categoryName,
    walletId = walletId,
    reminderEnabled = reminderEnabled,
    autopay = autopay,
    lastPaidEpochMonth = lastPaidEpochMonth,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmount: Double,
    val savedAmount: Double,
    val targetDateLabel: String,
    val updatedAtMillis: Long
) {
    fun toDomain() = Goal(
        id = id,
        name = name,
        targetAmount = targetAmount,
        savedAmount = savedAmount,
        targetDateLabel = targetDateLabel,
        updatedAtMillis = updatedAtMillis
    )
}

fun Goal.toEntity() = GoalEntity(
    id = id,
    name = name,
    targetAmount = targetAmount,
    savedAmount = savedAmount,
    targetDateLabel = targetDateLabel,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "holdings")
data class HoldingEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val name: String,
    val assetClass: String,
    val quantity: Double,
    val avgBuyPrice: Double,
    val currentPrice: Double,
    val updatedAtMillis: Long
) {
    fun toDomain() = Holding(
        id = id,
        symbol = symbol,
        name = name,
        assetClass = enumValues<AssetClass>().firstOrNull { it.name == assetClass } ?: AssetClass.STOCK,
        quantity = quantity,
        avgBuyPrice = avgBuyPrice,
        currentPrice = currentPrice,
        updatedAtMillis = updatedAtMillis
    )
}

fun Holding.toEntity() = HoldingEntity(
    id = id,
    symbol = symbol,
    name = name,
    assetClass = assetClass.name,
    quantity = quantity,
    avgBuyPrice = avgBuyPrice,
    currentPrice = currentPrice,
    updatedAtMillis = updatedAtMillis
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val entryType: String,
    val category: String,
    val amount: Double,
    val note: String,
    val updatedAtMillis: Long
) {
    fun toDomain() = AssetEntry(
        id = id,
        name = name,
        entryType = enumValues<AssetEntryType>().firstOrNull { it.name == entryType } ?: AssetEntryType.ASSET,
        category = category,
        amount = amount,
        note = note,
        updatedAtMillis = updatedAtMillis
    )
}

fun AssetEntry.toEntity() = AssetEntity(
    id = id,
    name = name,
    entryType = entryType.name,
    category = category,
    amount = amount,
    note = note,
    updatedAtMillis = updatedAtMillis
)
