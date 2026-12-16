package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Category
import com.example.data.model.CategoryKind
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.ReimbursementStatus
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFormSheet(
    existingTx: Transaction? = null,
    initialType: TxType = TxType.EXPENSE,
    aiDraft: ParsedTransactionDraft? = null,
    wallets: List<Wallet>,
    categories: List<Category>,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (newTx: Transaction, oldTx: Transaction?) -> Unit,
    onDelete: ((Transaction) -> Unit)? = null,
    onAddCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var txType by remember {
        mutableStateOf(existingTx?.txType ?: aiDraft?.txType ?: initialType)
    }
    var title by remember {
        mutableStateOf(existingTx?.title ?: aiDraft?.title ?: "")
    }
    var amountText by remember {
        mutableStateOf(
            existingTx?.amount?.toString()
                ?: aiDraft?.amount?.toString()
                ?: ""
        )
    }
    var adminFeeText by remember {
        mutableStateOf(
            existingTx?.adminFee?.takeIf { it > 0 }?.toString()
                ?: aiDraft?.adminFee?.takeIf { it > 0 }?.toString()
                ?: ""
        )
    }
    var selectedCategory by remember {
        mutableStateOf(
            existingTx?.categoryName
                ?: aiDraft?.categoryName
                ?: categories.firstOrNull()?.name
                ?: "Food & Drink"
        )
    }
    val matchedAiWallet = remember(aiDraft, wallets) {
        val hint = aiDraft?.walletHint.orEmpty()
        if (hint.isBlank()) null
        else wallets.firstOrNull {
            it.name.contains(hint, ignoreCase = true) || hint.contains(it.name, ignoreCase = true)
        }
    }
    var selectedWalletId by remember {
        mutableStateOf(
            existingTx?.walletId
                ?: matchedAiWallet?.id
                ?: wallets.firstOrNull()?.id.orEmpty()
        )
    }
    var targetWalletId by remember {
        mutableStateOf(
            existingTx?.targetWalletId
                ?: wallets.getOrNull(1)?.id
                ?: wallets.firstOrNull()?.id.orEmpty()
        )
    }
    var note by remember {
        mutableStateOf(existingTx?.note ?: aiDraft?.note ?: "")
    }
    var timestampMillis by remember {
        mutableLongStateOf(existingTx?.timestampMillis ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var reimbursementStatus by remember {
        mutableStateOf(
            existingTx?.reimbursementStatus
                ?: if (aiDraft?.isReimbursable == true || txType == TxType.REIMBURSEMENT) {
                    ReimbursementStatus.PENDING
                } else {
                    ReimbursementStatus.NONE
                }
        )
    }
    var showCategoryManager by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TallyCardLight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTx == null) "Record Transaction" else "Edit Transaction",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TallyInkPrimary
                )
                Row {
                    if (existingTx != null && onDelete != null) {
                        IconButton(onClick = { onDelete(existingTx) }) {
                            Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete", tint = TallyRose, modifier = Modifier.size(20.dp))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(painter = painterResource(R.drawable.ic_solar_close), contentDescription = "Close", modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Transaction Type Selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TxType.entries.forEach { type ->
                    FilterChip(
                        selected = txType == type,
                        onClick = {
                            txType = type
                            val expectedKind = if (type == TxType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                            val matching = categories.filter { it.kind == expectedKind }
                            if (matching.isNotEmpty() && matching.none { it.name.equals(selectedCategory, ignoreCase = true) }) {
                                selectedCategory = matching.first().name
                            }
                            if (type == TxType.TRANSFER && targetWalletId == selectedWalletId) {
                                targetWalletId = wallets.firstOrNull { it.id != selectedWalletId }?.id.orEmpty()
                            }
                            if (type == TxType.REIMBURSEMENT && reimbursementStatus == ReimbursementStatus.NONE) {
                                reimbursementStatus = ReimbursementStatus.PENDING
                            } else if (type != TxType.REIMBURSEMENT && type != TxType.EXPENSE) {
                                reimbursementStatus = ReimbursementStatus.NONE
                            }
                        },
                        label = { Text(type.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TallyCardDark,
                            selectedLabelColor = TallyInkOnDark
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Merchant / Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount ($currencyCode)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("tx_amount_input")
                )
                OutlinedTextField(
                    value = adminFeeText,
                    onValueChange = { adminFeeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Admin Fee") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.9f)
                )
            }

            // Source Wallet Selector
            Text(
                text = if (txType == TxType.TRANSFER) "From Wallet" else "Wallet / Card",
                style = MaterialTheme.typography.labelLarge,
                color = TallyInkPrimary
            )
            if (wallets.isEmpty()) {
                Text(
                    text = "No wallets added yet. Add a wallet in the Wallet tab first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TallyRose
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    wallets.forEach { wallet ->
                        FilterChip(
                            selected = selectedWalletId == wallet.id,
                            onClick = {
                                selectedWalletId = wallet.id
                                if (targetWalletId == wallet.id) {
                                    targetWalletId = wallets.firstOrNull { it.id != wallet.id }?.id.orEmpty()
                                }
                            },
                            label = { Text("${wallet.name} (••${wallet.lastFour})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
            }

            // Target Wallet for Transfers
            if (txType == TxType.TRANSFER) {
                Text(
                    text = "To Wallet",
                    style = MaterialTheme.typography.labelLarge,
                    color = TallyInkPrimary
                )
                if (wallets.size < 2) {
                    Text(
                        text = "Add a second wallet in the Wallet tab to transfer between accounts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TallyRose
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        wallets.filter { it.id != selectedWalletId }.forEach { wallet ->
                            FilterChip(
                                selected = targetWalletId == wallet.id,
                                onClick = { targetWalletId = wallet.id },
                                label = { Text("${wallet.name} (••${wallet.lastFour})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TallySignalOrange,
                                    selectedLabelColor = TallyInkOnDark
                                )
                            )
                        }
                    }
                }
            }

            // Categories + Manage Categories
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Category", style = MaterialTheme.typography.labelLarge, color = TallyInkPrimary)
                TextButton(onClick = { showCategoryManager = true }) {
                    Text("Custom Categories", color = TallySignalOrange)
                }
            }
            val relevantCategories = categories.filter {
                if (txType == TxType.INCOME) it.kind == CategoryKind.INCOME else it.kind == CategoryKind.EXPENSE
            }.ifEmpty { categories }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                relevantCategories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory.equals(category.name, ignoreCase = true),
                        onClick = { selectedCategory = category.name },
                        label = { Text(category.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TallyCardDark,
                            selectedLabelColor = TallyInkOnDark
                        )
                    )
                }
            }

            // Reimbursement options
            if (txType == TxType.EXPENSE || txType == TxType.REIMBURSEMENT) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TallyCardSoft,
                    border = BorderStroke(1.dp, TallyBorderLight)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Reimbursable", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Track work or shared expense claims",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }
                            Switch(
                                checked = reimbursementStatus != ReimbursementStatus.NONE,
                                onCheckedChange = { checked ->
                                    reimbursementStatus = if (checked) ReimbursementStatus.PENDING else ReimbursementStatus.NONE
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = TallySignalOrange)
                            )
                        }
                        if (reimbursementStatus != ReimbursementStatus.NONE) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(ReimbursementStatus.PENDING, ReimbursementStatus.REIMBURSED).forEach { status ->
                                    FilterChip(
                                        selected = reimbursementStatus == status,
                                        onClick = { reimbursementStatus = status },
                                        label = { Text(status.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = TallySignalOrange,
                                            selectedLabelColor = TallyInkOnDark
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Date selector
            val formattedDate = remember(timestampMillis) {
                java.text.SimpleDateFormat("EEE, MMM d yyyy", java.util.Locale.US)
                    .format(java.util.Date(timestampMillis))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Date: $formattedDate", style = MaterialTheme.typography.labelLarge, color = TallyInkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { timestampMillis = System.currentTimeMillis() }) {
                        Text("Today", color = TallyInkSecondary)
                    }
                    TextButton(onClick = { showDatePicker = true }) {
                        Text("Pick Date", color = TallySignalOrange)
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            val transferValid = txType != TxType.TRANSFER ||
                (wallets.size >= 2 && targetWalletId.isNotBlank() && targetWalletId != selectedWalletId)

            Button(
                onClick = {
                    val tx = (existingTx ?: Transaction()).copy(
                        title = title.trim().ifBlank { selectedCategory },
                        txType = txType,
                        amount = parsedAmount.coerceAtLeast(0.01),
                        adminFee = adminFeeText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                        categoryName = selectedCategory,
                        walletId = selectedWalletId,
                        targetWalletId = if (txType == TxType.TRANSFER) targetWalletId else null,
                        note = note.trim(),
                        timestampMillis = timestampMillis,
                        reimbursementStatus = reimbursementStatus
                    )
                    onSave(tx, existingTx)
                },
                enabled = parsedAmount > 0.0 && selectedWalletId.isNotBlank() && transferValid,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(
                    text = if (existingTx == null) "Save Transaction" else "Update Transaction",
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = timestampMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { chosenUtcMidnight ->
                        timestampMillis = chosenUtcMidnight + 12L * 3_600_000L
                    }
                    showDatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showCategoryManager) {
        CustomCategoryManagerDialog(
            categories = categories,
            onAddCategory = onAddCategory,
            onDeleteCategory = { catId ->
                val deleted = categories.firstOrNull { it.id == catId }
                onDeleteCategory(catId)
                if (deleted != null && deleted.name.equals(selectedCategory, ignoreCase = true)) {
                    selectedCategory = categories.firstOrNull { it.id != catId }?.name ?: "Food & Drink"
                }
            },
            onDismiss = { showCategoryManager = false }
        )
    }
}

@Composable
fun CustomCategoryManagerDialog(
    categories: List<Category>,
    onAddCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var newLimitText by remember { mutableStateOf("200") }
    var newKind by remember { mutableStateOf(CategoryKind.EXPENSE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Categories") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryKind.entries.forEach { kind ->
                        FilterChip(
                            selected = newKind == kind,
                            onClick = { newKind = kind },
                            label = { Text(kind.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New Category Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newLimitText,
                    onValueChange = { newLimitText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Monthly Limit (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAddCategory(
                                Category(
                                    name = newName.trim(),
                                    kind = newKind,
                                    iconKey = "category",
                                    monthlyLimit = newLimitText.toDoubleOrNull() ?: 0.0,
                                    builtIn = false
                                )
                            )
                            newName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(painter = painterResource(R.drawable.ic_solar_add), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Category")
                }

                Spacer(modifier = Modifier.height(4.dp))
                categories.forEach { cat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(cat.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${cat.kind.label} · ${if (cat.builtIn) "Default" else "Custom"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkSecondary
                            )
                        }
                        if (!cat.builtIn) {
                            IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete ${cat.name}", tint = TallyRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
