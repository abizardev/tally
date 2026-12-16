package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CardCatalogGroup
import com.example.data.model.CardTemplate
import com.example.data.model.CardTemplateCatalog
import com.example.data.model.Transaction
import com.example.data.model.TxType
import com.example.data.model.Wallet
import com.example.data.model.WalletType
import com.example.data.model.formatCurrency
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.components.DotProgressIndicator
import com.example.ui.components.TallyCircleIconButton
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardMuted
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyEmerald
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletsScreen(
    uiState: TallyUiState,
    onToggleHideBalances: () -> Unit,
    onSaveWallet: (Wallet) -> Unit,
    onDeleteWallet: (String) -> Unit
) {
    var editingWallet by remember { mutableStateOf<Wallet?>(null) }
    var detailsWallet by remember { mutableStateOf<Wallet?>(null) }
    var showCardPicker by remember { mutableStateOf(false) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var pickedTemplateForEditor by remember { mutableStateOf<CardTemplate?>(null) }
    var pickedCustomWithoutArt by remember { mutableStateOf(false) }

    val hidden = uiState.prefs.hideBalances
    val currency = uiState.prefs.currencyCode
    var filterType by remember { mutableStateOf<WalletType?>(null) }

    val visibleWallets = remember(uiState.wallets, filterType) {
        if (filterType == null) uiState.wallets else uiState.wallets.filter { it.walletType == filterType }
    }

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Wallets &",
                            style = MaterialTheme.typography.displayMedium,
                            color = TallyInkPrimary
                        )
                        Text(
                            text = "payment cards",
                            style = MaterialTheme.typography.displayMedium,
                            color = TallyInkSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TallyCircleIconButton(
                            iconRes = if (hidden) R.drawable.ic_solar_eye_closed else R.drawable.ic_solar_eye,
                            contentDescription = "Hide or show balances",
                            onClick = onToggleHideBalances,
                            modifier = Modifier.testTag("wallets_hide_balance")
                        )
                        TallyCircleIconButton(
                            iconRes = R.drawable.ic_solar_add,
                            contentDescription = "Add card or wallet",
                            onClick = {
                                editingWallet = null
                                pickedTemplateForEditor = null
                                pickedCustomWithoutArt = false
                                showCardPicker = true
                            },
                            containerColor = TallySignalOrange,
                            contentColor = TallyInkOnDark,
                            modifier = Modifier.testTag("add_wallet_button")
                        )
                    }
                }
            }

            // All 5 wallet types + All filter pills
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("All (${uiState.wallets.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TallyCardDark,
                            selectedLabelColor = TallyInkOnDark
                        )
                    )
                    WalletType.entries.forEach { type ->
                        FilterChip(
                            selected = filterType == type,
                            onClick = { filterType = if (filterType == type) null else type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
            }

            if (visibleWallets.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No wallets in this view", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Tap + to pick a bank card, digital bank, e-wallet, pay-later, or cash vault.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkSecondary
                            )
                        }
                    }
                }
            } else {
                items(visibleWallets, key = { it.id }) { wallet ->
                    val cardTemplate = CardTemplateCatalog.findById(wallet.cardArtId)
                    if (cardTemplate != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .clickable { detailsWallet = wallet }
                        ) {
                            Image(
                                painter = painterResource(cardTemplate.drawableRes),
                                contentDescription = cardTemplate.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.56f),
                                                Color.Black.copy(alpha = 0.68f),
                                                Color.Black.copy(alpha = 0.86f)
                                            )
                                        )
                                    )
                            )
                            WalletCardInner(
                                wallet = wallet,
                                currencyCode = currency,
                                hidden = hidden,
                                dark = true,
                                hasCardArt = true,
                                onEdit = {
                                    editingWallet = wallet
                                    pickedTemplateForEditor = cardTemplate
                                    pickedCustomWithoutArt = false
                                    showEditorDialog = true
                                },
                                onDelete = { onDeleteWallet(wallet.id) },
                                onToggleActive = { active -> onSaveWallet(wallet.copy(active = active)) }
                            )
                        }
                    } else {
                        val isDarkCard = wallet.walletType == WalletType.CREDIT || wallet.virtualCard
                        if (isDarkCard) {
                            DotMatrixDarkCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { detailsWallet = wallet },
                                cornerRadius = 24.dp
                            ) {
                                WalletCardInner(
                                    wallet = wallet,
                                    currencyCode = currency,
                                    hidden = hidden,
                                    dark = true,
                                    hasCardArt = false,
                                    onEdit = {
                                        editingWallet = wallet
                                        pickedTemplateForEditor = null
                                        pickedCustomWithoutArt = true
                                        showEditorDialog = true
                                    },
                                    onDelete = { onDeleteWallet(wallet.id) },
                                    onToggleActive = { active -> onSaveWallet(wallet.copy(active = active)) }
                                )
                            }
                        } else {
                            Surface(
                                onClick = { detailsWallet = wallet },
                                shape = RoundedCornerShape(24.dp),
                                color = TallyCardLight,
                                border = BorderStroke(1.dp, TallyBorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                WalletCardInner(
                                    wallet = wallet,
                                    currencyCode = currency,
                                    hidden = hidden,
                                    dark = false,
                                    hasCardArt = false,
                                    onEdit = {
                                        editingWallet = wallet
                                        pickedTemplateForEditor = null
                                        pickedCustomWithoutArt = true
                                        showEditorDialog = true
                                    },
                                    onDelete = { onDeleteWallet(wallet.id) },
                                    onToggleActive = { active -> onSaveWallet(wallet.copy(active = active)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    detailsWallet?.let { wallet ->
        val freshWallet = uiState.wallets.firstOrNull { it.id == wallet.id } ?: wallet
        WalletDetailsDialog(
            wallet = freshWallet,
            transactions = uiState.transactions,
            currencyCode = currency,
            hidden = hidden,
            onDismiss = { detailsWallet = null },
            onEdit = {
                detailsWallet = null
                editingWallet = freshWallet
                pickedTemplateForEditor = CardTemplateCatalog.findById(freshWallet.cardArtId)
                pickedCustomWithoutArt = pickedTemplateForEditor == null
                showEditorDialog = true
            },
            onDelete = {
                detailsWallet = null
                onDeleteWallet(freshWallet.id)
            }
        )
    }

    if (showCardPicker) {
        CardCatalogPickerSheet(
            selectedCardArtId = pickedTemplateForEditor?.id ?: editingWallet?.cardArtId.orEmpty(),
            onDismiss = { showCardPicker = false },
            onSelectTemplate = { template ->
                pickedTemplateForEditor = template
                pickedCustomWithoutArt = false
                showCardPicker = false
                showEditorDialog = true
            },
            onSelectCustomCash = {
                pickedTemplateForEditor = null
                pickedCustomWithoutArt = true
                showCardPicker = false
                showEditorDialog = true
            }
        )
    }

    if (showEditorDialog) {
        WalletEditorDialog(
            initial = editingWallet,
            selectedTemplate = if (pickedCustomWithoutArt) null else pickedTemplateForEditor,
            currencyCode = currency,
            onChangeCardArt = {
                showEditorDialog = false
                showCardPicker = true
            },
            onDismiss = {
                showEditorDialog = false
                editingWallet = null
                pickedTemplateForEditor = null
                pickedCustomWithoutArt = false
            },
            onSave = { wallet ->
                onSaveWallet(wallet)
                showEditorDialog = false
                editingWallet = null
                pickedTemplateForEditor = null
                pickedCustomWithoutArt = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardCatalogPickerSheet(
    selectedCardArtId: String,
    onDismiss: () -> Unit,
    onSelectTemplate: (CardTemplate) -> Unit,
    onSelectCustomCash: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(CardCatalogGroup.ALL) }

    val filteredTemplates = remember(searchQuery, selectedGroup) {
        val q = searchQuery.trim().lowercase()
        CardTemplateCatalog.templates.filter { tpl ->
            val matchesGroup = selectedGroup == CardCatalogGroup.ALL || tpl.group == selectedGroup
            val matchesQuery = q.isEmpty() ||
                tpl.bank.lowercase().contains(q) ||
                tpl.product.lowercase().contains(q) ||
                tpl.walletType.label.lowercase().contains(q)
            matchesGroup && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = TallyCanvasBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(TallyInkSecondary.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Choose Card or Wallet",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TallyInkPrimary
                    )
                    Text(
                        text = "${CardTemplateCatalog.templates.size} Indonesian banks, e-wallets & paylater cards",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TallyInkSecondary
                    )
                }
                TallyCircleIconButton(
                    iconRes = R.drawable.ic_solar_close,
                    contentDescription = "Close card picker",
                    onClick = onDismiss
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search BCA, Mandiri, GoPay, Jago, Kredivo...") },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_solar_magnifier),
                        contentDescription = null,
                        tint = TallyInkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_picker_search")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CardCatalogGroup.entries) { group ->
                    val count = if (group == CardCatalogGroup.ALL) {
                        CardTemplateCatalog.templates.size
                    } else {
                        CardTemplateCatalog.templates.count { it.group == group }
                    }
                    FilterChip(
                        selected = selectedGroup == group,
                        onClick = { selectedGroup = group },
                        label = { Text("${group.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TallyCardDark,
                            selectedLabelColor = TallyInkOnDark
                        )
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        onClick = onSelectCustomCash,
                        shape = RoundedCornerShape(18.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_picker_custom_cash")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(TallyCardMuted),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_wallet),
                                        contentDescription = null,
                                        tint = TallyInkPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Custom / Cash Wallet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TallyInkPrimary
                                    )
                                    Text(
                                        text = "Add physical cash or unlisted bank card",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TallyInkSecondary
                                    )
                                }
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_solar_arrow_right),
                                contentDescription = null,
                                tint = TallyInkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                items(filteredTemplates, key = { it.id }) { tpl ->
                    val isSelected = tpl.id == selectedCardArtId
                    Surface(
                        onClick = { onSelectTemplate(tpl) },
                        shape = RoundedCornerShape(18.dp),
                        color = TallyCardLight,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) TallySignalOrange else TallyBorderLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_template_${tpl.id}")
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Image(
                                painter = painterResource(tpl.drawableRes),
                                contentDescription = tpl.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.586f)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = tpl.bank,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TallyInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tpl.product} · ${tpl.walletType.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletCardInner(
    wallet: Wallet,
    currencyCode: String,
    hidden: Boolean,
    dark: Boolean,
    hasCardArt: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    val primaryText = if (dark) TallyInkOnDark else TallyInkPrimary
    val mutedText = if (dark) {
        if (hasCardArt) Color.White.copy(alpha = 0.78f) else TallyInkOnDarkMuted
    } else TallyInkSecondary

    Column(modifier = Modifier.padding(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (dark) Color.White.copy(alpha = 0.16f) else TallyCardSoft
                ) {
                    Text(
                        text = wallet.walletType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dark) TallyInkOnDark else TallyInkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (wallet.virtualCard) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TallySignalOrange.copy(alpha = 0.24f)
                    ) {
                        Text(
                            text = "VIRTUAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = TallySignalOrange,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit) {
                    Icon(painter = painterResource(R.drawable.ic_solar_pen), contentDescription = "Edit card", tint = mutedText, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(painter = painterResource(R.drawable.ic_solar_trash), contentDescription = "Delete card", tint = if (hasCardArt) Color(0xFFFF8688) else TallyRose, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = wallet.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = mutedText
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = formatCurrency(wallet.balance, currencyCode, hidden),
            style = MaterialTheme.typography.displayMedium,
            color = primaryText
        )

        if (wallet.creditLimit > 0.0 && (wallet.walletType == WalletType.CREDIT || wallet.walletType == WalletType.PAYLATER)) {
            Spacer(modifier = Modifier.height(10.dp))
            val used = kotlin.math.abs(wallet.balance.coerceAtMost(0.0))
            val ratio = (used / wallet.creditLimit).toFloat().coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Used ${formatCurrency(used, currencyCode, hidden)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedText
                )
                Text(
                    text = "Limit ${formatCurrency(wallet.creditLimit, currencyCode, hidden)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedText
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            DotProgressIndicator(
                progress = ratio,
                dotCount = 16,
                activeColor = TallySignalOrange,
                inactiveColor = mutedText.copy(alpha = 0.35f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "•••• ${wallet.lastFour.ifBlank { "0000" }} · Tap for details",
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedText
                )
                if (wallet.hiddenInTotal) {
                    Text(
                        text = "Excluded from total balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = TallySignalOrange
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (wallet.active) "Active" else "Frozen",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedText
                )
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = wallet.active,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(checkedTrackColor = TallySignalOrange)
                )
            }
        }
    }
}

@Composable
private fun WalletDetailsDialog(
    wallet: Wallet,
    transactions: List<Transaction>,
    currencyCode: String,
    hidden: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cardTemplate = CardTemplateCatalog.findById(wallet.cardArtId)
    val walletTxs = remember(transactions, wallet.id) {
        transactions.filter { it.walletId == wallet.id || it.targetWalletId == wallet.id }
    }
    val totalInflow = remember(walletTxs, wallet.id) {
        walletTxs.sumOf { tx ->
            when {
                tx.txType == TxType.INCOME && tx.walletId == wallet.id -> tx.amount - tx.adminFee
                tx.txType == TxType.TRANSFER && tx.targetWalletId == wallet.id -> tx.amount
                else -> 0.0
            }
        }
    }
    val totalOutflow = remember(walletTxs, wallet.id) {
        walletTxs.sumOf { tx ->
            when {
                (tx.txType == TxType.EXPENSE || tx.txType == TxType.REIMBURSEMENT) && tx.walletId == wallet.id -> tx.amount + tx.adminFee
                tx.txType == TxType.TRANSFER && tx.walletId == wallet.id -> tx.amount + tx.adminFee
                else -> 0.0
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(wallet.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${wallet.walletType.label} · •••• ${wallet.lastFour.ifBlank { "0000" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TallyInkSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (cardTemplate != null) {
                    Image(
                        painter = painterResource(cardTemplate.drawableRes),
                        contentDescription = cardTemplate.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.586f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Surface(shape = RoundedCornerShape(16.dp), color = TallyCardDark, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Current Balance", style = MaterialTheme.typography.labelMedium, color = TallyInkOnDarkMuted)
                        Text(
                            text = formatCurrency(wallet.balance, currencyCode, hidden),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = TallyInkOnDark
                        )
                        Text(
                            text = if (wallet.active) "Status: Active" else "Status: Frozen",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (wallet.active) TallyEmerald else TallyRose
                        )
                    }
                }

                if (wallet.creditLimit > 0.0 && (wallet.walletType == WalletType.CREDIT || wallet.walletType == WalletType.PAYLATER)) {
                    val used = kotlin.math.abs(wallet.balance.coerceAtMost(0.0))
                    val available = (wallet.creditLimit - used).coerceAtLeast(0.0)
                    Surface(shape = RoundedCornerShape(16.dp), color = TallyCardSoft, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Credit Limit: ${formatCurrency(wallet.creditLimit, currencyCode, hidden)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Used: ${formatCurrency(used, currencyCode, hidden)} · Available: ${formatCurrency(available, currencyCode, hidden)}", style = MaterialTheme.typography.labelMedium, color = TallyInkSecondary)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(shape = RoundedCornerShape(14.dp), color = TallyCardSoft, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Total In", style = MaterialTheme.typography.labelSmall, color = TallyInkSecondary)
                            Text(formatCurrency(totalInflow, currencyCode, hidden), style = MaterialTheme.typography.titleMedium, color = TallyEmerald)
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = TallyCardSoft, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Total Out", style = MaterialTheme.typography.labelSmall, color = TallyInkSecondary)
                            Text(formatCurrency(totalOutflow, currencyCode, hidden), style = MaterialTheme.typography.titleMedium, color = TallyRose)
                        }
                    }
                }

                Text("Recent Card Activity (${walletTxs.size})", style = MaterialTheme.typography.labelLarge, color = TallyInkSecondary)
                if (walletTxs.isEmpty()) {
                    Text("No transactions recorded on this card yet.", style = MaterialTheme.typography.bodyMedium, color = TallyInkSecondary)
                } else {
                    walletTxs.take(4).forEach { tx ->
                        val dateLabel = SimpleDateFormat("MMM d", Locale.US).format(Date(tx.timestampMillis))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tx.categoryName} · $dateLabel", style = MaterialTheme.typography.labelSmall, color = TallyInkSecondary)
                            }
                            Text(
                                text = formatCurrency(tx.amount + tx.adminFee, currencyCode, hidden),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (tx.txType == TxType.INCOME) TallyEmerald else TallyInkPrimary
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, TallyRose),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Card / Wallet", color = TallyRose)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onEdit,
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) {
                Text("Edit Details")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletEditorDialog(
    initial: Wallet?,
    selectedTemplate: CardTemplate?,
    currencyCode: String,
    onChangeCardArt: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (Wallet) -> Unit
) {
    var name by remember(initial?.id, selectedTemplate?.id) {
        mutableStateOf(
            selectedTemplate?.displayTitle ?: initial?.name ?: ""
        )
    }
    var walletType by remember(initial?.id, selectedTemplate?.id) {
        mutableStateOf(selectedTemplate?.walletType ?: initial?.walletType ?: WalletType.DEBIT)
    }
    var lastFour by remember(initial?.id) { mutableStateOf(initial?.lastFour ?: "") }
    var balanceText by remember(initial?.id) { mutableStateOf(initial?.balance?.toString() ?: "0") }
    var creditLimitText by remember(initial?.id) { mutableStateOf(initial?.creditLimit?.toString() ?: "0") }
    var virtualCard by remember(initial?.id) { mutableStateOf(initial?.virtualCard ?: false) }
    var hiddenInTotal by remember(initial?.id) { mutableStateOf(initial?.hiddenInTotal ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Configure Card / Wallet" else "Edit Wallet / Card")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTemplate != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, TallyBorderLight, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(selectedTemplate.drawableRes),
                            contentDescription = selectedTemplate.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(76.dp)
                                .aspectRatio(1.586f)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedTemplate.bank, style = MaterialTheme.typography.titleMedium)
                            Text(selectedTemplate.product, style = MaterialTheme.typography.labelSmall, color = TallyInkSecondary)
                        }
                        TextButton(onClick = onChangeCardArt) {
                            Text("Change", color = TallySignalOrange)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onChangeCardArt,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(painter = painterResource(R.drawable.ic_solar_card), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Choose Bank / E-Wallet Card Design")
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletType.entries.forEach { type ->
                        FilterChip(
                            selected = walletType == type,
                            onClick = { walletType = type },
                            label = { Text(type.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TallyCardDark,
                                selectedLabelColor = TallyInkOnDark
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Card / Wallet Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lastFour,
                        onValueChange = { if (it.length <= 4) lastFour = it.filter { c -> c.isDigit() } },
                        label = { Text("Last 4") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = balanceText,
                        onValueChange = { balanceText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' } },
                        label = { Text("Balance ($currencyCode)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                if (walletType == WalletType.CREDIT || walletType == WalletType.PAYLATER) {
                    OutlinedTextField(
                        value = creditLimitText,
                        onValueChange = { creditLimitText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Credit Limit") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Virtual card", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = virtualCard, onCheckedChange = { virtualCard = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Exclude from Total Balance", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hiddenInTotal, onCheckedChange = { hiddenInTotal = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val result = (initial ?: Wallet()).copy(
                        name = name.trim().ifBlank { walletType.label },
                        walletType = walletType,
                        lastFour = lastFour.ifBlank { "0000" },
                        balance = balanceText.toDoubleOrNull() ?: 0.0,
                        creditLimit = creditLimitText.toDoubleOrNull() ?: 0.0,
                        cardArtId = selectedTemplate?.id ?: "",
                        virtualCard = virtualCard,
                        hiddenInTotal = hiddenInTotal
                    )
                    onSave(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
