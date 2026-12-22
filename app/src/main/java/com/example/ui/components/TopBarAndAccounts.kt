package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.AccountSummary
import com.example.data.model.AccountThemeKey
import com.example.data.model.AppLanguage
import com.example.data.model.AppMode
import com.example.data.model.Currency
import com.example.i18n.FloussiStrings
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.BorderStrong
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.formatMoney

fun localizedAccountTitle(account: Account, strings: FloussiStrings): String = when (account.presetKey) {
    "bank" -> strings.cardPresetBank
    "cash" -> strings.cardPresetCash
    "vault" -> strings.cardPresetVault
    "business" -> strings.cardPresetBusiness
    else -> account.name
}

@Composable
fun FloussiTopHeader(
    language: AppLanguage,
    currency: Currency,
    strings: FloussiStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (Currency) -> Unit,
    onOpenDataModal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand Identity
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(LimeIncome, Color(0xFF34D399)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShowChart,
                    contentDescription = strings.appName,
                    tint = InkOnLime,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }

        // Instant Language + Currency + Data Backup Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompactCyclePill(
                text = language.code,
                accentColor = LimeIncome,
                testTag = "language_switcher_button",
                contentDescription = "Switch language",
                onClick = {
                    val next = when (language) {
                        AppLanguage.EN -> AppLanguage.FR
                        AppLanguage.FR -> AppLanguage.AR
                        AppLanguage.AR -> AppLanguage.EN
                    }
                    onLanguageChange(next)
                },
            )
            CompactCyclePill(
                text = currency.code,
                accentColor = AmberSavings,
                testTag = "currency_switcher_button",
                contentDescription = "Switch currency",
                onClick = {
                    val next = when (currency) {
                        Currency.MAD -> Currency.USD
                        Currency.USD -> Currency.EUR
                        Currency.EUR -> Currency.MAD
                    }
                    onCurrencyChange(next)
                },
            )
            IconButton(
                onClick = onOpenDataModal,
                modifier = Modifier.testTag("data_backup_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudUpload,
                    contentDescription = strings.dataBackup,
                    tint = TextSecondary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun CompactCyclePill(
    text: String,
    accentColor: Color,
    testTag: String,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(SurfaceElevated)
            .border(1.dp, BorderSubtle, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ModeSegmentedControl(
    selectedMode: AppMode,
    strings: FloussiStrings,
    onModeChange: (AppMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(50),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
        ) {
            SegmentPillItem(
                label = strings.modeAnalysis,
                selected = selectedMode == AppMode.ANALYSIS,
                icon = Icons.Rounded.ShowChart,
                testTag = "mode_analysis_tab",
                modifier = Modifier.weight(1f),
                onClick = { onModeChange(AppMode.ANALYSIS) },
            )
            SegmentPillItem(
                label = strings.modeSavingPlan,
                selected = selectedMode == AppMode.SAVING_PLAN,
                icon = Icons.Rounded.Savings,
                testTag = "mode_saving_plan_tab",
                modifier = Modifier.weight(1f),
                onClick = { onModeChange(AppMode.SAVING_PLAN) },
            )
        }
    }
}

@Composable
private fun SegmentPillItem(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) LimeIncome else Color.Transparent,
        animationSpec = tween(220),
        label = "segmentBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) InkOnLime else TextSecondary,
        animationSpec = tween(220),
        label = "segmentContent",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 11.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun NetBalanceHero(
    totalBalanceMad: Double,
    periodIncomeMad: Double,
    periodExpensesMad: Double,
    periodSurplusMad: Double,
    currency: Currency,
    selectedAccountName: String?,
    strings: FloussiStrings,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (selectedAccountName != null) {
                        "${strings.netBalance} · $selectedAccountName"
                    } else {
                        strings.totalBalanceAll
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectedAccountName != null) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceContainerHigh)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                        .clickable(onClick = onClearFilter)
                        .testTag("clear_account_filter_button")
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = strings.showAllAccounts,
                            style = MaterialTheme.typography.labelSmall,
                            color = LimeIncome,
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.showAllAccounts,
                            tint = LimeIncome,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatMoney(totalBalanceMad, currency),
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
            ),
            color = TextPrimary,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiniKpiPill(
                label = strings.summaryIncome,
                value = formatMoney(periodIncomeMad, currency, compact = true, showSign = true),
                accent = LimeIncome,
                modifier = Modifier.weight(1f),
            )
            MiniKpiPill(
                label = strings.summaryExpenses,
                value = formatMoney(-periodExpensesMad, currency, compact = true),
                accent = CoralExpense,
                modifier = Modifier.weight(1f),
            )
            MiniKpiPill(
                label = strings.summarySurplus,
                value = formatMoney(periodSurplusMad, currency, compact = true, showSign = true),
                accent = AmberSavings,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MiniKpiPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AccountsCarousel(
    summaries: List<AccountSummary>,
    selectedAccountId: Long?,
    currency: Currency,
    strings: FloussiStrings,
    onSelectAccount: (Long) -> Unit,
    onQuickAddForAccount: (Long) -> Unit,
    onAddAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = strings.accountsTitle,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = "${summaries.size}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = TextTertiary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(summaries, key = { it.account.id }) { summary ->
                val isSelected = selectedAccountId == summary.account.id
                PaymentAccountCard(
                    summary = summary,
                    isSelected = isSelected,
                    currency = currency,
                    strings = strings,
                    onClick = { onSelectAccount(summary.account.id) },
                    onQuickAdd = { onQuickAddForAccount(summary.account.id) },
                )
            }
            item(key = "add_account_card") {
                AddAccountCard(
                    label = strings.addAccount,
                    onClick = onAddAccountClick,
                )
            }
        }
    }
}

