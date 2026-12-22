package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Currency
import com.example.data.model.SavingRule
import com.example.data.model.SavingsGoal
import com.example.i18n.FloussiStrings
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.AmberSavingsSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.LimeIncomeSoft
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealVariable
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.formatMoney
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.roundToInt

fun localizedGoalTitle(goal: SavingsGoal, strings: FloussiStrings): String = when (goal.presetKey) {
    "emergency" -> strings.goalPresetEmergency
    "travel" -> strings.goalPresetTravel
    "tech" -> strings.goalPresetTech
    else -> goal.title
}

@Composable
fun SavingPlanSection(
    goals: List<SavingsGoal>,
    rules: List<SavingRule>,
    periodIncomeMad: Double,
    variableTxCount: Int,
    currency: Currency,
    strings: FloussiStrings,
    onAddGoalClick: () -> Unit,
    onContributeClick: (SavingsGoal) -> Unit,
    onDeleteGoalClick: (Long) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header + Add Goal
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.savingPlanTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
                Text(
                    text = strings.savingPlanSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(LimeIncome)
                    .clickable(onClick = onAddGoalClick)
                    .testTag("add_goal_button")
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = InkOnLime,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.addGoal,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = InkOnLime,
                        maxLines = 1,
                    )
                }
            }
        }

        // Goals List
        goals.forEach { goal ->
            SavingsGoalCard(
                goal = goal,
                currency = currency,
                strings = strings,
                onContribute = { onContributeClick(goal) },
                onDelete = { onDeleteGoalClick(goal.id) },
            )
        }

        // Monthly Contribution Simulator
        ContributionSimulatorCard(
            currency = currency,
            strings = strings,
        )

        // Automated Saving Rules
        AutomatedRulesCard(
            rules = rules,
            periodIncomeMad = periodIncomeMad,
            variableTxCount = variableTxCount,
            currency = currency,
            strings = strings,
            onToggleRule = onToggleRule,
        )
    }
}

