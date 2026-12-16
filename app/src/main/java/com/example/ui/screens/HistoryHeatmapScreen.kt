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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.formatCurrency
import com.example.ui.components.TallyTopHeader
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyDotEmpty
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryHeatmapScreen(
    uiState: TallyUiState,
    onBack: () -> Unit,
    onSelectTransaction: (Transaction) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<TxType?>(null) }
    var selectedDayOfMonth by remember { mutableStateOf<Int?>(null) }

    val hidden = uiState.prefs.hideBalances
    val currency = uiState.prefs.currencyCode

    // Current month metadata & daily spending heatmap totals
    val cal = remember { Calendar.getInstance() }
    val monthLabel = remember { SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time) }
    val daysInMonth = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }
    val firstDayOffset = remember {
        val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        // Mon=0 .. Sun=6
        when (c.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    val dailySpendMap = remember(uiState.transactions) {
        val map = mutableMapOf<Int, Double>()
        val targetYear = cal.get(Calendar.YEAR)
        val targetMonth = cal.get(Calendar.MONTH)
        val txCal = Calendar.getInstance()
        uiState.transactions.filter {
            it.txType == TxType.EXPENSE || it.txType == TxType.REIMBURSEMENT
        }.forEach { tx ->
            txCal.timeInMillis = tx.timestampMillis
            if (txCal.get(Calendar.YEAR) == targetYear && txCal.get(Calendar.MONTH) == targetMonth) {
                val day = txCal.get(Calendar.DAY_OF_MONTH)
                map[day] = (map[day] ?: 0.0) + tx.amount + tx.adminFee
            }
        }
        map
    }
    val maxDaySpend = (dailySpendMap.values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)

    val filteredTransactions = remember(uiState.transactions, searchQuery, selectedType, selectedDayOfMonth) {
        val txCal = Calendar.getInstance()
        val targetYear = cal.get(Calendar.YEAR)
        val targetMonth = cal.get(Calendar.MONTH)
        uiState.transactions.filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.categoryName.contains(searchQuery, ignoreCase = true) ||
                tx.note.contains(searchQuery, ignoreCase = true)
            val matchesType = selectedType == null || tx.txType == selectedType
            val matchesDay = selectedDayOfMonth == null || run {
                txCal.timeInMillis = tx.timestampMillis
                txCal.get(Calendar.YEAR) == targetYear &&
                    txCal.get(Calendar.MONTH) == targetMonth &&
                    txCal.get(Calendar.DAY_OF_MONTH) == selectedDayOfMonth
            }
            matchesQuery && matchesType && matchesDay
        }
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
            TallyTopHeader(title = "History & Heatmap", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Daily Spending Heatmap Card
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
                                Column {
                                    Text(
                                        text = "Daily Spending Map",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TallyInkPrimary
                                    )
                                    Text(
                                        text = monthLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TallyInkSecondary
                                    )
                                }
                                if (selectedDayOfMonth != null) {
                                    Text(
                                        text = "Day $selectedDayOfMonth · Clear",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TallySignalOrange,
                                        modifier = Modifier.clickable { selectedDayOfMonth = null }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Weekday headers
                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(d, style = MaterialTheme.typography.labelSmall, color = TallyInkSecondary)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))

                            val totalCells = firstDayOffset + daysInMonth
                            val rows = (totalCells + 6) / 7
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        for (c in 0 until 7) {
                                            val cellIdx = r * 7 + c
                                            val dayNum = cellIdx - firstDayOffset + 1
                                            if (dayNum in 1..daysInMonth) {
                                                val spend = dailySpendMap[dayNum] ?: 0.0
                                                val intensity = (spend / maxDaySpend).toFloat().coerceIn(0f, 1f)
                                                val isSelected = selectedDayOfMonth == dayNum
                                                val bgColor = when {
                                                    isSelected -> TallyCardDark
                                                    spend <= 0.0 -> TallyCardSoft
                                                    intensity < 0.33f -> TallyDotEmpty
                                                    intensity < 0.66f -> TallySignalOrange.copy(alpha = 0.45f)
                                                    else -> TallySignalOrange
                                                }
                                                val textColor = when {
                                                    isSelected || intensity >= 0.66f -> TallyInkOnDark
                                                    else -> TallyInkPrimary
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(bgColor)
                                                        .clickable {
                                                            selectedDayOfMonth = if (isSelected) null else dayNum
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dayNum.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (spend > 0) FontWeight.Bold else FontWeight.Normal,
                                                        color = textColor
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedDayOfMonth != null) {
                                val daySpent = dailySpendMap[selectedDayOfMonth] ?: 0.0
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Spent on day $selectedDayOfMonth: ${formatCurrency(daySpent, currency, hidden)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TallySignalOrange
                                )
                            }
                        }
                    }
                }

                // Search & Filters
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search merchant, category, or note") },
                        leadingIcon = { Icon(painter = painterResource(R.drawable.ic_solar_magnifier), contentDescription = null, modifier = Modifier.size(20.dp)) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(painter = painterResource(R.drawable.ic_solar_close), contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedType == null,
                            onClick = { selectedType = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                        TxType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = if (selectedType == type) null else type },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TallyCardDark,
                                    selectedLabelColor = TallyInkOnDark
                                )
                            )
                        }
                    }
                }

                if (filteredTransactions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = TallyCardLight,
                            border = BorderStroke(1.dp, TallyBorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No matching transactions", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Try clearing a filter or selecting another day on the heatmap.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filteredTransactions, key = { it.id }) { tx ->
                        TransactionRowCard(
                            tx = tx,
                            currencyCode = currency,
                            hidden = hidden,
                            onClick = { onSelectTransaction(tx) }
                        )
                    }
                }
            }
        }
    }
}
