package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AssetClass
import com.example.data.model.AssetEntry
import com.example.data.model.AssetEntryType
import com.example.data.model.Goal
import com.example.data.model.Holding
import com.example.data.model.formatCurrency
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.components.DotProgressIndicator
import com.example.ui.components.TallyTopHeader
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardMuted
import com.example.ui.theme.TallyEmerald
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import java.util.Locale

@Composable
fun WealthNetWorthScreen(
    uiState: TallyUiState,
    onBack: () -> Unit,
    onSaveAsset: (AssetEntry) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onSaveHolding: (Holding) -> Unit,
    onDeleteHolding: (String) -> Unit,
    onSaveGoal: (Goal) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val currency = uiState.prefs.currencyCode
    val hidden = uiState.prefs.hideBalances
    val metrics = uiState.metrics

    var activeTab by remember { mutableIntStateOf(0) } // 0=Net Worth, 1=Portfolio, 2=Goals
    var showAddAsset by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<AssetEntry?>(null) }
    var showAddHolding by remember { mutableStateOf(false) }
    var editingHolding by remember { mutableStateOf<Holding?>(null) }
    var showAddGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var contributingGoal by remember { mutableStateOf<Goal?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyCanvasBg)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            TallyTopHeader(
                title = "Wealth & Net Worth",
                onBack = onBack,
                trailingIconRes = R.drawable.ic_solar_add,
                trailingContentDescription = "Add entry",
                onTrailingClick = {
                    when (activeTab) {
                        0 -> showAddAsset = true
                        1 -> showAddHolding = true
                        else -> showAddGoal = true
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Net Worth Hero Card
                item {
                    DotMatrixDarkCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Total Net Worth", style = MaterialTheme.typography.labelLarge, color = TallyInkOnDarkMuted)
                            Text(
                                text = formatCurrency(metrics.netWorth, currency, hidden),
                                style = MaterialTheme.typography.displayLarge,
                                color = TallyInkOnDark
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TallyInkOnDark.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Total Assets", style = MaterialTheme.typography.labelMedium, color = TallyInkOnDarkMuted)
                                        Text(
                                            formatCurrency(metrics.totalAssetsValue, currency, hidden),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TallyEmerald
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TallyInkOnDark.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Liabilities", style = MaterialTheme.typography.labelMedium, color = TallyInkOnDarkMuted)
                                        Text(
                                            formatCurrency(metrics.totalLiabilitiesValue, currency, hidden),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TallyRose
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Segmented 3-Tab Switcher
                item {
                    Surface(shape = RoundedCornerShape(50), color = TallyCardMuted, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf("Assets/Debt", "Portfolio", "Goals").forEachIndexed { idx, label ->
                                val selected = activeTab == idx
                                Surface(
                                    onClick = { activeTab = idx },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) TallyCardDark else TallyCardMuted,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) TallyInkOnDark else TallyInkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when (activeTab) {
                    0 -> {
                        if (uiState.assets.isEmpty()) {
                            item { EmptyWealthCard("No manual assets or liabilities", "Tap + to record real estate, savings, or loans.") }
                        } else {
                            items(uiState.assets, key = { it.id }) { asset ->
                                Surface(
                                    onClick = { editingAsset = asset },
                                    shape = RoundedCornerShape(22.dp),
                                    color = TallyCardLight,
                                    border = BorderStroke(1.dp, TallyBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(asset.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${asset.entryType.label} · ${asset.category}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TallyInkSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatCurrency(asset.amount, currency, hidden),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (asset.entryType == AssetEntryType.ASSET) TallyEmerald else TallyRose
                                            )
                                            IconButton(onClick = { onDeleteAsset(asset.id) }) {
                                                Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete", tint = TallyRose, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (uiState.holdings.isEmpty()) {
                            item { EmptyWealthCard("No investment holdings", "Tap + to track stocks, ETFs, crypto, bonds, or commodities.") }
                        } else {
                            items(uiState.holdings, key = { it.id }) { h ->
                                Surface(
                                    onClick = { editingHolding = h },
                                    shape = RoundedCornerShape(22.dp),
                                    color = TallyCardLight,
                                    border = BorderStroke(1.dp, TallyBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${h.symbol} · ${h.name}", style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${h.quantity} units @ ${formatCurrency(h.currentPrice, currency, hidden)} · ${h.assetClass.label}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TallyInkSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatCurrency(h.marketValue, currency, hidden),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                                val pnlSign = if (h.unrealizedPnl >= 0) "+" else ""
                                                Text(
                                                    text = "$pnlSign${String.format(Locale.US, "%.1f", h.unrealizedPct)}%",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (h.unrealizedPnl >= 0) TallyEmerald else TallyRose
                                                )
                                            }
                                            IconButton(onClick = { onDeleteHolding(h.id) }) {
                                                Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete", tint = TallyRose, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (uiState.goals.isEmpty()) {
                            item { EmptyWealthCard("No savings goals", "Tap + to create a target fund and track progress.") }
                        } else {
                            items(uiState.goals, key = { it.id }) { goal ->
                                val progress = if (goal.targetAmount > 0) (goal.savedAmount / goal.targetAmount).toFloat() else 0f
                                Surface(
                                    onClick = { editingGoal = goal },
                                    shape = RoundedCornerShape(22.dp),
                                    color = TallyCardLight,
                                    border = BorderStroke(1.dp, TallyBorderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                                                Text("Target ${goal.targetDateLabel}", style = MaterialTheme.typography.bodyMedium, color = TallyInkSecondary)
                                            }
                                            IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                                Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete goal", tint = TallyRose, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = "${formatCurrency(goal.savedAmount, currency, hidden)} / ${formatCurrency(goal.targetAmount, currency, hidden)}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        DotProgressIndicator(progress = progress, dotCount = 18, activeColor = TallySignalOrange)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    val step = (goal.targetAmount * 0.05).coerceAtLeast(50.0)
                                                    onSaveGoal(goal.copy(savedAmount = goal.savedAmount + step))
                                                },
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text("+5% Quick")
                                            }
                                            Button(
                                                onClick = { contributingGoal = goal },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = TallyCardDark)
                                            ) {
                                                Text("+ Deposit")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAsset || editingAsset != null) {
        AssetEditorDialog(
            initial = editingAsset,
            currency = currency,
            onDismiss = {
                showAddAsset = false
                editingAsset = null
            },
            onSave = {
                onSaveAsset(it)
                showAddAsset = false
                editingAsset = null
            }
        )
    }
    if (showAddHolding || editingHolding != null) {
        HoldingEditorDialog(
            initial = editingHolding,
            currency = currency,
            onDismiss = {
                showAddHolding = false
                editingHolding = null
            },
            onSave = {
                onSaveHolding(it)
                showAddHolding = false
                editingHolding = null
            }
        )
    }
    if (showAddGoal || editingGoal != null) {
        GoalEditorDialog(
            initial = editingGoal,
            currency = currency,
            onDismiss = {
                showAddGoal = false
                editingGoal = null
            },
            onSave = {
                onSaveGoal(it)
                showAddGoal = false
                editingGoal = null
            }
        )
    }
    contributingGoal?.let { goal ->
        GoalDepositDialog(
            goal = goal,
            currency = currency,
            onDismiss = { contributingGoal = null },
            onDeposit = { extra ->
                onSaveGoal(goal.copy(savedAmount = goal.savedAmount + extra))
                contributingGoal = null
            }
        )
    }
}

@Composable
private fun EmptyWealthCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = TallyCardLight,
        border = BorderStroke(1.dp, TallyBorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TallyInkSecondary)
        }
    }
}

@Composable
private fun AssetEditorDialog(
    initial: AssetEntry?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (AssetEntry) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.entryType ?: AssetEntryType.ASSET) }
    var category by remember { mutableStateOf(initial?.category ?: "Savings") }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Asset or Liability" else "Edit Asset or Liability") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssetEntryType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Value ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (name.isNotBlank() && amt > 0.0) {
                        onSave(
                            (initial ?: AssetEntry()).copy(
                                name = name.trim(),
                                entryType = type,
                                category = category.trim().ifBlank { "General" },
                                amount = amt
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && amt > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HoldingEditorDialog(
    initial: Holding?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Holding) -> Unit
) {
    var symbol by remember { mutableStateOf(initial?.symbol ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var assetClass by remember { mutableStateOf(initial?.assetClass ?: AssetClass.STOCK) }
    var qtyText by remember { mutableStateOf(initial?.quantity?.toString() ?: "1") }
    var buyText by remember { mutableStateOf(initial?.avgBuyPrice?.toString() ?: "") }
    var currentText by remember { mutableStateOf(initial?.currentPrice?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Investment Holding" else "Edit Holding") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssetClass.entries.forEach { ac ->
                        FilterChip(
                            selected = assetClass == ac,
                            onClick = { assetClass = ac },
                            label = { Text(ac.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
                OutlinedTextField(value = symbol, onValueChange = { symbol = it.uppercase() }, label = { Text("Ticker (e.g. VOO)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = buyText,
                        onValueChange = { buyText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Avg Cost ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentText,
                        onValueChange = { currentText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            val qty = qtyText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val buy = buyText.toDoubleOrNull() ?: 0.0
                    val cur = currentText.toDoubleOrNull() ?: buy
                    if (symbol.isNotBlank() && qty > 0.0) {
                        onSave(
                            (initial ?: Holding()).copy(
                                symbol = symbol.trim(),
                                name = name.trim().ifBlank { symbol.trim() },
                                assetClass = assetClass,
                                quantity = qty,
                                avgBuyPrice = buy,
                                currentPrice = cur
                            )
                        )
                    }
                },
                enabled = symbol.isNotBlank() && qty > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GoalEditorDialog(
    initial: Goal?,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Goal) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var targetText by remember { mutableStateOf(initial?.targetAmount?.toString() ?: "") }
    var savedText by remember { mutableStateOf(initial?.savedAmount?.toString() ?: "0") }
    var dateLabel by remember { mutableStateOf(initial?.targetDateLabel ?: "Dec 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Savings Goal" else "Edit Savings Goal") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Target Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savedText,
                    onValueChange = { savedText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Already Saved ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Target Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val target = targetText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val saved = savedText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && target > 0.0) {
                        onSave(
                            (initial ?: Goal()).copy(
                                name = name.trim(),
                                targetAmount = target,
                                savedAmount = saved,
                                targetDateLabel = dateLabel.trim().ifBlank { "Ongoing" }
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && target > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GoalDepositDialog(
    goal: Goal,
    currency: String,
    onDismiss: () -> Unit,
    onDeposit: (Double) -> Unit
) {
    var depositText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contribute to ${goal.name}") },
        text = {
            OutlinedTextField(
                value = depositText,
                onValueChange = { depositText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Deposit Amount ($currency)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            val amt = depositText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { if (amt > 0.0) onDeposit(amt) },
                enabled = amt > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) { Text("Add Funds") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
