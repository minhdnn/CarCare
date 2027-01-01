package com.example.ui.common

import com.example.data.model.AppLanguage
import com.example.data.model.CurrencyOption
import com.example.data.model.DateFormatPattern
import com.example.data.model.DistanceUnit
import com.example.data.model.NumberFormatPattern
import com.example.data.model.VehicleUnitConfig
import com.example.data.model.VolumeUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToLong

object FormatUtils {
    private val viLocale = Locale("vi", "VN")
    private val enLocale = Locale.US
    private val viSymbols = DecimalFormatSymbols(viLocale)
    private val enSymbols = DecimalFormatSymbols(enLocale)

    @Volatile
    var currentLanguage: AppLanguage = AppLanguage.VI

    @Volatile
    var currentDateFormat: DateFormatPattern = DateFormatPattern.DMY

    @Volatile
    var currentNumberFormat: NumberFormatPattern = NumberFormatPattern.AUTO

    @Volatile
    var currentUnitConfig: VehicleUnitConfig = VehicleUnitConfig.Default

    fun resolveSeparators(
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): Pair<Char, Char> = numberFormat.resolveSeparators(language, unitConfig.currency)

    private fun symbolsFor(
        language: AppLanguage,
        currency: CurrencyOption,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): DecimalFormatSymbols {
        return when (numberFormat) {
            NumberFormatPattern.DOT_COMMA -> viSymbols
            NumberFormatPattern.COMMA_DOT -> enSymbols
            NumberFormatPattern.AUTO -> {
                if (language == AppLanguage.VI && currency == CurrencyOption.VND) viSymbols else enSymbols
            }
        }
    }

    private fun localeFor(language: AppLanguage): Locale {
        return if (language == AppLanguage.VI) viLocale else enLocale
    }

    private fun formatNumber(value: Double, decimals: Int, symbols: DecimalFormatSymbols): String {
        val pattern = when (decimals) {
            0 -> "#,##0"
            1 -> "#,##0.0"
            else -> "#,##0.00"
        }
        return DecimalFormat(pattern, symbols).format(value)
    }

    private fun formatDecimalTrimZero(value: Double, maxDecimals: Int, symbols: DecimalFormatSymbols): String {
        val pattern = if (maxDecimals <= 1) "#,##0.#" else "#,##0.##"
        return DecimalFormat(pattern, symbols).format(value)
    }

    fun formatMoney(
        amount: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val currency = unitConfig.currency
        val symbols = symbolsFor(language, currency, numberFormat)
        val absVal = abs(amount)
        val sign = if (amount < 0.0) "-" else ""
        val formattedNum = if (currency.decimals == 0) {
            formatNumber(absVal.roundToLong().toDouble(), 0, symbols)
        } else {
            val isWhole = abs(absVal - absVal.roundToLong().toDouble()) < 0.005
            if (isWhole) {
                formatNumber(absVal.roundToLong().toDouble(), 0, symbols)
            } else {
                formatNumber(absVal, currency.decimals, symbols)
            }
        }
        return if (currency.symbolPrefix) {
            "$sign${currency.symbol}$formattedNum"
        } else {
            "$sign$formattedNum ${currency.symbol}"
        }
    }

    fun formatMoneyCompact(
        amount: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val currency = unitConfig.currency
        val symbols = symbolsFor(language, currency, numberFormat)
        val absVal = abs(amount)
        val sign = if (amount < 0.0) "-" else ""
        if (absVal <= 0.0) {
            return if (currency.symbolPrefix) "${currency.symbol}0" else "0 ${currency.symbol}"
        }
        return when (currency) {
            CurrencyOption.VND -> when {
                absVal >= 1_000_000.0 -> {
                    val unit = if (language == AppLanguage.VI) " tr" else "M"
                    "$sign${formatNumber(absVal / 1_000_000.0, 1, symbols)}$unit"
                }
                absVal >= 1_000.0 -> "$sign${(absVal / 1_000.0).toInt()}k"
                else -> "$sign${absVal.toInt()} ${currency.symbol}"
            }
            CurrencyOption.JPY -> when {
                absVal >= 1_000_000.0 -> "$sign${currency.symbol}${formatDecimalTrimZero(absVal / 1_000_000.0, 1, symbols)}M"
                absVal >= 1_000.0 -> "$sign${currency.symbol}${formatDecimalTrimZero(absVal / 1_000.0, 1, symbols)}k"
                else -> "$sign${currency.symbol}${absVal.roundToLong()}"
            }
            else -> when {
                absVal >= 1_000_000.0 -> "$sign${currency.symbol}${formatDecimalTrimZero(absVal / 1_000_000.0, 1, symbols)}M"
                absVal >= 1_000.0 -> "$sign${currency.symbol}${formatDecimalTrimZero(absVal / 1_000.0, 1, symbols)}k"
                else -> formatMoney(amount, unitConfig, language, numberFormat)
            }
        }
    }

