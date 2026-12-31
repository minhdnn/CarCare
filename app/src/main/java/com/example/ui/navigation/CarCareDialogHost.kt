package com.example.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.Vehicle
import com.example.domain.CarCareOrderHelper
import com.example.ui.common.AppUiTokens
import com.example.ui.common.CarCareDialogFrame
import com.example.ui.common.DeleteConfirmDialog
import com.example.ui.common.LucideIcons
import com.example.ui.common.appCardBorder
import com.example.ui.dialogs.common.DuplicateWarningDialog
import com.example.ui.dialogs.entry.AddFuelDialog
import com.example.ui.dialogs.entry.BatchCareCheckInDialog
import com.example.ui.dialogs.entry.EditRecordDialog
import com.example.ui.dialogs.entry.OdoCheckpointDialog
import com.example.ui.dialogs.entry.QuickEntryDialog
import com.example.ui.dialogs.entry.QuickLogDialog
import com.example.ui.dialogs.entry.UniversalExpensePickerDialog
import com.example.ui.dialogs.settings.BackupRestoreDialog
import com.example.ui.dialogs.settings.CarCareCleanupDialog
import com.example.ui.dialogs.settings.CustomizeQuickActionsDialog
import com.example.ui.dialogs.settings.GarageAndSettingsSheet
import com.example.ui.dialogs.settings.LocationSettingsDialog
import com.example.ui.dialogs.task.AddEditTaskDialog
import com.example.ui.dialogs.task.ReorderCarCareTasksDialog
import com.example.ui.dialogs.vehicle.AddVehicleDialog
import com.example.ui.dialogs.vehicle.VehicleSwitcherSheet
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.carCareColors
import com.example.ui.viewmodel.CarCareViewModel

/**
 * Holds UI-local dialog/sheet coordination state owned by the app shell (outside ViewModel).
 */
@Stable
class CarCareDialogHostState {
    var showGarageSettingsSheet by mutableStateOf(false)
    var garageCarCareExpanded by mutableStateOf(false)
    var returnToSettingsAfterSubDialog by mutableStateOf(false)
    var returnToVehicleSwitcherAfterSubDialog by mutableStateOf(false)
    var pendingSafLaunchFromGarage by mutableStateOf(false)
    var vehiclePendingDelete by mutableStateOf<Vehicle?>(null)
    var taskPendingDelete by mutableStateOf<MaintenanceTaskTemplate?>(null)

    fun openGarageAndSettings() {
        garageCarCareExpanded = false
        returnToSettingsAfterSubDialog = false
        pendingSafLaunchFromGarage = false
        showGarageSettingsSheet = true
    }

    fun suspendGarageSheetForSubAction(
        isSafAction: Boolean = false,
        action: () -> Unit
    ) {
        returnToSettingsAfterSubDialog = true
        if (isSafAction) {
            pendingSafLaunchFromGarage = true
        }
        showGarageSettingsSheet = false
        action()
    }

    fun suspendVehicleSwitcherForSubAction(
        viewModel: CarCareViewModel,
        action: () -> Unit
    ) {
        returnToVehicleSwitcherAfterSubDialog = true
        viewModel.showVehicleSwitcher.value = false
        action()
    }

    fun hasLocalSubDialog(): Boolean = vehiclePendingDelete != null || taskPendingDelete != null

    fun hasActiveSubWindow(viewModelHasSubDialog: Boolean): Boolean =
        viewModelHasSubDialog || hasLocalSubDialog() || showGarageSettingsSheet
}

@Composable
fun rememberCarCareDialogHostState(): CarCareDialogHostState = remember { CarCareDialogHostState() }

