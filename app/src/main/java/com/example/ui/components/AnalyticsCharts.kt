package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChartMetric
import com.example.data.model.ChartPeriod
import com.example.data.model.ChartPoint
import com.example.data.model.Currency
import com.example.data.model.DonutSegment
import com.example.data.model.FinanceTransaction
import com.example.data.model.TransactionType
import com.example.i18n.FloussiStrings
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.SkyFixed
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealVariable
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.buildChartSeries
import com.example.util.buildDonutSegments
import com.example.util.formatMoney
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun InteractiveAnalyticsCard(
    periodTransactions: List<FinanceTransaction>,
    period: ChartPeriod,
    metric: ChartMetric,
    currency: Currency,
    strings: FloussiStrings,
    onPeriodChange: (ChartPeriod) -> Unit,
    onMetricChange: (ChartMetric) -> Unit,
    modifier: Modifier = Modifier,
) {
    val points = remember(periodTransactions, period, strings) {
        buildChartSeries(periodTransactions, period, strings)
    }

    val incomeTotal = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountMad }
    }
    val fixedTotal = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.FIXED_BILL }.sumOf { it.amountMad }
    }
    val variableItems = remember(periodTransactions) {
        periodTransactions.filter { it.type == TransactionType.VARIABLE_SPENDING }
    }
    val variableTotal = remember(variableItems) { variableItems.sumOf { it.amountMad } }

    val donutSegments = remember(incomeTotal, fixedTotal, variableTotal, metric, strings, variableItems) {
        buildDonutSegments(
            incomeMad = incomeTotal,
            fixedMad = fixedTotal,
            variableMad = variableTotal,
            strings = strings,
            focusExpensesOnly = metric == ChartMetric.EXPENSES || metric == ChartMetric.SPENDING,
            variableItems = if (metric == ChartMetric.SPENDING) variableItems else emptyList(),
        )
    }

    var selectedPointIndex by remember(period, metric, points.size) {
        mutableIntStateOf((points.size - 1).coerceAtLeast(0))
    }
    var selectedDonutIndex by remember(donutSegments.size, metric) {
        mutableIntStateOf(0)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header + Period Switcher Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.chartSectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = strings.chartSubtitleTrend,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PeriodPill(
                    label = strings.periodMonth1,
                    selected = period == ChartPeriod.MONTH_1,
                    testTag = "period_1m_pill",
                    modifier = Modifier.weight(1f),
                    onClick = { onPeriodChange(ChartPeriod.MONTH_1) },
                )
                PeriodPill(
                    label = strings.periodMonth6,
                    selected = period == ChartPeriod.MONTH_6,
                    testTag = "period_6m_pill",
                    modifier = Modifier.weight(1f),
                    onClick = { onPeriodChange(ChartPeriod.MONTH_6) },
                )
                PeriodPill(
                    label = strings.periodYear1,
                    selected = period == ChartPeriod.YEAR_1,
                    testTag = "period_1y_pill",
                    modifier = Modifier.weight(1f),
                    onClick = { onPeriodChange(ChartPeriod.YEAR_1) },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Metric Filter Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    listOf(
                        Triple(ChartMetric.COMBINED, strings.metricCombined, AmberSavings),
                        Triple(ChartMetric.INCOME, strings.metricIncome, LimeIncome),
                        Triple(ChartMetric.EXPENSES, strings.metricExpenses, CoralExpense),
                        Triple(ChartMetric.SPENDING, strings.metricSpending, TealVariable),
                    ),
                ) { (m, label, color) ->
                    MetricFilterPill(
                        label = label,
                        accent = color,
                        selected = metric == m,
                        testTag = "metric_${m.name.lowercase()}_pill",
                        onClick = { onMetricChange(m) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Tooltip Summary Strip for selected curve bucket
            val activePoint = points.getOrNull(selectedPointIndex)
            if (activePoint != null) {
                ChartTooltipReadout(
                    point = activePoint,
                    metric = metric,
                    currency = currency,
                    strings = strings,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Smooth Trend Curve Canvas
            val hasData = points.any { it.incomeMad > 0 || it.expensesMad > 0 }
            if (hasData && points.size >= 2) {
                SmoothTrendCurveChart(
                    points = points,
                    metric = metric,
                    selectedIndex = selectedPointIndex,
                    onSelectIndex = { idx -> selectedPointIndex = idx },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val step = if (points.size > 7) 2 else 1
                    points.forEachIndexed { idx, pt ->
                        if (idx % step == 0 || idx == points.lastIndex) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = if (idx == selectedPointIndex) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (idx == selectedPointIndex) LimeIncome else TextTertiary,
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.chartNoData,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Donut Breakdown Section
            if (donutSegments.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.chartSubtitleBreakdown,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    val safeIdx = selectedDonutIndex.coerceIn(0, donutSegments.lastIndex)
                    val activeSeg = donutSegments[safeIdx]

                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(donutSegments) {
                                    detectTapGestures { offset ->
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        var angle = Math.toDegrees(
                                            kotlin.math.atan2(
                                                (offset.y - cy).toDouble(),
                                                (offset.x - cx).toDouble(),
                                            ),
                                        ) + 90.0
                                        if (angle < 0) angle += 360.0
                                        var cursor = 0.0
                                        donutSegments.forEachIndexed { idx, seg ->
                                            val sweep = (seg.percentage / 100.0) * 360.0
                                            if (angle in cursor..(cursor + sweep)) {
                                                selectedDonutIndex = idx
                                                return@detectTapGestures
                                            }
                                            cursor += sweep
                                        }
                                    }
                                },
                        ) {
                            val strokeW = 18.dp.toPx()
                            val inset = strokeW / 2f + 2.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            var startAngle = -90f
                            donutSegments.forEachIndexed { idx, seg ->
                                val sweep = (seg.percentage / 100f) * 360f
                                val gap = if (donutSegments.size > 1) 4f else 0f
                                drawArc(
                                    color = seg.color.copy(alpha = if (idx == safeIdx) 1f else 0.62f),
                                    startAngle = startAngle + gap / 2f,
                                    sweepAngle = (sweep - gap).coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (idx == safeIdx) strokeW + 3.dp.toPx() else strokeW,
                                        cap = StrokeCap.Round,
                                    ),
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${activeSeg.percentage.roundToInt()}%",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                ),
                                color = activeSeg.color,
                            )
                            Text(
                                text = formatMoney(activeSeg.amountMad, currency, compact = true),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                ),
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        donutSegments.forEachIndexed { idx, seg ->
                            val isAct = idx == safeIdx
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isAct) SurfaceContainerHigh else Color.Transparent)
                                    .clickable { selectedDonutIndex = idx }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(seg.color),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = seg.label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isAct) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = if (isAct) TextPrimary else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = "${seg.percentage.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (isAct) seg.color else TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodPill(
    label: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) SurfaceContainerHigh else Color.Transparent, tween(180), label = "pBg")
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, if (selected) LimeIncome.copy(alpha = 0.6f) else BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) LimeIncome else TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun MetricFilterPill(
    label: String,
    accent: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) accent else SurfaceContainerHigh,
        animationSpec = tween(180),
        label = "mBg",
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, if (selected) accent else BorderSubtle, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (selected) InkOnLime else accent),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) InkOnLime else TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ChartTooltipReadout(
    point: ChartPoint,
    metric: ChartMetric,
    currency: Currency,
    strings: FloussiStrings,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceContainerHigh,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = strings.chartTapHint,
                    tint = TextTertiary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = TextPrimary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (metric) {
                    ChartMetric.COMBINED -> {
                        TooltipValue(strings.metricIncome, point.incomeMad, LimeIncome, currency)
                        TooltipValue(strings.metricExpenses, point.expensesMad, CoralExpense, currency)
                    }
                    ChartMetric.INCOME -> {
                        TooltipValue(strings.metricIncome, point.incomeMad, LimeIncome, currency)
                        TooltipValue(strings.legendSavingsTitle, point.surplusMad, AmberSavings, currency)
                    }
                    ChartMetric.EXPENSES -> {
                        TooltipValue(strings.legendFixedTitle, point.fixedBillsMad, SkyFixed, currency)
                        TooltipValue(strings.legendVariableTitle, point.variableSpendingMad, TealVariable, currency)
                    }
                    ChartMetric.SPENDING -> {
                        val share = if (point.expensesMad > 0) {
                            ((point.variableSpendingMad / point.expensesMad) * 100.0).roundToInt()
                        } else 0
                        TooltipValue(strings.metricSpending, point.variableSpendingMad, TealVariable, currency)
                        Text(
                            text = "$share%",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TealVariable,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TooltipValue(
    label: String,
    amountMad: Double,
    color: Color,
    currency: Currency,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = formatMoney(amountMad, currency, compact = true),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun SmoothTrendCurveChart(
    points: List<ChartPoint>,
    metric: ChartMetric,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxValue = remember(points, metric) {
        val rawMax = when (metric) {
            ChartMetric.COMBINED -> points.maxOf { maxOf(it.incomeMad, it.expensesMad) }
            ChartMetric.INCOME -> points.maxOf { it.incomeMad }
            ChartMetric.EXPENSES -> points.maxOf { it.expensesMad }
            ChartMetric.SPENDING -> points.maxOf { it.variableSpendingMad }
        }
        (rawMax * 1.15).coerceAtLeast(100.0)
    }

    Canvas(
        modifier = modifier
            .pointerInput(points.size) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            }
            .pointerInput(points.size) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val idx = (fraction * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            },
    ) {
        val padTop = 12.dp.toPx()
        val padBottom = 10.dp.toPx()
        val padH = 6.dp.toPx()
        val chartW = size.width - padH * 2
        val chartH = size.height - padTop - padBottom

        // Horizontal dashed gridlines
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        for (i in 0..3) {
            val y = padTop + (chartH / 3f) * i
            drawLine(
                color = BorderSubtle,
                start = Offset(padH, y),
                end = Offset(size.width - padH, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash,
            )
        }

        fun xFor(idx: Int): Float =
            padH + (idx.toFloat() / (points.size - 1).coerceAtLeast(1).toFloat()) * chartW

        fun yFor(value: Double): Float =
            padTop + chartH - ((value / maxValue).coerceIn(0.0, 1.0).toFloat() * chartH)

        fun drawSeries(values: List<Double>, color: Color, fillArea: Boolean) {
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, v ->
                val x = xFor(idx)
                val y = yFor(v)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, padTop + chartH)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = xFor(idx - 1)
                    val prevY = yFor(values[idx - 1])
                    val cx = (prevX + x) / 2f
                    linePath.cubicTo(cx, prevY, cx, y, x, y)
                    fillPath.cubicTo(cx, prevY, cx, y, x, y)
                }
            }
            if (fillArea) {
                fillPath.lineTo(xFor(values.lastIndex), padTop + chartH)
                fillPath.close()
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(color.copy(alpha = 0.24f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartH,
                    ),
                )
            }
            drawPath(
                path = linePath,
                color = color,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Crosshair vertical line for selected bucket
        val safeIdx = selectedIndex.coerceIn(0, points.lastIndex)
        val crossX = xFor(safeIdx)
        drawLine(
            color = Color.White.copy(alpha = 0.22f),
            start = Offset(crossX, padTop),
            end = Offset(crossX, padTop + chartH),
            strokeWidth = 1.dp.toPx(),
            pathEffect = dash,
        )

        when (metric) {
            ChartMetric.COMBINED -> {
                drawSeries(points.map { it.expensesMad }, CoralExpense, fillArea = true)
                drawSeries(points.map { it.incomeMad }, LimeIncome, fillArea = true)
                drawCircle(LimeIncome, radius = 5.5.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].incomeMad)))
                drawCircle(Color(0xFF111113), radius = 2.8.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].incomeMad)))
                drawCircle(CoralExpense, radius = 5.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].expensesMad)))
            }
            ChartMetric.INCOME -> {
                drawSeries(points.map { it.incomeMad }, LimeIncome, fillArea = true)
                drawSeries(points.map { it.surplusMad }, AmberSavings, fillArea = false)
                drawCircle(LimeIncome, radius = 5.5.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].incomeMad)))
                drawCircle(Color(0xFF111113), radius = 2.8.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].incomeMad)))
            }
            ChartMetric.EXPENSES -> {
                drawSeries(points.map { it.expensesMad }, CoralExpense, fillArea = true)
                drawSeries(points.map { it.fixedBillsMad }, SkyFixed, fillArea = false)
                drawCircle(CoralExpense, radius = 5.5.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].expensesMad)))
                drawCircle(Color(0xFF111113), radius = 2.8.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].expensesMad)))
            }
            ChartMetric.SPENDING -> {
                drawSeries(points.map { it.variableSpendingMad }, TealVariable, fillArea = true)
                drawCircle(TealVariable, radius = 5.5.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].variableSpendingMad)))
                drawCircle(Color(0xFF111113), radius = 2.8.dp.toPx(), center = Offset(crossX, yFor(points[safeIdx].variableSpendingMad)))
            }
        }
    }
}

@Composable
fun ChartLegendGuideCard(
    strings: FloussiStrings,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = LimeIncome,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.legendTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            val items = listOf(
                Triple(LimeIncome, strings.legendIncomeTitle, strings.legendIncomeDesc),
                Triple(CoralExpense, strings.legendExpensesTitle, strings.legendExpensesDesc),
                Triple(AmberSavings, strings.legendSavingsTitle, strings.legendSavingsDesc),
                Triple(SkyFixed, strings.legendFixedTitle, strings.legendFixedDesc),
                Triple(TealVariable, strings.legendVariableTitle, strings.legendVariableDesc),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (color, title, desc) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainerHigh)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = strings.legendFormula,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = LimeIncome,
                )
            }
        }
    }
}
