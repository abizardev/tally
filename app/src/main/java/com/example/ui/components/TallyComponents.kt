package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TallyBorderLight
import com.example.ui.theme.TallyCardDark
import com.example.ui.theme.TallyCardDarkElevated
import com.example.ui.theme.TallyCardLight
import com.example.ui.theme.TallyCardMuted
import com.example.ui.theme.TallyCardSoft
import com.example.ui.theme.TallyDarkDot
import com.example.ui.theme.TallyDotEmpty
import com.example.ui.theme.TallyInkOnDark
import com.example.ui.theme.TallyInkOnDarkMuted
import com.example.ui.theme.TallyInkPrimary
import com.example.ui.theme.TallyInkSecondary
import com.example.ui.theme.TallySignalOrange
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TallyBrandWordmark(
    modifier: Modifier = Modifier,
    color: Color = TallyInkPrimary
) {
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        Text(
            text = "Tally",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.0).sp
            ),
            color = color
        )
        Box(
            modifier = Modifier
                .padding(top = 5.dp, start = 2.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(TallySignalOrange)
        )
    }
}

@Composable
fun TallyCircleIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TallyCardLight,
    contentColor: Color = TallyInkPrimary,
    badgeCount: Int = 0
) {
    Box(modifier = modifier) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, TallyBorderLight),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(TallySignalOrange)
            )
        }
    }
}

@Composable
fun TallyTopHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    @DrawableRes trailingIconRes: Int? = null,
    trailingContentDescription: String = "Options",
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            TallyCircleIconButton(
                iconRes = R.drawable.ic_solar_arrow_left,
                contentDescription = "Back",
                onClick = onBack,
                modifier = Modifier.testTag("top_back_button")
            )
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TallyInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (trailingIconRes != null && onTrailingClick != null) {
            TallyCircleIconButton(
                iconRes = trailingIconRes,
                contentDescription = trailingContentDescription,
                onClick = onTrailingClick,
                modifier = Modifier.testTag("top_trailing_button")
            )
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
fun DotMatrixDarkCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(TallyCardDarkElevated, TallyCardDark)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 14.dp.toPx()
            val radius = 1.1.dp.toPx()
            var x = step * 0.6f
            while (x < size.width) {
                var y = step * 0.6f
                while (y < size.height) {
                    drawCircle(
                        color = TallyDarkDot.copy(alpha = 0.7f),
                        radius = radius,
                        center = Offset(x, y)
                    )
                    y += step
                }
                x += step
            }
        }
        content()
    }
}

/**
 * Dot-matrix "0%" hero artwork inspired by the left reference screen.
 */
@Composable
fun DotMatrixZeroPercentArtwork(modifier: Modifier = Modifier) {
    // 11 cols x 7 rows bitmap for "0%"
    val zeroPattern = rememberZeroPattern()
    val pctPattern = rememberPercentPattern()

    Canvas(modifier = modifier) {
        val cols = 13
        val rows = 7
        val cellW = size.width / cols
        val cellH = size.height / rows
        val maxDotR = minOf(cellW, cellH) * 0.34f
        val bgDotR = minOf(cellW, cellH) * 0.14f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = (c + 0.5f) * cellW
                val cy = (r + 0.5f) * cellH
                val inZero = c in 0..4 && zeroPattern[r][c] == 1
                val inPct = c in 6..12 && pctPattern[r][c - 6] == 1
                when {
                    inZero -> drawCircle(color = TallyInkPrimary, radius = maxDotR, center = Offset(cx, cy))
                    inPct -> drawCircle(color = TallySignalOrange, radius = maxDotR, center = Offset(cx, cy))
                    else -> drawCircle(color = TallyDotEmpty, radius = bgDotR, center = Offset(cx, cy))
                }
            }
        }
    }
}

private fun rememberZeroPattern(): Array<IntArray> = arrayOf(
    intArrayOf(0, 1, 1, 1, 0),
    intArrayOf(1, 0, 0, 0, 1),
    intArrayOf(1, 0, 0, 0, 1),
    intArrayOf(1, 0, 0, 0, 1),
    intArrayOf(1, 0, 0, 0, 1),
    intArrayOf(1, 0, 0, 0, 1),
    intArrayOf(0, 1, 1, 1, 0)
)

private fun rememberPercentPattern(): Array<IntArray> = arrayOf(
    intArrayOf(1, 1, 0, 0, 0, 0, 1),
    intArrayOf(1, 1, 0, 0, 0, 1, 0),
    intArrayOf(0, 0, 0, 0, 1, 0, 0),
    intArrayOf(0, 0, 0, 1, 0, 0, 0),
    intArrayOf(0, 0, 1, 0, 0, 0, 0),
    intArrayOf(0, 1, 0, 0, 0, 1, 1),
    intArrayOf(1, 0, 0, 0, 0, 1, 1)
)