    fun formatVnd(amount: Double): String = formatMoney(amount, currentUnitConfig, currentLanguage, currentNumberFormat)

    fun formatVndCompact(amount: Double): String = formatMoneyCompact(amount, currentUnitConfig, currentLanguage, currentNumberFormat)

    fun formatPlainInteger(
        value: Int,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val symbols = symbolsFor(language, unitConfig.currency, numberFormat)
        return formatNumber(value.toDouble(), 0, symbols)
    }

    fun formatKm(
        distanceValue: Int,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val symbols = symbolsFor(language, unitConfig.currency, numberFormat)
        return "${formatNumber(distanceValue.toDouble(), 0, symbols)} ${unitConfig.distance.shortSymbol}"
    }

    fun formatLiters(
        volumeValue: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val symbols = symbolsFor(language, unitConfig.currency, numberFormat)
        return "${formatNumber(volumeValue, 1, symbols)} ${unitConfig.volume.shortSymbol}"
    }

    fun formatVolumeCompact(
        volumeValue: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat,
        includeUnit: Boolean = true
    ): String {
        val symbols = symbolsFor(language, unitConfig.currency, numberFormat)
        val absVal = abs(volumeValue)
        val sign = if (volumeValue < 0.0) "-" else ""
        val numStr = when {
            absVal <= 0.0 -> "0"
            absVal >= 1_000.0 -> "${formatDecimalTrimZero(absVal / 1_000.0, 1, symbols)}k"
            absVal >= 100.0 -> formatNumber(absVal.roundToLong().toDouble(), 0, symbols)
            else -> formatDecimalTrimZero(absVal, 1, symbols)
        }
        return if (includeUnit) "$sign$numStr ${unitConfig.volume.shortSymbol}" else "$sign$numStr"
    }

