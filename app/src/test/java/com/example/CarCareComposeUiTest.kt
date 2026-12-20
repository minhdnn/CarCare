package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCatalog
import com.example.data.model.MaintenanceRecord
import com.example.data.model.MaintenanceTaskTemplate
import com.example.data.model.MaintenanceTodoNote
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.domain.CheckpointValidationResult
import com.example.domain.OdoTimelineBoundsResolver
import com.example.ui.common.FormatUtils
import com.example.ui.dialogs.entry.AddFuelDialog
import com.example.ui.dialogs.vehicle.AddVehicleDialog
import com.example.ui.dialogs.entry.OdoCheckpointDialog
import com.example.ui.dialogs.entry.QuickEntryDialog
import com.example.ui.dialogs.entry.QuickLogDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.screens.CostAnalyticsSubTab
import com.example.ui.screens.RemindersScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import com.example.domain.model.CostPeriodFilter
import com.example.domain.model.OperatingCostAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarCareComposeUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setThemedContent(
        language: AppLanguage = AppLanguage.VI,
        unitConfig: VehicleUnitConfig = VehicleUnitConfig.Default,
        content: @androidx.compose.runtime.Composable () -> Unit
    ) {
        composeTestRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalAppLanguage provides language,
                    LocalDateFormatPattern provides DateFormatPattern.DMY,
                    LocalVehicleUnitConfig provides unitConfig,
                    LocalAppStrings provides AppStrings.forLanguage(language),
                    LocalLocationCatalog provides LocationCatalog.defaultFor(language)
                ) {
                    content()
                }
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `add vehicle dialog allows optional plate and blocks duplicate normalized name`() {
        var savedVehicle: Vehicle? = null
        val existing = listOf(
            Vehicle(id = 1L, name = "Honda City RS", plateNumber = "30A-123.45", currentOdo = 15_000)
        )

        setThemedContent {
            AddVehicleDialog(
                vehicleToEdit = null,
                existingVehicles = existing,
                onDismiss = {},
                onSave = { savedVehicle = it }
            )
        }

        // Entering duplicate normalized name shows inline error and disables save button
        composeTestRule.onNodeWithTag("vehicle_name_input").performTextInput("  honda   city  rs ")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Tên xe này đã tồn tại trong gara").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_vehicle_button").assertIsNotEnabled()

        // Changing to a unique name without entering license plate enables save & saves with blank plate
        composeTestRule.onNodeWithTag("vehicle_name_input").performTextReplacement("Mazda CX-5")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("save_vehicle_button").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Mazda CX-5", savedVehicle?.name)
        assertEquals("", savedVehicle?.plateNumber)
    }

    @Test
    fun `edit vehicle dialog allows keeping the vehicle's own existing name`() {
        var savedVehicle: Vehicle? = null
        val editing = Vehicle(id = 7L, name = "VinFast VF6", plateNumber = "", currentOdo = 8_000)

        setThemedContent {
            AddVehicleDialog(
                vehicleToEdit = editing,
                existingVehicles = listOf(editing),
                onDismiss = {},
                onSave = { savedVehicle = it }
            )
        }

        composeTestRule.onNodeWithTag("save_vehicle_button").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()

        assertEquals("VinFast VF6", savedVehicle?.name)
        assertEquals(7L, savedVehicle?.id)
    }

    @Test
    fun `add fuel dialog warns on backdated out-of-range ODO and clears warning when inside bounds`() {
        val now = System.currentTimeMillis()
        val tenDaysAgo = now - 10 * 86_400_000L
        val fiveDaysAgo = now - 5 * 86_400_000L
        val twoDaysAgo = now - 2 * 86_400_000L
        val midDateStr = FormatUtils.formatDate(fiveDaysAgo, DateFormatPattern.DMY, AppLanguage.VI)

        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Mốc cũ", type = "FUEL", odometer = 10_000, timestamp = tenDaysAgo),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Mốc mới", type = "FUEL", odometer = 12_000, timestamp = twoDaysAgo)
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 12_000, lastOdoUpdatedAt = twoDaysAgo)

        setThemedContent {
            AddFuelDialog(
                fuelType = "Xăng RON 95",
                currentOdo = 12_000,
                defaultPricePerLiter = 21_000.0,
                defaultLocation = "Petrolimex",
                existingRecords = records,
                checkpoints = emptyList(),
                activeVehicle = vehicle,
                onDismiss = {},
                onConfirm = { _, _, _, _, _, _, _ -> }
            )
        }

        // Backdate to 5 days ago
        composeTestRule.onNode(hasSetTextAction() and hasText("Ngày đổ xăng", substring = true))
            .performTextReplacement(midDateStr)
        // Enter ODO below older day (9,500 < 10,000) -> warning appears
        composeTestRule.onNodeWithTag("fuel_odo_input").performScrollTo().performTextInput("9500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("odo_bounds_warning_banner").performScrollTo().assertIsDisplayed()

        // Enter ODO above newer day (12,500 > 12,000) -> warning appears
        composeTestRule.onNodeWithTag("fuel_odo_input").performScrollTo().performTextReplacement("12500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("odo_bounds_warning_banner").performScrollTo().assertIsDisplayed()

        // Enter valid ODO between 10,000 and 12,000 -> warning disappears
        composeTestRule.onNodeWithTag("fuel_odo_input").performTextReplacement("11000")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("odo_bounds_warning_banner").assertDoesNotExist()
    }

    @Test
    fun `quick entry dialog displays timeline bounds warning for backdated out-of-range ODO`() {
        val now = System.currentTimeMillis()
        val tenDaysAgo = now - 10 * 86_400_000L
        val fiveDaysAgo = now - 5 * 86_400_000L
        val twoDaysAgo = now - 2 * 86_400_000L
        val midDateStr = FormatUtils.formatDate(fiveDaysAgo, DateFormatPattern.DMY, AppLanguage.VI)
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Mốc 1", type = "SERVICE", odometer = 20_000, timestamp = tenDaysAgo),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Mốc 2", type = "SERVICE", odometer = 22_000, timestamp = twoDaysAgo)
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 22_000, lastOdoUpdatedAt = twoDaysAgo)

        setThemedContent {
            QuickEntryDialog(
                vehicleId = 1L,
                currentOdo = 22_000,
                existingRecords = records,
                checkpoints = emptyList(),
                activeVehicle = vehicle,
                initialType = "SERVICE",
                onDismiss = {},
                onSave = {}
            )
        }
        composeTestRule.onNode(hasSetTextAction() and hasText("Ngày thực hiện", substring = true))
            .performScrollTo()
            .performTextReplacement(midDateStr)
        composeTestRule.onNodeWithTag("quick_entry_odo_input").performScrollTo().performTextReplacement("19500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("odo_bounds_warning_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `quick log dialog displays timeline bounds warning for backdated out-of-range ODO`() {
        val now = System.currentTimeMillis()
        val tenDaysAgo = now - 10 * 86_400_000L
        val fiveDaysAgo = now - 5 * 86_400_000L
        val twoDaysAgo = now - 2 * 86_400_000L
        val midDateStr = FormatUtils.formatDate(fiveDaysAgo, DateFormatPattern.DMY, AppLanguage.VI)
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Mốc 1", type = "SERVICE", odometer = 20_000, timestamp = tenDaysAgo),
            MaintenanceRecord(id = 2L, vehicleId = 1L, title = "Mốc 2", type = "SERVICE", odometer = 22_000, timestamp = twoDaysAgo)
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 22_000, lastOdoUpdatedAt = twoDaysAgo)
        val task = MaintenanceTaskTemplate(id = 10L, title = "Rửa xe", category = "CAR_CARE", iconKey = "wash")

        setThemedContent {
            QuickLogDialog(
                task = task,
                currentOdo = 22_000,
                existingRecords = records,
                checkpoints = emptyList(),
                activeVehicle = vehicle,
                onDismiss = {},
                onConfirm = { _, _, _, _, _ -> }
            )
        }
        composeTestRule.onNodeWithTag("log_date_input").performScrollTo().performTextReplacement(midDateStr)
        composeTestRule.onNodeWithTag("log_odo_input").performScrollTo().performTextInput("22500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("odo_bounds_warning_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `odo checkpoint dialog requires warning acknowledgment before enabling save on out-of-range ODO`() {
        val now = System.currentTimeMillis()
        val fiveDaysAgo = now - 5 * 86_400_000L
        val records = listOf(
            MaintenanceRecord(id = 1L, vehicleId = 1L, title = "Mốc 1", type = "SERVICE", odometer = 30_000, timestamp = fiveDaysAgo)
        )
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 30_000, lastOdoUpdatedAt = fiveDaysAgo)
        var savedOdo: Int? = null

        setThemedContent {
            OdoCheckpointDialog(
                activeVehicle = vehicle,
                checkpoints = emptyList(),
                onValidateCheckpoint = { odo, ts, excludingId ->
                    val bounds = OdoTimelineBoundsResolver.resolveBounds(
                        targetTimestamp = ts,
                        enteredOdo = odo,
                        records = records,
                        checkpoints = emptyList(),
                        vehicle = vehicle,
                        excludingCheckpointId = excludingId
                    )
                    CheckpointValidationResult(
                        isValid = true,
                        warningMessage = bounds.formatWarningMessage(VehicleUnitConfig.Default, DateFormatPattern.DMY, AppLanguage.VI)
                    )
                },
                onSaveCheckpoint = { savedOdo = it.odometer },
                onDeleteCheckpoint = {},
                onDismiss = {}
            )
        }

        // Enter ODO below earlier 30,000 -> warning shows & save button is disabled until acknowledged
        composeTestRule.onNodeWithTag("input_checkpoint_odo").performTextReplacement("29000")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("checkbox_ack_checkpoint_warning").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_save_checkpoint").assertIsNotEnabled()
        assertNull(savedOdo)

        // Acknowledge warning -> save button becomes enabled and saves 29,000
        composeTestRule.onNodeWithTag("checkbox_ack_checkpoint_warning").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_save_checkpoint").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        assertEquals(29_000, savedOdo)
    }

    @Test
    fun `cost analytics tab renders dash for costPer1000Km when monthly period distance is zero`() {
        val zeroDistanceMonthlyAnalytics = OperatingCostAnalytics(
            periodFilter = CostPeriodFilter.THIS_MONTH,
            periodLabel = "Tháng 12/2026",
            periodTotalCost = 500_000.0,
            unfilteredPeriodTotalCost = 500_000.0,
            periodRecordsCount = 1,
            periodDistanceKm = 0,
            costPer1000Km = 0.0
        )

        setThemedContent {
            CostAnalyticsSubTab(
                analytics = zeroDistanceMonthlyAnalytics,
                selectedCategoryFilter = null,
                onSelectCategoryFilter = {},
                selectedPeriodFilter = CostPeriodFilter.THIS_MONTH,
                onPeriodFilterChange = {},
                onSelectMonth = { _, _ -> },
                onStepMonth = {},
                onSelectYear = {},
                onStepYear = {},
                sixMonthsData = emptyList(),
                onEditRecord = {},
                onExportCsvClick = {}
            )
        }

        composeTestRule.onNodeWithText("—").assertIsDisplayed()
    }

    @Test
    fun `reminders screen prompts delete confirmation before emptying trash and toggles notes immediately`() {
        val now = System.currentTimeMillis()
        val notes = listOf(
            MaintenanceTodoNote(id = "a1", vehicleId = 1L, content = "Kiểm tra áp suất lốp", createdAt = now - 10_000L),
            MaintenanceTodoNote(id = "t1", vehicleId = 1L, content = "Rửa gầm xe", createdAt = now - 20_000L, trashedAt = now - 1_000L)
        )
        var toggledId: String? = null
        var emptiedCount = 0

        setThemedContent {
            RemindersScreen(
                notes = notes,
                onAddNote = {},
                onToggleNote = { toggledId = it },
                onMoveToTrash = {},
                onDeletePermanently = {},
                onEmptyTrash = { emptiedCount++ }
            )
        }

        // Toggle active note calls onToggleNote immediately (no artificial 280ms delay)
        composeTestRule.onNodeWithTag("note_row_a1").performClick()
        composeTestRule.waitForIdle()
        assertEquals("a1", toggledId)

        // Expand trash and tap Empty -> confirmation dialog appears before deleting
        composeTestRule.onNodeWithTag("btn_toggle_trash_top").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_empty_trash").performClick()
        composeTestRule.waitForIdle()

        assertEquals(0, emptiedCount)
        composeTestRule.onNodeWithTag("confirm_delete_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, emptiedCount)
    }
}
