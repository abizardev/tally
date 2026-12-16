package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Bill
import com.example.data.model.BillFrequency
import com.example.data.model.Category
import com.example.data.model.CategoryKind
import com.example.data.model.Wallet
import com.example.data.model.formatCurrency
import com.example.data.repository.FinanceRepository
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.components.TallyTopHeader
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyEmerald
import com.example.ui.theme.TallyEmeraldSoft
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import java.util.Calendar

@Composable
fun BillsCalendarScreen(
    uiState: TallyUiState,
    onBack: () -> Unit,
    onSaveBill: (Bill) -> Unit,
    onMarkPaid: (Bill) -> Unit,
    onDeleteBill: (String) -> Unit
) {
    val currency = uiState.prefs.currencyCode
    val hidden = uiState.prefs.hideBalances
    val currentEpochMonth = remember { FinanceRepository.currentEpochMonth() }
    val cal = remember { Calendar.getInstance() }
    val todayDay = remember { cal.get(Calendar.DAY_OF_MONTH) }
    val daysInMonth = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }

    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<Bill?>(null) }

    val totalRecurring = remember(uiState.bills) { uiState.bills.sumOf { it.amount } }
    val paidBills = remember(uiState.bills, currentEpochMonth) {
        uiState.bills.filter { it.lastPaidEpochMonth >= currentEpochMonth }
    }
    val unpaidBills = remember(uiState.bills, currentEpochMonth) {
        uiState.bills.filter { it.lastPaidEpochMonth < currentEpochMonth }
    }
    val remainingDue = remember(unpaidBills) { unpaidBills.sumOf { it.amount } }
    val upcoming7Days = remember(unpaidBills, todayDay) {
        unpaidBills.count { it.dueDay in todayDay..(todayDay + 7) }
    }

    val displayedBills = remember(uiState.bills, selectedDay) {
        if (selectedDay == null) uiState.bills else uiState.bills.filter { it.dueDay == selectedDay }
    }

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
                title = "Bills & Calendar",
                onBack = onBack,
                trailingIconRes = R.drawable.ic_solar_add,
                trailingContentDescription = "Add Bill",
                onTrailingClick = { showAddDialog = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Bill Insights Dark Card
                item {
                    DotMatrixDarkCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Bill Insights",
                                style = MaterialTheme.typography.labelLarge,
                                color = TallyInkOnDarkMuted
                            )
                            Text(
                                text = formatCurrency(remainingDue, currency, hidden),
                                style = MaterialTheme.typography.displayMedium,
                                color = TallyInkOnDark
                            )
                            Text(
                                text = "Remaining due this month · ${unpaidBills.size} unpaid, ${paidBills.size} paid",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkOnDarkMuted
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
                                        Text("Monthly Total", style = MaterialTheme.typography.labelMedium, color = TallyInkOnDarkMuted)
                                        Text(
                                            formatCurrency(totalRecurring, currency, hidden),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TallyInkOnDark
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = TallyInkOnDark.copy(alpha = 0.08f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Due Next 7 Days", style = MaterialTheme.typography.labelMedium, color = TallyInkOnDarkMuted)
                                        Text(
                                            "$upcoming7Days bills",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TallySignalOrange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Due Date Calendar Grid
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Due Date Calendar", style = MaterialTheme.typography.titleMedium)
                                if (selectedDay != null) {
                                    Text(
                                        text = "Day $selectedDay · Show all",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TallySignalOrange,
                                        modifier = Modifier.clickable { selectedDay = null }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            val rows = (daysInMonth + 6) / 7
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (c in 0 until 7) {
                                            val day = r * 7 + c + 1
                                            if (day <= daysInMonth) {
                                                val dayBills = uiState.bills.filter { it.dueDay == day }
                                                val hasUnpaid = dayBills.any { it.lastPaidEpochMonth < currentEpochMonth }
                                                val hasPaid = dayBills.isNotEmpty() && !hasUnpaid
                                                val isSelected = selectedDay == day
                                                val bg = when {
                                                    isSelected -> TallyCardDark
                                                    day == todayDay -> TallyCardSoft
                                                    else -> TallyCardLight
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(bg)
                                                        .clickable { selectedDay = if (isSelected) null else day },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = day.toString(),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isSelected) TallyInkOnDark else TallyInkPrimary
                                                        )
                                                        if (hasUnpaid || hasPaid) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(if (hasUnpaid) TallySignalOrange else TallyEmerald)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (displayedBills.isEmpty()) {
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
                                Text("No recurring bills found", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    if (selectedDay != null) "No bills due on day $selectedDay." else "Tap + to add your recurring bills.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }
                        }
                    }
                }

                // Recurring Bills List
                items(displayedBills, key = { it.id }) { bill ->
                    val isPaid = bill.lastPaidEpochMonth >= currentEpochMonth
                    val walletName = uiState.wallets.firstOrNull { it.id == bill.walletId }?.name
                    Surface(
                        onClick = { editingBill = bill },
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(bill.name, style = MaterialTheme.typography.titleMedium, color = TallyInkPrimary)
                                    if (bill.autopay) {
                                        Surface(shape = RoundedCornerShape(50), color = TallyCardSoft) {
                                            Text(
                                                "Autopay",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TallyInkSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildString {
                                        append("Due day ${bill.dueDay} · ${bill.frequency.label} · ${formatCurrency(bill.amount, currency, hidden)}")
                                        if (!walletName.isNullOrBlank()) append(" · $walletName")
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isPaid) {
                                    Surface(
                                        onClick = { onSaveBill(bill.copy(lastPaidEpochMonth = 0)) },
                                        shape = RoundedCornerShape(50),
                                        color = TallyEmeraldSoft
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(painter = painterResource(R.drawable.ic_solar_check), contentDescription = null, tint = TallyEmerald, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Paid", style = MaterialTheme.typography.labelMedium, color = TallyEmerald)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { onMarkPaid(bill) },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("mark_paid_${bill.id}")
                                    ) {
                                        Text("Mark Paid", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                IconButton(onClick = { onDeleteBill(bill.id) }) {
                                    Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete bill", tint = TallyRose, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingBill != null) {
        BillEditorDialog(
            initial = editingBill,
            wallets = uiState.wallets,
            categories = uiState.categories,
            currencyCode = currency,
            onDismiss = {
                showAddDialog = false
                editingBill = null
            },
            onSave = { bill ->
                onSaveBill(bill)
                showAddDialog = false
                editingBill = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillEditorDialog(
    initial: Bill?,
    wallets: List<Wallet>,
    categories: List<Category>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (Bill) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: "") }
    var dueDayText by remember { mutableStateOf((initial?.dueDay ?: 15).toString()) }
    var frequency by remember { mutableStateOf(initial?.frequency ?: BillFrequency.MONTHLY) }
    var selectedWalletId by remember { mutableStateOf(initial?.walletId?.ifBlank { wallets.firstOrNull()?.id.orEmpty() } ?: wallets.firstOrNull()?.id.orEmpty()) }
    var selectedCategory by remember { mutableStateOf(initial?.categoryName ?: "Bills") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }
    var autopay by remember { mutableStateOf(initial?.autopay ?: false) }

    val expenseCats = remember(categories) {
        categories.filter { it.kind == CategoryKind.EXPENSE }.map { it.name }.ifEmpty { listOf("Bills", "Housing", "Utilities") }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Recurring Bill" else "Edit Recurring Bill") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bill Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount ($currencyCode)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = dueDayText,
                        onValueChange = { dueDayText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Due Day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Text("Frequency", style = MaterialTheme.typography.labelLarge, color = TallyInkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BillFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            label = { Text(freq.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }

                if (wallets.isNotEmpty()) {
                    Text("Pay From Wallet", style = MaterialTheme.typography.labelLarge, color = TallyInkSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        wallets.forEach { w ->
                            FilterChip(
                                selected = selectedWalletId == w.id,
                                onClick = { selectedWalletId = w.id },
                                label = { Text(w.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TallyCardDark,
                                    selectedLabelColor = TallyInkOnDark
                                )
                            )
                        }
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelLarge, color = TallyInkSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expenseCats.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallySignalOrange,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Due reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Autopay enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autopay, onCheckedChange = { autopay = it })
                }
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val day = (dueDayText.toIntOrNull() ?: 1).coerceIn(1, 31)
                    if (name.isNotBlank() && amt > 0.0) {
                        onSave(
                            (initial ?: Bill()).copy(
                                name = name.trim(),
                                amount = amt,
                                dueDay = day,
                                frequency = frequency,
                                categoryName = selectedCategory,
                                walletId = selectedWalletId,
                                reminderEnabled = reminderEnabled,
                                autopay = autopay
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && amt > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
