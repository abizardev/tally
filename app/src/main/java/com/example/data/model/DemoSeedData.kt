package com.example.data.model

import java.util.Calendar

data class DemoSnapshot(
    val wallets: List<Wallet>,
    val categories: List<Category>,
    val transactions: List<Transaction>,
    val bills: List<Bill>,
    val goals: List<Goal>,
    val holdings: List<Holding>,
    val assets: List<AssetEntry>,
    val monthlyBudget: Double = 1605.0,
    val dailySpendLimit: Double = 160.0
)

object DemoSeedData {
    fun build(): DemoSnapshot {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val cal = Calendar.getInstance()
        val currentEpochMonth = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)

        val wallets = listOf(
            Wallet(
                id = "demo_w1",
                name = "BCA Everyday Card",
                walletType = WalletType.DEBIT,
                lastFour = "1609",
                balance = 38_420.40,
                creditLimit = 0.0,
                cardArtId = "bca_everyday",
                virtualCard = false,
                active = true
            ),
            Wallet(
                id = "demo_w2",
                name = "Mandiri Visa Platinum",
                walletType = WalletType.CREDIT,
                lastFour = "8842",
                balance = -640.00,
                creditLimit = 8_000.0,
                cardArtId = "mandiri_visa_platinum",
                virtualCard = true,
                active = true
            ),
            Wallet(
                id = "demo_w3",
                name = "GoPay",
                walletType = WalletType.EWALLET,
                lastFour = "4120",
                balance = 9_640.00,
                creditLimit = 0.0,
                cardArtId = "gopay_wallet",
                virtualCard = false,
                active = true
            ),
            Wallet(
                id = "demo_w4",
                name = "Kredivo PayLater",
                walletType = WalletType.PAYLATER,
                lastFour = "3301",
                balance = -280.00,
                creditLimit = 2_500.0,
                cardArtId = "kredivo_paylater",
                virtualCard = false,
                active = true
            ),
            Wallet(
                id = "demo_w5",
                name = "Cash Vault",
                walletType = WalletType.CASH,
                lastFour = "CASH",
                balance = 1_120.00,
                creditLimit = 0.0,
                cardArtId = "",
                virtualCard = false,
                active = true
            )
        )

        val categories = defaultBuiltInCategories()

        val transactions = listOf(
            Transaction(
                id = "demo_tx1",
                title = "Mono Coffee",
                txType = TxType.EXPENSE,
                amount = 5.40,
                adminFee = 0.0,
                categoryName = "Food & Drink",
                walletId = "demo_w1",
                note = "Oat flat white & sourdough toast",
                timestampMillis = now - 2 * 3_600_000L
            ),
            Transaction(
                id = "demo_tx2",
                title = "Whole Foods Market",
                txType = TxType.EXPENSE,
                amount = 142.80,
                adminFee = 0.0,
                categoryName = "Groceries",
                walletId = "demo_w1",
                note = "Weekly fresh produce & pantry",
                timestampMillis = now - 1 * dayMs
            ),
            Transaction(
                id = "demo_tx3",
                title = "City Transit & Uber",
                txType = TxType.EXPENSE,
                amount = 48.00,
                adminFee = 0.0,
                categoryName = "Transport",
                walletId = "demo_w3",
                note = "Airport express + ride",
                timestampMillis = now - 1 * dayMs - 7_200_000L
            ),
            Transaction(
                id = "demo_tx4",
                title = "Organic Co-op",
                txType = TxType.EXPENSE,
                amount = 117.20,
                adminFee = 0.0,
                categoryName = "Groceries",
                walletId = "demo_w1",
                note = "Farmers market staples",
                timestampMillis = now - 2 * dayMs
            ),
            Transaction(
                id = "demo_tx5",
                title = "Client Flight Reimbursement",
                txType = TxType.REIMBURSEMENT,
                amount = 274.26,
                adminFee = 0.0,
                categoryName = "Travel",
                walletId = "demo_w2",
                note = "Q4 design summit travel",
                timestampMillis = now - 3 * dayMs,
                reimbursementStatus = ReimbursementStatus.PENDING
            ),
            Transaction(
                id = "demo_tx6",
                title = "Metro Rail Pass",
                txType = TxType.EXPENSE,
                amount = 48.00,
                adminFee = 0.0,
                categoryName = "Transport",
                walletId = "demo_w3",
                note = "Monthly commute pass",
                timestampMillis = now - 4 * dayMs
            ),
            Transaction(
                id = "demo_tx7",
                title = "Studio Payroll Deposit",
                txType = TxType.INCOME,
                amount = 4_850.00,
                adminFee = 0.0,
                categoryName = "Salary",
                walletId = "demo_w1",
                note = "Bi-weekly salary",
                timestampMillis = now - 5 * dayMs
            ),
            Transaction(
                id = "demo_tx8",
                title = "Wallet Rebalance",
                txType = TxType.TRANSFER,
                amount = 500.00,
                adminFee = 1.50,
                categoryName = "Bills",
                walletId = "demo_w1",
                targetWalletId = "demo_w3",
                note = "Instant transfer to Pulse E-Wallet",
                timestampMillis = now - 6 * dayMs
            ),
            Transaction(
                id = "demo_tx9",
                title = "Fiber Internet",
                txType = TxType.EXPENSE,
                amount = 79.00,
                adminFee = 0.0,
                categoryName = "Bills",
                walletId = "demo_w1",
                note = "Gigabit home connection",
                timestampMillis = now - 7 * dayMs
            ),
            Transaction(
                id = "demo_tx10",
                title = "Bistro Ramen",
                txType = TxType.EXPENSE,
                amount = 64.50,
                adminFee = 0.0,
                categoryName = "Food & Drink",
                walletId = "demo_w2",
                note = "Dinner with team",
                timestampMillis = now - 8 * dayMs
            ),
            Transaction(
                id = "demo_tx11",
                title = "Design Advisory",
                txType = TxType.INCOME,
                amount = 1_250.00,
                adminFee = 0.0,
                categoryName = "Freelance",
                walletId = "demo_w1",
                note = "Product sprint consulting",
                timestampMillis = now - 11 * dayMs
            ),
            Transaction(
                id = "demo_tx12",
                title = "Pharmacy & Wellness",
                txType = TxType.EXPENSE,
                amount = 42.10,
                adminFee = 0.0,
                categoryName = "Health",
                walletId = "demo_w5",
                note = "Vitamins & checkup",
                timestampMillis = now - 13 * dayMs
            )
        )

