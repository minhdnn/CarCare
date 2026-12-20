package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.text.Normalizer
import java.util.Locale

object TagNormalizer {
    private val viLocale = Locale.forLanguageTag("vi-VN")
    private val multiSpaceRegex = Regex("\\s+")
    private val diacriticsRegex = Regex("\\p{Mn}+")

    fun normalizeKey(raw: String): String {
        val nfc = Normalizer.normalize(raw, Normalizer.Form.NFC)
        return nfc.trim().replace(multiSpaceRegex, " ").lowercase(viLocale)
    }

    fun searchKey(raw: String): String {
        val collapsed = raw.trim().replace(multiSpaceRegex, " ")
        val nfd = Normalizer.normalize(collapsed, Normalizer.Form.NFD)
        return diacriticsRegex.replace(nfd, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)
    }
}

@Entity(
    tableName = "expense_tags",
    indices = [
        Index(value = ["normalizedName"], unique = true),
        Index(value = ["systemKey"], unique = true),
        Index(value = ["sortOrder"])
    ]
)
data class ExpenseTagEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val normalizedName: String = TagNormalizer.normalizeKey(name),
    val colorKey: String = "blue",
    val iconKey: String = "tag",
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val systemKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expense_labels",
    indices = [
        Index(value = ["normalizedName"], unique = true)
    ]
)
data class ExpenseLabelEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val normalizedName: String = TagNormalizer.normalizeKey(name),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "record_secondary_label_cross_ref",
    primaryKeys = ["recordId", "labelId"],
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = MaintenanceRecord::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        ),
        androidx.room.ForeignKey(
            entity = ExpenseLabelEntity::class,
            parentColumns = ["id"],
            childColumns = ["labelId"],
            onDelete = androidx.room.ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("recordId"),
        Index("labelId")
    ]
)
data class RecordSecondaryLabelCrossRef(
    val recordId: Long,
    val labelId: Long
)
