package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.example.R
import com.example.data.model.CategoryKind
import com.example.data.model.TxType
import com.example.data.model.formatCurrency
import com.example.data.model.splitCurrencyParts
import com.example.ui.components.DotBarEntry
import com.example.ui.components.DotMatrixBarChart
import com.example.ui.components.DotMatrixDarkCard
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
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsOverviewScreen(
    uiState: TallyUiState,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val prefs = uiState.prefs
    val hidden = prefs.hideBalances
    val currency = prefs.currencyCode
    val metrics = uiState.metrics

    var showExpenses by remember { mutableStateOf(true) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

    // Build exact 7 consecutive calendar-day dot bars ([today - 6 days .. today])
    val dayBars = remember(uiState.transactions, showExpenses) {
        val labelFormatter = java.text.SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val dayStarts = LongArray(7)
        val labels = Array(7) { "" }
        for (i in 0..6) {
            dayStarts[i] = cal.timeInMillis
            labels[i] = labelFormatter.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val windowEnd = cal.timeInMillis
        val totals = DoubleArray(7)

        uiState.transactions.filter { tx ->
            tx.timestampMillis >= dayStarts[0] && tx.timestampMillis < windowEnd && if (showExpenses) {
                tx.txType == TxType.EXPENSE || tx.txType == TxType.REIMBURSEMENT
            } else {
                tx.txType == TxType.INCOME
            }
        }.forEach { tx ->
            var idx = -1
            for (i in 0..6) {
                val end = if (i < 6) dayStarts[i + 1] else windowEnd
                if (tx.timestampMillis >= dayStarts[i] && tx.timestampMillis < end) {
                    idx = i
                    break
                }
            }
            if (idx in 0..6) {
                totals[idx] += tx.amount + if (showExpenses) tx.adminFee else 0.0
            }
        }
        labels.mapIndexed { index, label ->
            DotBarEntry(label = label, amount = totals[index])
        }
    }

    val defaultPeakIdx = remember(dayBars) {
        val peak = dayBars.indices.maxByOrNull { dayBars[it].amount } ?: 6
        if (dayBars.getOrNull(peak)?.amount == 0.0) 6 else peak
    }
    var selectedBarIndex by remember(dayBars, defaultPeakIdx) { mutableIntStateOf(defaultPeakIdx) }

    val weeklyTotal = remember(dayBars) { dayBars.sumOf { it.amount } }
    val avgDaily = weeklyTotal / 7.0
    val currentWeekOfYear = remember { Calendar.getInstance().get(Calendar.WEEK_OF_YEAR) }

    // Top categories breakdown for the month
    val categoryBreakdowns = remember(uiState.transactions, uiState.categories, showExpenses) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val monthStart = cal.timeInMillis

        val grouped = uiState.transactions
            .filter {
                it.timestampMillis >= monthStart && if (showExpenses) {
                    it.txType == TxType.EXPENSE || it.txType == TxType.REIMBURSEMENT
                } else {
                    it.txType == TxType.INCOME
                }
            }
            .groupBy { it.categoryName }
            .mapValues { (_, list) -> list.sumOf { it.amount + it.adminFee } }

        val targetKind = if (showExpenses) CategoryKind.EXPENSE else CategoryKind.INCOME
        val allNames = (uiState.categories.filter { it.kind == targetKind }.map { it.name } + grouped.keys).distinct()
        allNames.map { name ->
            val spent = grouped[name] ?: 0.0
            val cap = uiState.categories.firstOrNull { it.name.equals(name, true) }?.monthlyLimit ?: 0.0
            Triple(name, spent, if (cap > 0.0) cap else (spent.coerceAtLeast(100.0)))
        }.sortedByDescending { it.second }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyCanvasBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            TallyTopHeader(
                title = "Activity",
                trailingIconRes = R.drawable.ic_solar_more_vert,
                trailingContentDescription = "Open History",
                onTrailingClick = onOpenHistory
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Split-tone header matching right reference screen ("Spending / this week")
                item {
                    Column {
                        Text(
                            text = if (showExpenses) "Spending" else "Income",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                            color = TallyInkPrimary
                        )
                        Text(
                            text = "this week",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                            color = TallyInkSecondary
                        )
                    }
                }

                // Segmented Expense / Income Pill
                item {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = TallyCardMuted,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf(true to "Expense", false to "Income").forEach { (isExp, label) ->
                                val selected = showExpenses == isExp
                                Surface(
                                    onClick = { showExpenses = isExp },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) TallyCardDark else TallyCardMuted,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("analytics_toggle_$label")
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

                // Total spent + % vs last week pill
                item {
                    val (whole, frac) = splitCurrencyParts(weeklyTotal, currency, hidden)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (showExpenses) "Total spent" else "Total earned",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TallyInkSecondary
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = TallyInkPrimary)) { append(whole) }
                                    withStyle(SpanStyle(color = TallyInkSecondary)) { append(frac) }
                                },
                                style = MaterialTheme.typography.displayMedium
                            )
                        }

                        if (showExpenses) {
                            val pct = metrics.weeklyChangePercent
                            val isDown = pct <= 0
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = TallyCardLight,
                                border = BorderStroke(1.dp, TallyBorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isDown) R.drawable.ic_solar_arrow_right_down else R.drawable.ic_solar_arrow_right_up
                                        ),
                                        contentDescription = null,
                                        tint = if (isDown) TallySignalOrange else TallyRose,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${kotlin.math.abs(pct).roundToInt()}% vs last week",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TallyInkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Dot-Matrix Bar Chart Card matching right reference screen
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = TallyCardLight,
                        border = BorderStroke(1.dp, TallyBorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            DotMatrixBarChart(
                                entries = dayBars,
                                selectedIndex = selectedBarIndex,
                                onSelectIndex = { selectedBarIndex = it },
                                formattedTooltip = { amt -> formatCurrency(amt, currency, hidden) }
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Week $currentWeekOfYear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TallyInkSecondary
                                )
                                Text(
                                    text = "Avg ${formatCurrency(avgDaily, currency, hidden)} / day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TallyInkSecondary
                                )
                            }
                        }
                    }
                }

                // Financial Overview: Atmospheric Bento Widget Grid inspired by widget reference
                item {
                    val netCashFlow = metrics.totalIncomeThisMonth - metrics.totalSpentThisMonth
                    val isPositiveFlow = netCashFlow >= 0
                    val savingsRateClamped = metrics.savingsRatePercent.coerceIn(0.0, 100.0)
                    val budgetRemainingRatio = (1f - metrics.budgetUsedRatio.coerceIn(0f, 1f)).coerceIn(0f, 1f)
                    val projRatio = if (metrics.totalLiquidBalance > 0.0) {
                        (metrics.projectedEndOfMonthBalance / metrics.totalLiquidBalance).toFloat().coerceIn(0.05f, 1f)
                    } else 0.5f

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Financial overview",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TallyInkPrimary
                                )
                                Text(
                                    text = "This month's widgets",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkSecondary
                                )
                            }
                            Surface(
                                onClick = onOpenSettings,
                                shape = RoundedCornerShape(50),
                                color = TallyCardLight,
                                border = BorderStroke(1.dp, TallyBorderLight),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Budgets ›",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TallySignalOrange,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Cash Flow Widget (Sapphire Blue atmospheric glow + glowing trend curve)
                            AtmosphericBentoWidget(
                                baseColor = Color(0xFF0A0F18),
                                glowColor = Color(0xFF1A4E8A),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(176.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Cash Flow",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TallyInkOnDark.copy(alpha = 0.78f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    if (isPositiveFlow) R.drawable.ic_solar_arrow_right_up else R.drawable.ic_solar_arrow_right_down
                                                ),
                                                contentDescription = null,
                                                tint = if (isPositiveFlow) Color(0xFF56A8FF) else TallyRose,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = formatCurrency(netCashFlow, currency, hidden),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp
                                            ),
                                            color = TallyInkOnDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isPositiveFlow) "Net surplus" else "Net deficit",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF7AB8FF)
                                        )
                                    }

                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height
                                        val wavePath = Path().apply {
                                            moveTo(0f, h * 0.78f)
                                            cubicTo(
                                                w * 0.25f, h * 0.75f,
                                                w * 0.35f, h * 0.22f,
                                                w * 0.58f, h * 0.34f
                                            )
                                            cubicTo(
                                                w * 0.76f, h * 0.44f,
                                                w * 0.84f, if (isPositiveFlow) h * 0.14f else h * 0.68f,
                                                w, if (isPositiveFlow) h * 0.28f else h * 0.75f
                                            )
                                        }
                                        val strokeColor = if (isPositiveFlow) Color(0xFF3E95FF) else Color(0xFFFF6D5A)
                                        drawPath(
                                            path = wavePath,
                                            color = strokeColor.copy(alpha = 0.28f),
                                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawPath(
                                            path = wavePath,
                                            color = strokeColor,
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }

                            // 2. Savings Rate Widget (Warm burnt orange/amber glow + Circular ring with dot)
                            AtmosphericBentoWidget(
                                baseColor = Color(0xFF100B08),
                                glowColor = Color(0xFF6B3110),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(176.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Savings Rate",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TallyInkOnDark.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = "Goal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFF9A62)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier.size(86.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val arcFraction = (savingsRateClamped / 100.0).toFloat()
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val strokeW = 8.dp.toPx()
                                            val pad = strokeW / 2f + 2.dp.toPx()
                                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                                            drawArc(
                                                color = Color.White.copy(alpha = 0.14f),
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = Offset(pad, pad),
                                                size = arcSize,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                            )
                                            val sweep = (arcFraction * 360f).coerceAtLeast(10f)
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    listOf(Color(0xFFFF7A30), TallySignalOrange, Color(0xFFFFA559))
                                                ),
                                                startAngle = -90f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                topLeft = Offset(pad, pad),
                                                size = arcSize,
                                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                            )
                                            val endAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
                                            val r = arcSize.width / 2f
                                            val cx = size.width / 2f + cos(endAngleRad) * r
                                            val cy = size.height / 2f + sin(endAngleRad) * r
                                            drawCircle(color = TallySignalOrange, radius = 5.dp.toPx(), center = Offset(cx, cy))
                                            drawCircle(color = Color.White, radius = 2.6.dp.toPx(), center = Offset(cx, cy))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${savingsRateClamped.roundToInt()}%",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = TallyInkOnDark
                                            )
                                            Text(
                                                text = "Saved",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = TallyInkOnDarkMuted
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "IN ${formatCurrency(metrics.totalIncomeThisMonth, currency, hidden)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = TallyInkOnDark.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "OUT ${formatCurrency(metrics.totalSpentThisMonth, currency, hidden)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color(0xFFFF9A62),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 3. Daily Limit Widget (Teal glow + Vertical Segmented Progress Bars like Today Progress)
                            AtmosphericBentoWidget(
                                baseColor = Color(0xFF071112),
                                glowColor = Color(0xFF105456),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(176.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Daily Limit",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TallyInkOnDark.copy(alpha = 0.78f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_solar_wallet),
                                                contentDescription = null,
                                                tint = Color(0xFF3FE0C5),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = formatCurrency(metrics.remainingDailyAllowance, currency, hidden),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp
                                            ),
                                            color = TallyInkOnDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Remaining / day",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF56E3CB)
                                        )
                                    }

                                    // Vertical segmented glowing bars matching widget reference
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(34.dp)
                                    ) {
                                        val segments = 14
                                        val gap = 4.dp.toPx()
                                        val segW = (size.width - gap * (segments - 1)) / segments
                                        val activeSegs = (budgetRemainingRatio * segments).roundToInt().coerceIn(0, segments)
                                        for (i in 0 until segments) {
                                            val x = i * (segW + gap)
                                            val active = i < activeSegs
                                            drawRoundRect(
                                                color = if (active) Color(0xFF39DFC4) else Color.White.copy(alpha = 0.14f),
                                                topLeft = Offset(x, 0f),
                                                size = Size(segW, size.height),
                                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }

                            // 4. Month-End Projection Widget (Deep Violet/Indigo glow + Gradient Track Capsule)
                            AtmosphericBentoWidget(
                                baseColor = Color(0xFF0C0A16),
                                glowColor = Color(0xFF3E2475),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(176.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Month-End",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TallyInkOnDark.copy(alpha = 0.78f)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_solar_graph_up),
                                                contentDescription = null,
                                                tint = Color(0xFFB59CFF),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = formatCurrency(metrics.projectedEndOfMonthBalance, currency, hidden),
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 22.sp
                                            ),
                                            color = TallyInkOnDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Projected after bills",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFB59CFF)
                                        )
                                    }

                                    // Glowing gradient zone slider track matching bottom widgets in widget_908ff1fb.jpg
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp)
                                    ) {
                                        val trackH = 12.dp.toPx()
                                        val topY = (size.height - trackH) / 2f
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.14f),
                                            topLeft = Offset(0f, topY),
                                            size = Size(size.width, trackH),
                                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                                        )
                                        val fillW = (size.width * projRatio).coerceAtLeast(trackH)
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(
                                                listOf(Color(0xFF6B5CFF), Color(0xFFBA7AFF), Color(0xFFFF88B7))
                                            ),
                                            topLeft = Offset(0f, topY),
                                            size = Size(fillW, trackH),
                                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                                        )
                                        val knobX = fillW.coerceIn(trackH / 2f, size.width - trackH / 2f)
                                        drawCircle(
                                            color = Color.White,
                                            radius = 6.5.dp.toPx(),
                                            center = Offset(knobX, size.height / 2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dark "Top categories" card matching bottom of right reference screen
                item {
                    DotMatrixDarkCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 28.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Top categories",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TallyInkOnDark
                                )
                                Text(
                                    text = "History ›",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TallySignalOrange,
                                    modifier = Modifier.clickable(onClick = onOpenHistory)
                                )
                            }

                            val displayed = if (selectedCategoryFilter == null) {
                                categoryBreakdowns.take(4)
                            } else {
                                categoryBreakdowns.filter { it.first.equals(selectedCategoryFilter, true) }
                            }

                            if (displayed.isEmpty()) {
                                Text(
                                    text = "No category activity recorded this month yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TallyInkOnDarkMuted
                                )
                            } else {
                                displayed.forEach { (name, spent, limit) ->
                                    val progress = (spent / limit.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TallyInkOnDark
                                            )
                                            Text(
                                                text = "${formatCurrency(spent, currency, hidden)} / ${formatCurrency(limit, currency, hidden)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TallyInkOnDarkMuted
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = TallySignalOrange,
                                            trackColor = Color(0xFF2B2B2B),
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }

                            // Category Filter Chips matching reference bottom chips
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categoryBreakdowns.take(4).forEach { (name, _, _) ->
                                    val active = selectedCategoryFilter.equals(name, true)
                                    Surface(
                                        onClick = {
                                            selectedCategoryFilter = if (active) null else name
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = if (active) TallySignalOrange else Color(0xFF252525)
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TallyInkOnDark,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                if (categoryBreakdowns.size > 4) {
                                    Surface(
                                        onClick = { selectedCategoryFilter = null },
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF252525)
                                    ) {
                                        Text(
                                            text = "+${categoryBreakdowns.size - 4}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TallyInkOnDarkMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
}

@Composable
private fun AtmosphericBentoWidget(
    baseColor: Color,
    glowColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(baseColor)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.78f), Color.Transparent),
                    center = Offset(size.width * 0.72f, size.height * 0.16f),
                    radius = maxOf(size.width, size.height) * 0.92f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.88f),
                    radius = maxOf(size.width, size.height) * 0.72f
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            content()
        }
    }
}
