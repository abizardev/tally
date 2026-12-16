package com.example.data.model

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import java.util.UUID

enum class WalletType(val label: String) {
    DEBIT("Debit Card"),
    CREDIT("Credit Card"),
    EWALLET("E-Wallet"),
    PAYLATER("PayLater"),
    CASH("Cash")
}

enum class CategoryKind(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income")
}

enum class TxType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
    REIMBURSEMENT("Reimbursement")
}

enum class ReimbursementStatus(val label: String) {
    NONE("None"),
    PENDING("Pending"),
    REIMBURSED("Reimbursed")
}

enum class BillFrequency(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    YEARLY("Yearly")
}

enum class AssetClass(val label: String) {
    STOCK("Stocks"),
    ETF("ETFs"),
    CRYPTO("Crypto"),
    BOND("Bonds"),
    GOLD("Commodities")
}

enum class AssetEntryType(val label: String) {
    ASSET("Asset"),
    LIABILITY("Liability")
}

enum class AuthMode {
    UNDECIDED,
    GOOGLE_AUTHENTICATED,
    ACCOUNT_FREE
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String,
    val decimals: Int = 2
)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("USD", "$", "US Dollar", 2),
    CurrencyOption("EUR", "€", "Euro", 2),
    CurrencyOption("GBP", "£", "British Pound", 2),
    CurrencyOption("IDR", "Rp", "Indonesian Rupiah", 0),
    CurrencyOption("SGD", "S$", "Singapore Dollar", 2),
    CurrencyOption("JPY", "¥", "Japanese Yen", 0),
    CurrencyOption("AUD", "A$", "Australian Dollar", 2),
    CurrencyOption("BDT", "৳", "Bangladeshi Taka", 2)
)

fun currencyForCode(code: String): CurrencyOption =
    SUPPORTED_CURRENCIES.firstOrNull { it.code.equals(code, ignoreCase = true) }
        ?: SUPPORTED_CURRENCIES.first()

fun formatCurrency(amount: Double, currencyCode: String, hidden: Boolean = false): String {
    if (hidden) return "••••••"
    val option = currencyForCode(currencyCode)
    val absAmount = kotlin.math.abs(amount)
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = option.decimals
        maximumFractionDigits = option.decimals
    }
    val prefix = if (amount < 0) "-" else ""
    return "$prefix${option.symbol}${formatter.format(absAmount)}"
}

fun splitCurrencyParts(amount: Double, currencyCode: String, hidden: Boolean = false): Pair<String, String> {
    if (hidden) return "••••••" to ""
    val option = currencyForCode(currencyCode)
    val absAmount = kotlin.math.abs(amount)
    val sign = if (amount < 0) "-" else ""
    if (option.decimals == 0) {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        return "$sign${option.symbol}${formatter.format(absAmount)}" to ""
    }
    val whole = absAmount.toLong()
    val frac = kotlin.math.round((absAmount - whole) * 100).toInt().coerceIn(0, 99)
    val wholeFormatted = NumberFormat.getNumberInstance(Locale.US).format(whole)
    return "$sign${option.symbol}$wholeFormatted" to String.format(Locale.US, ".%02d", frac)
}