        val bills = listOf(
            Bill(
                id = "demo_b1",
                name = "Apartment Rent",
                amount = 1_650.00,
                dueDay = 1,
                frequency = BillFrequency.MONTHLY,
                categoryName = "Bills",
                walletId = "demo_w1",
                reminderEnabled = true,
                autopay = true,
                lastPaidEpochMonth = currentEpochMonth
            ),
            Bill(
                id = "demo_b2",
                name = "Sonic Fiber 1Gbps",
                amount = 79.00,
                dueDay = 12,
                frequency = BillFrequency.MONTHLY,
                categoryName = "Bills",
                walletId = "demo_w1",
                reminderEnabled = true,
                autopay = true,
                lastPaidEpochMonth = currentEpochMonth
            ),
            Bill(
                id = "demo_b3",
                name = "Clean Energy Electric",
                amount = 118.40,
                dueDay = 19,
                frequency = BillFrequency.MONTHLY,
                categoryName = "Bills",
                walletId = "demo_w1",
                reminderEnabled = true,
                autopay = false,
                lastPaidEpochMonth = currentEpochMonth - 1
            ),
            Bill(
                id = "demo_b4",
                name = "Cloud & AI Suite",
                amount = 29.00,
                dueDay = 24,
                frequency = BillFrequency.MONTHLY,
                categoryName = "Bills",
                walletId = "demo_w2",
                reminderEnabled = true,
                autopay = true,
                lastPaidEpochMonth = currentEpochMonth - 1
            ),
            Bill(
                id = "demo_b5",
                name = "Equinox Wellness",
                amount = 145.00,
                dueDay = 28,
                frequency = BillFrequency.MONTHLY,
                categoryName = "Health",
                walletId = "demo_w2",
                reminderEnabled = true,
                autopay = false,
                lastPaidEpochMonth = currentEpochMonth - 1
            )
        )

        val goals = listOf(
            Goal(
                id = "demo_g1",
                name = "Emergency Reserve",
                targetAmount = 18_000.0,
                savedAmount = 12_400.0,
                targetDateLabel = "Oct 2027"
            ),
            Goal(
                id = "demo_g2",
                name = "Kyoto Autumn Trip",
                targetAmount = 4_500.0,
                savedAmount = 3_150.0,
                targetDateLabel = "Nov 2027"
            )
        )

        val holdings = listOf(
            Holding(
                id = "demo_h1",
                symbol = "VOO",
                name = "Vanguard S&P 500 ETF",
                assetClass = AssetClass.ETF,
                quantity = 38.0,
                avgBuyPrice = 448.0,
                currentPrice = 532.50
            ),
            Holding(
                id = "demo_h2",
                symbol = "AAPL",
                name = "Apple Inc.",
                assetClass = AssetClass.STOCK,
                quantity = 24.0,
                avgBuyPrice = 188.0,
                currentPrice = 234.20
            ),
            Holding(
                id = "demo_h3",
                symbol = "BTC",
                name = "Bitcoin",
                assetClass = AssetClass.CRYPTO,
                quantity = 0.14,
                avgBuyPrice = 61_500.0,
                currentPrice = 94_200.0
            ),
            Holding(
                id = "demo_h4",
                symbol = "SGOV",
                name = "0-3M Treasury ETF",
                assetClass = AssetClass.BOND,
                quantity = 80.0,
                avgBuyPrice = 100.20,
                currentPrice = 100.65
            )
        )

        val assets = listOf(
            AssetEntry(
                id = "demo_a1",
                name = "High-Yield Savings",
                entryType = AssetEntryType.ASSET,
                category = "Cash Reserve",
                amount = 15_000.0,
                note = "4.65% APY Treasury savings"
            ),
            AssetEntry(
                id = "demo_a2",
                name = "MacBook & Studio Gear",
                entryType = AssetEntryType.ASSET,
                category = "Equipment",
                amount = 4_200.0,
                note = "Workstation assets"
            ),
            AssetEntry(
                id = "demo_a3",
                name = "Auto Lease Remainder",
                entryType = AssetEntryType.LIABILITY,
                category = "Loan",
                amount = 6_400.0,
                note = "2.9% APR fixed"
            )
        )

        return DemoSnapshot(
            wallets = wallets,
            categories = categories,
            transactions = transactions,
            bills = bills,
            goals = goals,
            holdings = holdings,
            assets = assets
        )
    }
}