@Composable
private fun SavingsGoalCard(
    goal: SavingsGoal,
    currency: Currency,
    strings: FloussiStrings,
    onContribute: () -> Unit,
    onDelete: () -> Unit,
) {
    val rawProgress = if (goal.targetMad > 0) (goal.savedMad / goal.targetMad).toFloat().coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(420),
        label = "goalProgress",
    )
    val accent = goal.accentKey.accentColor
    val remaining = (goal.targetMad - goal.savedMad).coerceAtLeast(0.0)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = localizedGoalTitle(goal, strings),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${goal.targetMonths} ${strings.monthsUnit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
                Text(
                    text = "${(rawProgress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(SurfaceContainerHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accent.copy(alpha = 0.8f), accent),
                            ),
                        ),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "${formatMoney(goal.savedMad, currency, compact = true)} / ${formatMoney(goal.targetMad, currency, compact = true)}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = TextPrimary,
                    )
                    if (remaining > 0) {
                        Text(
                            text = "-${formatMoney(remaining, currency, compact = true)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = TextTertiary,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .clickable(onClick = onContribute)
                            .testTag("contribute_goal_${goal.id}")
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.contribute,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_goal_${goal.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = strings.delete,
                            tint = CoralExpense.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributionSimulatorCard(
    currency: Currency,
    strings: FloussiStrings,
) {
    var monthlyMad by remember { mutableFloatStateOf(2500f) }
    var targetMad by remember { mutableFloatStateOf(50000f) }
    var annualYieldPct by remember { mutableFloatStateOf(3f) }

    val r = (annualYieldPct / 100.0) / 12.0
    val monthsNeeded = remember(monthlyMad, targetMad, annualYieldPct) {
        val m = monthlyMad.toDouble().coerceAtLeast(100.0)
        val t = targetMad.toDouble().coerceAtLeast(m)
        if (r <= 0.0001) {
            ceil(t / m).toInt().coerceIn(1, 240)
        } else {
            val valLn = ln((t * r / m) + 1.0) / ln(1.0 + r)
            ceil(valLn).toInt().coerceIn(1, 240)
        }
    }

    val curveSeries = remember(monthlyMad, annualYieldPct, monthsNeeded) {
        val steps = 8
        val stepMonth = (monthsNeeded.toDouble() / (steps - 1)).coerceAtLeast(1.0)
        (0 until steps).map { idx ->
            val n = (idx * stepMonth).coerceAtMost(monthsNeeded.toDouble())
            if (r <= 0.0001) {
                monthlyMad * n
            } else {
                monthlyMad * ((Math.pow(1.0 + r, n) - 1.0) / r)
            }
        }
    }
    val projectedTotal = curveSeries.lastOrNull() ?: targetMad.toDouble()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberSavingsSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = AmberSavings,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.simulatorTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = strings.simulatorSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Result Summary Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceContainerHigh)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = strings.estimatedTimeline,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = "$monthsNeeded ${strings.monthsUnit}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = LimeIncome,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.projectedTotal,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = formatMoney(projectedTotal, currency, compact = true),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = AmberSavings,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mini Compounding Growth Curve
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            ) {
                val maxV = curveSeries.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
                val padV = 8.dp.toPx()
                val h = size.height - padV * 2
                val line = Path()
                val fill = Path()
                curveSeries.forEachIndexed { idx, v ->
                    val x = (idx.toFloat() / (curveSeries.size - 1).coerceAtLeast(1)) * size.width
                    val y = padV + h - ((v / maxV).toFloat() * h)
                    if (idx == 0) {
                        line.moveTo(x, y)
                        fill.moveTo(x, size.height)
                        fill.lineTo(x, y)
                    } else {
                        val px = ((idx - 1).toFloat() / (curveSeries.size - 1)) * size.width
                        val py = padV + h - ((curveSeries[idx - 1] / maxV).toFloat() * h)
                        val cx = (px + x) / 2f
                        line.cubicTo(cx, py, cx, y, x, y)
                        fill.cubicTo(cx, py, cx, y, x, y)
                    }
                }
                fill.lineTo(size.width, size.height)
                fill.close()
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        colors = listOf(AmberSavings.copy(alpha = 0.28f), Color.Transparent),
                    ),
                )
                drawPath(
                    path = line,
                    color = AmberSavings,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = LimeIncome,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width - 4.dp.toPx(), padV),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            SimulatorSliderRow(
                label = strings.monthlyContribution,
                valueText = formatMoney(monthlyMad.toDouble(), currency, compact = true),
                value = monthlyMad,
                range = 300f..15000f,
                accent = LimeIncome,
                onValueChange = { monthlyMad = it },
            )
            SimulatorSliderRow(
                label = strings.targetGoalAmount,
                valueText = formatMoney(targetMad.toDouble(), currency, compact = true),
                value = targetMad,
                range = 5000f..250000f,
                accent = AmberSavings,
                onValueChange = { targetMad = it },
            )
            SimulatorSliderRow(
                label = strings.expectedReturn,
                valueText = "${annualYieldPct.roundToInt()}%",
                value = annualYieldPct,
                range = 0f..12f,
                accent = TealVariable,
                onValueChange = { annualYieldPct = it },
            )
        }
    }
}

@Composable
private fun SimulatorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = SurfaceContainerHigh,
            ),
        )
    }
}

@Composable
private fun AutomatedRulesCard(
    rules: List<SavingRule>,
    periodIncomeMad: Double,
    variableTxCount: Int,
    currency: Currency,
    strings: FloussiStrings,
    onToggleRule: (Long, Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(LimeIncomeSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoMode,
                        contentDescription = null,
                        tint = LimeIncome,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.rulesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = strings.rulesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rules.forEach { rule ->
                    val (title, desc, estImpactMad) = when (rule.ruleKey) {
                        "pct_20" -> Triple(
                            strings.rule20PercentTitle,
                            strings.rule20PercentDesc,
                            (periodIncomeMad * 0.20).coerceAtLeast(0.0),
                        )
                        "round_up" -> Triple(
                            strings.ruleRoundUpTitle,
                            strings.ruleRoundUpDesc,
                            (variableTxCount.coerceAtLeast(4) * 5.0),
                        )
                        else -> Triple(
                            strings.rulePayFirstTitle,
                            strings.rulePayFirstDesc,
                            rule.percentageOrAmount,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceContainerHigh)
                            .border(
                                1.dp,
                                if (rule.isEnabled) LimeIncome.copy(alpha = 0.4f) else BorderSubtle,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                            )
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${strings.ruleImpactPerMonth}: ${formatMoney(estImpactMad, currency, compact = true)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (rule.isEnabled) LimeIncome else TextTertiary,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = rule.isEnabled,
                            onCheckedChange = { onToggleRule(rule.id, it) },
                            modifier = Modifier.testTag("toggle_rule_${rule.ruleKey}"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = InkOnLime,
                                checkedTrackColor = LimeIncome,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SurfaceElevated,
                            ),
                        )
                    }
                }
            }
        }
    }
}