data class Wallet(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val walletType: WalletType = WalletType.DEBIT,
    val lastFour: String = "0000",
    val balance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val cardArtId: String = "",
    val virtualCard: Boolean = false,
    val active: Boolean = true,
    val hiddenInTotal: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Category(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val kind: CategoryKind = CategoryKind.EXPENSE,
    val iconKey: String = "category",
    val monthlyLimit: Double = 0.0,
    val builtIn: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val txType: TxType = TxType.EXPENSE,
    val amount: Double = 0.0,
    val adminFee: Double = 0.0,
    val categoryName: String = "Food & Drink",
    val walletId: String = "",
    val targetWalletId: String? = null,
    val note: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
    val reimbursementStatus: ReimbursementStatus = ReimbursementStatus.NONE,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Bill(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val amount: Double = 0.0,
    val dueDay: Int = 1,
    val frequency: BillFrequency = BillFrequency.MONTHLY,
    val categoryName: String = "Bills",
    val walletId: String = "",
    val reminderEnabled: Boolean = true,
    val autopay: Boolean = false,
    val lastPaidEpochMonth: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val targetDateLabel: String = "Dec 2027",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class Holding(
    val id: String = UUID.randomUUID().toString(),
    val symbol: String = "",
    val name: String = "",
    val assetClass: AssetClass = AssetClass.STOCK,
    val quantity: Double = 0.0,
    val avgBuyPrice: Double = 0.0,
    val currentPrice: Double = 0.0,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val marketValue: Double get() = quantity * currentPrice
    val costBasis: Double get() = quantity * avgBuyPrice
    val unrealizedPnl: Double get() = marketValue - costBasis
    val unrealizedPct: Double get() = if (costBasis > 0) (unrealizedPnl / costBasis) * 100.0 else 0.0
}

data class AssetEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val entryType: AssetEntryType = AssetEntryType.ASSET,
    val category: String = "Property",
    val amount: Double = 0.0,
    val note: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class PartnerSnapshot(
    val ownerUid: String = "",
    val partnerCode: String = "",
    val displayName: String = "",
    val currencyCode: String = "USD",
    val monthlySpent: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val netWorth: Double = 0.0
)

data class AppPreferences(
    val authMode: AuthMode = AuthMode.UNDECIDED,
    val onboardingCompleted: Boolean = true,
    val displayName: String = "Personal Ledger",
    val currencyCode: String = "USD",
    val monthlyBudget: Double = 2500.0,
    val dailySpendLimit: Double = 100.0,
    val hideBalances: Boolean = false,
    val virtualCardActive: Boolean = true,
    val billRemindersEnabled: Boolean = true,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val partnerCode: String = "",
    val linkedPartnerCode: String = ""
)

data class ParsedTransactionDraft(
    val title: String,
    val txType: TxType,
    val amount: Double,
    val adminFee: Double,
    val categoryName: String,
    val walletHint: String,
    val note: String,
    val isReimbursable: Boolean = false
)

fun defaultBuiltInCategories(): List<Category> = listOf(
    Category(id = "cat_groceries", name = "Groceries", kind = CategoryKind.EXPENSE, iconKey = "shopping_bag", monthlyLimit = 400.0, builtIn = true),
    Category(id = "cat_food", name = "Food & Drink", kind = CategoryKind.EXPENSE, iconKey = "coffee", monthlyLimit = 250.0, builtIn = true),
    Category(id = "cat_transport", name = "Transport", kind = CategoryKind.EXPENSE, iconKey = "directions_car", monthlyLimit = 150.0, builtIn = true),
    Category(id = "cat_bills", name = "Bills", kind = CategoryKind.EXPENSE, iconKey = "receipt_long", monthlyLimit = 650.0, builtIn = true),
    Category(id = "cat_travel", name = "Travel", kind = CategoryKind.EXPENSE, iconKey = "flight", monthlyLimit = 300.0, builtIn = true),
    Category(id = "cat_shopping", name = "Shopping", kind = CategoryKind.EXPENSE, iconKey = "storefront", monthlyLimit = 200.0, builtIn = true),
    Category(id = "cat_health", name = "Health", kind = CategoryKind.EXPENSE, iconKey = "favorite", monthlyLimit = 120.0, builtIn = true),
    Category(id = "cat_salary", name = "Salary", kind = CategoryKind.INCOME, iconKey = "payments", monthlyLimit = 0.0, builtIn = true),
    Category(id = "cat_freelance", name = "Freelance", kind = CategoryKind.INCOME, iconKey = "laptop", monthlyLimit = 0.0, builtIn = true),
    Category(id = "cat_invest", name = "Dividends", kind = CategoryKind.INCOME, iconKey = "trending_up", monthlyLimit = 0.0, builtIn = true)
)
