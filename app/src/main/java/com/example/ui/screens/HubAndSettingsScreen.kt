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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.annotation.DrawableRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.PartnerSnapshot
import com.example.data.model.SUPPORTED_CURRENCIES
import com.example.data.model.formatCurrency
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.signOutGoogle
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange
import com.example.ui.viewmodel.TallyUiState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HubAndSettingsScreen(
    uiState: TallyUiState,
    partnerLookupState: Result<PartnerSnapshot?>?,
    onOpenHistory: () -> Unit,
    onOpenBills: () -> Unit,
    onOpenWealth: () -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onLockNow: () -> Unit,
    onSaveProfile: (name: String, currency: String, monthlyBudget: Double, dailyLimit: Double) -> Unit,
    onLinkPartnerCode: (String) -> Unit,
    onRefreshPartner: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onSignedOut: () -> Unit,
    onDeleteLocalData: () -> Unit,
    onAddCategory: (com.example.data.model.Category) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val prefs = uiState.prefs

    var nameInput by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
    var currencyInput by remember(prefs.currencyCode) { mutableStateOf(prefs.currencyCode) }
    var budgetInput by remember(prefs.monthlyBudget) { mutableStateOf(prefs.monthlyBudget.toInt().toString()) }
    var dailyLimitInput by remember(prefs.dailySpendLimit) { mutableStateOf(prefs.dailySpendLimit.toInt().toString()) }
    var partnerInput by remember(prefs.linkedPartnerCode) { mutableStateOf(prefs.linkedPartnerCode) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCategoryManager by remember { mutableStateOf(false) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }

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
                Column {
                    Text("Hub &", style = MaterialTheme.typography.displayMedium, color = TallyInkPrimary)
                    Text("settings", style = MaterialTheme.typography.displayMedium, color = TallyInkSecondary)
                }
            }

            // Quick Module Navigation Grid
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTile(
                        title = "History & Map",
                        subtitle = "${uiState.transactions.size} entries",
                        iconRes = R.drawable.ic_solar_history,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f).testTag("hub_history")
                    )
                    HubTile(
                        title = "Bills & Dates",
                        subtitle = "${uiState.bills.size} recurring",
                        iconRes = R.drawable.ic_solar_calendar,
                        onClick = onOpenBills,
                        modifier = Modifier.weight(1f).testTag("hub_bills")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HubTile(
                        title = "Net Worth",
                        subtitle = formatCurrency(uiState.metrics.netWorth, prefs.currencyCode, prefs.hideBalances),
                        iconRes = R.drawable.ic_solar_bank,
                        onClick = onOpenWealth,
                        modifier = Modifier.weight(1f).testTag("hub_wealth")
                    )
                    HubTile(
                        title = "Categories",
                        subtitle = "${uiState.categories.size} total",
                        iconRes = R.drawable.ic_solar_tag,
                        onClick = { showCategoryManager = true },
                        modifier = Modifier.weight(1f).testTag("hub_categories")
                    )
                }
            }

            // Demo Mode Card
            item {
                DotMatrixDarkCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(painter = painterResource(R.drawable.ic_solar_play_circle), contentDescription = null, tint = TallySignalOrange, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Demo Mode", style = MaterialTheme.typography.titleMedium, color = TallyInkOnDark)
                                Text(
                                    "Explore sample cards, charts & bills without altering Room data",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkOnDarkMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.isDemoMode,
                            onCheckedChange = onToggleDemoMode,
                            colors = SwitchDefaults.colors(checkedTrackColor = TallySignalOrange),
                            modifier = Modifier.testTag("demo_mode_switch")
                        )
                    }
                }
            }

            // Security / PIN Lock Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(painter = painterResource(R.drawable.ic_solar_lock), contentDescription = null, tint = TallyInkPrimary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("App Lock (PIN)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (prefs.pinEnabled) "4-digit PIN protection active" else "Require PIN on app launch",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }
                        }
                        if (prefs.pinEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                TextButton(onClick = onLockNow) { Text("Lock", color = TallySignalOrange) }
                                TextButton(onClick = { showPinDialog = true }) { Text("Change") }
                                TextButton(onClick = onDisablePin) { Text("Off", color = TallyRose) }
                            }
                        } else {
                            Button(
                                onClick = { showPinDialog = true },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TallyCardDark)
                            ) {
                                Text("Set PIN")
                            }
                        }
                    }
                }
            }

            // Account & Partner Code Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painter = painterResource(R.drawable.ic_solar_users), contentDescription = null, tint = TallySignalOrange, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Account & Partner Code", style = MaterialTheme.typography.titleMedium)
                        }

                        val activeUser = currentUser
                        Text(
                            text = if (activeUser != null) {
                                "Signed in as ${activeUser.email ?: activeUser.displayName ?: "Google User"}"
                            } else {
                                "Account-Free Mode (Local Room Storage)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TallyInkSecondary
                        )

                        if (activeUser == null) {
                            Button(
                                onClick = {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            authStatusMessage = "Signed in with Google"
                                            onGoogleAuthSuccess()
                                        },
                                        onAuthError = { authStatusMessage = it },
                                        scope = scope
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TallyCardDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sign in with Google for Cloud Sync")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    signOutGoogle(credentialManager, scope) {
                                        onSignedOut()
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Sign Out (Switch to Account-Free)")
                            }
                        }

                        if (!authStatusMessage.isNullOrBlank()) {
                            Text(authStatusMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = TallySignalOrange)
                        }

                        Surface(shape = RoundedCornerShape(16.dp), color = TallyCardSoft) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Your Partner Code", style = MaterialTheme.typography.bodyMedium, color = TallyInkSecondary)
                                Text(
                                    text = prefs.partnerCode,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TallyInkPrimary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = partnerInput,
                                onValueChange = { partnerInput = it.uppercase().take(12) },
                                label = { Text("Link Partner Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onLinkPartnerCode(partnerInput) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
                            ) {
                                Text("Link")
                            }
                        }

                        partnerLookupState?.fold(
                            onSuccess = { partner ->
                                if (partner != null) {
                                    Surface(shape = RoundedCornerShape(16.dp), color = TallyCardSoft) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Partner: ${partner.displayName} (${partner.partnerCode})", style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "Net Worth ${formatCurrency(partner.netWorth, partner.currencyCode)} · Spent ${formatCurrency(partner.monthlySpent, partner.currencyCode)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TallyInkSecondary
                                                )
                                            }
                                            TextButton(onClick = onRefreshPartner) {
                                                Text("Refresh", color = TallySignalOrange)
                                            }
                                        }
                                    }
                                } else if (prefs.linkedPartnerCode.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "No partner snapshot found for ${prefs.linkedPartnerCode}.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TallyInkSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onRefreshPartner) { Text("Refresh") }
                                    }
                                }
                            },
                            onFailure = { err ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        err.localizedMessage ?: "Unable to look up partner",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TallyRose,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (prefs.linkedPartnerCode.isNotBlank()) {
                                        TextButton(onClick = onRefreshPartner) { Text("Retry") }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Profile, Currency & Budget Preferences
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Profile, Currency & Budgets", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = budgetInput,
                                onValueChange = { budgetInput = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Monthly Budget") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dailyLimitInput,
                                onValueChange = { dailyLimitInput = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Daily Limit") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SUPPORTED_CURRENCIES.forEach { c ->
                                FilterChip(
                                    selected = currencyInput == c.code,
                                    onClick = { currencyInput = c.code },
                                    label = { Text("${c.symbol} ${c.code}") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TallyCardDark,
                                        selectedLabelColor = TallyInkOnDark
                                    )
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onSaveProfile(
                                    nameInput,
                                    currencyInput,
                                    budgetInput.toDoubleOrNull() ?: 2500.0,
                                    dailyLimitInput.toDoubleOrNull() ?: 100.0
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = TallyCardDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Preferences")
                        }
                    }
                }
            }

            // Data Management: Delete Local Data via Room
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Local Storage (Room)", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, TallyRose),
                            modifier = Modifier.fillMaxWidth().testTag("delete_room_data_button")
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_solar_trash_forever), contentDescription = null, tint = TallyRose, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Local Data (Room)", color = TallyRose)
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-Digit App PIN") },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("4-Digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput.length == 4) {
                            onSetPin(pinInput)
                            showPinDialog = false
                        }
                    },
                    enabled = pinInput.length == 4,
                    colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange)
                ) { Text("Save PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Local Data?") },
            text = { Text("This clears all wallets, transactions, bills, goals, and holdings stored locally in Room.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLocalData()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TallyRose)
                ) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showCategoryManager) {
        CustomCategoryManagerDialog(
            categories = uiState.categories,
            onAddCategory = onAddCategory,
            onDeleteCategory = onDeleteCategory,
            onDismiss = { showCategoryManager = false }
        )
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painter = painterResource(iconRes), contentDescription = null, tint = TallySignalOrange, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TallyInkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TallyInkSecondary)
        }
    }
}
