package com.example

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.AppLanguage
import com.example.data.model.DateFormatPattern
import com.example.data.model.LocalLocationCatalog
import com.example.data.model.LocationCatalog
import com.example.data.model.MaintenanceTodoNote
import com.example.data.model.OdoCheckpointEntity
import com.example.data.model.Vehicle
import com.example.data.model.VehicleUnitConfig
import com.example.domain.CheckpointValidationResult
import com.example.ui.dialogs.entry.OdoCheckpointDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalDateFormatPattern
import com.example.ui.i18n.LocalVehicleUnitConfig
import com.example.ui.screens.RemindersScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarCareMainActivityBackNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun pressSystemBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `back exits at home tab, returns to nearest sub-tab or home from secondary tabs`() {
        composeRule.waitForIdle()

        // 1. On Home (Tổng quan): no back callback is enabled so OS back/swipe exits app
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        // 2. From History tab -> Back returns to Home -> back callback disabled again
        composeRule.onNodeWithTag("nav_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_history_input").assertIsDisplayed()
        assertTrue(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        pressSystemBack()
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        // 3. From Reminders tab -> Back returns to Home
        composeRule.onNodeWithTag("nav_tab_reminders").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        pressSystemBack()
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        // 4. Cost tab -> Cost Overview sub-tab -> Back returns to Fuel -> Back returns to Home
        composeRule.onNodeWithTag("nav_tab_cost").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_add_fuel_from_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertDoesNotExist()

        composeRule.onNodeWithTag("cost_sub_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertIsDisplayed()

        pressSystemBack()
        composeRule.onNodeWithTag("btn_add_fuel_from_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertDoesNotExist()

        pressSystemBack()
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        // 5. Direct Hero Card shortcut to Cost Overview -> Back returns straight to Home
        composeRule.onNodeWithTag("monthly_cost_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertIsDisplayed()

        pressSystemBack()
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()
        assertFalse(composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks())

        // 6. Re-entering Cost tab after backing out of Dashboard shortcut starts on Fuel (sub-tab 0), not sticky Overview
        composeRule.onNodeWithTag("nav_tab_cost").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_add_fuel_from_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertDoesNotExist()

        pressSystemBack()
        composeRule.onNodeWithTag("monthly_cost_tile").assertIsDisplayed()

        // 7. Switching away from direct Cost Overview via bottom nav also resets Cost sub-tab to Fuel
        composeRule.onNodeWithTag("monthly_cost_tile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_cost").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_add_fuel_from_tab").assertIsDisplayed()
        composeRule.onNodeWithTag("cost_period_mode_dropdown").assertDoesNotExist()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CarCareInnerBackNavigationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `reminders screen back closes trash before parent navigation`() {
        val now = System.currentTimeMillis()
        val notes = listOf(
            MaintenanceTodoNote(id = "a1", vehicleId = 1L, content = "Kiểm tra lốp", createdAt = now - 10_000L),
            MaintenanceTodoNote(id = "t1", vehicleId = 1L, content = "Rửa gầm", createdAt = now - 20_000L, trashedAt = now - 1_000L)
        )
        var dispatcher: OnBackPressedDispatcher? = null

        composeRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.VI,
                    LocalDateFormatPattern provides DateFormatPattern.DMY,
                    LocalVehicleUnitConfig provides VehicleUnitConfig.Default,
                    LocalAppStrings provides AppStrings.forLanguage(AppLanguage.VI),
                    LocalLocationCatalog provides LocationCatalog.defaultFor(AppLanguage.VI)
                ) {
                    dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                    RemindersScreen(
                        notes = notes,
                        onAddNote = {},
                        onToggleNote = {},
                        onMoveToTrash = {},
                        onDeletePermanently = {},
                        onEmptyTrash = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        assertFalse(dispatcher!!.hasEnabledCallbacks())

        composeRule.onNodeWithTag("btn_toggle_trash_top").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_empty_trash").assertIsDisplayed()
        assertTrue(dispatcher!!.hasEnabledCallbacks())

        composeRule.runOnUiThread { dispatcher!!.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_empty_trash").assertDoesNotExist()
        composeRule.onNodeWithTag("note_row_a1").assertIsDisplayed()
        assertFalse(dispatcher!!.hasEnabledCallbacks())
    }

    @Test
    fun `odo checkpoint dialog back returns edit-from-history to history then check-in then dismiss`() {
        val now = System.currentTimeMillis()
        val vehicle = Vehicle(id = 1L, name = "City", plateNumber = "", currentOdo = 30_000, lastOdoUpdatedAt = now)
        val checkpoints = listOf(
            OdoCheckpointEntity(id = 1L, vehicleId = 1L, odometer = 30_000, timestamp = now - 86_400_000L, title = "Mốc test")
        )
        var dismissed = false

        composeRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.VI,
                    LocalDateFormatPattern provides DateFormatPattern.DMY,
                    LocalVehicleUnitConfig provides VehicleUnitConfig.Default,
                    LocalAppStrings provides AppStrings.forLanguage(AppLanguage.VI),
                    LocalLocationCatalog provides LocationCatalog.defaultFor(AppLanguage.VI)
                ) {
                    OdoCheckpointDialog(
                        activeVehicle = vehicle,
                        checkpoints = checkpoints,
                        onValidateCheckpoint = { _, _, _ -> CheckpointValidationResult(isValid = true) },
                        onSaveCheckpoint = {},
                        onDeleteCheckpoint = {},
                        onDismiss = { dismissed = true }
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Step 1: Open History
        composeRule.onNodeWithTag("btn_open_checkpoint_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_back_from_odo_history").assertIsDisplayed()

        // Step 2: Edit checkpoint from History
        composeRule.onNodeWithTag("btn_edit_checkpoint_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("input_checkpoint_odo").assertIsDisplayed()

        // Step 3: Cancel edit returns to History (nearest screen), NOT Check-in form
        composeRule.onNodeWithTag("close_odo_checkpoint_dialog").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_back_from_odo_history").assertIsDisplayed()
        assertFalse(dismissed)

        // Step 4: Back from History returns to Check-in form
        composeRule.onNodeWithTag("btn_back_from_odo_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_save_checkpoint").assertIsDisplayed()
        assertFalse(dismissed)

        // Step 5: Close from Check-in form dismisses dialog
        composeRule.onNodeWithTag("close_odo_checkpoint_dialog").performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun `selection bottom sheet back handler steps back from nested step before dismissing`() {
        var step by androidx.compose.runtime.mutableIntStateOf(0)
        var showSheet by androidx.compose.runtime.mutableStateOf(true)

        composeRule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.VI,
                    LocalDateFormatPattern provides DateFormatPattern.DMY,
                    LocalVehicleUnitConfig provides VehicleUnitConfig.Default,
                    LocalAppStrings provides AppStrings.forLanguage(AppLanguage.VI),
                    LocalLocationCatalog provides LocationCatalog.defaultFor(AppLanguage.VI)
                ) {
                    if (showSheet) {
                        if (step == 0) {
                            com.example.ui.common.SelectionBottomSheet(
                                title = "Khoảng thời gian",
                                options = listOf(
                                    com.example.ui.common.SelectionSheetOption(
                                        value = "year",
                                        label = "Theo từng năm",
                                        testTag = "opt_period_year"
                                    )
                                ),
                                onSelect = { step = 1 },
                                onDismiss = { showSheet = false }
                            )
                        } else {
                            com.example.ui.common.SelectionBottomSheet(
                                title = "Chọn năm",
                                onBackClick = { step = 0 },
                                backTestTag = "btn_sheet_back",
                                options = listOf(
                                    com.example.ui.common.SelectionSheetOption(
                                        value = 2026,
                                        label = "Năm 2026",
                                        testTag = "opt_year_2026"
                                    )
                                ),
                                onSelect = { showSheet = false },
                                onDismiss = { showSheet = false }
                            )
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Go to nested step 1
        composeRule.onNodeWithTag("opt_period_year").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("btn_sheet_back").assertIsDisplayed()
        composeRule.onNodeWithTag("opt_year_2026").assertIsDisplayed()

        // System back inside ModalBottomSheet steps back to step 0 instead of closing sheet
        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog()
            as androidx.activity.OnBackPressedDispatcherOwner
        composeRule.runOnUiThread {
            dialog.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertTrue(showSheet)
        composeRule.onNodeWithTag("opt_period_year").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sheet_back").assertDoesNotExist()
    }

    @Test
    fun `dialog host state resets garage car care expanded when reopening settings`() {
        val state = com.example.ui.navigation.CarCareDialogHostState()
        state.garageCarCareExpanded = true
        state.returnToSettingsAfterSubDialog = true

        state.openGarageAndSettings()

        assertTrue(state.showGarageSettingsSheet)
        assertFalse(state.garageCarCareExpanded)
        assertFalse(state.returnToSettingsAfterSubDialog)
    }
}
