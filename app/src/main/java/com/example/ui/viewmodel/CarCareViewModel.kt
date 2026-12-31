package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupData
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupPreferences
import com.example.data.defaults.HondaCityMaintenanceDefaults
import com.example.data.local.AppDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.ExpenseCategories
import com.example.data.model.NumberFormatPattern
import com.example.data.model.ExpenseLabelEntity
import com.example.data.model.ExpenseTagDefaultMappingEntity
import com.example.data.model.ExpenseTagEntity
import com.example.data.model.LocationCatalog
import com.example.data.model.LocationCategory
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceScheduleRule
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MaintenanceTodoNote
import com.example.data.model.MaintenanceTodoSerializer
import com.example.data.model.MaintenanceTodoTrashPolicy
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.PrimaryExpenseCategory
import com.example.data.model.QuickActionDefaults
import com.example.data.model.QuickActionShortcut
import com.example.data.model.RecordSecondaryLabelCrossRef
import com.example.data.model.RecordTaskCrossRef
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.data.repository.CarCareRepository
import com.example.data.repository.CheckpointRepository
import com.example.data.repository.ExpenseTagRepository
import com.example.domain.model.*
import com.example.domain.CarCareCleanupPolicy
import com.example.domain.CareCheckInService
import com.example.domain.CarCareOrderHelper
import com.example.domain.CareTaskEffectiveHistory
import com.example.domain.CareTaskHistoryCalculator
import com.example.domain.CheckpointValidationResult
import com.example.domain.CostAnalyticsWithTags
import com.example.domain.DefaultExpenseTagResolver
import com.example.domain.ExpenseAnalyticsCalculator
import com.example.domain.FuelAnchorIntervalSummary
import com.example.domain.FuelAnchorMode
import com.example.domain.FuelIntervalMeasurementUseCase
import com.example.domain.LatestOdoCheckIn
import com.example.domain.OdoCheckInResolver
import com.example.domain.OdoSanitizedTimeline
import com.example.domain.OdoTimelineBoundsResolver
import com.example.domain.OperatingCostAnalyzer
import com.example.ui.common.FormatUtils
import com.example.ui.dialogs.common.DuplicatePromptData
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import kotlin.math.roundToLong

class CarCareViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: CarCareRepository
    private val tagRepository: ExpenseTagRepository
    private val checkpointRepository: CheckpointRepository
    private val careCheckInService: CareCheckInService
    private val prefs = application.getSharedPreferences("carcare_prefs", Context.MODE_PRIVATE)

    val allVehicles: StateFlow<List<Vehicle>>
    val allTasks: StateFlow<List<MaintenanceTaskTemplate>>
    val quickTasks: StateFlow<List<MaintenanceTaskTemplate>>
    val allRecords: StateFlow<List<MaintenanceRecord>>
    val allTags: StateFlow<List<ExpenseTagEntity>>
    val activeTags: StateFlow<List<ExpenseTagEntity>>
    val allLabels: StateFlow<List<ExpenseLabelEntity>>
    val allSecondaryCrossRefs: StateFlow<List<RecordSecondaryLabelCrossRef>>
    val allDefaultMappings: StateFlow<List<ExpenseTagDefaultMappingEntity>>
    val allRecordTaskCrossRefs: StateFlow<List<RecordTaskCrossRef>>

    private val _selectedVehicleId = MutableStateFlow<Long?>(null)
    val selectedVehicleId: StateFlow<Long?> = _selectedVehicleId.asStateFlow()

    private val _themeMode = MutableStateFlow(loadSavedThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(loadSavedAppLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _dateFormatPattern = MutableStateFlow(loadSavedDateFormatPattern())
    val dateFormatPattern: StateFlow<DateFormatPattern> = _dateFormatPattern.asStateFlow()

    private val _numberFormatPattern = MutableStateFlow(loadSavedNumberFormatPattern())
    val numberFormatPattern: StateFlow<NumberFormatPattern> = _numberFormatPattern.asStateFlow()

    private val _locationCatalog = MutableStateFlow(loadSavedLocationCatalog())
    val locationCatalog: StateFlow<LocationCatalog> = _locationCatalog.asStateFlow()

    private val _quickActions = MutableStateFlow(loadSavedQuickActions())
    val quickActions: StateFlow<List<QuickActionShortcut>> = _quickActions.asStateFlow()

    private val _todoNotes = MutableStateFlow(loadSavedTodoNotes())
    val todoNotes: StateFlow<List<MaintenanceTodoNote>> = _todoNotes.asStateFlow()

    private val _costPeriodFilter = MutableStateFlow(CostPeriodFilter.ALL_TIME)
    val costPeriodFilter: StateFlow<CostPeriodFilter> = _costPeriodFilter.asStateFlow()

    private val _selectedCostYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _selectedCostMonthZeroBased = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))

    private val _selectedCostTagFilterId = MutableStateFlow<Long?>(null)
    val selectedCostTagFilterId: StateFlow<Long?> = _selectedCostTagFilterId.asStateFlow()

    private val _selectedCostCategoryFilter = MutableStateFlow<PrimaryExpenseCategory?>(null)
    val selectedCostCategoryFilter: StateFlow<PrimaryExpenseCategory?> = _selectedCostCategoryFilter.asStateFlow()

    private val _fuelAnchorMode = MutableStateFlow(loadSavedFuelAnchorMode())
    val fuelAnchorMode: StateFlow<FuelAnchorMode> = _fuelAnchorMode.asStateFlow()

    private val _selectedFuelAnchorStartKey = MutableStateFlow<String?>(null)
    private val _selectedFuelAnchorEndKey = MutableStateFlow<String?>(null)

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    // Dialog & Sheet States
    val quickLogTask = MutableStateFlow<MaintenanceTaskTemplate?>(null)
    val showAddFuelDialog = MutableStateFlow(false)
    val fuelShortcutContext = MutableStateFlow<QuickActionShortcut?>(null)
    val showQuickEntryDialog = MutableStateFlow(false)
    val quickEntryInitialType = MutableStateFlow("SERVICE")
    val quickEntryPreset = MutableStateFlow(QuickEntryPreset())
    val showCustomizeQuickActionsDialog = MutableStateFlow(false)
    val showBackupRestoreDialog = MutableStateFlow(false)
    val backupPreviewData = MutableStateFlow<BackupData?>(null)
    val pendingBackupJson = MutableStateFlow<String?>(null)
    val editingVehicle = MutableStateFlow<Vehicle?>(null)
    val showVehicleDialog = MutableStateFlow(false)
    val editingTask = MutableStateFlow<MaintenanceTaskTemplate?>(null)
    val showTaskDialog = MutableStateFlow(false)
    val showReorderCareTasksDialog = MutableStateFlow(false)
    val showVehicleSwitcher = MutableStateFlow(false)
    val showUpdateOdoDialog = MutableStateFlow(false)

    // Duplicate detection prompt state (+ pending secondary labels if user accepts duplicate/replace)
    val duplicatePrompt = MutableStateFlow<DuplicatePromptData?>(null)
    private var pendingDuplicateLabels: List<String> = emptyList()

    // Edit record state
    val editingRecord = MutableStateFlow<MaintenanceRecord?>(null)

    // Maintenance tab dialog states
    val showAddRuleDialog = MutableStateFlow(false)
    val editingRule = MutableStateFlow<MaintenanceScheduleRule?>(null)
    val showAddMaintenanceRecordDialog = MutableStateFlow(false)

    // CarCare Dialog & Event states
    val showCleanupDialog = MutableStateFlow(false)
    val showOdoCheckpointDialog = MutableStateFlow(false)
    val showBatchCareDialog = MutableStateFlow(false)
    val showUniversalExpensePickerDialog = MutableStateFlow(false)
    val showLocationSettingsDialog = MutableStateFlow(false)
    val batchCareInitialTaskIds = MutableStateFlow<Set<Long>>(emptySet())
    val undoCareCheckInPayload = MutableStateFlow<UndoCareCheckInPayload?>(null)

    init {
        val database = AppDatabase.getDatabase(application)
        repository = CarCareRepository(database)
        tagRepository = ExpenseTagRepository(database)
        checkpointRepository = CheckpointRepository(database)
        careCheckInService = CareCheckInService(database)

        allVehicles = repository.allVehicles.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allTasks = repository.allTasks.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        quickTasks = repository.quickTasks.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allRecords = repository.allRecords.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allTags = tagRepository.allTags.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        activeTags = tagRepository.activeTags.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allLabels = tagRepository.allLabels.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allSecondaryCrossRefs = tagRepository.allSecondaryCrossRefs.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allDefaultMappings = tagRepository.allDefaultMappings.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        allRecordTaskCrossRefs = repository.allRecordTaskCrossRefs.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        FormatUtils.currentLanguage = _appLanguage.value
        FormatUtils.currentDateFormat = _dateFormatPattern.value
        FormatUtils.currentNumberFormat = _numberFormatPattern.value

        viewModelScope.launch {
            repository.purgeExpiredTrash()
            val skipSeedAfterWipe = prefs.getBoolean("skip_default_seed_after_wipe", false)
            if (!skipSeedAfterWipe) {
                val tagsSeededOnce = prefs.getBoolean("initial_tags_seeded_once", false)
                val mappingsSeededOnce = prefs.getBoolean("initial_mappings_seeded_once", false)
                repository.initializeDefaultDataIfEmpty(
                    initialTagsSeededOnce = tagsSeededOnce,
                    initialMappingsSeededOnce = mappingsSeededOnce
                )
                if (!tagsSeededOnce || !mappingsSeededOnce) {
                    prefs.edit()
                        .putBoolean("initial_tags_seeded_once", true)
                        .putBoolean("initial_mappings_seeded_once", true)
                        .apply()
                }
                if (!prefs.getBoolean("car_care_defaults_reconciled", false)) {
                    repository.ensureMissingEssentialTasks()
                    prefs.edit().putBoolean("car_care_defaults_reconciled", true).apply()
                }
            }
        }

        // Auto select default vehicle and sync FormatUtils active vehicle unit config
        viewModelScope.launch {
            repository.allVehicles.collect { list ->
                if (list.isNotEmpty()) {
                    if (_selectedVehicleId.value == null || list.none { it.id == _selectedVehicleId.value }) {
                        val defaultCar = list.find { it.isDefault } ?: list.first()
                        _selectedVehicleId.value = defaultCar.id
                    }
                    val currentCar = list.find { it.id == _selectedVehicleId.value } ?: list.find { it.isDefault } ?: list.first()
                    FormatUtils.currentUnitConfig = currentCar.unitConfig()
                }
            }
        }
    }

    private fun loadSavedThemeMode(): ThemeMode {
        val raw = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return try {
            ThemeMode.valueOf(raw)
        } catch (e: Exception) {
            Log.w("CarCareViewModel", "Invalid saved theme_mode='$raw', falling back to SYSTEM", e)
            ThemeMode.SYSTEM
        }
    }

    private fun loadSavedAppLanguage(): AppLanguage {
        val raw = prefs.getString("app_language", AppLanguage.VI.code)
        return AppLanguage.fromCode(raw)
    }

    private fun loadSavedDateFormatPattern(): DateFormatPattern {
        val raw = prefs.getString("date_format_pattern", DateFormatPattern.DMY.code)
        return DateFormatPattern.fromCode(raw)
    }

    private fun loadSavedNumberFormatPattern(): NumberFormatPattern {
        val raw = prefs.getString("number_format_pattern", NumberFormatPattern.AUTO.code)
        return NumberFormatPattern.fromCode(raw)
    }

    private fun loadSavedLocationCatalog(): LocationCatalog {
        val lang = loadSavedAppLanguage()
        val raw = prefs.getString("location_catalog_json", null)
        return LocationCatalog.fromJson(raw, lang)
    }

    private fun persistLocationCatalog(catalog: LocationCatalog) {
        _locationCatalog.value = catalog
        prefs.edit().putString("location_catalog_json", catalog.toJson()).apply()
    }

    fun addCustomLocation(category: LocationCategory, name: String) {
        val updated = _locationCatalog.value.addLocation(category, name)
        if (updated != _locationCatalog.value) {
            persistLocationCatalog(updated)
        }
    }

    fun removeCustomLocation(category: LocationCategory, name: String) {
        val updated = _locationCatalog.value.removeLocation(category, name)
        persistLocationCatalog(updated)
    }

    fun setDefaultLocation(category: LocationCategory, name: String) {
        val updated = _locationCatalog.value.setDefaultLocation(category, name)
        persistLocationCatalog(updated)
    }

    fun resetLocationCategory(category: LocationCategory) {
        val updated = _locationCatalog.value.resetCategory(category, _appLanguage.value)
        persistLocationCatalog(updated)
    }

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        FormatUtils.currentLanguage = language
        prefs.edit().putString("app_language", language.code).apply()
        if (!prefs.contains("location_catalog_json")) {
            _locationCatalog.value = LocationCatalog.defaultFor(language)
        }
    }

    fun setDateFormatPattern(pattern: DateFormatPattern) {
        _dateFormatPattern.value = pattern
        FormatUtils.currentDateFormat = pattern
        prefs.edit().putString("date_format_pattern", pattern.code).apply()
    }

    fun setNumberFormatPattern(pattern: NumberFormatPattern) {
        _numberFormatPattern.value = pattern
        FormatUtils.currentNumberFormat = pattern
        prefs.edit().putString("number_format_pattern", pattern.code).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
    }

    fun cycleThemeMode() {
        val next = when (_themeMode.value) {
            ThemeMode.SYSTEM -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        viewModelScope.launch {
            val strings = AppStrings.forLanguage(_appLanguage.value)
            val label = when (next) {
                ThemeMode.SYSTEM -> strings.themeSystem
                ThemeMode.DARK -> strings.themeDark
                ThemeMode.LIGHT -> strings.themeLight
            }
            _userMessage.emit("${strings.themeTitle}: $label")
        }
    }

    private fun loadSavedFuelAnchorMode(): FuelAnchorMode {
        return FuelAnchorMode.COMBINED
    }

    fun setFuelAnchorMode(mode: FuelAnchorMode) {
        _fuelAnchorMode.value = mode
        prefs.edit().putString("fuel_anchor_mode", mode.name).apply()
    }

    private fun loadSavedQuickActions(): List<QuickActionShortcut> {
        val raw = prefs.getString("custom_quick_actions_json", null)
        return QuickActionDefaults.deserialize(raw)
    }

    private fun persistQuickActions(updated: List<QuickActionShortcut>) {
        val normalized = updated.mapIndexed { index, item -> item.copy(sortOrder = index) }
        _quickActions.value = normalized
        prefs.edit().putString("custom_quick_actions_json", QuickActionDefaults.serialize(normalized)).apply()
    }

    fun triggerQuickAction(shortcut: QuickActionShortcut) {
        if (shortcut.actionType == "FUEL") {
            fuelShortcutContext.value = shortcut
            showAddFuelDialog.value = true
        } else {
            val usePresetTitle = if (!shortcut.isBuiltIn || shortcut.presetTitle.isNotBlank()) {
                shortcut.presetTitle.ifBlank { shortcut.title }
            } else null
            quickEntryInitialType.value = shortcut.actionType
            quickEntryPreset.value = QuickEntryPreset(
                type = shortcut.actionType,
                title = usePresetTitle,
                cost = if (shortcut.presetCost > 0.0) shortcut.presetCost else null,
                location = shortcut.presetLocation.ifBlank { null },
                iconKey = shortcut.iconKey,
                quickActionId = shortcut.id,
                defaultExpenseTagId = shortcut.defaultExpenseTagId
            )
            showQuickEntryDialog.value = true
        }
    }

    fun toggleQuickActionEnabled(id: String) {
        val updated = _quickActions.value.map { item ->
            if (item.id == id) item.copy(isEnabled = !item.isEnabled) else item
        }
        persistQuickActions(updated)
    }

    fun moveQuickAction(id: String, moveUp: Boolean) {
        val list = _quickActions.value.toMutableList()
        val index = list.indexOfFirst { it.id == id }
        if (index == -1) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in list.indices) return
        val item = list.removeAt(index)
        list.add(targetIndex, item)
        persistQuickActions(list)
    }

    fun saveQuickAction(shortcut: QuickActionShortcut) {
        val list = _quickActions.value.toMutableList()
        val existingIdx = list.indexOfFirst { it.id == shortcut.id }
        if (existingIdx >= 0) {
            list[existingIdx] = shortcut
        } else {
            list.add(shortcut.copy(sortOrder = list.size))
        }
        persistQuickActions(list)
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (existingIdx >= 0) {
                    if (isVi) "Đã cập nhật nút: ${shortcut.title}" else "Updated shortcut: ${shortcut.title}"
                } else {
                    if (isVi) "Đã thêm nút ghi nhận nhanh: ${shortcut.title}" else "Added shortcut: ${shortcut.title}"
                }
            )
        }
    }

    fun deleteQuickAction(id: String) {
        val target = _quickActions.value.find { it.id == id } ?: return
        if (target.isBuiltIn) {
            toggleQuickActionEnabled(id)
        } else {
            val updated = _quickActions.value.filterNot { it.id == id }
            persistQuickActions(updated)
            viewModelScope.launch {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    if (isVi) "Đã xoá nút: ${target.title}" else "Deleted shortcut: ${target.title}"
                )
            }
        }
    }

    fun resetQuickActionsToDefault() {
        persistQuickActions(QuickActionDefaults.builtInDefaults())
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) "Đã khôi phục các nút ghi nhận nhanh mặc định"
                else "Restored default quick action shortcuts"
            )
        }
    }

    fun openQuickEntry(initialType: String) {
        quickEntryInitialType.value = initialType
        quickEntryPreset.value = QuickEntryPreset(type = initialType)
        showQuickEntryDialog.value = true
    }

    fun openQuickEntryWithCombo(tierPreset: HondaCityMaintenanceDefaults.HondaServiceTierPreset) {
        quickEntryInitialType.value = "SERVICE"
        quickEntryPreset.value = QuickEntryPreset(
            type = "SERVICE",
            title = tierPreset.title,
            cost = tierPreset.estimatedCostVnd,
            location = tierPreset.defaultLocation,
            iconKey = "oil_change",
            items = tierPreset.items,
            ruleItemKeys = tierPreset.ruleItemKeys,
            serviceMilestoneKey = tierPreset.key
        )
        showQuickEntryDialog.value = true
    }

    fun setCostPeriodFilter(filter: CostPeriodFilter) {
        _costPeriodFilter.value = filter
    }

    fun setCostTagFilter(tagId: Long?) {
        _selectedCostTagFilterId.value = tagId
    }

    fun setCostCategoryFilter(category: PrimaryExpenseCategory?) {
        _selectedCostCategoryFilter.value = category
    }

    fun selectCostMonth(year: Int, monthZeroBased: Int) {
        _selectedCostYear.value = year
        _selectedCostMonthZeroBased.value = monthZeroBased.coerceIn(0, 11)
        _costPeriodFilter.value = CostPeriodFilter.THIS_MONTH
    }

    fun stepCostMonth(deltaMonths: Int) {
        val cal = Calendar.getInstance().apply {
            set(_selectedCostYear.value, _selectedCostMonthZeroBased.value, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        val now = Calendar.getInstance()
        val nowKey = now.get(Calendar.YEAR) * 12 + now.get(Calendar.MONTH)
        val targetKey = cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        if (targetKey <= nowKey) {
            _selectedCostYear.value = cal.get(Calendar.YEAR)
            _selectedCostMonthZeroBased.value = cal.get(Calendar.MONTH)
        }
        _costPeriodFilter.value = CostPeriodFilter.THIS_MONTH
    }

    fun selectCostYear(year: Int) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        _selectedCostYear.value = year.coerceAtMost(currentYear)
        _costPeriodFilter.value = CostPeriodFilter.THIS_YEAR
    }

    fun stepCostYear(deltaYears: Int) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val nextYear = (_selectedCostYear.value + deltaYears).coerceAtMost(currentYear)
        _selectedCostYear.value = nextYear
        _costPeriodFilter.value = CostPeriodFilter.THIS_YEAR
    }

    fun selectFuelAnchorStart(anchorKey: String) {
        _selectedFuelAnchorStartKey.value = anchorKey
    }

    fun selectFuelAnchorEnd(anchorKey: String) {
        _selectedFuelAnchorEndKey.value = anchorKey
    }

    fun selectFuelAnchorPair(startKey: String?, endKey: String?) {
        _fuelAnchorMode.value = FuelAnchorMode.COMBINED
        prefs.edit().putString("fuel_anchor_mode", FuelAnchorMode.COMBINED.name).apply()
        _selectedFuelAnchorStartKey.value = startKey
        _selectedFuelAnchorEndKey.value = endKey
    }

    // Active vehicle object
    val activeVehicle: StateFlow<Vehicle?> = combine(allVehicles, _selectedVehicleId) { list, id ->
        val car = list.find { it.id == id } ?: list.find { it.isDefault } ?: list.firstOrNull()
        if (car != null) {
            FormatUtils.currentUnitConfig = car.unitConfig()
        }
        car
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeVehicleUnitConfig: StateFlow<VehicleUnitConfig> = activeVehicle
        .map { it?.unitConfig() ?: VehicleUnitConfig.Default }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VehicleUnitConfig.Default)

    // Current vehicle records (active only)
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentVehicleRecords: StateFlow<List<MaintenanceRecord>> = _selectedVehicleId.flatMapLatest { id ->
        if (id != null) repository.getRecordsForVehicle(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Trashed records for active vehicle (soft-deleted via Data Cleanup, 30-day retention)
    @OptIn(ExperimentalCoroutinesApi::class)
    val trashedRecordsForActiveVehicle: StateFlow<List<MaintenanceRecord>> = _selectedVehicleId.flatMapLatest { id ->
        if (id != null) repository.getTrashedRecordsForVehicle(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Candidate 0-cost Car Care records older than 1 month for active vehicle
    val cleanupCandidateRecords: StateFlow<List<MaintenanceRecord>> = currentVehicleRecords
        .map { records -> CarCareCleanupPolicy.findCleanupCandidates(records) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Current vehicle ODO Checkpoints
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentVehicleCheckpoints: StateFlow<List<OdoCheckpointEntity>> = _selectedVehicleId.flatMapLatest { id ->
        if (id != null) checkpointRepository.getCheckpointsForVehicle(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Sanitized ODO timeline (identifies historical entries that violate monotonic day rule)
    val sanitizedOdoTimeline: StateFlow<OdoSanitizedTimeline> = combine(
        currentVehicleRecords,
        currentVehicleCheckpoints
    ) { records, checkpoints ->
        OdoTimelineBoundsResolver.sanitizeTimeline(
            records = records,
            checkpoints = checkpoints
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OdoSanitizedTimeline())

    // Latest ODO Check-in (across Checkpoints and ODO-bearing records)
    val latestOdoCheckIn: StateFlow<LatestOdoCheckIn?> = combine(
        currentVehicleCheckpoints,
        currentVehicleRecords
    ) { checkpoints, records ->
        OdoCheckInResolver.resolveLatestCheckIn(checkpoints, records)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Maintenance Schedule Rules for active vehicle
    @OptIn(ExperimentalCoroutinesApi::class)
    val scheduleRules: StateFlow<List<MaintenanceScheduleRule>> = _selectedVehicleId.flatMapLatest { id ->
        if (id != null) repository.getRulesForVehicle(id) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentVehicleFuelRecords: StateFlow<List<MaintenanceRecord>> = currentVehicleRecords
        .map { records -> records.filter { it.type == "FUEL" } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Unified Care task histories (merges legacy taskTemplateId + RecordTaskCrossRef batch logs)
    val careTaskHistories: StateFlow<Map<Long, CareTaskEffectiveHistory>> = combine(
        allTasks,
        currentVehicleRecords,
        allRecordTaskCrossRefs,
        currentVehicleCheckpoints
    ) { tasks, records, crossRefs, checkpoints ->
        CareTaskHistoryCalculator.buildTaskHistories(
            tasks = tasks,
            records = records,
            crossRefs = crossRefs,
            checkpoints = checkpoints
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Per-vehicle Smart Sorted Dashboard Pinned Quick Tasks (excluding archived tasks)
    val dashboardTaskItems: StateFlow<List<DashboardTaskUiItem>> = combine(
        allTasks,
        currentVehicleRecords,
        allRecordTaskCrossRefs,
        currentVehicleCheckpoints
    ) { tasks, records, crossRefs, checkpoints ->
        val displayTasks = CarCareOrderHelper.sortedForDisplay(
            tasks.filter { !it.isArchived && it.isPinnedToQuickActions }
        )

        val sanitized = OdoTimelineBoundsResolver.sanitizeTimeline(records, checkpoints)
        val histories = CareTaskHistoryCalculator.buildTaskHistories(displayTasks, records, crossRefs, checkpoints)

        displayTasks
            .map { task ->
                val history = histories[task.id]
                val latestByTitle = records
                    .filter { it.title.equals(task.title, ignoreCase = true) }
                    .maxByOrNull { it.timestamp }
                val latestValidOdoByTitle = records
                    .filter {
                        it.title.equals(task.title, ignoreCase = true) &&
                            it.odometer > 0 &&
                            !sanitized.isRecordIgnored(it.id)
                    }
                    .maxByOrNull { it.timestamp }
                val latestTime = listOfNotNull(history?.lastPerformedAt, latestByTitle?.timestamp).maxOrNull()
                val latestOdo = when {
                    history?.lastPerformedAt != null && (latestValidOdoByTitle == null || history.lastPerformedAt >= latestValidOdoByTitle.timestamp) ->
                        history.lastPerformedOdo ?: latestValidOdoByTitle?.odometer
                    else -> latestValidOdoByTitle?.odometer ?: history?.lastPerformedOdo
                }
                DashboardTaskUiItem(
                    task = task,
                    lastPerformedAt = latestTime,
                    lastPerformedOdo = latestOdo
                )
            }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Monthly summary calculation
    val monthlySummary: StateFlow<MonthlyExpenseSummary> = combine(
        currentVehicleRecords,
        activeVehicle,
        _appLanguage
    ) { records, _, lang ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        var total = 0.0
        var fuel = 0.0
        var maintenance = 0.0
        var diyCount = 0
        var liters = 0.0

        val itemCalendar = Calendar.getInstance()
        for (record in records) {
            itemCalendar.timeInMillis = record.timestamp
            if (itemCalendar.get(Calendar.MONTH) == currentMonth && itemCalendar.get(Calendar.YEAR) == currentYear) {
                total += record.cost
                if (record.type == "FUEL") {
                    fuel += record.cost
                    liters += (record.fuelLiters ?: 0.0)
                } else {
                    maintenance += record.cost
                    if (ExpenseCategories.isCarCareType(record.type)) {
                        diyCount++
                    }
                }
            }
        }

        val monthName = if (lang == AppLanguage.VI) {
            "Tháng ${currentMonth + 1}/${currentYear}"
        } else {
            "${currentMonth + 1}/${currentYear}"
        }
        MonthlyExpenseSummary(
            totalCost = total,
            fuelCost = fuel,
            maintenanceCost = maintenance,
            diyCount = diyCount,
            fuelLiters = liters,
            monthName = monthName
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonthlyExpenseSummary())

    // Fuel Analytics (L/100km or MPG, cost/distance, weighted avg price — tag-neutral & checkpoint-aware)
    val fuelAnalytics: StateFlow<FuelAnalytics> = combine(
        combine(currentVehicleRecords, currentVehicleCheckpoints, _fuelAnchorMode) { records, checkpoints, mode ->
            Triple(records, checkpoints, mode)
        },
        combine(_appLanguage, _dateFormatPattern, activeVehicle) { lang, dateFmt, car ->
            Triple(lang, dateFmt, car)
        }
    ) { left, right ->
        FuelIntervalMeasurementUseCase.calculate(
            records = left.first,
            checkpoints = left.second,
            anchorMode = left.third,
            language = right.first,
            datePattern = right.second,
            unitConfig = right.third?.unitConfig() ?: VehicleUnitConfig.Default
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FuelAnalytics())

    // Smart defaults remembered from recent fuel/charge records for quick 3-second entry
    val fuelDraftDefaults: StateFlow<FuelDraftDefaults> = combine(
        currentVehicleFuelRecords,
        activeVehicle,
        _locationCatalog,
        latestOdoCheckIn
    ) { fuelRecords, vehicle, catalog, checkIn ->
        val sortedFuel = fuelRecords.sortedByDescending { it.timestamp }
        val lastPriceRecord = sortedFuel.firstOrNull { (it.fuelPricePerLiter ?: 0.0) > 0.0 }
        val derivedPrice = lastPriceRecord?.fuelPricePerLiter
            ?: sortedFuel.firstOrNull { it.cost > 0.0 && (it.fuelLiters ?: 0.0) > 0.0 }
                ?.let { it.cost / it.fuelLiters!! }
        val locationCategory = if (vehicle?.isElectric() == true) {
            LocationCategory.EV_CHARGER
        } else {
            LocationCategory.GAS_STATION
        }
        val configuredDefault = catalog.defaultFor(locationCategory)
        FuelDraftDefaults(
            lastPricePerLiter = derivedPrice,
            lastStation = configuredDefault,
            suggestedOdo = checkIn?.odometer ?: vehicle?.currentOdo ?: 0
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FuelDraftDefaults())

    // Operating Cost Breakdown Analytics (period-filtered + primary category filter + selectable month/year + fun fact)
    val operatingCostAnalytics: StateFlow<OperatingCostAnalytics> = combine(
        combine(currentVehicleRecords, activeVehicle, allTasks, allRecordTaskCrossRefs, currentVehicleCheckpoints) { recs, car, tasks, refs, checkpoints ->
            Quint(recs, car, tasks, refs, checkpoints)
        },
        combine(_costPeriodFilter, _selectedCostYear, _selectedCostMonthZeroBased, _selectedCostCategoryFilter, _appLanguage) { period, yr, mo, cat, lang ->
            Quint(period, yr, mo, cat, lang)
        }
    ) { left, right ->
        val car = left.second
        OperatingCostAnalyzer.calculate(
            records = left.first,
            currentVehicleOdo = car?.currentOdo ?: 0,
            periodFilter = right.first,
            selectedYear = right.second,
            selectedMonthZeroBased = right.third,
            selectedCategoryFilter = right.fourth,
            taskTemplates = left.third,
            taskCrossRefs = left.fourth,
            checkpoints = left.fifth,
            unitConfig = car?.unitConfig() ?: VehicleUnitConfig.Default,
            language = right.fifth
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OperatingCostAnalytics())

    // Cost Analytics with Primary Expense Tags + Secondary Labels (conservative total invariant)
    val costAnalyticsWithTags: StateFlow<CostAnalyticsWithTags> = combine(
        combine(currentVehicleRecords, allTags, allLabels, allSecondaryCrossRefs, currentVehicleCheckpoints) { recs, tags, labels, refs, checkpoints ->
            Quint(recs, tags, labels, refs, checkpoints)
        },
        combine(activeVehicle, _costPeriodFilter, _selectedCostYear, _selectedCostMonthZeroBased, _selectedCostTagFilterId) { car, period, yr, mo, tagFilter ->
            Quint(car, period, yr, mo, tagFilter)
        },
        _appLanguage
    ) { left, right, lang ->
        ExpenseAnalyticsCalculator.calculate(
            records = left.first,
            tags = left.second,
            labels = left.third,
            labelCrossRefs = left.fourth,
            currentVehicleOdo = right.first?.currentOdo ?: 0,
            periodFilter = right.second,
            selectedYear = right.third,
            selectedMonthZeroBased = right.fourth,
            selectedTagFilterId = right.fifth,
            checkpoints = left.fifth,
            unitConfig = right.first?.unitConfig() ?: VehicleUnitConfig.Default,
            language = lang
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CostAnalyticsWithTags())

    // Last 6 months bar breakdown for Fuel (cash & time-prorated) and Maintenance
    val sixMonthsBreakdown: StateFlow<List<MonthSpendBar>> = combine(
        currentVehicleRecords,
        activeVehicle,
        _appLanguage
    ) { records, _, lang ->
        FormatUtils.currentLanguage = lang
        FuelIntervalMeasurementUseCase.computeSixMonthsBreakdown(records, language = lang)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Unified Anchor-based Fuel Interval Summary (Maintenance + ODO Checkpoints + Combined)
    val fuelAnchorIntervalSummary: StateFlow<FuelAnchorIntervalSummary> = combine(
        combine(
            currentVehicleRecords,
            currentVehicleCheckpoints,
            _fuelAnchorMode,
            _selectedFuelAnchorStartKey,
            _selectedFuelAnchorEndKey
        ) { records, checkpoints, mode, startKey, endKey ->
            Quint(records, checkpoints, mode, startKey, endKey)
        },
        combine(_appLanguage, _dateFormatPattern, activeVehicle) { lang, dateFmt, car ->
            Triple(lang, dateFmt, car)
        }
    ) { left, right ->
        FuelIntervalMeasurementUseCase.computeAnchorIntervalConsumption(
            allRecords = left.first,
            checkpoints = left.second,
            anchorMode = left.third,
            selectedStartKey = left.fourth,
            selectedEndKey = left.fifth,
            language = right.first,
            datePattern = right.second,
            unitConfig = right.third?.unitConfig() ?: VehicleUnitConfig.Default
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FuelAnchorIntervalSummary())

    private fun loadSavedTodoNotes(): List<MaintenanceTodoNote> {
        val raw = prefs.getString("maintenance_todo_notes_json", null)
        val parsed = MaintenanceTodoSerializer.deserialize(raw)
        val purged = MaintenanceTodoTrashPolicy.purgeExpired(parsed)
        if (purged.size != parsed.size) {
            prefs.edit().putString("maintenance_todo_notes_json", MaintenanceTodoSerializer.serialize(purged)).apply()
        }
        return purged
    }

    private fun persistTodoNotes(updated: List<MaintenanceTodoNote>) {
        val purged = MaintenanceTodoTrashPolicy.purgeExpired(updated)
        _todoNotes.value = purged
        prefs.edit().putString("maintenance_todo_notes_json", MaintenanceTodoSerializer.serialize(purged)).apply()
    }

    fun addTodoNote(content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        val newNote = MaintenanceTodoNote(
            id = "todo_${UUID.randomUUID().toString().take(8)}",
            vehicleId = 0L,
            content = trimmed,
            isDone = false,
            createdAt = System.currentTimeMillis(),
            trashedAt = null
        )
        persistTodoNotes(listOf(newNote) + _todoNotes.value)
    }

    fun toggleTodoNote(noteId: String) {
        val now = System.currentTimeMillis()
        val updated = _todoNotes.value.map { note ->
            if (note.id == noteId) {
                val nextInTrash = !MaintenanceTodoTrashPolicy.isInTrash(note)
                note.copy(
                    isDone = nextInTrash,
                    trashedAt = if (nextInTrash) now else null
                )
            } else {
                note
            }
        }
        persistTodoNotes(updated)
    }

    fun moveTodoNoteToTrash(noteId: String) {
        val now = System.currentTimeMillis()
        val updated = _todoNotes.value.map { note ->
            if (note.id == noteId) note.copy(isDone = true, trashedAt = now) else note
        }
        persistTodoNotes(updated)
    }

    fun editTodoNote(note: MaintenanceTodoNote, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isEmpty()) return
        val updated = _todoNotes.value.map { item ->
            if (item.id == note.id) item.copy(content = trimmed) else item
        }
        persistTodoNotes(updated)
    }

    fun deleteTodoNote(noteId: String) {
        val updated = _todoNotes.value.filterNot { it.id == noteId }
        persistTodoNotes(updated)
    }

    fun emptyTodoTrash() {
        val updated = _todoNotes.value.filterNot { MaintenanceTodoTrashPolicy.isInTrash(it) }
        persistTodoNotes(updated)
    }

    fun selectVehicle(vehicleId: Long) {
        _selectedVehicleId.value = vehicleId
        showVehicleSwitcher.value = false
    }

    private fun checkDuplicateAndProceed(
        newRecord: MaintenanceRecord,
        secondaryLabels: List<String> = emptyList(),
        onNoDuplicate: suspend () -> Unit
    ) {
        viewModelScope.launch {
            val duplicate = repository.findDuplicateOnSameDay(
                newRecord.vehicleId,
                newRecord.title,
                newRecord.timestamp
            )
            if (duplicate != null) {
                pendingDuplicateLabels = secondaryLabels
                duplicatePrompt.value = DuplicatePromptData(
                    existingRecord = duplicate,
                    newRecord = newRecord
                )
            } else {
                pendingDuplicateLabels = emptyList()
                onNoDuplicate()
            }
        }
    }

    fun dismissDuplicatePrompt() {
        pendingDuplicateLabels = emptyList()
        duplicatePrompt.value = null
    }

    fun logTaskInstant(task: MaintenanceTaskTemplate) {
        val car = activeVehicle.value ?: return
        val now = System.currentTimeMillis()
        val lang = _appLanguage.value
        val isVi = lang == AppLanguage.VI
        val strings = AppStrings.forLanguage(lang)
        val displayTitle = strings.carCareSubItemTitle(task.title)
        val defaultLocation = if (ExpenseCategories.isCarWashItem(task.iconKey, task.title)) {
            LocationCatalog.defaultCarWashLocation(task.defaultCost, lang)
        } else {
            _locationCatalog.value.defaultFor(
                LocationCategory.categoryForRecordType(task.category, car.isElectric())
            )
        }
        val resolvedTagId = DefaultExpenseTagResolver.resolveDefaultTagId(
            recordType = task.category,
            vehicleId = car.id,
            taskTemplateId = task.id,
            mappings = allDefaultMappings.value,
            tags = activeTags.value,
            itemTitle = task.title,
            historicalRecords = currentVehicleRecords.value
        )
        val quickNote = if (isVi) "Ghi nhận nhanh: $displayTitle" else "Quick log: $displayTitle"
        val draft = MaintenanceRecord(
            vehicleId = car.id,
            taskTemplateId = task.id,
            title = task.title,
            type = task.category,
            iconKey = task.iconKey,
            cost = task.defaultCost,
            timestamp = now,
            odometer = 0,
            itemsDone = task.title,
            notes = quickNote,
            location = defaultLocation,
            primaryExpenseTagId = resolvedTagId
        )

        checkDuplicateAndProceed(draft) {
            val insertedId = repository.logMaintenanceEvent(
                vehicleId = car.id,
                taskTemplate = task,
                odometer = 0,
                cost = task.defaultCost,
                itemsDone = task.title,
                notes = quickNote,
                timestamp = now,
                primaryExpenseTagId = resolvedTagId,
                locationOverride = defaultLocation
            )
            undoCareCheckInPayload.value = UndoCareCheckInPayload(
                recordId = insertedId,
                taskTemplateIds = listOf(task.id),
                scheduleRuleIds = emptyList(),
                description = displayTitle
            )
        }
    }

    fun logTaskDetailed(
        task: MaintenanceTaskTemplate,
        odometer: Int,
        cost: Double,
        itemsDone: String,
        notes: String,
        timestamp: Long,
        primaryTagId: Long? = DefaultExpenseTagResolver.resolveDefaultTagId(
            recordType = task.category,
            vehicleId = activeVehicle.value?.id,
            taskTemplateId = task.id,
            mappings = allDefaultMappings.value,
            tags = activeTags.value,
            itemTitle = task.title,
            historicalRecords = currentVehicleRecords.value
        ),
        secondaryLabels: List<String> = emptyList()
    ) {
        val car = activeVehicle.value ?: return
        val defaultLocation = if (ExpenseCategories.isCarWashItem(task.iconKey, task.title)) {
            LocationCatalog.defaultCarWashLocation(cost, _appLanguage.value)
        } else {
            _locationCatalog.value.defaultFor(
                LocationCategory.categoryForRecordType(task.category, car.isElectric())
            )
        }
        val draft = MaintenanceRecord(
            vehicleId = car.id,
            taskTemplateId = task.id,
            title = task.title,
            type = task.category,
            iconKey = task.iconKey,
            cost = cost,
            timestamp = timestamp,
            odometer = odometer,
            itemsDone = itemsDone.ifEmpty { task.title },
            notes = notes,
            location = defaultLocation,
            primaryExpenseTagId = primaryTagId
        )

        checkDuplicateAndProceed(draft, secondaryLabels) {
            try {
                val insertedId = repository.logMaintenanceEvent(
                    vehicleId = car.id,
                    taskTemplate = task,
                    odometer = odometer,
                    cost = cost,
                    itemsDone = itemsDone.ifEmpty { task.title },
                    notes = notes,
                    timestamp = timestamp,
                    primaryExpenseTagId = primaryTagId,
                    locationOverride = defaultLocation
                )
                if (secondaryLabels.isNotEmpty()) {
                    tagRepository.setLabelsForRecord(insertedId, secondaryLabels)
                }
                quickLogTask.value = null
                undoCareCheckInPayload.value = UndoCareCheckInPayload(
                    recordId = insertedId,
                    taskTemplateIds = listOf(task.id),
                    scheduleRuleIds = emptyList(),
                    description = task.title
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun saveQuickEntryRecord(
        record: MaintenanceRecord,
        linkedRuleItemKeys: Set<String> = emptySet(),
        secondaryLabels: List<String> = emptyList()
    ) {
        val resolvedTagId = record.primaryExpenseTagId ?: DefaultExpenseTagResolver.resolveDefaultTagId(
            recordType = record.type,
            vehicleId = record.vehicleId,
            taskTemplateId = record.taskTemplateId,
            quickActionId = quickEntryPreset.value.quickActionId,
            quickActionShortcutDefaultTagId = quickEntryPreset.value.defaultExpenseTagId,
            mappings = allDefaultMappings.value,
            tags = activeTags.value,
            itemTitle = record.title,
            historicalRecords = currentVehicleRecords.value
        )
        val recordToSave = record.copy(primaryExpenseTagId = resolvedTagId)

        checkDuplicateAndProceed(recordToSave, secondaryLabels) {
            try {
                val insertedId = repository.insertRecord(recordToSave)
                if (secondaryLabels.isNotEmpty()) {
                    tagRepository.setLabelsForRecord(insertedId, secondaryLabels)
                }
                if (linkedRuleItemKeys.isNotEmpty()) {
                    repository.updateMultipleScheduleRulesLastPerformed(
                        vehicleId = recordToSave.vehicleId,
                        itemKeys = linkedRuleItemKeys,
                        timestamp = recordToSave.timestamp,
                        odometer = recordToSave.odometer,
                        linkedRecordId = insertedId
                    )
                } else {
                    repository.syncMatchingRulesForRecord(recordToSave.copy(id = insertedId))
                }
                showQuickEntryDialog.value = false
                val unitCfg = activeVehicleUnitConfig.value
                val lang = _appLanguage.value
                val moneyStr = FormatUtils.formatMoney(recordToSave.cost, unitCfg, lang)
                _userMessage.emit(
                    if (lang == AppLanguage.VI) "Đã lưu: ${recordToSave.title} ($moneyStr)"
                    else "Saved: ${recordToSave.title} ($moneyStr)"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun logFuel(
        cost: Double,
        liters: Double,
        pricePerLiter: Double,
        odometer: Int,
        location: String,
        notes: String,
        timestamp: Long,
        primaryTagId: Long? = DefaultExpenseTagResolver.resolveDefaultTagId(
            recordType = "FUEL",
            vehicleId = activeVehicle.value?.id,
            quickActionId = fuelShortcutContext.value?.id,
            quickActionShortcutDefaultTagId = fuelShortcutContext.value?.defaultExpenseTagId,
            mappings = allDefaultMappings.value,
            tags = activeTags.value,
            itemTitle = activeVehicle.value?.let { "Đổ xăng ${it.fuelType}" },
            historicalRecords = currentVehicleRecords.value
        ),
        secondaryLabels: List<String> = emptyList()
    ) {
        val car = activeVehicle.value ?: return
        val lang = _appLanguage.value
        val unitCfg = car.unitConfig()
        val isEv = car.isElectric()
        val isVi = lang == AppLanguage.VI
        val titleStr = if (isEv) {
            if (isVi) "Sạc điện (${car.fuelType})" else "EV Charge (${car.fuelType})"
        } else {
            if (isVi) "Đổ xăng ${car.fuelType}" else "Fuel ${car.fuelType}"
        }
        val itemsStr = if (liters > 0) {
            val vol = FormatUtils.formatLiters(liters, unitCfg, lang)
            if (isEv) {
                if (isVi) "Sạc $vol (${car.fuelType})" else "Charged $vol (${car.fuelType})"
            } else {
                if (isVi) "Đổ $vol (${car.fuelType})" else "Filled $vol (${car.fuelType})"
            }
        } else {
            if (isEv) {
                if (isVi) "Sạc điện (${car.fuelType})" else "EV Charge (${car.fuelType})"
            } else {
                if (isVi) "Đổ xăng (${car.fuelType})" else "Refuel (${car.fuelType})"
            }
        }
        val draft = MaintenanceRecord(
            vehicleId = car.id,
            title = titleStr,
            type = "FUEL",
            iconKey = "fuel",
            cost = cost,
            timestamp = timestamp,
            odometer = odometer,
            itemsDone = itemsStr,
            notes = notes.ifEmpty { itemsStr },
            location = location.trim(),
            fuelLiters = if (liters > 0) liters else null,
            fuelPricePerLiter = if (pricePerLiter > 0) pricePerLiter else null,
            isFullTank = true,
            primaryExpenseTagId = primaryTagId
        )

        checkDuplicateAndProceed(draft, secondaryLabels) {
            try {
                val insertedId = repository.insertRecord(draft)
                if (secondaryLabels.isNotEmpty()) {
                    tagRepository.setLabelsForRecord(insertedId, secondaryLabels)
                }
                showAddFuelDialog.value = false
                fuelShortcutContext.value = null
                val moneyStr = FormatUtils.formatMoney(cost, unitCfg, lang)
                _userMessage.emit(
                    if (isEv) {
                        if (isVi) "Đã ghi nhận sạc điện: $moneyStr" else "Logged charge: $moneyStr"
                    } else {
                        if (isVi) "Đã ghi nhận đổ xăng: $moneyStr" else "Logged fuel: $moneyStr"
                    }
                )
            } catch (e: IllegalArgumentException) {
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun replaceExistingRecord(existingId: Long, newRecord: MaintenanceRecord) {
        val labelsToSave = pendingDuplicateLabels
        viewModelScope.launch {
            try {
                val recordToSave = newRecord.copy(id = existingId)
                repository.updateRecord(recordToSave)
                tagRepository.setLabelsForRecord(existingId, labelsToSave)
                repository.syncMatchingRulesForRecord(recordToSave)
                pendingDuplicateLabels = emptyList()
                duplicatePrompt.value = null
                quickLogTask.value = null
                showAddFuelDialog.value = false
                fuelShortcutContext.value = null
                showQuickEntryDialog.value = false
                _userMessage.emit(
                    if (_appLanguage.value == AppLanguage.VI) "Đã thay thế bản ghi cũ trong ngày"
                    else "Replaced same-day record"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun saveDuplicateAsNew(newRecord: MaintenanceRecord) {
        val labelsToSave = pendingDuplicateLabels
        viewModelScope.launch {
            try {
                val insertedId = repository.insertRecord(newRecord)
                if (labelsToSave.isNotEmpty()) {
                    tagRepository.setLabelsForRecord(insertedId, labelsToSave)
                }
                repository.syncMatchingRulesForRecord(newRecord.copy(id = insertedId))
                pendingDuplicateLabels = emptyList()
                duplicatePrompt.value = null
                quickLogTask.value = null
                showAddFuelDialog.value = false
                fuelShortcutContext.value = null
                showQuickEntryDialog.value = false
                _userMessage.emit(
                    if (_appLanguage.value == AppLanguage.VI) "Đã lưu thêm bản ghi mới"
                    else "Saved as additional record"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun updateRecord(record: MaintenanceRecord, secondaryLabels: List<String>? = null) {
        viewModelScope.launch {
            try {
                repository.updateRecord(record)
                if (secondaryLabels != null) {
                    tagRepository.setLabelsForRecord(record.id, secondaryLabels)
                }
                editingRecord.value = null
                _userMessage.emit(
                    if (_appLanguage.value == AppLanguage.VI) "Đã cập nhật bản ghi"
                    else "Record updated"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun deleteRecord(record: MaintenanceRecord) {
        viewModelScope.launch {
            repository.deleteRecord(record)
            _userMessage.emit(
                if (_appLanguage.value == AppLanguage.VI) "Đã xoá bản ghi lịch sử"
                else "History record deleted"
            )
        }
    }

    fun saveVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            val trimmedName = vehicle.name.trim()
            if (trimmedName.isBlank()) {
                _userMessage.emit(if (isVi) "Vui lòng nhập tên xe" else "Please enter a vehicle name")
                return@launch
            }
            if (com.example.domain.VehicleNameValidator.isDuplicateName(
                    candidateName = trimmedName,
                    existingVehicles = allVehicles.value,
                    excludingVehicleId = vehicle.id
                )
            ) {
                _userMessage.emit(
                    if (isVi) "Tên xe \"$trimmedName\" đã tồn tại trong gara"
                    else "Vehicle name \"$trimmedName\" already exists in garage"
                )
                return@launch
            }
            val cleanedVehicle = vehicle.copy(
                name = trimmedName,
                plateNumber = vehicle.plateNumber.trim()
            )
            if (cleanedVehicle.id == 0L) {
                val wasWiped = prefs.getBoolean("skip_default_seed_after_wipe", false)
                val newId = repository.insertVehicle(cleanedVehicle)
                if (wasWiped) {
                    prefs.edit()
                        .putBoolean("skip_default_seed_after_wipe", false)
                        .putBoolean("initial_tags_seeded_once", true)
                        .putBoolean("initial_mappings_seeded_once", true)
                        .putBoolean("car_care_defaults_reconciled", true)
                        .apply()
                    repository.initializeDefaultDataIfEmpty(
                        initialTagsSeededOnce = false,
                        initialMappingsSeededOnce = false
                    )
                }
                _selectedVehicleId.value = newId
                _userMessage.emit(if (isVi) "Đã thêm xe mới: ${cleanedVehicle.name}" else "Added vehicle: ${cleanedVehicle.name}")
            } else {
                repository.updateVehicle(cleanedVehicle)
                _userMessage.emit(if (isVi) "Đã cập nhật xe: ${cleanedVehicle.name}" else "Updated vehicle: ${cleanedVehicle.name}")
            }
            showVehicleDialog.value = false
            editingVehicle.value = null
        }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            val isLastVehicle = allVehicles.value.size <= 1
            if (_selectedVehicleId.value == vehicle.id || isLastVehicle) {
                _selectedVehicleId.value = null
            }
            if (isLastVehicle) {
                prefs.edit()
                    .putBoolean("skip_default_seed_after_wipe", true)
                    .putBoolean("initial_tags_seeded_once", false)
                    .putBoolean("initial_mappings_seeded_once", false)
                    .putBoolean("car_care_defaults_reconciled", false)
                    .apply()
                persistTodoNotes(emptyList())
                repository.clearAllAppData()
                _userMessage.emit(
                    if (isVi) "Đã xóa toàn bộ dữ liệu ứng dụng"
                    else "All app data has been deleted"
                )
            } else {
                repository.deleteVehicle(vehicle)
                _userMessage.emit(
                    if (isVi) "Đã xoá xe: ${vehicle.name}"
                    else "Removed vehicle: ${vehicle.name}"
                )
            }
        }
    }

    fun saveTaskTemplate(task: MaintenanceTaskTemplate) {
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            if (task.id == 0L) {
                val nextSortOrder = if (task.sortOrder > 0) {
                    task.sortOrder
                } else {
                    (allTasks.value.maxOfOrNull { it.sortOrder } ?: 0) + 1
                }
                repository.insertTask(task.copy(sortOrder = nextSortOrder))
                _userMessage.emit(
                    if (isVi) "Đã thêm mục chăm sóc xe: ${task.title}"
                    else "Added care item: ${task.title}"
                )
            } else {
                repository.updateTask(task)
                _userMessage.emit(
                    if (isVi) "Đã cập nhật mục: ${task.title}"
                    else "Updated care item: ${task.title}"
                )
            }
            showTaskDialog.value = false
            editingTask.value = null
        }
    }

    fun moveDashboardTask(taskId: Long, delta: Int) {
        val displayed = dashboardTaskItems.value.map { it.task }
        val reorderedDisplayed = CarCareOrderHelper.moveTaskByDelta(displayed, taskId, delta)
        if (reorderedDisplayed == displayed) return
        persistReorderedTasks(reorderedDisplayed)
    }

    fun moveCareTaskInFullList(taskId: Long, delta: Int) {
        val activeTasks = CarCareOrderHelper.sortedForDisplay(allTasks.value.filter { !it.isArchived })
        val reorderedActive = CarCareOrderHelper.moveTaskByDelta(activeTasks, taskId, delta)
        if (reorderedActive == activeTasks) return
        persistReorderedTasks(reorderedActive)
    }

    fun reorderCareTasks(orderedTasks: List<MaintenanceTaskTemplate>) {
        val normalized = CarCareOrderHelper.normalizeSequentialOrder(orderedTasks)
        persistReorderedTasks(normalized)
    }

    fun resetCarCareTasksOrder() {
        val displayed = dashboardTaskItems.value.map { it.task }
        if (displayed.isEmpty()) return
        val resetDisplayed = CarCareOrderHelper.resetToDefaultOrder(displayed)
        persistReorderedTasks(resetDisplayed)
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) "Đã khôi phục thứ tự Chăm sóc xe mặc định"
                else "Restored default Car Care order"
            )
        }
    }

    fun resetAllCareTasksOrder() {
        val activeTasks = CarCareOrderHelper.sortedForDisplay(allTasks.value.filter { !it.isArchived })
        if (activeTasks.isEmpty()) return
        val resetActive = CarCareOrderHelper.resetToDefaultOrder(activeTasks)
        persistReorderedTasks(resetActive)
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) "Đã khôi phục thứ tự Chăm sóc xe mặc định"
                else "Restored default Car Care order"
            )
        }
    }

    private fun persistReorderedTasks(orderedDisplayed: List<MaintenanceTaskTemplate>) {
        val displayedIds = orderedDisplayed.map { it.id }.toSet()
        val remaining = CarCareOrderHelper.sortedForDisplay(
            allTasks.value.filter { it.id !in displayedIds }
        ).mapIndexed { idx, task ->
            task.copy(sortOrder = orderedDisplayed.size + idx + 1)
        }
        viewModelScope.launch {
            repository.reorderTasks(orderedDisplayed + remaining)
        }
    }

    fun deleteTaskTemplate(task: MaintenanceTaskTemplate) {
        viewModelScope.launch {
            repository.deleteTask(task)
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) "Đã xoá mục: ${task.title}"
                else "Deleted care item: ${task.title}"
            )
        }
    }

    fun toggleTaskReminder(task: MaintenanceTaskTemplate) {
        viewModelScope.launch {
            val next = !task.isReminderEnabled
            repository.updateTask(task.copy(isReminderEnabled = next))
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) {
                    if (next) "Đã bật nhắc hạn: ${task.title}" else "Đã tắt nhắc hạn: ${task.title}"
                } else {
                    if (next) "Enabled reminder: ${task.title}" else "Disabled reminder: ${task.title}"
                }
            )
        }
    }

    fun setTaskPinnedToQuickActions(task: MaintenanceTaskTemplate, pinned: Boolean) {
        viewModelScope.launch {
            repository.updateTask(
                task.copy(
                    isPinnedToQuickActions = pinned,
                    isArchived = false
                )
            )
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) {
                    if (pinned) "Đã bật \"${task.title}\" trên Tổng quan"
                    else "Đã ẩn \"${task.title}\" khỏi Tổng quan (vẫn giữ trong Nhiều mục)"
                } else {
                    if (pinned) "Pinned \"${task.title}\" to Overview"
                    else "Hidden \"${task.title}\" from Overview (kept in Multi-select)"
                }
            )
        }
    }

    fun toggleTaskPinnedToQuickActions(task: MaintenanceTaskTemplate) {
        val nextPinned = if (task.isArchived) true else !task.isPinnedToQuickActions
        setTaskPinnedToQuickActions(task, nextPinned)
    }

    fun toggleTaskArchived(task: MaintenanceTaskTemplate) {
        viewModelScope.launch {
            val next = !task.isArchived
            repository.updateTask(task.copy(isArchived = next))
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) {
                    if (next) "Đã lưu trữ mục: ${task.title}" else "Đã khôi phục mục: ${task.title}"
                } else {
                    if (next) "Archived item: ${task.title}" else "Restored item: ${task.title}"
                }
            )
        }
    }

    fun openBatchCareDialog(preselectedTaskIds: Set<Long> = emptySet()) {
        batchCareInitialTaskIds.value = preselectedTaskIds
        showBatchCareDialog.value = true
    }

    fun performBatchCareCheckIn(
        selectedTasks: List<MaintenanceTaskTemplate>,
        totalCost: Double,
        splitCostEvenlyInCrossRef: Boolean,
        odometer: Int,
        timestamp: Long,
        location: String,
        notes: String,
        primaryExpenseTagId: Long?,
        secondaryLabelNames: List<String>
    ) {
        val car = activeVehicle.value ?: return
        viewModelScope.launch {
            val result = careCheckInService.performBatchCheckIn(
                vehicleId = car.id,
                tasks = selectedTasks,
                totalCost = totalCost,
                splitCostEvenlyInCrossRef = splitCostEvenlyInCrossRef,
                odometer = odometer,
                timestamp = timestamp,
                location = location,
                notes = notes,
                primaryExpenseTagId = primaryExpenseTagId,
                secondaryLabelNames = secondaryLabelNames
            )
            result.onSuccess { checkIn ->
                showBatchCareDialog.value = false
                batchCareInitialTaskIds.value = emptySet()
                undoCareCheckInPayload.value = checkIn.undoPayload
            }.onFailure { err ->
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    err.localizedMessage ?: if (isVi) "Không thể ghi nhận công việc chăm sóc" else "Could not log care tasks"
                )
            }
        }
    }

    fun undoLastCareCheckIn() {
        val payload = undoCareCheckInPayload.value ?: return
        undoCareCheckInPayload.value = null
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            careCheckInService.undoBatchCheckIn(payload)
                .onSuccess {
                    _userMessage.emit(
                        if (isVi) "Đã hoàn tác: ${payload.description}"
                        else "Undone: ${payload.description}"
                    )
                }
                .onFailure { err ->
                    _userMessage.emit(
                        if (isVi) "Không thể hoàn tác: ${err.localizedMessage ?: "Lỗi dữ liệu"}"
                        else "Cannot undo: ${err.localizedMessage ?: "Data error"}"
                    )
                }
        }
    }

    fun clearUndoCareCheckIn() {
        undoCareCheckInPayload.value = null
    }

    fun addMissingEssentialTasks() {
        viewModelScope.launch {
            val added = repository.ensureMissingEssentialTasks()
            val isVi = _appLanguage.value == AppLanguage.VI
            if (added > 0) {
                _userMessage.emit(
                    if (isVi) "Đã bổ sung $added mục chăm sóc xe còn thiếu (Dưỡng ghế da, Phủ Ceramic, Xịt WD40...)"
                    else "Added $added missing car care items"
                )
            } else {
                _userMessage.emit(
                    if (isVi) "Tất cả các mục chăm sóc xe mặc định đã có sẵn"
                    else "All default car care items are already present"
                )
            }
        }
    }

    // Expense Tag & Label Management
    suspend fun createExpenseTag(name: String, colorKey: String, iconKey: String): Result<ExpenseTagEntity> =
        tagRepository.createTag(name, colorKey, iconKey)

    suspend fun updateExpenseTag(tagId: Long, newName: String, colorKey: String, iconKey: String): Result<ExpenseTagEntity> =
        tagRepository.updateTag(tagId, newName, colorKey, iconKey)

    fun reorderExpenseTags(orderedIds: List<Long>) {
        viewModelScope.launch {
            tagRepository.reorderTags(orderedIds)
        }
    }

    fun setExpenseTagArchived(tagId: Long, archived: Boolean) {
        viewModelScope.launch {
            tagRepository.setArchived(tagId, archived)
            if (!archived || _selectedCostTagFilterId.value == tagId) {
                // keep existing filter or let user inspect archived tag freely
            }
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) {
                    if (archived) "Đã lưu trữ Tag chi phí" else "Đã bỏ lưu trữ Tag chi phí"
                } else {
                    if (archived) "Archived expense tag" else "Unarchived expense tag"
                }
            )
        }
    }

    suspend fun mergeExpenseTags(sourceTagId: Long, targetTagId: Long): Result<Unit> =
        tagRepository.mergeTags(sourceTagId, targetTagId)

    suspend fun countRecordsUsingTag(tagId: Long): Int =
        tagRepository.countRecordsUsingTag(tagId)

    suspend fun countMappingsUsingTag(tagId: Long): Int =
        tagRepository.countMappingsUsingTag(tagId)

    suspend fun transferRecordsAndDeleteTag(tagId: Long, transferToTagId: Long?): Result<Int> =
        tagRepository.transferRecordsAndDeleteTag(tagId, transferToTagId)

    fun upsertDefaultTagMapping(scopeType: String, scopeKey: String, tagId: Long, vehicleId: Long? = null) {
        viewModelScope.launch {
            tagRepository.upsertDefaultMapping(scopeType, scopeKey, tagId, vehicleId)
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(if (isVi) "Đã lưu Tag mặc định" else "Saved default tag")
        }
    }

    fun deleteDefaultTagMapping(scopeType: String, scopeKey: String, vehicleId: Long? = null) {
        viewModelScope.launch {
            tagRepository.deleteDefaultMapping(scopeType, scopeKey, vehicleId)
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(if (isVi) "Đã xoá ánh xạ Tag mặc định" else "Removed default tag mapping")
        }
    }

    // Data Cleanup & 30-day Trash actions
    fun openCleanupDialog() {
        showCleanupDialog.value = true
        viewModelScope.launch {
            repository.purgeExpiredTrash()
        }
    }

    fun moveZeroCostRecordsToTrash(recordIds: List<Long>) {
        if (recordIds.isEmpty()) return
        viewModelScope.launch {
            val moved = repository.softDeleteRecordsToTrash(recordIds)
            if (moved > 0) {
                val msg = if (_appLanguage.value == AppLanguage.VI) {
                    "Đã chuyển $moved mục 0đ vào Mục đã xóa (tự xóa sau 30 ngày)"
                } else {
                    "Moved $moved 0-cost logs to Deleted (auto-purges in 30 days)"
                }
                _userMessage.emit(msg)
            }
        }
    }

    fun restoreTrashedRecords(recordIds: List<Long>) {
        if (recordIds.isEmpty()) return
        viewModelScope.launch {
            val restored = repository.restoreRecordsFromTrash(recordIds)
            if (restored > 0) {
                val msg = if (_appLanguage.value == AppLanguage.VI) {
                    "Đã khôi phục $restored mục về Lịch sử"
                } else {
                    "Restored $restored logs to History"
                }
                _userMessage.emit(msg)
            }
        }
    }

    fun deleteTrashedRecordsForever(recordIds: List<Long>) {
        if (recordIds.isEmpty()) return
        viewModelScope.launch {
            val deleted = repository.deleteTrashedRecordsForever(recordIds)
            if (deleted > 0) {
                val msg = if (_appLanguage.value == AppLanguage.VI) {
                    "Đã xóa vĩnh viễn $deleted mục"
                } else {
                    "Permanently deleted $deleted logs"
                }
                _userMessage.emit(msg)
            }
        }
    }

    fun emptyRecordTrash() {
        viewModelScope.launch {
            val deleted = repository.emptyTrash()
            if (deleted > 0) {
                val msg = if (_appLanguage.value == AppLanguage.VI) {
                    "Đã dọn sạch $deleted mục trong Mục đã xóa"
                } else {
                    "Permanently emptied $deleted items from Deleted"
                }
                _userMessage.emit(msg)
            }
        }
    }

    // ODO Checkpoints
    suspend fun validateOdoCheckpoint(odometer: Int, timestamp: Long, excludingId: Long = 0L): CheckpointValidationResult {
        val isVi = _appLanguage.value == AppLanguage.VI
        val vid = activeVehicle.value?.id ?: return CheckpointValidationResult(
            false,
            if (isVi) "Chưa chọn xe" else "No active vehicle selected"
        )
        return checkpointRepository.validateCheckpoint(vid, odometer, timestamp, excludingId)
    }

    fun saveOdoCheckpoint(checkpoint: OdoCheckpointEntity) {
        viewModelScope.launch {
            val lang = _appLanguage.value
            val unitCfg = activeVehicleUnitConfig.value
            checkpointRepository.saveCheckpoint(checkpoint)
                .onSuccess {
                    val odoStr = FormatUtils.formatKm(checkpoint.odometer, unitCfg, lang)
                    _userMessage.emit(
                        if (lang == AppLanguage.VI) "Đã lưu mốc ODO $odoStr"
                        else "Saved ODO checkpoint $odoStr"
                    )
                }
                .onFailure { err ->
                    _userMessage.emit(
                        if (lang == AppLanguage.VI) "Lỗi lưu Checkpoint: ${err.localizedMessage ?: "Dữ liệu không hợp lệ"}"
                        else "Checkpoint error: ${err.localizedMessage ?: "Invalid data"}"
                    )
                }
        }
    }

    fun saveIntegratedOdoCheckIn(
        odometer: Int,
        timestamp: Long,
        title: String?,
        note: String?,
        editingCheckpointId: Long = 0L,
        saveAsCheckpoint: Boolean = true,
        closeDialogAfterSave: Boolean = true
    ) {
        val car = activeVehicle.value ?: return
        val vid = car.id
        viewModelScope.launch {
            val lang = _appLanguage.value
            val unitCfg = car.unitConfig()
            val odoStr = FormatUtils.formatKm(odometer, unitCfg, lang)
            checkpointRepository.saveIntegratedOdoCheckIn(
                vehicleId = vid,
                odometer = odometer,
                timestamp = timestamp,
                title = title,
                note = note,
                editingCheckpointId = editingCheckpointId,
                saveAsCheckpoint = saveAsCheckpoint
            ).onSuccess {
                if (closeDialogAfterSave) {
                    showUpdateOdoDialog.value = false
                    showOdoCheckpointDialog.value = false
                }
                val actionMsg = if (lang == AppLanguage.VI) {
                    when {
                        editingCheckpointId > 0L -> "Đã cập nhật mốc Check-in $odoStr"
                        saveAsCheckpoint -> "Đã cập nhật & check-in ODO $odoStr"
                        else -> "Đã cập nhật số ODO mới: $odoStr"
                    }
                } else {
                    when {
                        editingCheckpointId > 0L -> "Updated ODO checkpoint $odoStr"
                        saveAsCheckpoint -> "Updated & checked in ODO $odoStr"
                        else -> "Updated ODO: $odoStr"
                    }
                }
                _userMessage.emit(actionMsg)
            }.onFailure { err ->
                _userMessage.emit(
                    if (lang == AppLanguage.VI) "Lỗi lưu ODO: ${err.localizedMessage ?: "Dữ liệu không hợp lệ"}"
                    else "ODO error: ${err.localizedMessage ?: "Invalid data"}"
                )
            }
        }
    }

    fun deleteOdoCheckpoint(checkpoint: OdoCheckpointEntity) {
        viewModelScope.launch {
            checkpointRepository.deleteCheckpoint(checkpoint)
            _userMessage.emit(
                if (_appLanguage.value == AppLanguage.VI) "Đã xoá mốc kiểm tra ODO"
                else "Deleted ODO checkpoint"
            )
        }
    }

    suspend fun getBackupJson(): String {
        val preferences = BackupPreferences(
            themeMode = _themeMode.value.name,
            quickActionsJson = QuickActionDefaults.serialize(_quickActions.value),
            todoNotesJson = MaintenanceTodoSerializer.serialize(_todoNotes.value),
            fuelAnchorMode = _fuelAnchorMode.value.name,
            appLanguage = _appLanguage.value.code,
            dateFormatPattern = _dateFormatPattern.value.code,
            numberFormatPattern = _numberFormatPattern.value.code,
            locationCatalogJson = _locationCatalog.value.toJson()
        )
        return repository.createBackupJson(preferences)
    }

    fun inspectBackupJson(jsonString: String) {
        viewModelScope.launch {
            try {
                val parsed = BackupManager.deserializeFromJson(jsonString)
                pendingBackupJson.value = jsonString
                backupPreviewData.value = parsed
                showBackupRestoreDialog.value = true
            } catch (e: Exception) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    if (isVi) "Lỗi đọc JSON: ${e.message ?: "Không đúng định dạng sao lưu CarCare"}"
                    else "JSON read error: ${e.message ?: "Invalid CarCare backup format"}"
                )
            }
        }
    }

    fun clearBackupPreview() {
        pendingBackupJson.value = null
        backupPreviewData.value = null
    }

    private fun applyRestoredPreferences(prefsData: BackupPreferences?) {
        if (prefsData == null) return
        prefsData.themeMode?.let { modeName ->
            runCatching { ThemeMode.valueOf(modeName) }.getOrNull()?.let { setThemeMode(it) }
        }
        prefsData.quickActionsJson?.let { raw ->
            persistQuickActions(QuickActionDefaults.deserialize(raw))
        }
        prefsData.todoNotesJson?.let { raw ->
            persistTodoNotes(MaintenanceTodoSerializer.deserialize(raw))
        }
        prefsData.fuelAnchorMode?.let {
            setFuelAnchorMode(FuelAnchorMode.COMBINED)
        }
        prefsData.appLanguage?.let { code ->
            setAppLanguage(AppLanguage.fromCode(code))
        }
        prefsData.dateFormatPattern?.let { code ->
            setDateFormatPattern(DateFormatPattern.fromCode(code))
        }
        prefsData.numberFormatPattern?.let { code ->
            setNumberFormatPattern(NumberFormatPattern.fromCode(code))
        }
        prefsData.locationCatalogJson?.let { raw ->
            persistLocationCatalog(LocationCatalog.fromJson(raw, _appLanguage.value))
        }
    }

    fun confirmRestoreBackup(
        replaceExisting: Boolean = true,
        addMissingDefaults: Boolean = true
    ) {
        val json = pendingBackupJson.value ?: return
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            val result = repository.restoreFromBackupJson(
                jsonString = json,
                replaceExisting = replaceExisting,
                addMissingDefaults = addMissingDefaults
            )
            val summary = result.getOrNull()
            if (summary != null) {
                if (summary.primaryVehicleId != null) {
                    _selectedVehicleId.value = summary.primaryVehicleId
                }
                applyRestoredPreferences(summary.restoredPreferences)
                clearBackupPreview()
                showBackupRestoreDialog.value = false
                val extraMsg = if (summary.addedMissingTasksCount > 0) {
                    if (isVi) " (+${summary.addedMissingTasksCount} mục mới)"
                    else " (+${summary.addedMissingTasksCount} new items)"
                } else ""
                _userMessage.emit(
                    if (isVi) "Khôi phục xong: ${summary.vehiclesCount} xe, ${summary.recordsCount} bản ghi, ${summary.rulesCount} quy tắc$extraMsg"
                    else "Restored: ${summary.vehiclesCount} vehicles, ${summary.recordsCount} records, ${summary.rulesCount} rules$extraMsg"
                )
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: if (isVi) "Không đúng định dạng JSON CarCare" else "Invalid CarCare JSON"
                _userMessage.emit(if (isVi) "Lỗi khôi phục: $err" else "Restore failed: $err")
            }
        }
    }

    fun saveScheduleRule(rule: MaintenanceScheduleRule) {
        val car = activeVehicle.value ?: return
        viewModelScope.launch {
            val isVi = _appLanguage.value == AppLanguage.VI
            val toSave = rule.copy(vehicleId = car.id)
            if (toSave.id == 0L) {
                repository.insertScheduleRule(toSave)
                _userMessage.emit(
                    if (isVi) "Đã thêm quy tắc bảo dưỡng: ${toSave.title}"
                    else "Added schedule rule: ${toSave.title}"
                )
            } else {
                repository.updateScheduleRule(toSave)
                _userMessage.emit(
                    if (isVi) "Đã cập nhật quy tắc: ${toSave.title}"
                    else "Updated rule: ${toSave.title}"
                )
            }
            showAddRuleDialog.value = false
            editingRule.value = null
        }
    }

    fun deleteScheduleRule(rule: MaintenanceScheduleRule) {
        viewModelScope.launch {
            repository.deleteScheduleRule(rule)
            val isVi = _appLanguage.value == AppLanguage.VI
            _userMessage.emit(
                if (isVi) "Đã xoá quy tắc: ${rule.title}"
                else "Deleted rule: ${rule.title}"
            )
        }
    }

    fun saveMaintenanceServiceRecord(
        record: MaintenanceRecord,
        ruleItemKey: String? = null,
        ruleId: Long? = null,
        secondaryLabels: List<String> = emptyList()
    ) {
        viewModelScope.launch {
            try {
                val insertedId = repository.insertRecord(record)
                if (secondaryLabels.isNotEmpty()) {
                    tagRepository.setLabelsForRecord(insertedId, secondaryLabels)
                }
                when {
                    ruleId != null -> repository.updateScheduleRuleLastPerformedById(
                        ruleId = ruleId,
                        timestamp = record.timestamp,
                        odometer = record.odometer,
                        linkedRecordId = insertedId
                    )
                    ruleItemKey != null -> repository.updateScheduleRuleLastPerformed(
                        vehicleId = record.vehicleId,
                        itemKey = ruleItemKey,
                        timestamp = record.timestamp,
                        odometer = record.odometer
                    )
                    else -> repository.syncMatchingRulesForRecord(record.copy(id = insertedId))
                }
                showAddMaintenanceRecordDialog.value = false
                val lang = _appLanguage.value
                val unitCfg = activeVehicleUnitConfig.value
                val moneyStr = FormatUtils.formatMoney(record.cost, unitCfg, lang)
                _userMessage.emit(
                    if (lang == AppLanguage.VI) "Đã lưu bảo dưỡng: ${record.title} ($moneyStr)"
                    else "Saved service: ${record.title} ($moneyStr)"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun linkExistingRecordToRule(
        rule: MaintenanceScheduleRule,
        record: MaintenanceRecord,
        overrideOdo: Int? = null
    ) {
        viewModelScope.launch {
            try {
                repository.linkRecordToScheduleRule(
                    ruleId = rule.id,
                    record = record,
                    overrideOdo = overrideOdo
                )
                showAddMaintenanceRecordDialog.value = false
                val lang = _appLanguage.value
                val unitCfg = activeVehicleUnitConfig.value
                val dateFmt = _dateFormatPattern.value
                val odoValue = when {
                    overrideOdo != null && overrideOdo > 0 -> overrideOdo
                    record.odometer > 0 -> record.odometer
                    else -> null
                }
                val odoSuffix = if (odoValue != null) " • ${FormatUtils.formatKm(odoValue, unitCfg, lang)}" else ""
                val dateStr = FormatUtils.formatDate(record.timestamp, dateFmt, lang)
                _userMessage.emit(
                    if (lang == AppLanguage.VI) "Đã gán \"${record.title}\" ($dateStr$odoSuffix) cho ${rule.title}"
                    else "Linked \"${record.title}\" ($dateStr$odoSuffix) to ${rule.title}"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun linkExistingRecordToItemKeys(
        itemKeys: Collection<String>,
        record: MaintenanceRecord,
        overrideOdo: Int? = null,
        targetLabel: String = if (_appLanguage.value == AppLanguage.VI) "gói bảo dưỡng" else "maintenance package"
    ) {
        val vehicleId = activeVehicle.value?.id ?: return
        viewModelScope.launch {
            try {
                repository.linkRecordToItemKeys(
                    vehicleId = vehicleId,
                    itemKeys = itemKeys,
                    record = record,
                    overrideOdo = overrideOdo
                )
                showAddMaintenanceRecordDialog.value = false
                val lang = _appLanguage.value
                val unitCfg = activeVehicleUnitConfig.value
                val dateFmt = _dateFormatPattern.value
                val odoValue = when {
                    overrideOdo != null && overrideOdo > 0 -> overrideOdo
                    record.odometer > 0 -> record.odometer
                    else -> null
                }
                val odoSuffix = if (odoValue != null) " • ${FormatUtils.formatKm(odoValue, unitCfg, lang)}" else ""
                val dateStr = FormatUtils.formatDate(record.timestamp, dateFmt, lang)
                _userMessage.emit(
                    if (lang == AppLanguage.VI) "Đã gán \"${record.title}\" ($dateStr$odoSuffix) cho $targetLabel"
                    else "Linked \"${record.title}\" ($dateStr$odoSuffix) to $targetLabel"
                )
            } catch (e: IllegalArgumentException) {
                val isVi = _appLanguage.value == AppLanguage.VI
                _userMessage.emit(
                    e.localizedMessage ?: if (isVi) "ODO không hợp lệ." else "Invalid ODO."
                )
            }
        }
    }

    fun generateMaintenanceCsv(): String = buildMaintenanceCsv(
        records = currentVehicleRecords.value.filter { it.type != "FUEL" },
        lang = _appLanguage.value,
        unitConfig = activeVehicleUnitConfig.value,
        dateFmt = _dateFormatPattern.value
    )
}

internal fun buildMaintenanceCsv(
    records: List<MaintenanceRecord>,
    lang: AppLanguage,
    unitConfig: VehicleUnitConfig,
    dateFmt: DateFormatPattern
): String {
    fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        val trimmedLeading = cleaned.trimStart()
        val safe = if (
            cleaned.startsWith('\t') ||
            (trimmedLeading.isNotEmpty() && trimmedLeading[0] in charArrayOf('=', '+', '-', '@'))
        ) {
            "'$cleaned"
        } else {
            cleaned
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    val strings = AppStrings.forLanguage(lang)
    val curCode = unitConfig.currency.code
    val distSymbol = unitConfig.distance.shortSymbol

    val sb = StringBuilder("\uFEFF")
    if (lang == AppLanguage.VI) {
        sb.append("ID,Ngày,Odometer ($distSymbol),Hạng mục,Chỉ tiêu chính,Loại công việc,Phụ tùng & Mã,Tiền phụ tùng ($curCode),Tiền công ($curCode),Tổng chi phí ($curCode),Địa điểm,Nguồn xác minh,Ghi chú\n")
    } else {
        sb.append("ID,Date,Odometer ($distSymbol),Title,Category,Work Type,Parts & Code,Parts Cost ($curCode),Labor Cost ($curCode),Total Cost ($curCode),Location,Verification Source,Notes\n")
    }
    for (r in records) {
        val dateStr = FormatUtils.formatDate(r.timestamp, dateFmt, lang)
        val cat = ExpenseCategories.normalizeCategory(r.type, r.title, r.itemsDone)
        val catLabel = strings.categoryLabel(cat)
        val parts = if (unitConfig.currency.decimals == 0) r.partsCost.roundToLong().toString() else String.format(java.util.Locale.US, "%.2f", r.partsCost)
        val labor = if (unitConfig.currency.decimals == 0) r.laborCost.roundToLong().toString() else String.format(java.util.Locale.US, "%.2f", r.laborCost)
        val total = if (unitConfig.currency.decimals == 0) r.cost.roundToLong().toString() else String.format(java.util.Locale.US, "%.2f", r.cost)
        sb.append(
            listOf(
                r.id.toString(),
                escapeCsv(dateStr),
                r.odometer.toString(),
                escapeCsv(r.title),
                escapeCsv(catLabel),
                escapeCsv(r.workType),
                escapeCsv(r.partBrandAndCode),
                parts,
                labor,
                total,
                escapeCsv(r.location),
                escapeCsv(r.verificationSource),
                escapeCsv(r.notes)
            ).joinToString(",")
        ).append("\n")
    }
    return sb.toString()
}

private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
