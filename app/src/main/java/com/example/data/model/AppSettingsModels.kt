package com.example.data.model

enum class AppLanguage(
    val code: String,
    val nativeLabel: String
) {
    VI("vi", "Tiếng Việt"),
    EN("en", "English");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: VI
    }
}

enum class DateFormatPattern(
    val code: String,
    val datePattern: String,
    val shortDatePattern: String,
    val dateTimePattern: String,
    val monthYearPattern: String,
    val placeholderLabel: String
) {
    DMY(
        code = "DMY",
        datePattern = "dd/MM/yyyy",
        shortDatePattern = "dd/MM",
        dateTimePattern = "HH:mm - dd/MM/yyyy",
        monthYearPattern = "MM/yyyy",
        placeholderLabel = "dd/MM/yyyy"
    ),
    MDY(
        code = "MDY",
        datePattern = "MM/dd/yyyy",
        shortDatePattern = "MM/dd",
        dateTimePattern = "HH:mm - MM/dd/yyyy",
        monthYearPattern = "MM/yyyy",
        placeholderLabel = "MM/dd/yyyy"
    );

    companion object {
        fun fromCode(raw: String?): DateFormatPattern =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: DMY
    }
}

enum class NumberFormatPattern(
    val code: String,
    val thousandsSeparator: Char?,
    val decimalSeparator: Char?,
    val previewLabel: String
) {
    AUTO(
        code = "AUTO",
        thousandsSeparator = null,
        decimalSeparator = null,
        previewLabel = "Auto"
    ),
    DOT_COMMA(
        code = "DOT_COMMA",
        thousandsSeparator = '.',
        decimalSeparator = ',',
        previewLabel = "1.000,5"
    ),
    COMMA_DOT(
        code = "COMMA_DOT",
        thousandsSeparator = ',',
        decimalSeparator = '.',
        previewLabel = "1,000.5"
    );

    fun resolveSeparators(language: AppLanguage, currency: CurrencyOption): Pair<Char, Char> {
        return if (thousandsSeparator != null && decimalSeparator != null) {
            thousandsSeparator to decimalSeparator
        } else {
            if (language == AppLanguage.VI && currency == CurrencyOption.VND) {
                '.' to ','
            } else {
                ',' to '.'
            }
        }
    }

    companion object {
        fun fromCode(raw: String?): NumberFormatPattern =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

