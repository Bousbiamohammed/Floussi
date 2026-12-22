package com.example.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppMode
import com.example.data.model.EntryCategory
import com.example.data.model.SavingsGoal
import com.example.data.model.TransactionType
import com.example.i18n.stringsFor
import com.example.ui.components.AccountsCarousel
import com.example.ui.components.AddAccountDialog
import com.example.ui.components.AddGoalDialog
import com.example.ui.components.ChartLegendGuideCard
import com.example.ui.components.ContributeGoalDialog
import com.example.ui.components.DataBackupDialog
import com.example.ui.components.EmptyEntriesCard
import com.example.ui.components.FloussiTopHeader
import com.example.ui.components.InputsAndFixedPaymentsHeader
import com.example.ui.components.InteractiveAnalyticsCard
import com.example.ui.components.ModeSegmentedControl
import com.example.ui.components.NetBalanceHero
import com.example.ui.components.SavingPlanSection
import com.example.ui.components.SmartSavingTipsFooter
import com.example.ui.components.TransactionDraft
import com.example.ui.components.TransactionEntryBottomSheet
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.localizedAccountTitle
import com.example.ui.theme.FloussiTheme
import com.example.ui.theme.InkOnLime
import com.example.ui.theme.LimeIncome
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.TextPrimary
import com.example.util.computeSmartSavingTips
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun createTempReceiptUri(context: Context): Uri {
    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val name = "receipt_${System.currentTimeMillis()}.jpg"
    val file = File(dir, name)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@Composable
fun FloussiApp(viewModel: FloussiViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scanState by viewModel.receiptScanState.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { stringsFor(uiState.language) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Modal & Launcher State
    var activeDraft by remember { mutableStateOf<TransactionDraft?>(null) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var contributeTarget by remember { mutableStateOf<SavingsGoal?>(null) }
    var showDataDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraWarning by remember { mutableStateOf<String?>(null) }

    // Return to Analysis tab on Back press while in Saving Plan
    BackHandler(enabled = uiState.mode == AppMode.SAVING_PLAN) {
        viewModel.setMode(AppMode.ANALYSIS)
    }

    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.consumeSnackbar()
        }
    }

    // Camera capture launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            cameraWarning = null
            if (activeDraft == null) {
                activeDraft = TransactionDraft(
                    initialAccountId = uiState.selectedAccountId ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                )
            }
            viewModel.scanReceiptFromUri(context, uri)
        }
    }

    // Runtime CAMERA permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraWarning = null
            val uri = createTempReceiptUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraWarning = strings.cameraPermissionDenied
        }
    }

    // Zero-permission Photo Picker launcher for receipt upload
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            cameraWarning = null
            if (activeDraft == null) {
                activeDraft = TransactionDraft(
                    initialAccountId = uiState.selectedAccountId ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                )
            }
            viewModel.scanReceiptFromUri(context, uri)
        }
    }

    // SAF JSON Export
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.exportJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                if (ok) viewModel.showMessage(strings.exportSuccess)
            }
        }
    }

    // SAF CSV Export
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.exportCsv()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                if (ok) viewModel.showMessage(strings.exportSuccess)
            }
        }
    }

    // SAF JSON Import
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                            it.readText()
                        }
                    }.getOrNull()
                }
                if (content != null) {
                    viewModel.importJson(content, strings.importSuccess, strings.importError)
                } else {
                    viewModel.showMessage(strings.importError)
                }
            }
        }
    }

    fun launchCameraScan() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            cameraWarning = null
            val uri = createTempReceiptUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchPhotoScan() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    FloussiTheme(isRtl = uiState.language.isRtl) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            containerColor = ObsidianBg,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        containerColor = SurfaceContainerHigh,
                        contentColor = TextPrimary,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            },
            floatingActionButton = {
                if (uiState.mode == AppMode.ANALYSIS) {
                    FloatingActionButton(
                        onClick = {
                            cameraWarning = null
                            viewModel.clearReceiptScanState()
                            activeDraft = TransactionDraft(
                                initialAccountId = uiState.selectedAccountId
                                    ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                            )
                        },
                        containerColor = LimeIncome,
                        contentColor = InkOnLime,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("fab_scan_or_add"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = strings.scanReceipt,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
        ) { innerPadding ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = LimeIncome)
                }
            } else {
                val accountMap = remember(uiState.accounts, strings) {
                    uiState.accounts.associate { it.id to localizedAccountTitle(it, strings) }
                }
                val selectedAccountName = uiState.selectedAccountId?.let { accountMap[it] }

                val displayedEntries = remember(uiState.filteredTransactions, uiState.entriesTab) {
                    when (uiState.entriesTab) {
                        EntriesTab.ALL -> uiState.filteredTransactions.take(24)
                        EntriesTab.FIXED_BILLS -> uiState.filteredTransactions.filter { it.type == TransactionType.FIXED_BILL }
                        EntriesTab.INCOME -> uiState.filteredTransactions.filter { it.type == TransactionType.INCOME }.take(20)
                        EntriesTab.SPENDING -> uiState.filteredTransactions.filter { it.type == TransactionType.VARIABLE_SPENDING }.take(20)
                    }
                }

                val savingTips = remember(
                    uiState.periodTransactions,
                    uiState.allTransactions,
                    uiState.currency,
                    strings,
                ) {
                    computeSmartSavingTips(
                        periodTransactions = uiState.periodTransactions,
                        allFixedBills = uiState.allTransactions.filter { it.type == TransactionType.FIXED_BILL },
                        currency = uiState.currency,
                        strings = strings,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        // Top bar + Segmented Mode Switcher always accessible
                        FloussiTopHeader(
                            language = uiState.language,
                            currency = uiState.currency,
                            strings = strings,
                            onLanguageChange = viewModel::setLanguage,
                            onCurrencyChange = viewModel::setCurrency,
                            onOpenDataModal = { showDataDialog = true },
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        ModeSegmentedControl(
                            selectedMode = uiState.mode,
                            strings = strings,
                            onModeChange = viewModel::setMode,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AnimatedContent(
                            targetState = uiState.mode,
                            transitionSpec = {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                            },
                            label = "modeSwitch",
                            modifier = Modifier.weight(1f),
                        ) { activeMode ->
                            when (activeMode) {
                                AppMode.ANALYSIS -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 96.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        item(key = "net_balance_hero") {
                                            NetBalanceHero(
                                                totalBalanceMad = uiState.totalNetBalanceMad,
                                                periodIncomeMad = uiState.periodIncomeMad,
                                                periodExpensesMad = uiState.periodExpensesMad,
                                                periodSurplusMad = uiState.periodSurplusMad,
                                                currency = uiState.currency,
                                                selectedAccountName = selectedAccountName,
                                                strings = strings,
                                                onClearFilter = { viewModel.selectAccountFilter(null) },
                                            )
                                        }

                                        item(key = "accounts_carousel") {
                                            AccountsCarousel(
                                                summaries = uiState.accountSummaries,
                                                selectedAccountId = uiState.selectedAccountId,
                                                currency = uiState.currency,
                                                strings = strings,
                                                onSelectAccount = viewModel::selectAccountFilter,
                                                onQuickAddForAccount = { accId ->
                                                    cameraWarning = null
                                                    viewModel.clearReceiptScanState()
                                                    activeDraft = TransactionDraft(initialAccountId = accId)
                                                },
                                                onAddAccountClick = { showAddAccountDialog = true },
                                            )
                                        }

                                        item(key = "analytics_charts") {
                                            InteractiveAnalyticsCard(
                                                periodTransactions = uiState.periodTransactions,
                                                period = uiState.chartPeriod,
                                                metric = uiState.chartMetric,
                                                currency = uiState.currency,
                                                strings = strings,
                                                onPeriodChange = viewModel::setChartPeriod,
                                                onMetricChange = viewModel::setChartMetric,
                                            )
                                        }

                                        item(key = "chart_legend_guide") {
                                            ChartLegendGuideCard(strings = strings)
                                        }

                                        item(key = "inputs_header") {
                                            InputsAndFixedPaymentsHeader(
                                                selectedTab = uiState.entriesTab,
                                                strings = strings,
                                                onTabSelected = viewModel::setEntriesTab,
                                                onAddEntryClick = {
                                                    cameraWarning = null
                                                    viewModel.clearReceiptScanState()
                                                    activeDraft = TransactionDraft(
                                                        initialAccountId = uiState.selectedAccountId
                                                            ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                                                    )
                                                },
                                                onScanReceiptClick = {
                                                    cameraWarning = null
                                                    viewModel.clearReceiptScanState()
                                                    activeDraft = TransactionDraft(
                                                        initialAccountId = uiState.selectedAccountId
                                                            ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                                                    )
                                                    launchPhotoScan()
                                                },
                                                onPresetBillClick = { cat, label ->
                                                    cameraWarning = null
                                                    viewModel.clearReceiptScanState()
                                                    activeDraft = TransactionDraft(
                                                        initialAccountId = uiState.selectedAccountId
                                                            ?: uiState.accounts.firstOrNull()?.id ?: 1L,
                                                        initialTitle = label,
                                                        initialType = TransactionType.FIXED_BILL,
                                                        initialCategory = cat,
                                                        initialIsPaid = false,
                                                        initialDueDay = "1",
                                                    )
                                                },
                                            )
                                        }

                                        if (displayedEntries.isEmpty()) {
                                            item(key = "empty_entries") {
                                                EmptyEntriesCard(
                                                    strings = strings,
                                                    onAddClick = {
                                                        viewModel.clearReceiptScanState()
                                                        activeDraft = TransactionDraft(
                                                            initialAccountId = uiState.accounts.firstOrNull()?.id ?: 1L,
                                                        )
                                                    },
                                                )
                                            }
                                        } else {
                                            items(displayedEntries, key = { it.id }) { tx ->
                                                TransactionRowCard(
                                                    tx = tx,
                                                    accountName = accountMap[tx.accountId].orEmpty(),
                                                    currency = uiState.currency,
                                                    language = uiState.language,
                                                    strings = strings,
                                                    onTogglePaid = {
                                                        viewModel.toggleTransactionPaid(tx.id, !tx.isPaid)
                                                    },
                                                    onEdit = {
                                                        cameraWarning = null
                                                        viewModel.clearReceiptScanState()
                                                        val displayAmt = uiState.currency.fromMad(tx.amountMad)
                                                        activeDraft = TransactionDraft(
                                                            editingId = tx.id,
                                                            initialAccountId = tx.accountId,
                                                            initialTitle = tx.title,
                                                            initialAmountDisplay = String.format(Locale.US, "%.2f", displayAmt)
                                                                .trimEnd('0').trimEnd('.'),
                                                            initialType = tx.type,
                                                            initialCategory = tx.category,
                                                            initialDateMillis = tx.dateMillis,
                                                            initialIsPaid = tx.isPaid,
                                                            initialDueDay = (tx.dueDay ?: 1).toString(),
                                                            initialNotes = tx.notes,
                                                            initialReceiptScanned = tx.receiptScanned,
                                                        )
                                                    },
                                                    onDelete = { viewModel.deleteTransaction(tx.id) },
                                                )
                                            }
                                        }

                                        item(key = "smart_saving_tips") {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            SmartSavingTipsFooter(
                                                tips = savingTips,
                                                strings = strings,
                                            )
                                        }
                                    }
                                }

                                AppMode.SAVING_PLAN -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 48.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        item(key = "saving_plan_content") {
                                            val variableCount = uiState.periodTransactions.count {
                                                it.type == TransactionType.VARIABLE_SPENDING
                                            }
                                            SavingPlanSection(
                                                goals = uiState.goals,
                                                rules = uiState.rules,
                                                periodIncomeMad = uiState.periodIncomeMad,
                                                variableTxCount = variableCount,
                                                currency = uiState.currency,
                                                strings = strings,
                                                onAddGoalClick = { showAddGoalDialog = true },
                                                onContributeClick = { goal -> contributeTarget = goal },
                                                onDeleteGoalClick = viewModel::deleteGoal,
                                                onToggleRule = viewModel::toggleRule,
                                            )
                                        }
                                        item(key = "saving_plan_tips") {
                                            SmartSavingTipsFooter(
                                                tips = savingTips,
                                                strings = strings,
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

        // Modals & Bottom Sheets
        activeDraft?.let { draft ->
            TransactionEntryBottomSheet(
                draft = draft,
                accounts = uiState.accounts,
                currency = uiState.currency,
                strings = strings,
                scanState = scanState,
                cameraWarning = cameraWarning,
                onScanCameraClick = { launchCameraScan() },
                onScanUploadClick = { launchPhotoScan() },
                onDismissError = { viewModel.clearReceiptScanState() },
                onSave = { id, accId, title, amtDisplay, type, cat, dateMs, isPaid, dueDay, notes, scanned ->
                    viewModel.upsertTransaction(
                        id = id,
                        accountId = accId,
                        title = title,
                        amountDisplay = amtDisplay,
                        type = type,
                        category = cat,
                        dateMillis = dateMs,
                        isPaid = isPaid,
                        dueDay = dueDay,
                        notes = notes,
                        receiptScanned = scanned,
                    )
                    viewModel.clearReceiptScanState()
                    activeDraft = null
                },
                onDismiss = {
                    viewModel.clearReceiptScanState()
                    cameraWarning = null
                    activeDraft = null
                },
            )
        }

        if (showAddAccountDialog) {
            AddAccountDialog(
                currency = uiState.currency,
                strings = strings,
                onSave = { name, lastFour, balance, theme ->
                    viewModel.addAccount(name, lastFour, balance, theme)
                    showAddAccountDialog = false
                },
                onDismiss = { showAddAccountDialog = false },
            )
        }

        if (showAddGoalDialog) {
            AddGoalDialog(
                currency = uiState.currency,
                strings = strings,
                onSave = { title, target, saved, months, accent ->
                    viewModel.addGoal(title, target, saved, months, accent)
                    showAddGoalDialog = false
                },
                onDismiss = { showAddGoalDialog = false },
            )
        }

        contributeTarget?.let { goal ->
            ContributeGoalDialog(
                goal = goal,
                currency = uiState.currency,
                strings = strings,
                onConfirm = { amtDisplay ->
                    viewModel.contributeToGoal(goal.id, amtDisplay)
                    contributeTarget = null
                },
                onDismiss = { contributeTarget = null },
            )
        }

        if (showDataDialog) {
            val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            DataBackupDialog(
                strings = strings,
                onExportJson = {
                    showDataDialog = false
                    exportJsonLauncher.launch("floussi_backup_$stamp.json")
                },
                onExportCsv = {
                    showDataDialog = false
                    exportCsvLauncher.launch("floussi_transactions_$stamp.csv")
                },
                onImportJson = {
                    showDataDialog = false
                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onResetSample = {
                    showDataDialog = false
                    viewModel.resetToSampleData()
                },
                onDismiss = { showDataDialog = false },
            )
        }
    }
}
