package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Account
import com.example.data.model.AppLanguage
import com.example.data.model.Currency
import com.example.data.model.EntryCategory
import com.example.data.model.FinanceTransaction
import com.example.data.model.SavingTip
import com.example.data.model.TipSeverity
import com.example.data.model.TransactionType
import com.example.i18n.FloussiStrings
import com.example.i18n.categoryLabel
import com.example.ui.EntriesTab
import com.example.ui.theme.AmberSavings
import com.example.ui.theme.AmberSavingsSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralExpense
import com.example.ui.theme.CoralExpenseSoft
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.LimeIncomeSoft
import com.example.ui.theme.SkyFixed
import com.example.ui.theme.SkyFixedSoft
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TealVariable
import com.example.ui.theme.TealVariableSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.formatMoney
import com.example.util.formatShortDate

fun categoryIcon(category: EntryCategory): ImageVector = when (category) {
    EntryCategory.SALARY -> Icons.Rounded.Payments
    EntryCategory.FREELANCE -> Icons.Rounded.Work
    EntryCategory.BONUS -> Icons.AutoMirrored.Rounded.TrendingUp
    EntryCategory.INVESTMENT -> Icons.AutoMirrored.Rounded.TrendingUp
    EntryCategory.RENT -> Icons.Rounded.Home
    EntryCategory.WATER -> Icons.Rounded.WaterDrop
    EntryCategory.ELECTRICITY -> Icons.Rounded.Bolt
    EntryCategory.INTERNET -> Icons.Rounded.Wifi
    EntryCategory.SUBSCRIPTIONS -> Icons.Rounded.Subscriptions
    EntryCategory.GROCERIES -> Icons.Rounded.ShoppingCart
    EntryCategory.DINING -> Icons.Rounded.Restaurant
    EntryCategory.TRANSPORT -> Icons.Rounded.DirectionsBus
    EntryCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    EntryCategory.HEALTH -> Icons.Rounded.LocalHospital
    EntryCategory.ENTERTAINMENT -> Icons.Rounded.Movie
    EntryCategory.OTHER_EXPENSE -> Icons.Rounded.ReceiptLong
}