@Composable
private fun PaymentAccountCard(
    summary: AccountSummary,
    isSelected: Boolean,
    currency: Currency,
    strings: FloussiStrings,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
) {
    val account = summary.account
    val theme = account.themeKey
    val borderColor = if (isSelected) theme.accentColor else BorderSubtle
    val borderWidth = if (isSelected) 1.8.dp else 1.dp
    val icon = when (theme) {
        AccountThemeKey.BANK -> Icons.Rounded.AccountBalance
        AccountThemeKey.CASH -> Icons.Rounded.Wallet
        AccountThemeKey.VAULT -> Icons.Rounded.Savings
        AccountThemeKey.BUSINESS -> Icons.Rounded.BusinessCenter
        AccountThemeKey.CORAL -> Icons.Rounded.Wallet
    }

    Box(
        modifier = Modifier
            .width(232.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(theme.startColor, theme.endColor),
                ),
            )
            .border(borderWidth, borderColor, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("account_card_${account.id}"),
    ) {
        // Subtle decorative fintech glow arcs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = theme.accentColor.copy(alpha = 0.08f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.08f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = size.height * 0.45f,
                center = Offset(size.width * 0.1f, size.height * 0.95f),
            )
            // Subtle EMV chip glyph
            val chipLeft = 18.dp.toPx()
            val chipTop = 58.dp.toPx()
            val chipW = 28.dp.toPx()
            val chipH = 20.dp.toPx()
            drawRoundRect(
                color = theme.accentColor.copy(alpha = 0.45f),
                topLeft = Offset(chipLeft, chipTop),
                size = Size(chipW, chipH),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawLine(
                color = theme.accentColor.copy(alpha = 0.35f),
                start = Offset(chipLeft + chipW * 0.35f, chipTop),
                end = Offset(chipLeft + chipW * 0.35f, chipTop + chipH),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = theme.accentColor.copy(alpha = 0.35f),
                start = Offset(chipLeft, chipTop + chipH * 0.5f),
                end = Offset(chipLeft + chipW, chipTop + chipH * 0.5f),
                strokeWidth = 1.dp.toPx(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = theme.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = localizedAccountTitle(account, strings),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.filteredBy,
                            tint = theme.accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onQuickAdd,
                    modifier = Modifier.testTag("account_quick_add_${account.id}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.quickAdd,
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column {
                Text(
                    text = "•••• ${account.lastFour}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        letterSpacing = 1.6.sp,
                    ),
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatMoney(summary.liveBalanceMad, currency),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currency.code,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            color = theme.accentColor,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddAccountCard(
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(124.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianBg)
            .border(1.dp, BorderStrong, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("add_account_card_button"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = label,
                    tint = LimeIncome,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}