@Composable
fun rememberHasActiveSubDialog(
    viewModel: CarCareViewModel,
    hostState: CarCareDialogHostState
): Boolean {
    val quickLogTask by viewModel.quickLogTask.collectAsStateWithLifecycle()
    val showQuickEntry by viewModel.showQuickEntryDialog.collectAsStateWithLifecycle()
    val showCustomizeQuickActions by viewModel.showCustomizeQuickActionsDialog.collectAsStateWithLifecycle()
    val showAddFuel by viewModel.showAddFuelDialog.collectAsStateWithLifecycle()
    val showBackupRestore by viewModel.showBackupRestoreDialog.collectAsStateWithLifecycle()
    val showVehicleDialog by viewModel.showVehicleDialog.collectAsStateWithLifecycle()
    val showTaskDialog by viewModel.showTaskDialog.collectAsStateWithLifecycle()
    val showReorderCareTasks by viewModel.showReorderCareTasksDialog.collectAsStateWithLifecycle()
    val showVehicleSwitcher by viewModel.showVehicleSwitcher.collectAsStateWithLifecycle()
    val showCleanupDialog by viewModel.showCleanupDialog.collectAsStateWithLifecycle()
    val duplicatePrompt by viewModel.duplicatePrompt.collectAsStateWithLifecycle()
    val editingRecord by viewModel.editingRecord.collectAsStateWithLifecycle()
    val showUpdateOdo by viewModel.showUpdateOdoDialog.collectAsStateWithLifecycle()
    val showOdoCheckpoint by viewModel.showOdoCheckpointDialog.collectAsStateWithLifecycle()
    val showBatchCare by viewModel.showBatchCareDialog.collectAsStateWithLifecycle()
    val showUniversalExpensePicker by viewModel.showUniversalExpensePickerDialog.collectAsStateWithLifecycle()
    val showLocationSettings by viewModel.showLocationSettingsDialog.collectAsStateWithLifecycle()

    return quickLogTask != null ||
        showQuickEntry ||
        showCustomizeQuickActions ||
        showAddFuel ||
        showBackupRestore ||
        showVehicleDialog ||
        showTaskDialog ||
        showReorderCareTasks ||
        showVehicleSwitcher ||
        showCleanupDialog ||
        duplicatePrompt != null ||
        editingRecord != null ||
        showUpdateOdo ||
        showOdoCheckpoint ||
        showBatchCare ||
        showUniversalExpensePicker ||
        showLocationSettings ||
        hostState.hasLocalSubDialog()
}

fun dismissActiveSubWindow(
    viewModel: CarCareViewModel,
    hostState: CarCareDialogHostState
) {
    when {
        hostState.vehiclePendingDelete != null -> hostState.vehiclePendingDelete = null
        hostState.taskPendingDelete != null -> hostState.taskPendingDelete = null
        viewModel.showLocationSettingsDialog.value -> viewModel.showLocationSettingsDialog.value = false
        viewModel.showCleanupDialog.value -> viewModel.showCleanupDialog.value = false
        viewModel.showUniversalExpensePickerDialog.value -> viewModel.showUniversalExpensePickerDialog.value = false
        viewModel.showBatchCareDialog.value -> {
            viewModel.showBatchCareDialog.value = false
            viewModel.batchCareInitialTaskIds.value = emptySet()
        }
        viewModel.showOdoCheckpointDialog.value -> viewModel.showOdoCheckpointDialog.value = false
        viewModel.duplicatePrompt.value != null -> viewModel.dismissDuplicatePrompt()
        viewModel.showUpdateOdoDialog.value -> viewModel.showUpdateOdoDialog.value = false
        viewModel.quickLogTask.value != null -> viewModel.quickLogTask.value = null
        viewModel.showQuickEntryDialog.value -> viewModel.showQuickEntryDialog.value = false
        viewModel.showCustomizeQuickActionsDialog.value -> viewModel.showCustomizeQuickActionsDialog.value = false
        viewModel.showAddFuelDialog.value -> {
            viewModel.showAddFuelDialog.value = false
            viewModel.fuelShortcutContext.value = null
        }
        viewModel.editingRecord.value != null -> viewModel.editingRecord.value = null
        viewModel.showVehicleDialog.value -> {
            viewModel.showVehicleDialog.value = false
            viewModel.editingVehicle.value = null
        }
        viewModel.showTaskDialog.value -> {
            viewModel.showTaskDialog.value = false
            viewModel.editingTask.value = null
        }
        viewModel.showReorderCareTasksDialog.value -> viewModel.showReorderCareTasksDialog.value = false
        viewModel.showVehicleSwitcher.value -> {
            hostState.returnToVehicleSwitcherAfterSubDialog = false
            viewModel.showVehicleSwitcher.value = false
        }
        viewModel.showBackupRestoreDialog.value -> {
            viewModel.clearBackupPreview()
            viewModel.showBackupRestoreDialog.value = false
        }
        hostState.showGarageSettingsSheet -> {
            hostState.garageCarCareExpanded = false
            hostState.returnToSettingsAfterSubDialog = false
            hostState.showGarageSettingsSheet = false
        }
    }
}