@Composable
fun InputsAndFixedPaymentsHeader(
    selectedTab: EntriesTab,
    strings: FloussiStrings,
    onTabSelected: (EntriesTab) -> Unit,
    onAddEntryClick: () -> Unit,
    onScanReceiptClick: () -> Unit,
    onPresetBillClick: (EntryCategory, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = strings.inputsSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
        Text(
            text = strings.inputsSectionSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Primary Actions: Add Entry + AI Scan Receipt
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LimeIncome)
                    .clickable(onClick = onAddEntryClick)
                    .testTag("add_entry_button")
                    .padding(vertical = 13.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = InkOnLime,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.addEntry,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkOnLime,
                        maxLines = 1,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(SurfaceContainerHigh, Color(0xFF1F2A1A)),
                        ),
                    )
                    .border(1.dp, LimeIncome.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onScanReceiptClick)
                    .testTag("scan_receipt_cta_button")
                    .padding(vertical = 13.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = LimeIncome,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.scanReceipt,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = LimeIncome,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Fixed Bill Presets
        Text(
            text = strings.fixedBillPresetsLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        val presets = listOf(
            EntryCategory.RENT to strings.presetRent,
            EntryCategory.WATER to strings.presetWater,
            EntryCategory.ELECTRICITY to strings.presetElectricity,
            EntryCategory.INTERNET to strings.presetInternet,
            EntryCategory.SUBSCRIPTIONS to strings.presetSubscriptions,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets, key = { it.first.name }) { (cat, label) ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(SurfaceElevated)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                        .clickable { onPresetBillClick(cat, label) }
                        .testTag("preset_bill_${cat.name.lowercase()}")
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = categoryIcon(cat),
                            contentDescription = null,
                            tint = SkyFixed,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filter Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                EntriesTab.ALL to strings.tabAll,
                EntriesTab.FIXED_BILLS to strings.tabFixedBills,
                EntriesTab.INCOME to strings.tabIncome,
                EntriesTab.SPENDING to strings.tabSpending,
            ).forEach { (tab, label) ->
                val active = selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) SurfaceContainerHigh else Color.Transparent)
                        .border(
                            1.dp,
                            if (active) BorderSubtle else Color.Transparent,
                            RoundedCornerShape(12.dp),
                        )
                        .clickable { onTabSelected(tab) }
                        .testTag("entries_tab_${tab.name.lowercase()}")
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: FinanceTransaction,
    accountName: String,
    currency: Currency,
    language: AppLanguage,
    strings: FloussiStrings,
    onTogglePaid: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = when (tx.type) {
        TransactionType.INCOME -> LimeIncome
        TransactionType.FIXED_BILL -> SkyFixed
        TransactionType.VARIABLE_SPENDING -> TealVariable
    }
    val softBg = when (tx.type) {
        TransactionType.INCOME -> LimeIncomeSoft
        TransactionType.FIXED_BILL -> SkyFixedSoft
        TransactionType.VARIABLE_SPENDING -> TealVariableSoft
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(softBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = categoryIcon(tx.category),
                        contentDescription = strings.categoryLabel(tx.category),
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = tx.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (tx.receiptScanned) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(LimeIncomeSoft)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = strings.receiptScannedTag,
                                        tint = LimeIncome,
                                        modifier = Modifier.size(10.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = strings.receiptScannedTag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = LimeIncome,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(strings.categoryLabel(tx.category))
                            append(" · ")
                            append(accountName)
                            append(" · ")
                            append(formatShortDate(tx.dateMillis, language))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    val amountColor = if (tx.type == TransactionType.INCOME) LimeIncome else CoralExpense
                    val signedVal = if (tx.type == TransactionType.INCOME) tx.amountMad else -tx.amountMad
                    Text(
                        text = formatMoney(signedVal, currency, showSign = tx.type == TransactionType.INCOME),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = amountColor,
                        maxLines = 1,
                    )
                    if (tx.dueDay != null && tx.type == TransactionType.FIXED_BILL) {
                        Text(
                            text = "${strings.dueDayPrefix} ${tx.dueDay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer actions row with 48.dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (tx.type == TransactionType.FIXED_BILL) {
                    val statusColor = if (tx.isPaid) LimeIncome else AmberSavings
                    val statusBg = if (tx.isPaid) LimeIncomeSoft else AmberSavingsSoft
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(statusBg)
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .clickable(onClick = onTogglePaid)
                            .testTag("toggle_paid_${tx.id}")
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (tx.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (tx.isPaid) strings.statusPaid else strings.statusUnpaid,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                            )
                        }
                    }
                } else if (tx.notes.isNotBlank()) {
                    Text(
                        text = tx.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_tx_${tx.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = strings.edit,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_tx_${tx.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = strings.delete,
                            tint = CoralExpense.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyEntriesCard(
    strings: FloussiStrings,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.emptyEntriesTitle,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.emptyEntriesDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(LimeIncome)
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(
                    text = strings.addEntry,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkOnLime,
                )
            }
        }
    }
}

@Composable
fun SmartSavingTipsFooter(
    tips: List<SavingTip>,
    strings: FloussiStrings,
    modifier: Modifier = Modifier,
) {
    if (tips.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(AmberSavingsSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = AmberSavings,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.savingTipsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = strings.savingTipsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                tips.forEach { tip ->
                    val (accent, soft, icon) = when (tip.severity) {
                        TipSeverity.POSITIVE -> Triple(LimeIncome, LimeIncomeSoft, Icons.Rounded.CheckCircle)
                        TipSeverity.WARNING -> Triple(CoralExpense, CoralExpenseSoft, Icons.Rounded.Warning)
                        TipSeverity.INFO -> Triple(SkyFixed, SkyFixedSoft, Icons.Rounded.Lightbulb)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceContainerHigh)
                            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(soft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = tip.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(soft)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = tip.metricBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = accent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tip.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}
