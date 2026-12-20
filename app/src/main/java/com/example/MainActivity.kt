package com.example

import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppLanguage
import com.example.data.model.LocalLocationCatalog
import com.example.ui.common.AppUiTokens
import com.example.ui.common.FormatUtils
import com.example.ui.common.LucideIcons
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalNumberFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.navigation.CarCareDialogHost
import com.example.ui.navigation.dismissActiveSubWindow
import com.example.ui.navigation.rememberCarCareDialogHostState
import com.example.ui.navigation.rememberHasActiveSubDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FuelScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.carCareColors
import com.example.ui.viewmodel.CarCareViewModel
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: CarCareViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            MyApplicationTheme(themeMode = themeMode) {
                CarCareApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestinationItem(
    val index: Int,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val testTag: String
)

@Composable
fun CarCareApp(viewModel: CarCareViewModel = viewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var costSubTab by remember { mutableIntStateOf(0) }
    var costOverviewOpenedDirectlyFromDashboard by remember { mutableStateOf(false) }
    val dialogHostState = rememberCarCareDialogHostState()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Reactive state from ViewModel
    val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val dashboardTaskItems by viewModel.dashboardTaskItems.collectAsStateWithLifecycle()
    val records by viewModel.currentVehicleRecords.collectAsStateWithLifecycle()
    val fuelRecords by viewModel.currentVehicleFuelRecords.collectAsStateWithLifecycle()
    val latestOdoCheckIn by viewModel.latestOdoCheckIn.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val sixMonthsBreakdown by viewModel.sixMonthsBreakdown.collectAsStateWithLifecycle()
    val fuelAnalytics by viewModel.fuelAnalytics.collectAsStateWithLifecycle()
    val fuelAnchorIntervalSummary by viewModel.fuelAnchorIntervalSummary.collectAsStateWithLifecycle()
    val costPeriodFilter by viewModel.costPeriodFilter.collectAsStateWithLifecycle()
    val selectedCostCategoryFilter by viewModel.selectedCostCategoryFilter.collectAsStateWithLifecycle()
    val operatingCostAnalytics by viewModel.operatingCostAnalytics.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val dateFormatPattern by viewModel.dateFormatPattern.collectAsStateWithLifecycle()
    val numberFormatPattern by viewModel.numberFormatPattern.collectAsStateWithLifecycle()
    val activeVehicleUnitConfig by viewModel.activeVehicleUnitConfig.collectAsStateWithLifecycle()
    val quickActions by viewModel.quickActions.collectAsStateWithLifecycle()
    val todoNotes by viewModel.todoNotes.collectAsStateWithLifecycle()
    val locationCatalog by viewModel.locationCatalog.collectAsStateWithLifecycle()
    val undoCareCheckInPayload by viewModel.undoCareCheckInPayload.collectAsStateWithLifecycle()

    val strings = remember(appLanguage) { AppStrings.forLanguage(appLanguage) }
    FormatUtils.currentLanguage = appLanguage
    FormatUtils.currentDateFormat = dateFormatPattern
    FormatUtils.currentNumberFormat = numberFormatPattern
    FormatUtils.currentUnitConfig = activeVehicleUnitConfig

    // SAF JSON Backup Export Launcher
    val exportToFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        dialogHostState.pendingSafLaunchFromGarage = false
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val json = viewModel.getBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar(
                        if (appLanguage == AppLanguage.VI) "Đã xuất tệp sao lưu JSON thành công"
                        else "JSON backup exported successfully"
                    )
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        if (appLanguage == AppLanguage.VI) "Lỗi khi xuất tệp: ${e.localizedMessage}"
                        else "Export failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    // SAF CSV Export Launcher
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        dialogHostState.pendingSafLaunchFromGarage = false
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val csv = viewModel.generateMaintenanceCsv()
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar(
                        if (appLanguage == AppLanguage.VI) "Đã xuất tệp CSV lịch sử bảo dưỡng thành công"
                        else "Maintenance CSV exported successfully"
                    )
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        if (appLanguage == AppLanguage.VI) "Lỗi khi xuất CSV: ${e.localizedMessage}"
                        else "CSV export failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    // SAF JSON Restore Launcher
    val restoreFromFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).readText()
                    }
                    if (content.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(
                            if (appLanguage == AppLanguage.VI) "Tệp được chọn trống hoặc không đọc được"
                            else "Selected file is empty or unreadable"
                        )
                    } else {
                        viewModel.inspectBackupJson(content)
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar(
                        if (appLanguage == AppLanguage.VI) "Lỗi khi đọc tệp khôi phục: ${e.localizedMessage}"
                        else "Failed to read backup file: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    fun triggerFileExport() {
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        try {
            exportToFileLauncher.launch("carcare_backup_$dateStr.json")
        } catch (e: Exception) {
            Log.w("MainActivity", "Failed to launch JSON backup export picker", e)
            dialogHostState.pendingSafLaunchFromGarage = false
        }
    }

    fun triggerCsvExport() {
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        try {
            exportCsvLauncher.launch("carcare_baoduong_$dateStr.csv")
        } catch (e: Exception) {
            Log.w("MainActivity", "Failed to launch CSV export picker", e)
            dialogHostState.pendingSafLaunchFromGarage = false
        }
    }

    fun triggerFileRestore() {
        restoreFromFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
    }

    fun openGarageAndSettings() {
        dialogHostState.openGarageAndSettings()
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(undoCareCheckInPayload, appLanguage) {
        val payload = undoCareCheckInPayload ?: return@LaunchedEffect
        val prefix = if (appLanguage == AppLanguage.VI) "Đã ghi nhận:" else "Logged:"
        val result = snackbarHostState.showSnackbar(
            message = "$prefix ${payload.description}",
            actionLabel = strings.undo,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastCareCheckIn()
        } else {
            viewModel.clearUndoCareCheckIn()
        }
    }

    val hasActiveSubDialog = rememberHasActiveSubDialog(viewModel, dialogHostState)
    val hasActiveSubWindow = dialogHostState.hasActiveSubWindow(hasActiveSubDialog)

    // Tier 1: Dismiss active dialog/sheet while staying on current tab
    BackHandler(enabled = hasActiveSubWindow) {
        dismissActiveSubWindow(viewModel, dialogHostState)
    }

    // Tier 2: Return from Cost Overview sub-tab back to Fuel only when entered via Cost tab
    val shouldReturnFromCostOverviewToFuel =
        !hasActiveSubWindow && selectedTab == 1 && costSubTab > 0 && !costOverviewOpenedDirectlyFromDashboard
    BackHandler(enabled = shouldReturnFromCostOverviewToFuel) {
        costSubTab = 0
    }

    // Tier 3: From secondary tabs (Cost, History, Reminders), return to Tab 0 (Tổng quan)
    BackHandler(enabled = !hasActiveSubWindow && selectedTab != 0 && !shouldReturnFromCostOverviewToFuel) {
        if (costOverviewOpenedDirectlyFromDashboard) {
            costSubTab = 0
        }
        costOverviewOpenedDirectlyFromDashboard = false
        selectedTab = 0
    }

    // Tier 4: At Tab 0 (Tổng quan) with no dialogs/sheets/edit-mode, back is not intercepted so OS exits app

    val destinations = remember(strings) {
        listOf(
            NavDestinationItem(0, strings.navDashboard, LucideIcons.Home, "nav_tab_dashboard"),
            NavDestinationItem(1, strings.navCost, LucideIcons.Fuel, "nav_tab_cost"),
            NavDestinationItem(2, strings.navHistory, LucideIcons.History, "nav_tab_history"),
            NavDestinationItem(3, strings.navReminders, LucideIcons.Bell, "nav_tab_reminders")
        )
    }

    val colors = MaterialTheme.carCareColors

    CompositionLocalProvider(
        LocalAppLanguage provides appLanguage,
        LocalDateFormatPattern provides dateFormatPattern,
        LocalNumberFormatPattern provides numberFormatPattern,
        LocalVehicleUnitConfig provides activeVehicleUnitConfig,
        LocalAppStrings provides strings,
        LocalLocationCatalog provides locationCatalog
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = AppUiTokens.InnerCardShape,
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.textPrimary,
                        actionColor = colors.accentBlue,
                        actionContentColor = colors.accentBlue
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(
                            color = colors.subtleDivider.copy(alpha = 0.65f),
                            thickness = 0.75.dp
                        )
                        NavigationBar(
                            containerColor = colors.surfacePrimary,
                            tonalElevation = 0.dp
                        ) {
                            destinations.forEach { dest ->
                                val isSelected = selectedTab == dest.index
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = {
                                        if (costOverviewOpenedDirectlyFromDashboard) {
                                            costSubTab = 0
                                        }
                                        costOverviewOpenedDirectlyFromDashboard = false
                                        selectedTab = dest.index
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.accentBlue,
                                        selectedTextColor = colors.accentBlue,
                                        indicatorColor = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.72f else 0.85f),
                                        unselectedIconColor = colors.textTertiary,
                                        unselectedTextColor = colors.textTertiary
                                    ),
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = dest.label,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = colors.surfacePrimary
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        destinations.forEach { dest ->
                            val isSelected = selectedTab == dest.index
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    if (costOverviewOpenedDirectlyFromDashboard) {
                                        costSubTab = 0
                                    }
                                    costOverviewOpenedDirectlyFromDashboard = false
                                    selectedTab = dest.index
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.accentBlue,
                                    selectedTextColor = colors.accentBlue,
                                    indicatorColor = colors.primaryContainer.copy(alpha = if (colors.isDark) 0.72f else 0.85f),
                                    unselectedIconColor = colors.textTertiary,
                                    unselectedTextColor = colors.textTertiary
                                ),
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    VerticalDivider(color = colors.subtleDivider.copy(alpha = 0.65f), thickness = 0.75.dp)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(110)) togetherWith fadeOut(animationSpec = tween(90))
                            },
                            label = "main_tab_transition"
                        ) { targetTab ->
                            when (targetTab) {
                                0 -> DashboardScreen(
                                    activeVehicle = activeVehicle,
                                    quickActions = quickActions,
                                    taskItems = dashboardTaskItems,
                                    recentRecords = records,
                                    monthlySummary = monthlySummary,
                                    onUniversalAddExpenseClick = {
                                        viewModel.showUniversalExpensePickerDialog.value = true
                                    },
                                    onOpenGarageSettingsClick = { openGarageAndSettings() },
                                    onQuickActionClick = { shortcut -> viewModel.triggerQuickAction(shortcut) },
                                    onCustomizeQuickActionsClick = { viewModel.showCustomizeQuickActionsDialog.value = true },
                                    onQuickLogClick = { task -> viewModel.quickLogTask.value = task },
                                    onQuickEntryClick = { initialType -> viewModel.openQuickEntry(initialType) },
                                    onAddNewTaskClick = {
                                        viewModel.editingTask.value = null
                                        viewModel.showTaskDialog.value = true
                                    },
                                    onEditTaskClick = { task ->
                                        viewModel.editingTask.value = task
                                        viewModel.showTaskDialog.value = true
                                    },
                                    onHideTaskClick = { task ->
                                        viewModel.setTaskPinnedToQuickActions(task, false)
                                    },
                                    onSwitchVehicleClick = { viewModel.showVehicleSwitcher.value = true },
                                    onNavigateToCost = {
                                        costSubTab = 1
                                        costOverviewOpenedDirectlyFromDashboard = true
                                        selectedTab = 1
                                    },
                                    onNavigateToHistory = {
                                        costOverviewOpenedDirectlyFromDashboard = false
                                        selectedTab = 2
                                    },
                                    onEditRecentRecord = { record -> viewModel.editingRecord.value = record },
                                    onUpdateOdoClick = { viewModel.showOdoCheckpointDialog.value = true },
                                    onBatchCareClick = { viewModel.openBatchCareDialog(emptySet()) },
                                    onMoveTaskClick = { task, delta -> viewModel.moveDashboardTask(task.id, delta) },
                                    onReorderTasksClick = { viewModel.showReorderCareTasksDialog.value = true },
                                    hiddenCareTasksCount = allTasks.count { !it.isArchived && !it.isPinnedToQuickActions },
                                    onManageCheckpointsClick = { viewModel.showOdoCheckpointDialog.value = true },
                                    latestOdoCheckIn = latestOdoCheckIn,
                                    fuelAnalytics = fuelAnalytics,
                                    onNavigateToFuel = {
                                        costSubTab = 0
                                        costOverviewOpenedDirectlyFromDashboard = false
                                        selectedTab = 1
                                    }
                                )

                                1 -> {
                                    FuelScreen(
                                        activeVehicle = activeVehicle,
                                        fuelRecords = fuelRecords,
                                        monthlySummary = monthlySummary,
                                        sixMonthsData = sixMonthsBreakdown,
                                        fuelAnalytics = fuelAnalytics,
                                        fuelAnchorIntervalSummary = fuelAnchorIntervalSummary,
                                        onFuelAnchorModeChange = { viewModel.setFuelAnchorMode(it) },
                                        onSelectFuelAnchorStart = { viewModel.selectFuelAnchorStart(it) },
                                        onSelectFuelAnchorEnd = { viewModel.selectFuelAnchorEnd(it) },
                                        onSelectFuelAnchorPair = { startKey, endKey ->
                                            viewModel.selectFuelAnchorPair(startKey, endKey)
                                        },
                                        onManageCheckpointsClick = { viewModel.showOdoCheckpointDialog.value = true },
                                        operatingCostAnalytics = operatingCostAnalytics,
                                        selectedCategoryFilter = selectedCostCategoryFilter,
                                        onSelectCostCategoryFilter = { viewModel.setCostCategoryFilter(it) },
                                        selectedPeriodFilter = costPeriodFilter,
                                        onPeriodFilterChange = { viewModel.setCostPeriodFilter(it) },
                                        onSelectMonth = { year, monthZeroBased ->
                                            viewModel.selectCostMonth(year, monthZeroBased)
                                        },
                                        onStepMonth = { delta -> viewModel.stepCostMonth(delta) },
                                        onSelectYear = { year -> viewModel.selectCostYear(year) },
                                        onStepYear = { delta -> viewModel.stepCostYear(delta) },
                                        selectedSubTab = costSubTab,
                                        onSubTabChange = { newSubTab ->
                                            costOverviewOpenedDirectlyFromDashboard = false
                                            costSubTab = newSubTab
                                        },
                                        onOpenGarageSettingsClick = { openGarageAndSettings() },
                                        onAddFuelClick = {
                                            viewModel.fuelShortcutContext.value = null
                                            viewModel.showAddFuelDialog.value = true
                                        },
                                        onEditRecord = { record -> viewModel.editingRecord.value = record },
                                        onExportCsvClick = { triggerCsvExport() }
                                    )
                                }

                                2 -> HistoryScreen(
                                    activeVehicle = activeVehicle,
                                    records = records,
                                    onOpenGarageSettingsClick = { openGarageAndSettings() },
                                    onEditRecord = { record -> viewModel.editingRecord.value = record },
                                    onAddNewRecordClick = { viewModel.openQuickEntry("SERVICE") }
                                )

                                else -> RemindersScreen(
                                    notes = todoNotes,
                                    onAddNote = { content -> viewModel.addTodoNote(content) },
                                    onToggleNote = { noteId -> viewModel.toggleTodoNote(noteId) },
                                    onMoveToTrash = { noteId -> viewModel.moveTodoNoteToTrash(noteId) },
                                    onDeletePermanently = { noteId -> viewModel.deleteTodoNote(noteId) },
                                    onEmptyTrash = { viewModel.emptyTodoTrash() }
                                )
                            }
                        }

                        // Sheets & Dialogs
                        CarCareDialogHost(
                            viewModel = viewModel,
                            hostState = dialogHostState,
                            hasActiveSubDialog = hasActiveSubDialog,
                            onExportBackup = ::triggerFileExport,
                            onExportCsv = ::triggerCsvExport,
                            onPickRestoreFile = ::triggerFileRestore
                        )
                    }
                }
            }
        }
    }
    }
}