    fun formatConsumption(
        volumePer100Distance: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String {
        val symbols = symbolsFor(language, unitConfig.currency, numberFormat)
        return when {
            unitConfig.isImperialMpg -> {
                val mpg = if (volumePer100Distance > 0.0) 100.0 / volumePer100Distance else 0.0
                "${formatNumber(mpg, 1, symbols)} ${unitConfig.consumptionUnitLabel()}"
            }
            unitConfig.isImperialEvEfficiency -> {
                val miPerKwh = if (volumePer100Distance > 0.0) 100.0 / volumePer100Distance else 0.0
                "${formatNumber(miPerKwh, 2, symbols)} ${unitConfig.consumptionUnitLabel()}"
            }
            else -> {
                "${formatNumber(volumePer100Distance, 2, symbols)} ${unitConfig.consumptionUnitLabel()}"
            }
        }
    }

    fun formatFuelPricePerUnit(
        pricePerUnit: Double,
        unitConfig: VehicleUnitConfig = currentUnitConfig,
        language: AppLanguage = currentLanguage,
        numberFormat: NumberFormatPattern = currentNumberFormat
    ): String = "${formatMoney(pricePerUnit, unitConfig, language, numberFormat)}/${unitConfig.volume.shortSymbol}"

    fun normalizeDecimalNumberString(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val isNegative = trimmed.startsWith('-')
        val filtered = trimmed.filter { it.isDigit() || it == '.' || it == ',' }
        if (filtered.isEmpty()) return ""

        val lastDot = filtered.lastIndexOf('.')
        val lastComma = filtered.lastIndexOf(',')
        val dotCount = filtered.count { it == '.' }
        val commaCount = filtered.count { it == ',' }

        val decimalIndex = when {
            lastDot >= 0 && lastComma >= 0 -> maxOf(lastDot, lastComma)
            dotCount > 1 || commaCount > 1 -> -1
            dotCount == 1 -> lastDot
            commaCount == 1 -> lastComma
            else -> -1
        }

        val sb = StringBuilder()
        if (isNegative) sb.append('-')
        for (i in filtered.indices) {
            val ch = filtered[i]
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (i == decimalIndex) {
                if (sb.isEmpty() || (sb.length == 1 && sb[0] == '-')) sb.append('0')
                sb.append('.')
            }
        }
        return sb.toString()
    }

    fun computeFuelLitersFromCostAndPrice(costStr: String, priceStr: String): String? {
        val cost = normalizeDecimalNumberString(costStr).toDoubleOrNull() ?: 0.0
        val price = normalizeDecimalNumberString(priceStr).toDoubleOrNull() ?: 0.0
        if (cost <= 0.0 || price <= 0.0) return null
        return String.format(Locale.US, "%.2f", cost / price)
    }

    fun formatDate(
        timestamp: Long,
        pattern: DateFormatPattern = currentDateFormat,
        language: AppLanguage = currentLanguage
    ): String {
        val sdf = SimpleDateFormat(pattern.datePattern, localeFor(language))
        return sdf.format(Date(timestamp))
    }

    fun formatDateShort(
        timestamp: Long,
        pattern: DateFormatPattern = currentDateFormat,
        language: AppLanguage = currentLanguage
    ): String {
        val sdf = SimpleDateFormat(pattern.shortDatePattern, localeFor(language))
        return sdf.format(Date(timestamp))
    }

    fun parseDate(
        dateStr: String,
        pattern: DateFormatPattern = currentDateFormat
    ): Long? {
        val trimmed = dateStr.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val sdf = SimpleDateFormat(pattern.datePattern, Locale.US).apply {
                isLenient = false
            }
            sdf.parse(trimmed)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun parseDateOrNow(
        dateStr: String,
        pattern: DateFormatPattern = currentDateFormat
    ): Long {
        return parseDate(dateStr, pattern) ?: System.currentTimeMillis()
    }

    fun formatDateTime(
        timestamp: Long,
        pattern: DateFormatPattern = currentDateFormat,
        language: AppLanguage = currentLanguage
    ): String {
        val sdf = SimpleDateFormat(pattern.dateTimePattern, localeFor(language))
        return sdf.format(Date(timestamp))
    }

    fun formatMonthYear(
        timestamp: Long,
        language: AppLanguage = currentLanguage
    ): String {
        val sdf = SimpleDateFormat(
            if (language == AppLanguage.VI) "MM/yyyy" else "MMM yyyy",
            localeFor(language)
        )
        val formatted = sdf.format(Date(timestamp))
        return if (language == AppLanguage.VI) "Tháng $formatted" else formatted
    }

    fun formatRelativeTime(
        timestamp: Long?,
        language: AppLanguage = currentLanguage,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val isVi = language == AppLanguage.VI
        if (timestamp == null || timestamp <= 0) return if (isVi) "Chưa làm" else "Never"

        val calNow = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calTarget = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val dayDiffMs = calNow.timeInMillis - calTarget.timeInMillis
        val calendarDays = (dayDiffMs.toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()).roundToLong()

        if (calendarDays <= 0L) return if (isVi) "Hôm nay" else "Today"
        if (calendarDays == 1L) return if (isVi) "Hôm qua" else "Yesterday"
        if (calendarDays < 7L) return if (isVi) "$calendarDays ngày trước" else "${calendarDays}d ago"

        val weeks = calendarDays / 7L
        if (weeks < 5L) return if (isVi) "$weeks tuần trước" else "${weeks}w ago"

        val months = calendarDays / 30L
        if (months < 12L) return if (isVi) "$months tháng trước" else "${months}mo ago"

        val years = calendarDays / 365L
        return if (isVi) "$years năm trước" else "${years}y ago"
    }

    fun defaultFuelPresets(unitConfig: VehicleUnitConfig = currentUnitConfig): List<Double> {
        if (!unitConfig.isElectric) return unitConfig.currency.fuelAmountPresets
        return when (unitConfig.currency) {
            CurrencyOption.VND -> listOf(50_000.0, 100_000.0, 200_000.0, 300_000.0)
            CurrencyOption.JPY -> listOf(1_000.0, 2_000.0, 3_000.0, 5_000.0)
            else -> listOf(10.0, 20.0, 30.0, 50.0)
        }
    }

    fun distanceLabel(unitConfig: VehicleUnitConfig = currentUnitConfig): String =
        unitConfig.distance.shortSymbol

    fun volumeLabel(unitConfig: VehicleUnitConfig = currentUnitConfig, language: AppLanguage = currentLanguage): String =
        when (unitConfig.volume) {
            VolumeUnit.LITERS -> if (language == AppLanguage.VI) "Lít" else "Liters"
            VolumeUnit.GALLONS -> if (language == AppLanguage.VI) "Gallon" else "Gallons"
            VolumeUnit.KWH -> "kWh"
        }

    fun distanceFullName(unitConfig: VehicleUnitConfig = currentUnitConfig, language: AppLanguage = currentLanguage): String =
        when (unitConfig.distance) {
            DistanceUnit.KM -> if (language == AppLanguage.VI) "km" else "km"
            DistanceUnit.MILES -> if (language == AppLanguage.VI) "dặm" else "mi"
        }
}
