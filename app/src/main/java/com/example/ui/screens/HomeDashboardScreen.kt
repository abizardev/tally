package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ReimbursementStatus
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.formatCurrency
import com.example.data.model.splitCurrencyParts
import com.example.data.repository.FinanceRepository
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.CircularTickDial
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.components.DotProgressIndicator
import com.example.ui.components.TallyBrandWordmark
import com.example.ui.components.TallyCircleIconButton
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardMuted
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyDarkOrangeText
import com.example.ui.theme.TallyEmerald
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.SUPPORTED_CURRENCIES

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardScreen(
    uiState: TallyUiState,
    onToggleHideBalances: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onToggleVirtualCard: (Boolean) -> Unit,
    onRecordTransaction: (TxType) -> Unit,
    onOpenChatLog: () -> Unit,
    onOpenScanReceipt: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenWealth: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onExitDemoMode: () -> Unit
) {
    val prefs = uiState.prefs
    val metrics = uiState.metrics
    val hidden = prefs.hideBalances
    val primaryWallet = uiState.wallets.firstOrNull()
    val primaryGoal = uiState.goals.firstOrNull()
    val currentEpochMonth = FinanceRepository.currentEpochMonth()
    val unpaidBillsCount = uiState.bills.count { it.lastPaidEpochMonth < currentEpochMonth }
    val virtualActive = uiState.wallets.firstOrNull { it.virtualCard }?.active ?: prefs.virtualCardActive
    var showCurrencyDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyCanvasBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Clean brand header without AI-slop greeting or stock avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TallyBrandWordmark()
                        if (uiState.isDemoMode) {
                            Surface(
                                onClick = onExitDemoMode,
                                shape = RoundedCornerShape(50),
                                color = TallySignalOrange.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, TallySignalOrange.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("exit_demo_pill")
                            ) {
                                Text(
                                    text = "Demo · Exit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TallySignalOrange,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TallyCircleIconButton(
                            iconRes = R.drawable.ic_solar_magnifier,
                            contentDescription = "Search transactions",
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("home_search_button")
                        )
                        TallyCircleIconButton(
                            iconRes = R.drawable.ic_solar_bell,
                            contentDescription = "Bills and reminders",
                            onClick = onOpenBills,
                            badgeCount = unpaidBillsCount,
                            modifier = Modifier.testTag("home_bills_button")
                        )
                    }
                }
            }

            // Hero Dark Dot-Matrix Card matching middle reference screen
            item {
                val (wholePart, fracPart) = splitCurrencyParts(
                    amount = metrics.totalLiquidBalance,
                    currencyCode = prefs.currencyCode,
                    hidden = hidden
                )

                DotMatrixDarkCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_balance_card")
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Total balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkOnDarkMuted
                                )
                                IconButton(
                                    onClick = onToggleHideBalances,
                                    modifier = Modifier.testTag("toggle_hide_balance")
                                ) {
                                    Icon(
                                        painter = painterResource(if (hidden) R.drawable.ic_solar_eye_closed else R.drawable.ic_solar_eye),
                                        contentDescription = if (hidden) "Show balances" else "Hide balances",
                                        tint = TallyInkOnDarkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showCurrencyDialog = true },
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF232323)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prefs.currencyCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TallyInkOnDark
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_alt_arrow_down),
                                        contentDescription = "Change currency",
                                        tint = TallyInkOnDarkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = TallyInkOnDark)) {
                                    append(wholePart)
                                }
                                withStyle(SpanStyle(color = TallyInkOnDarkMuted)) {
                                    append(fracPart)
                                }
                            },
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF222222)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_arrow_right_down),
                                        contentDescription = null,
                                        tint = TallyEmerald,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "In ${formatCurrency(metrics.totalIncomeThisMonth, prefs.currencyCode, hidden)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TallyInkOnDark
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF222222)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_arrow_right_up),
                                        contentDescription = null,
                                        tint = TallyDarkOrangeText,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Out ${formatCurrency(metrics.totalSpentThisMonth, prefs.currencyCode, hidden)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TallyInkOnDark
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = primaryWallet?.let { "${it.name} · •••• ${it.lastFour}" } ?: "No card added yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyInkOnDarkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            // Overlapping dual-circle emblem matching reference card
                            Box(modifier = Modifier.width(38.dp).height(22.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(TallySignalOrange)
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = 14.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(TallyInkOnDark.copy(alpha = 0.9f))
                                )
                            }
                        }
                    }
                }
            }

            // 4 Quick Action Tiles matching middle reference screen
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "Record",
                        iconRes = R.drawable.ic_solar_add,
                        isPrimary = true,
                        onClick = { onRecordTransaction(TxType.EXPENSE) },
                        modifier = Modifier.weight(1f).testTag("action_record")
                    )
                    QuickActionTile(
                        label = "Chat AI",
                        iconRes = R.drawable.ic_solar_sparkles,
                        isPrimary = false,
                        onClick = onOpenChatLog,
                        modifier = Modifier.weight(1f).testTag("action_chat_log")
                    )
                    QuickActionTile(
                        label = "Scan",
                        iconRes = R.drawable.ic_solar_scanner,
                        isPrimary = false,
                        onClick = onOpenScanReceipt,
                        modifier = Modifier.weight(1f).testTag("action_scan_receipt")
                    )
                    QuickActionTile(
                        label = "Transfer",
                        iconRes = R.drawable.ic_solar_transfer,
                        isPrimary = false,
                        onClick = { onRecordTransaction(TxType.TRANSFER) },
                        modifier = Modifier.weight(1f).testTag("action_transfer")
                    )
                }
            }

            // Asymmetric Bento Row: Budget Tick-Dial on left, Savings Goal + Virtual Card on right
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Left square-ish Budget Tick Dial card
                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(24.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            CircularTickDial(
                                progress = metrics.budgetUsedRatio.coerceIn(0f, 1f),
                                modifier = Modifier.size(116.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val pct = (metrics.budgetUsedRatio * 100).roundToInt()
                            Text(
                                text = "Budget · $pct% used",
                                style = MaterialTheme.typography.labelMedium,
                                color = TallyInkSecondary
                            )
                            Text(
                                text = "${formatCurrency(metrics.remainingDailyAllowance, prefs.currencyCode, hidden)}/day left",
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyInkPrimary
                            )
                        }
                    }

                    // Right stacked column
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Savings goal card
                        Surface(
                            onClick = onOpenWealth,
                            shape = RoundedCornerShape(22.dp),
                            color = TallyCardLight,
                            border = BorderStroke(1.dp, TallyBorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = primaryGoal?.name ?: "Savings goal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TallyInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = formatCurrency(
                                        primaryGoal?.savedAmount ?: metrics.netWorth.coerceAtLeast(0.0),
                                        prefs.currencyCode,
                                        hidden
                                    ),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TallyInkPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                val goalProgress = if (primaryGoal != null && primaryGoal.targetAmount > 0) {
                                    (primaryGoal.savedAmount / primaryGoal.targetAmount).toFloat()
                                } else 0.65f
                                DotProgressIndicator(progress = goalProgress, dotCount = 12)
                            }
                        }

                        // Dark Virtual Card toggle card
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = TallyCardDark,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Virtual card",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TallyInkOnDarkMuted
                                    )
                                    Text(
                                        text = if (virtualActive) "Active" else "Paused",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = TallyInkOnDark
                                    )
                                }
                                Switch(
                                    checked = virtualActive,
                                    onCheckedChange = onToggleVirtualCard,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = TallyInkOnDark,
                                        checkedTrackColor = TallySignalOrange,
                                        uncheckedThumbColor = TallyInkOnDarkMuted,
                                        uncheckedTrackColor = Color(0xFF2B2B2B)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Recent activity header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent activity",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TallyInkPrimary
                    )
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelLarge,
                        color = TallyInkSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenHistory)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("see_all_transactions")
                    )
                }
            }

            if (uiState.transactions.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No transactions yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TallyInkPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Record, Chat AI, or Scan Receipt above to log your first entry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkSecondary
                            )
                        }
                    }
                }
            } else {
                items(uiState.transactions.take(6), key = { it.id }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        currencyCode = prefs.currencyCode,
                        hidden = hidden,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Select Currency") },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SUPPORTED_CURRENCIES.forEach { option ->
                        FilterChip(
                            selected = prefs.currencyCode == option.code,
                            onClick = {
                                onSelectCurrency(option.code)
                                showCurrencyDialog = false
                            },
                            label = { Text("${option.symbol} ${option.code}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    @DrawableRes iconRes: Int,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = TallyCardLight,
        border = BorderStroke(1.dp, TallyBorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isPrimary) TallySignalOrange else TallyCardMuted),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = label,
                    tint = if (isPrimary) TallyInkOnDark else TallyInkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TallyInkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: Transaction,
    currencyCode: String,
    hidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeText = SimpleDateFormat("MMM d · HH:mm", Locale.US).format(Date(tx.timestampMillis))
    val signedAmount = when (tx.txType) {
        TxType.INCOME -> "+${formatCurrency(tx.amount, currencyCode, hidden)}"
        TxType.EXPENSE, TxType.REIMBURSEMENT -> "-${formatCurrency(tx.amount + tx.adminFee, currencyCode, hidden)}"
        TxType.TRANSFER -> formatCurrency(tx.amount + tx.adminFee, currencyCode, hidden)
    }
    val amountColor = when (tx.txType) {
        TxType.INCOME -> TallyEmerald
        TxType.TRANSFER -> TallyInkSecondary
        else -> TallyInkPrimary
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = TallyCardLight,
        border = BorderStroke(1.dp, TallyBorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(iconKey = "", categoryName = tx.categoryName)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TallyInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${tx.categoryName} · $timeText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TallyInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.txType == TxType.REIMBURSEMENT || tx.reimbursementStatus != ReimbursementStatus.NONE) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = TallyCardSoft
                        ) {
                            Text(
                                text = tx.reimbursementStatus.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TallySignalOrange,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = signedAmount,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = amountColor
            )
        }
    }
}
