package com.example

import androidx.compose.ui.text.AnnotatedString
import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatPattern
import com.example.data.model.DistanceUnit
import com.example.data.model.MaintenanceRecord
import com.example.data.model.NumberFormatPattern
import com.example.data.model.VehiclePowertrain
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import com.example.ui.common.DecimalNumberVisualTransformation
import com.example.ui.common.FormatUtils
import com.example.ui.common.ThousandSeparatorVisualTransformation
import com.example.ui.common.parseMoneyInput
import com.example.ui.common.sanitizeIntegerDigits
import com.example.ui.common.sanitizeMoneyInput
import com.example.ui.viewmodel.buildMaintenanceCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NumberFormatTest {

    @Test
    fun numberFormatPatternOverridesFormattingAcrossLocales() {
        val vnConfig = VehicleUnitConfig(
            powertrain = VehiclePowertrain.GAS,
            distance = DistanceUnit.KM,
            volume = VolumeUnit.LITERS,
            currency = CurrencyOption.VND
        )
        val usConfig = VehicleUnitConfig(
            powertrain = VehiclePowertrain.GAS,
            distance = DistanceUnit.MILES,
            volume = VolumeUnit.GALLONS,
            currency = CurrencyOption.USD
        )

        // Explicit DOT_COMMA (1.000,5)
        assertEquals("60.500 km", FormatUtils.formatKm(60500, vnConfig, AppLanguage.VI, NumberFormatPattern.DOT_COMMA))
        assertEquals("60.500 mi", FormatUtils.formatKm(60500, usConfig, AppLanguage.EN, NumberFormatPattern.DOT_COMMA))
        assertEquals("6,50 L/100km", FormatUtils.formatConsumption(6.5, vnConfig, AppLanguage.EN, NumberFormatPattern.DOT_COMMA))
        assertEquals("$1.234,50", FormatUtils.formatMoney(1234.5, usConfig, AppLanguage.EN, NumberFormatPattern.DOT_COMMA))

        // Explicit COMMA_DOT (1,000.5)
        assertEquals("60,500 km", FormatUtils.formatKm(60500, vnConfig, AppLanguage.VI, NumberFormatPattern.COMMA_DOT))
        assertEquals("750,000 ₫", FormatUtils.formatMoney(750000.0, vnConfig, AppLanguage.VI, NumberFormatPattern.COMMA_DOT))
        assertEquals("6.50 L/100km", FormatUtils.formatConsumption(6.5, vnConfig, AppLanguage.VI, NumberFormatPattern.COMMA_DOT))
        assertEquals("12.4 gal", FormatUtils.formatLiters(12.4, usConfig, AppLanguage.VI, NumberFormatPattern.COMMA_DOT))

        // AUTO preserves default behavior
        assertEquals("750.000 ₫", FormatUtils.formatMoney(750000.0, vnConfig, AppLanguage.VI, NumberFormatPattern.AUTO))
        assertEquals("$1,234.50", FormatUtils.formatMoney(1234.5, usConfig, AppLanguage.EN, NumberFormatPattern.AUTO))
    }

    @Test
    fun odoAndDecimalVisualTransformationsMapOffsetsAccurately() {
        assertEquals("60500", sanitizeIntegerDigits("60.500"))
        assertEquals("60500", sanitizeIntegerDigits("60,500 km"))

        val odoDot = ThousandSeparatorVisualTransformation('.').filter(AnnotatedString("123456"))
        assertEquals("123.456", odoDot.text.text)
        for (i in 0..6) {
            val trans = odoDot.offsetMapping.originalToTransformed(i)
            val back = odoDot.offsetMapping.transformedToOriginal(trans)
            assertEquals(i, back)
        }

        val decVn = DecimalNumberVisualTransformation('.', ',').filter(AnnotatedString("1234.56"))
        assertEquals("1.234,56", decVn.text.text)
        for (i in 0.."1234.56".length) {
            val trans = decVn.offsetMapping.originalToTransformed(i)
            val back = decVn.offsetMapping.transformedToOriginal(trans)
            assertEquals(i, back)
        }

        val decTrailing = DecimalNumberVisualTransformation(',', '.').filter(AnnotatedString("1234."))
        assertEquals("1,234.", decTrailing.text.text)
        assertEquals(6, decTrailing.offsetMapping.originalToTransformed(5))
        assertEquals(5, decTrailing.offsetMapping.transformedToOriginal(6))
    }

    @Test
    fun multiSeparatorPasteAndFuelCalculationParseReliably() {
        assertEquals("1234.56", sanitizeMoneyInput("1.234,56", allowDecimals = true))
        assertEquals("1234.56", sanitizeMoneyInput("1,234.56", allowDecimals = true))
        assertEquals("1000000", sanitizeMoneyInput("1.000.000", allowDecimals = true))
        assertEquals("1000000", sanitizeMoneyInput("1,000,000", allowDecimals = true))
        assertEquals("12.34", sanitizeMoneyInput("12.345", allowDecimals = true))
        assertEquals("12.5", sanitizeMoneyInput("12,5", allowDecimals = true))
        assertEquals("0.5", sanitizeMoneyInput(".5", allowDecimals = true))
        assertEquals("600000", sanitizeMoneyInput("600.000", allowDecimals = false))

        assertEquals(1234.56, parseMoneyInput("1.234,56"), 0.0001)
        assertEquals(1234.56, parseMoneyInput("1,234.56"), 0.0001)
        assertEquals(1_000_000.0, parseMoneyInput("1.000.000"), 0.0001)
        assertEquals(1_000_000.0, parseMoneyInput("1,000,000"), 0.0001)
        assertEquals(12.5, parseMoneyInput("12,5"), 0.0001)

        assertEquals("385.80", FormatUtils.computeFuelLitersFromCostAndPrice("1,234.56", "3.20"))
        assertEquals("617.28", FormatUtils.computeFuelLitersFromCostAndPrice("1.234,56", "2,00"))
        assertEquals("40.00", FormatUtils.computeFuelLitersFromCostAndPrice("1.000.000", "25000"))
    }

    @Test
    fun csvExportRoundsZeroDecimalCurrenciesAndNeutralizesFormulas() {
        val record = MaintenanceRecord(
            id = 42L,
            vehicleId = 1L,
            title = "=SUM(A1:A2)",
            type = "SERVICE",
            cost = 500_000.7,
            partsCost = 300_000.6,
            laborCost = 200_000.4,
            timestamp = 1_700_000_000_000L,
            odometer = 15_000,
            location = "+Honda \"Test\"",
            verificationSource = "@invoice",
            notes = "- Kiểm tra lọc gió"
        )
        val csv = buildMaintenanceCsv(
            records = listOf(record),
            lang = AppLanguage.VI,
            unitConfig = VehicleUnitConfig.Default,
            dateFmt = DateFormatPattern.DMY
        )

        assertTrue(csv.contains("\"'=SUM(A1:A2)\""))
        assertTrue(csv.contains("\"'+Honda \"\"Test\"\"\""))
        assertTrue(csv.contains("\"'@invoice\""))
        assertTrue(csv.contains("\"'- Kiểm tra lọc gió\""))
        assertTrue(csv.contains(",300001,200000,500001,"))
    }

    @Test
    fun formatRelativeTimeUsesCalendarDays() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 19, 14, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis

        val todayMidnight = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 19, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val yesterdayLate = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 18, 23, 55, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val threeDaysAgo = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 16, 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals("Hôm nay", FormatUtils.formatRelativeTime(todayMidnight, AppLanguage.VI, now))
        assertEquals("Today", FormatUtils.formatRelativeTime(todayMidnight, AppLanguage.EN, now))
        assertEquals("Hôm qua", FormatUtils.formatRelativeTime(yesterdayLate, AppLanguage.VI, now))
        assertEquals("Yesterday", FormatUtils.formatRelativeTime(yesterdayLate, AppLanguage.EN, now))
        assertEquals("3 ngày trước", FormatUtils.formatRelativeTime(threeDaysAgo, AppLanguage.VI, now))
        assertEquals("3d ago", FormatUtils.formatRelativeTime(threeDaysAgo, AppLanguage.EN, now))
    }
}