data class DotBarEntry(
    val label: String,
    val amount: Double
)

/**
 * Interactive Dot-Matrix Vertical Bar Chart matching the right reference screen.
 */
@Composable
fun DotMatrixBarChart(
    entries: List<DotBarEntry>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    formattedTooltip: (Double) -> String,
    modifier: Modifier = Modifier
) {
    val maxVal = (entries.maxOfOrNull { it.amount } ?: 1.0).coerceAtLeast(1.0)
    val safeSelected = selectedIndex.coerceIn(0, (entries.size - 1).coerceAtLeast(0))

    Column(modifier = modifier) {
        if (entries.isNotEmpty()) {
            // Floating pill tooltip positioned above the selected column
            Row(modifier = Modifier.fillMaxWidth()) {
                entries.forEachIndexed { idx, entry ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (idx == safeSelected) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TallyCardDark,
                                shadowElevation = 2.dp
                            ) {
                                Text(
                                    text = formattedTooltip(entry.amount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = TallyInkOnDark
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .pointerInput(entries.size) {
                    detectTapGestures { offset ->
                        if (entries.isNotEmpty()) {
                            val colW = size.width / entries.size.toFloat()
                            val tapped = (offset.x / colW).toInt().coerceIn(0, entries.lastIndex)
                            onSelectIndex(tapped)
                        }
                    }
                }
        ) {
            if (entries.isEmpty()) return@Canvas
            val cols = entries.size
            val rows = 11
            val subCols = 3
            val colWidth = size.width / cols
            val rowHeight = size.height / rows
            val activeDotR = minOf(colWidth / (subCols * 2.7f), rowHeight * 0.34f)
            val emptyDotR = activeDotR * 0.52f

            entries.forEachIndexed { colIdx, entry ->
                val ratio = (entry.amount / maxVal).coerceIn(0.0, 1.0)
                val filledRows = if (entry.amount <= 0.0) 0 else (ratio * rows).roundToInt().coerceIn(1, rows)
                val isSelected = colIdx == safeSelected
                val colStartX = colIdx * colWidth
                val clusterWidth = activeDotR * 2f * subCols + activeDotR * 1.1f * (subCols - 1)
                val clusterOffsetX = colStartX + (colWidth - clusterWidth) / 2f

                for (r in 0 until rows) {
                    val rowFromBottom = rows - 1 - r
                    val isFilled = rowFromBottom < filledRows
                    val dotColor = when {
                        isFilled && isSelected -> TallySignalOrange
                        isFilled -> TallyInkPrimary
                        else -> TallyDotEmpty
                    }
                    val radius = if (isFilled) activeDotR else emptyDotR
                    val cy = (r + 0.5f) * rowHeight

                    for (sc in 0 until subCols) {
                        val cx = clusterOffsetX + activeDotR + sc * (activeDotR * 3.1f)
                        drawCircle(color = dotColor, radius = radius, center = Offset(cx, cy))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            entries.forEachIndexed { idx, entry ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (idx == safeSelected) TallyInkPrimary else TallyInkSecondary,
                        fontWeight = if (idx == safeSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Circular radial tick-dial gauge matching the middle reference screen ("Budget · 64% used").
 */
@Composable
fun CircularTickDial(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "tickDialProgress"
    )
    Canvas(modifier = modifier) {
        val totalTicks = 40
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = minOf(size.width, size.height) * 0.46f
        val innerR = outerR * 0.76f
        val activeCount = (animatedProgress * totalTicks).roundToInt()

        for (i in 0 until totalTicks) {
            val angleDeg = -90f + (360f / totalTicks) * i
            val rad = (angleDeg * PI / 180.0).toFloat()
            val start = Offset(center.x + cos(rad) * innerR, center.y + sin(rad) * innerR)
            val end = Offset(center.x + cos(rad) * outerR, center.y + sin(rad) * outerR)
            val isActive = i < activeCount
            drawLine(
                color = if (isActive) TallyInkPrimary else TallyDotEmpty,
                start = start,
                end = end,
                strokeWidth = if (isActive) 2.4.dp.toPx() else 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Inner dark dial hub + indicator hands matching reference
        val hubR = outerR * 0.44f
        drawCircle(color = TallyCardDark, radius = hubR, center = center)
        val handAngle = (-90f + 360f * animatedProgress) * (PI / 180.0).toFloat()
        drawLine(
            color = TallyInkOnDark,
            start = center,
            end = Offset(center.x + cos(handAngle) * (hubR * 0.62f), center.y + sin(handAngle) * (hubR * 0.62f)),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = TallySignalOrange,
            start = center,
            end = Offset(center.x + cos(handAngle + 1.8f) * (hubR * 0.42f), center.y + sin(handAngle + 1.8f) * (hubR * 0.42f)),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = TallySignalOrange, radius = 3.dp.toPx(), center = center)
    }
}

/**
 * Horizontal dot-matrix progress indicator matching "Savings goal $12,400".
 */
@Composable
fun DotProgressIndicator(
    progress: Float,
    dotCount: Int = 18,
    activeColor: Color = TallyInkPrimary,
    inactiveColor: Color = TallyDotEmpty,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0f, 1f)
    val filledCount = (clamped * dotCount).roundToInt()
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until dotCount) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (i < filledCount) activeColor else inactiveColor)
            )
        }
    }
}

/**
 * Floating dark pill bottom bar with center signal-orange action button,
 * directly echoing the reference middle screen.
 */
enum class TallyBottomTab(val route: String, val label: String) {
    HOME("home", "Home"),
    ANALYTICS("analytics", "Activity"),
    WALLETS("wallets", "Wallet"),
    HUB("hub", "More")
}

@Composable
fun TallyFloatingBottomBar(
    currentRoute: String,
    onSelectTab: (TallyBottomTab) -> Unit,
    onCenterAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = TallyCardDark,
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavIconItem(
                    selected = currentRoute == TallyBottomTab.HOME.route,
                    iconRes = R.drawable.ic_solar_home,
                    contentDescription = "Home",
                    onClick = { onSelectTab(TallyBottomTab.HOME) },
                    modifier = Modifier.testTag("nav_home")
                )
                BottomNavIconItem(
                    selected = currentRoute == TallyBottomTab.ANALYTICS.route,
                    iconRes = R.drawable.ic_solar_chart,
                    contentDescription = "Activity",
                    onClick = { onSelectTab(TallyBottomTab.ANALYTICS) },
                    modifier = Modifier.testTag("nav_analytics")
                )

                // Signature center Signal-Orange circular action button (Scan / Record)
                Surface(
                    onClick = onCenterAction,
                    shape = CircleShape,
                    color = TallySignalOrange,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("nav_center_action")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_solar_scanner),
                            contentDescription = "Quick Log or Scan Receipt",
                            tint = TallyInkOnDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                BottomNavIconItem(
                    selected = currentRoute == TallyBottomTab.WALLETS.route,
                    iconRes = R.drawable.ic_solar_wallet,
                    contentDescription = "Wallets",
                    onClick = { onSelectTab(TallyBottomTab.WALLETS) },
                    modifier = Modifier.testTag("nav_wallets")
                )
                BottomNavIconItem(
                    selected = currentRoute == TallyBottomTab.HUB.route,
                    iconRes = R.drawable.ic_solar_widget,
                    contentDescription = "Bills, Wealth and Settings",
                    onClick = { onSelectTab(TallyBottomTab.HUB) },
                    modifier = Modifier.testTag("nav_hub")
                )
            }
        }
    }
}

@Composable
private fun BottomNavIconItem(
    selected: Boolean,
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .size(width = 50.dp, height = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = if (selected) TallyInkOnDark else TallyInkOnDarkMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) TallySignalOrange else Color.Transparent)
        )
    }
}

@DrawableRes
fun categoryDrawableRes(iconKey: String, categoryName: String = ""): Int {
    val key = iconKey.lowercase()
    val name = categoryName.lowercase()
    return when {
        key == "coffee" || "food" in name || "coffee" in name -> R.drawable.ic_solar_cup_hot
        key == "shopping_bag" || "grocer" in name -> R.drawable.ic_solar_bag
        key == "directions_car" || "transport" in name || "uber" in name -> R.drawable.ic_solar_car
        key == "receipt_long" || "bill" in name -> R.drawable.ic_solar_bill
        key == "flight" || "travel" in name -> R.drawable.ic_solar_plane
        key == "storefront" || "shop" in name -> R.drawable.ic_solar_shop
        key == "favorite" || "health" in name -> R.drawable.ic_solar_heart
        key == "payments" || "salary" in name -> R.drawable.ic_solar_banknote
        key == "laptop" || "freelance" in name -> R.drawable.ic_solar_laptop
        key == "trending_up" || "invest" in name || "dividend" in name -> R.drawable.ic_solar_graph_up
        key == "credit_card" -> R.drawable.ic_solar_card
        key == "calendar" -> R.drawable.ic_solar_calendar
        key == "attach_money" -> R.drawable.ic_solar_dollar
        else -> R.drawable.ic_solar_tag
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    categoryName: String,
    modifier: Modifier = Modifier,
    containerColor: Color = TallyCardSoft,
    iconTint: Color = TallyInkPrimary
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, TallyBorderLight, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(categoryDrawableRes(iconKey, categoryName)),
            contentDescription = categoryName,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
    }
}
