package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.ParsedTransactionDraft
import com.example.data.model.formatCurrency
import com.example.ui.components.DotMatrixDarkCard
import com.example.ui.components.TallyCircleIconButton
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
import com.example.ui.viewmodel.AiDraftUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiQuickLogBottomSheet(
    initialTab: Int = 0, // 0 = Chat Log, 1 = Scan Receipt
    currencyCode: String,
    aiState: AiDraftUiState,
    onDismiss: () -> Unit,
    onSubmitChat: (String) -> Unit,
    onScanReceiptBitmap: (Bitmap) -> Unit,
    onReviewAndSaveDraft: (ParsedTransactionDraft) -> Unit,
    onResetAi: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var chatPrompt by remember { mutableStateOf("") }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onResetAi() }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeBitmapFromUri(context, uri)
            if (bmp != null) {
                previewBitmap = bmp
                onScanReceiptBitmap(bmp)
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = cameraTempUri
        if (success && uri != null) {
            val bmp = decodeBitmapFromUri(context, uri)
            if (bmp != null) {
                previewBitmap = bmp
                onScanReceiptBitmap(bmp)
            }
        }
    }

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        cameraTempUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            launchCameraCapture()
        } else {
            permissionMessage = "Camera permission is needed to snap a receipt. You can still pick one from Gallery."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = TallyCanvasBg,
        scrimColor = Color.Black.copy(alpha = 0.48f),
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
                .heightIn(min = 360.dp, max = 560.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact iOS-style half-sheet header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeTab == 0) "Quick Log via Chat" else "Scan Receipt",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TallyInkPrimary
                    )
                    Text(
                        text = if (activeTab == 0) "Type naturally to fill a transaction" else "Snap or pick a receipt photo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TallyInkSecondary
                    )
                }
                TallyCircleIconButton(
                    iconRes = R.drawable.ic_solar_close,
                    contentDescription = "Close quick log sheet",
                    onClick = onDismiss,
                    modifier = Modifier.testTag("ai_sheet_close")
                )
            }

            // Segmented Pill Switcher
            Surface(
                shape = RoundedCornerShape(50),
                color = TallyCardMuted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Log via Chat", "Scan Receipt").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = {
                                activeTab = idx
                                onResetAi()
                            },
                            shape = RoundedCornerShape(50),
                            color = if (selected) TallyCardDark else TallyCardMuted,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("ai_sheet_tab_$idx")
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

            if (activeTab == 0) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = chatPrompt,
                            onValueChange = { chatPrompt = it },
                            placeholder = { Text("e.g. Kopi Susu 28rb GoPay, or Groceries 64.50 Debit") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_chat_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "Coffee 25rb GoPay",
                                "Groceries 68.20 Debit",
                                "Transfer 200 to E-Wallet"
                            ).forEach { example ->
                                SuggestionChip(
                                    onClick = { chatPrompt = example },
                                    label = { Text(example, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Button(
                            onClick = { onSubmitChat(chatPrompt) },
                            enabled = chatPrompt.isNotBlank() && aiState !is AiDraftUiState.Loading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ai_chat_submit")
                        ) {
                            Icon(painter = painterResource(R.drawable.ic_solar_plain), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Extract Transaction")
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TallyCardLight,
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (previewBitmap != null) {
                            Image(
                                bitmap = previewBitmap!!.asImageBitmap(),
                                contentDescription = "Selected receipt photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    permissionMessage = null
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TallyCardDark),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("pick_receipt_photo")
                            ) {
                                Icon(painter = painterResource(R.drawable.ic_solar_gallery), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery")
                            }

                            OutlinedButton(
                                onClick = {
                                    val hasCamera = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasCamera) {
                                        launchCameraCapture()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, TallyBorderLight),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("camera_receipt_photo")
                            ) {
                                Icon(painter = painterResource(R.drawable.ic_solar_camera), contentDescription = null, tint = TallySignalOrange, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera", color = TallyInkPrimary)
                            }
                        }

                        if (!permissionMessage.isNullOrBlank()) {
                            Text(
                                text = permissionMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyRose
                            )
                        }
                    }
                }
            }

            when (aiState) {
                AiDraftUiState.Idle -> Unit
                AiDraftUiState.Loading -> {
                    DotMatrixDarkCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = TallySignalOrange,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Reading details...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TallyInkOnDark
                                )
                                Text(
                                    text = "Extracting merchant, amount & category",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkOnDarkMuted
                                )
                            }
                        }
                    }
                }

                is AiDraftUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyRose),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Could not extract details",
                                style = MaterialTheme.typography.titleMedium,
                                color = TallyRose
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkSecondary
                            )
                        }
                    }
                }

                is AiDraftUiState.Ready -> {
                    val draft = aiState.draft
                    DotMatrixDarkCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_sparkles),
                                        contentDescription = null,
                                        tint = TallySignalOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = aiState.sourceLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TallyInkOnDarkMuted
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = TallyEmerald.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = draft.txType.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TallyEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${draft.title} · ${formatCurrency(draft.amount, currencyCode)}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TallyInkOnDark
                            )

                            Text(
                                text = "Category: ${draft.categoryName}" +
                                    (if (draft.adminFee > 0.0) " · Fee: ${formatCurrency(draft.adminFee, currencyCode)}" else "") +
                                    (if (draft.walletHint.isNotBlank()) " · Wallet: ${draft.walletHint}" else ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkOnDarkMuted
                            )

                            Button(
                                onClick = { onReviewAndSaveDraft(draft) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TallySignalOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ai_review_save_button")
                            ) {
                                Icon(painter = painterResource(R.drawable.ic_solar_check_circle), contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Review & Save to Ledger", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    } catch (_: Exception) {
        null
    }
}