@Composable
fun CarCareDialogHost(
    viewModel: CarCareViewModel,
    hostState: CarCareDialogHostState,
    hasActiveSubDialog: Boolean,
    onExportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onPickRestoreFile: () -> Unit
) {
    val strings = LocalAppStrings.current

    // Collect ViewModel state needed by dialogs
    val activeVehicle by viewModel.activeVehicle.collectAsStateWithLifecycle()
    val allVehicles by viewModel.allVehicles.collectAsStateWithLifecycle()
    val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
    val careTaskHistories by viewModel.careTaskHistories.collectAsStateWithLifecycle()
    val records by viewModel.currentVehicleRecords.collectAsStateWithLifecycle()
    val allRecords by viewModel.allRecords.collectAsStateWithLifecycle()
    val currentVehicleCheckpoints by viewModel.currentVehicleCheckpoints.collectAsStateWithLifecycle()
    val sanitizedOdoTimeline by viewModel.sanitizedOdoTimeline.collectAsStateWithLifecycle()
    val latestOdoCheckIn by viewModel.latestOdoCheckIn.collectAsStateWithLifecycle()
    val sanitizedCurrentOdo = latestOdoCheckIn?.odometer ?: (activeVehicle?.currentOdo ?: 0)
    val fuelDraftDefaults by viewModel.fuelDraftDefaults.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val dateFormatPattern by viewModel.dateFormatPattern.collectAsStateWithLifecycle()
    val numberFormatPattern by viewModel.numberFormatPattern.collectAsStateWithLifecycle()
    val activeVehicleUnitConfig by viewModel.activeVehicleUnitConfig.collectAsStateWithLifecycle()
    val cleanupCandidateRecords by viewModel.cleanupCandidateRecords.collectAsStateWithLifecycle()
    val trashedRecordsForActiveVehicle by viewModel.trashedRecordsForActiveVehicle.collectAsStateWithLifecycle()
    val quickActions by viewModel.quickActions.collectAsStateWithLifecycle()
    val locationCatalog by viewModel.locationCatalog.collectAsStateWithLifecycle()

    // Dialog visibility & payload state
    val quickLogTask by viewModel.quickLogTask.collectAsStateWithLifecycle()
    val showAddFuel by viewModel.showAddFuelDialog.collectAsStateWithLifecycle()
    val showQuickEntry by viewModel.showQuickEntryDialog.collectAsStateWithLifecycle()
    val quickEntryInitialType by viewModel.quickEntryInitialType.collectAsStateWithLifecycle()
    val quickEntryPreset by viewModel.quickEntryPreset.collectAsStateWithLifecycle()
    val showCustomizeQuickActions by viewModel.showCustomizeQuickActionsDialog.collectAsStateWithLifecycle()
    val showBackupRestore by viewModel.showBackupRestoreDialog.collectAsStateWithLifecycle()
    val backupPreviewData by viewModel.backupPreviewData.collectAsStateWithLifecycle()
    val showVehicleDialog by viewModel.showVehicleDialog.collectAsStateWithLifecycle()
    val editingVehicle by viewModel.editingVehicle.collectAsStateWithLifecycle()
    val showTaskDialog by viewModel.showTaskDialog.collectAsStateWithLifecycle()
    val editingTask by viewModel.editingTask.collectAsStateWithLifecycle()
    val showReorderCareTasks by viewModel.showReorderCareTasksDialog.collectAsStateWithLifecycle()
    val showVehicleSwitcher by viewModel.showVehicleSwitcher.collectAsStateWithLifecycle()
    val duplicatePrompt by viewModel.duplicatePrompt.collectAsStateWithLifecycle()
    val editingRecord by viewModel.editingRecord.collectAsStateWithLifecycle()
    val showUpdateOdo by viewModel.showUpdateOdoDialog.collectAsStateWithLifecycle()
    val showCleanupDialog by viewModel.showCleanupDialog.collectAsStateWithLifecycle()
    val showOdoCheckpoint by viewModel.showOdoCheckpointDialog.collectAsStateWithLifecycle()
    val showBatchCare by viewModel.showBatchCareDialog.collectAsStateWithLifecycle()
    val showUniversalExpensePicker by viewModel.showUniversalExpensePickerDialog.collectAsStateWithLifecycle()
    val showLocationSettings by viewModel.showLocationSettingsDialog.collectAsStateWithLifecycle()
    val batchCareInitialTaskIds by viewModel.batchCareInitialTaskIds.collectAsStateWithLifecycle()

    LaunchedEffect(hasActiveSubDialog, hostState.pendingSafLaunchFromGarage) {
        if (hostState.returnToSettingsAfterSubDialog &&
            !hasActiveSubDialog &&
            !hostState.pendingSafLaunchFromGarage &&
            !hostState.showGarageSettingsSheet
        ) {
            hostState.returnToSettingsAfterSubDialog = false
            hostState.showGarageSettingsSheet = true
        } else if (hostState.returnToVehicleSwitcherAfterSubDialog &&
            !hasActiveSubDialog &&
            !hostState.pendingSafLaunchFromGarage &&
            !showVehicleSwitcher
        ) {
            hostState.returnToVehicleSwitcherAfterSubDialog = false
            viewModel.showVehicleSwitcher.value = true
        }
    }

    if (hostState.showGarageSettingsSheet) {
        GarageAndSettingsSheet(
            tasks = allTasks,
            allRecordsCount = allRecords.size,
            themeMode = themeMode,
            appLanguage = appLanguage,
            dateFormatPattern = dateFormatPattern,
            numberFormatPattern = numberFormatPattern,
            cleanupCandidateCount = cleanupCandidateRecords.size,
            trashCount = trashedRecordsForActiveVehicle.size,
            carCareExpanded = hostState.garageCarCareExpanded,
            onCarCareExpandedChange = { hostState.garageCarCareExpanded = it },
            onDismiss = {
                hostState.returnToSettingsAfterSubDialog = false
                hostState.showGarageSettingsSheet = false
            },
            onThemeModeChange = { mode -> viewModel.setThemeMode(mode) },
            onLanguageChange = { lang -> viewModel.setAppLanguage(lang) },
            onDateFormatChange = { fmt -> viewModel.setDateFormatPattern(fmt) },
            onNumberFormatChange = { fmt -> viewModel.setNumberFormatPattern(fmt) },
            onOpenCleanupClick = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.openCleanupDialog()
                }
            },
            onAddTaskClick = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.editingTask.value = null
                    viewModel.showTaskDialog.value = true
                }
            },
            onEditTaskClick = { task ->
                hostState.suspendGarageSheetForSubAction {
                    viewModel.editingTask.value = task
                    viewModel.showTaskDialog.value = true
                }
            },
            onRequestDeleteTask = { task ->
                hostState.suspendGarageSheetForSubAction {
                    hostState.taskPendingDelete = task
                }
            },
            onToggleTaskPinned = { task -> viewModel.toggleTaskPinnedToQuickActions(task) },
            onExportBackup = {
                hostState.suspendGarageSheetForSubAction(isSafAction = true) {
                    onExportBackup()
                }
            },
            onRestoreBackup = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.clearBackupPreview()
                    viewModel.showBackupRestoreDialog.value = true
                }
            },
            onExportCsv = {
                hostState.suspendGarageSheetForSubAction(isSafAction = true) {
                    onExportCsv()
                }
            },
            onAddMissingTasks = { viewModel.addMissingEssentialTasks() },
            onCustomizeQuickActionsClick = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.showCustomizeQuickActionsDialog.value = true
                }
            },
            checkpointsCount = currentVehicleCheckpoints.size,
            isActiveVehicleElectric = activeVehicleUnitConfig.isElectric,
            onManageCheckpointsClick = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.showOdoCheckpointDialog.value = true
                }
            },
            locationsCount = locationCatalog.categories.values.sumOf { it.items.size },
            onManageLocationsClick = {
                hostState.suspendGarageSheetForSubAction {
                    viewModel.showLocationSettingsDialog.value = true
                }
            }
        )
    }

    hostState.vehiclePendingDelete?.let { car ->
        val isLastVehicle = allVehicles.size <= 1
        DeleteVehicleConfirmDialog(
            vehicle = car,
            isLastVehicle = isLastVehicle,
            onBackupNow = {
                hostState.pendingSafLaunchFromGarage = true
                hostState.vehiclePendingDelete = null
                onExportBackup()
            },
            onConfirmDelete = {
                if (isLastVehicle) {
                    hostState.returnToVehicleSwitcherAfterSubDialog = false
                }
                hostState.vehiclePendingDelete = null
                viewModel.deleteVehicle(car)
            },
            onDismiss = { hostState.vehiclePendingDelete = null }
        )
    }

    hostState.taskPendingDelete?.let { targetTask ->
        val taskTitle = strings.carCareSubItemTitle(targetTask.title)
        DeleteConfirmDialog(
            title = strings.deleteTaskTitle,
            message = if (strings.isVietnamese()) {
                "Bạn có chắc muốn xoá nút nhanh \"$taskTitle\"? Lịch sử đã ghi trước đây vẫn giữ nguyên."
            } else {
                "Remove quick tile \"$taskTitle\"? Previously logged history will remain intact."
            },
            onConfirm = {
                hostState.taskPendingDelete = null
                viewModel.deleteTaskTemplate(targetTask)
            },
            onDismiss = { hostState.taskPendingDelete = null }
        )
    }

    if (showLocationSettings) {
        LocationSettingsDialog(
            catalog = locationCatalog,
            initialCategory = if (activeVehicleUnitConfig.isElectric) {
                LocationCategory.EV_CHARGER
            } else {
                LocationCategory.GAS_STATION
            },
            onAddLocation = { cat, name -> viewModel.addCustomLocation(cat, name) },
            onRemoveLocation = { cat, name -> viewModel.removeCustomLocation(cat, name) },
            onSetDefaultLocation = { cat, name -> viewModel.setDefaultLocation(cat, name) },
            onResetCategory = { cat -> viewModel.resetLocationCategory(cat) },
            onDismiss = { viewModel.showLocationSettingsDialog.value = false }
        )
    }

    if (showCleanupDialog) {
        CarCareCleanupDialog(
            candidateRecords = cleanupCandidateRecords,
            trashedRecords = trashedRecordsForActiveVehicle,
            onMoveToTrash = { ids -> viewModel.moveZeroCostRecordsToTrash(ids) },
            onRestoreRecords = { ids -> viewModel.restoreTrashedRecords(ids) },
            onDeleteForever = { ids -> viewModel.deleteTrashedRecordsForever(ids) },
            onEmptyTrash = { viewModel.emptyRecordTrash() },
            onDismiss = { viewModel.showCleanupDialog.value = false }
        )
    }

    if (showCustomizeQuickActions) {
        CustomizeQuickActionsDialog(
            shortcuts = quickActions,
            onToggleEnabled = { id -> viewModel.toggleQuickActionEnabled(id) },
            onMoveShortcut = { id, moveUp -> viewModel.moveQuickAction(id, moveUp) },
            onSaveShortcut = { shortcut -> viewModel.saveQuickAction(shortcut) },
            onDeleteShortcut = { id -> viewModel.deleteQuickAction(id) },
            onResetDefault = { viewModel.resetQuickActionsToDefault() },
            onDismiss = { viewModel.showCustomizeQuickActionsDialog.value = false }
        )
    }

    quickLogTask?.let { targetTask ->
        QuickLogDialog(
            task = targetTask,
            currentOdo = sanitizedCurrentOdo,
            existingRecords = records,
            checkpoints = currentVehicleCheckpoints,
            activeVehicle = activeVehicle,
            onDismiss = { viewModel.quickLogTask.value = null },
            onConfirm = { odo, cost, itemsDone, notes, timestamp ->
                viewModel.logTaskDetailed(
                    task = targetTask,
                    odometer = odo,
                    cost = cost,
                    itemsDone = itemsDone,
                    notes = notes,
                    timestamp = timestamp,
                    primaryTagId = null,
                    secondaryLabels = emptyList()
                )
            }
        )
    }

    val currentVehicle = activeVehicle
    if (showQuickEntry && currentVehicle != null) {
        val currentPreset = quickEntryPreset
        QuickEntryDialog(
            vehicleId = currentVehicle.id,
            currentOdo = sanitizedCurrentOdo,
            existingRecords = records,
            checkpoints = currentVehicleCheckpoints,
            activeVehicle = currentVehicle,
            initialType = quickEntryInitialType,
            initialPresetTitle = currentPreset.title,
            initialPresetCost = currentPreset.cost,
            initialPresetLocation = currentPreset.location,
            initialPresetIconKey = currentPreset.iconKey,
            initialPresetItems = currentPreset.items,
            careTasks = allTasks,
            onDismiss = { viewModel.showQuickEntryDialog.value = false },
            onSave = { record ->
                viewModel.saveQuickEntryRecord(record, currentPreset.ruleItemKeys, emptyList())
            }
        )
    }

    if (showUniversalExpensePicker) {
        UniversalExpensePickerDialog(
            quickActions = quickActions,
            allCareTasks = allTasks,
            onSelectPrimaryCategory = { category ->
                if (category == PrimaryExpenseCategory.FUEL) {
                    viewModel.fuelShortcutContext.value = null
                    viewModel.showAddFuelDialog.value = true
                } else {
                    viewModel.openQuickEntry(category.code)
                }
            },
            onSelectCareTask = { task ->
                viewModel.quickLogTask.value = task
            },
            onBatchCareClick = {
                viewModel.openBatchCareDialog(emptySet())
            },
            onSelectCustomShortcut = { shortcut ->
                viewModel.triggerQuickAction(shortcut)
            },
            onDismiss = {
                viewModel.showUniversalExpensePickerDialog.value = false
            }
        )
    }

    if (showAddFuel) {
        AddFuelDialog(
            fuelType = activeVehicle?.fuelType ?: "Xăng RON 95",
            currentOdo = sanitizedCurrentOdo,
            existingRecords = records,
            checkpoints = currentVehicleCheckpoints,
            activeVehicle = activeVehicle,
            defaultPricePerLiter = fuelDraftDefaults.lastPricePerLiter,
            defaultLocation = fuelDraftDefaults.lastStation,
            onDismiss = {
                viewModel.showAddFuelDialog.value = false
                viewModel.fuelShortcutContext.value = null
            },
            onConfirm = { cost, liters, price, odo, location, notes, timestamp ->
                viewModel.logFuel(
                    cost = cost,
                    liters = liters,
                    pricePerLiter = price,
                    odometer = odo,
                    location = location,
                    notes = notes,
                    timestamp = timestamp,
                    primaryTagId = null,
                    secondaryLabels = emptyList()
                )
            }
        )
    }

    if (showVehicleDialog) {
        AddVehicleDialog(
            vehicleToEdit = editingVehicle,
            existingVehicles = allVehicles,
            onDismiss = {
                viewModel.showVehicleDialog.value = false
                viewModel.editingVehicle.value = null
            },
            onSave = { vehicle -> viewModel.saveVehicle(vehicle) }
        )
    }

    if (showTaskDialog) {
        AddEditTaskDialog(
            taskToEdit = editingTask,
            onDismiss = {
                viewModel.showTaskDialog.value = false
                viewModel.editingTask.value = null
            },
            onSave = { task -> viewModel.saveTaskTemplate(task) },
            onDelete = { task ->
                viewModel.deleteTaskTemplate(task)
                viewModel.showTaskDialog.value = false
                viewModel.editingTask.value = null
            }
        )
    }

    if (showReorderCareTasks) {
        val activeCareTasks = remember(allTasks) {
            CarCareOrderHelper.sortedForDisplay(
                allTasks.filter { !it.isArchived }
            )
        }
        ReorderCarCareTasksDialog(
            tasks = activeCareTasks,
            onToggleTaskVisible = { task, visible ->
                viewModel.setTaskPinnedToQuickActions(task, visible)
            },
            onMoveTask = { taskId, delta -> viewModel.moveCareTaskInFullList(taskId, delta) },
            onResetDefault = { viewModel.resetAllCareTasksOrder() },
            onDismiss = { viewModel.showReorderCareTasksDialog.value = false }
        )
    }

    if (showVehicleSwitcher) {
        VehicleSwitcherSheet(
            vehicles = allVehicles,
            activeVehicleId = activeVehicle?.id,
            onSelectVehicle = { id -> viewModel.selectVehicle(id) },
            onAddNewVehicle = {
                hostState.suspendVehicleSwitcherForSubAction(viewModel) {
                    viewModel.editingVehicle.value = null
                    viewModel.showVehicleDialog.value = true
                }
            },
            onEditVehicle = { vehicle ->
                hostState.suspendVehicleSwitcherForSubAction(viewModel) {
                    viewModel.editingVehicle.value = vehicle
                    viewModel.showVehicleDialog.value = true
                }
            },
            onRequestDeleteVehicle = { vehicle ->
                hostState.suspendVehicleSwitcherForSubAction(viewModel) {
                    hostState.vehiclePendingDelete = vehicle
                }
            },
            onDismiss = {
                hostState.returnToVehicleSwitcherAfterSubDialog = false
                viewModel.showVehicleSwitcher.value = false
            }
        )
    }

    if (showBackupRestore) {
        BackupRestoreDialog(
            vehicleCount = allVehicles.size,
            taskCount = allTasks.size,
            recordCount = allRecords.size,
            previewData = backupPreviewData,
            onDismiss = {
                viewModel.clearBackupPreview()
                viewModel.showBackupRestoreDialog.value = false
            },
            onExportFile = {
                if (hostState.returnToSettingsAfterSubDialog) {
                    hostState.pendingSafLaunchFromGarage = true
                }
                viewModel.showBackupRestoreDialog.value = false
                onExportBackup()
            },
            onPickRestoreFile = {
                onPickRestoreFile()
            },
            onInspectPastedJson = { pasted ->
                viewModel.inspectBackupJson(pasted)
            },
            onClearPreview = {
                viewModel.clearBackupPreview()
            },
            onConfirmImport = { replaceExisting, addMissingDefaults ->
                viewModel.confirmRestoreBackup(replaceExisting, addMissingDefaults)
            }
        )
    }

    duplicatePrompt?.let { prompt ->
        DuplicateWarningDialog(
            promptData = prompt,
            onDismiss = { viewModel.dismissDuplicatePrompt() },
            onReplaceOld = { existingId, newRec ->
                viewModel.replaceExistingRecord(existingId, newRec)
            },
            onSaveAsNew = { newRec ->
                viewModel.saveDuplicateAsNew(newRec)
            }
        )
    }

    editingRecord?.let { currentRec ->
        EditRecordDialog(
            record = currentRec,
            existingRecords = records,
            checkpoints = currentVehicleCheckpoints,
            activeVehicle = activeVehicle,
            onDismiss = { viewModel.editingRecord.value = null },
            onSave = { updated ->
                viewModel.updateRecord(updated, null)
            },
            onDelete = { viewModel.deleteRecord(currentRec) }
        )
    }

    if ((showOdoCheckpoint || showUpdateOdo) && currentVehicle != null) {
        OdoCheckpointDialog(
            activeVehicle = currentVehicle,
            checkpoints = currentVehicleCheckpoints,
            ignoredCheckpointIds = sanitizedOdoTimeline.ignoredCheckpointIds,
            latestCheckIn = latestOdoCheckIn,
            onValidateCheckpoint = { odo, ts, exId ->
                viewModel.validateOdoCheckpoint(odo, ts, exId)
            },
            onSaveCheckpoint = { cp -> viewModel.saveOdoCheckpoint(cp) },
            onSaveIntegrated = { odo, ts, title, note, editingId, saveCp ->
                viewModel.saveIntegratedOdoCheckIn(
                    odometer = odo,
                    timestamp = ts,
                    title = title,
                    note = note,
                    editingCheckpointId = editingId,
                    saveAsCheckpoint = saveCp,
                    closeDialogAfterSave = true
                )
            },
            onDeleteCheckpoint = { cp -> viewModel.deleteOdoCheckpoint(cp) },
            onDismiss = {
                viewModel.showOdoCheckpointDialog.value = false
                viewModel.showUpdateOdoDialog.value = false
            }
        )
    }

    if (showBatchCare) {
        BatchCareCheckInDialog(
            activeVehicle = activeVehicle,
            tasks = allTasks,
            taskHistories = careTaskHistories,
            existingRecords = records,
            checkpoints = currentVehicleCheckpoints,
            initialSelectedTaskIds = batchCareInitialTaskIds,
            onConfirmBatchCheckIn = { selectedTasks, totalCost, splitCost, odo, ts, loc, notes ->
                viewModel.performBatchCareCheckIn(
                    selectedTasks = selectedTasks,
                    totalCost = totalCost,
                    splitCostEvenlyInCrossRef = splitCost,
                    odometer = odo,
                    timestamp = ts,
                    location = loc,
                    notes = notes,
                    primaryExpenseTagId = null,
                    secondaryLabelNames = emptyList()
                )
            },
            onDismiss = {
                viewModel.showBatchCareDialog.value = false
                viewModel.batchCareInitialTaskIds.value = emptySet()
            }
        )
    }
}

