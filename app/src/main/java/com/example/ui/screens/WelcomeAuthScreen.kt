package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.DotMatrixZeroPercentArtwork
import com.example.ui.components.TallyBrandWordmark
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyDotEmpty
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange
import kotlin.math.roundToInt

@Composable
fun WelcomeAuthScreen(
    onContinueAccountFree: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onTryDemoMode: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoadingGoogle by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyCanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar matching left reference screen ("Tally°   Version 2.0")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TallyBrandWordmark()
                Text(
                    text = "Version 2.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = TallyInkSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero dot-matrix showcase card matching left reference screen
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = TallyCardSoft,
                border = BorderStroke(1.dp, TallyBorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val step = 12.dp.toPx()
                        val r = 0.9.dp.toPx()
                        var x = step * 0.7f
                        while (x < size.width) {
                            var y = step * 0.7f
                            while (y < size.height) {
                                drawCircle(
                                    color = TallyDotEmpty.copy(alpha = 0.45f),
                                    radius = r,
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TallyCardLight,
                                border = BorderStroke(1.dp, TallyBorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(TallySignalOrange)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "PRIVATE & AI-POWERED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = TallyInkPrimary
                                    )
                                }
                            }
                            Text(
                                text = "SYNC READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = TallyInkSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        DotMatrixZeroPercentArtwork(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Track across cards, bills & AI receipts.",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = TallyInkPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Room offline vault · Cloud sync optional",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TallyInkSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                onClick = onTryDemoMode,
                                shape = CircleShape,
                                color = TallyCardDark,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("demo_quick_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_arrow_right_up),
                                        contentDescription = "Try Demo Mode",
                                        tint = TallyInkOnDark,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Split-tone headline matching reference
            Column {
                Text(
                    text = "Track smarter.",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp, lineHeight = 38.sp),
                    color = TallyInkPrimary
                )
                Text(
                    text = "Spend intentionally.",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp, lineHeight = 38.sp),
                    color = TallyInkSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Start locally in Account-Free mode or sign in with Google for multi-device sync and partner sharing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TallyInkSecondary
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Interactive Swipe / Tap CTA Pill ("Swipe to get started >>>")
            Surface(
                shape = RoundedCornerShape(50),
                color = TallyCardDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("account_free_start_button")
                    .clickable(onClick = onContinueAccountFree)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "Get started (Account-Free)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TallyInkOnDark,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Text(
                        text = "›››",
                        style = MaterialTheme.typography.titleMedium,
                        color = TallyInkSecondary,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = TallySignalOrange,
                        modifier = Modifier
                            .offset { IntOffset(dragOffsetPx.roundToInt().coerceIn(0, 320), 0) }
                            .size(48.dp)
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragOffsetPx > 120f) {
                                            onContinueAccountFree()
                                        }
                                        dragOffsetPx = 0f
                                    },
                                    onDragCancel = { dragOffsetPx = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceAtLeast(0f)
                                    }
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_solar_arrow_right),
                                contentDescription = "Start without account",
                                tint = TallyInkOnDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Google Sign-In button + Try Demo Mode row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        authError = null
                        isLoadingGoogle = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoadingGoogle = false
                                onGoogleAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoadingGoogle = false
                                authError = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoadingGoogle = false
                            }
                        )
                    },
                    enabled = !isLoadingGoogle,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(50.dp)
                        .testTag("google_signin_button")
                ) {
                    if (isLoadingGoogle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = TallyInkPrimary
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_solar_user_circle),
                            contentDescription = null,
                            tint = TallyInkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.labelLarge,
                            color = TallyInkPrimary,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onTryDemoMode,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, TallyBorderLight),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(50.dp)
                        .testTag("try_demo_button")
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_solar_play),
                        contentDescription = null,
                        tint = TallySignalOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Demo",
                        style = MaterialTheme.typography.labelLarge,
                        color = TallyInkPrimary
                    )
                }
            }

            if (!authError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = authError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TallyRose
                )
            }
        }
    }
}
