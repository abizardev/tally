package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.TallyBrandWordmark
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCanvasBg
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyDotEmpty
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallyRose
import com.example.ui.theme.TallySignalOrange

@Composable
fun PinLockScreen(
    expectedLength: Int = 4,
    onVerifyPin: (String) -> Boolean
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun appendDigit(d: String) {
        if (entered.length >= expectedLength) return
        errorMsg = null
        val next = entered + d
        entered = next
        if (next.length == expectedLength) {
            val ok = onVerifyPin(next)
            if (!ok) {
                errorMsg = "Incorrect PIN. Try again."
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyCanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TallyBrandWordmark()
            Spacer(modifier = Modifier.height(28.dp))

            Surface(
                shape = CircleShape,
                color = TallyCardDark,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_solar_lock),
                        contentDescription = "App Locked",
                        tint = TallyInkOnDark,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Enter PIN to Unlock",
                style = MaterialTheme.typography.headlineMedium,
                color = TallyInkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your financial data is protected locally",
                style = MaterialTheme.typography.bodyMedium,
                color = TallyInkSecondary
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (i in 0 until expectedLength) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (i < entered.length) TallySignalOrange else TallyDotEmpty)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TallyRose
                )
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        Surface(
                            shape = CircleShape,
                            color = TallyCardLight,
                            border = BorderStroke(1.dp, TallyBorderLight),
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .size(72.dp)
                                .clip(CircleShape)
                                .testTag("pin_key_$key")
                                .clickable {
                                    when (key) {
                                        "CLR" -> {
                                            entered = ""
                                            errorMsg = null
                                        }
                                        "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> appendDigit(key)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_solar_backspace),
                                        contentDescription = "Backspace",
                                        tint = TallyInkPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        style = if (key == "CLR") MaterialTheme.typography.labelSmall else MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TallyInkPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