@Composable
private fun DeleteVehicleConfirmDialog(
    vehicle: Vehicle,
    isLastVehicle: Boolean,
    onBackupNow: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.carCareColors
    val strings = LocalAppStrings.current
    var confirmDeleteText by remember(vehicle.id) { mutableStateOf("") }
    val canConfirmDelete = confirmDeleteText.trim().equals("OK", ignoreCase = true)

    CarCareDialogFrame(
        title = if (isLastVehicle) {
            if (strings.isVietnamese()) "Xóa toàn bộ dữ liệu app?" else "Delete all app data?"
        } else {
            strings.deleteVehicleTitle
        },
        headerIconKey = "alert",
        headerCustomIcon = LucideIcons.Trash2,
        headerAccentColor = colors.racingRed,
        dismissLabel = strings.cancel,
        confirmLabel = if (isLastVehicle) {
            if (strings.isVietnamese()) "Xóa tất cả" else "Delete all"
        } else {
            strings.delete
        },
        confirmIcon = LucideIcons.Trash2,
        confirmColor = colors.racingRed,
        confirmEnabled = canConfirmDelete,
        confirmTestTag = "confirm_delete_vehicle_btn",
        onDismiss = onDismiss,
        onConfirm = {
            if (!canConfirmDelete) return@CarCareDialogFrame
            onConfirmDelete()
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = AppUiTokens.InnerCardShape,
                color = colors.errorContainer.copy(alpha = if (colors.isDark) 0.5f else 0.72f),
                border = appCardBorder(colors.racingRed.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isLastVehicle) {
                        if (strings.isVietnamese()) {
                            "Đây là xe cuối cùng. Khuyên bạn nên sao lưu trước khi xóa. Xác nhận sẽ xóa vĩnh viễn \"${vehicle.name}\" cùng toàn bộ nhật ký, ghi chú và dữ liệu ứng dụng."
                        } else {
                            "This is your last vehicle. Please back up first. Confirming will permanently delete \"${vehicle.name}\" along with all logs, notes, and app data."
                        }
                    } else {
                        if (strings.isVietnamese()) {
                            "Khuyên bạn nên sao lưu dữ liệu trước khi xóa. Xe \"${vehicle.name}\" cùng toàn bộ nhật ký chi phí liên quan sẽ bị xoá vĩnh viễn."
                        } else {
                            "We strongly recommend backing up your data first. Vehicle \"${vehicle.name}\" and all associated records will be permanently deleted."
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            FilledTonalButton(
                onClick = onBackupNow,
                shape = AppUiTokens.ButtonShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.accentBlue
                ),
                border = BorderStroke(1.dp, colors.accentBlue.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(LucideIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (strings.isVietnamese()) "Sao lưu dữ liệu ngay (Backup)" else "Backup Data Now",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (strings.isVietnamese()) {
                        "Nhập \"OK\" để xác nhận xóa"
                    } else {
                        "Type \"OK\" to confirm deletion"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = confirmDeleteText,
                    onValueChange = { confirmDeleteText = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "OK",
                            color = colors.textTertiary
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters
                    ),
                    shape = AppUiTokens.InnerCardShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.racingRed,
                        unfocusedBorderColor = colors.outline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.racingRed,
                        focusedContainerColor = colors.surfaceSecondary,
                        unfocusedContainerColor = colors.surfaceSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_vehicle_confirm_input")
                )
            }
        }
    }
}
