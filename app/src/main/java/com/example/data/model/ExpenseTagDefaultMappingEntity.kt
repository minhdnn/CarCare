package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object MappingScopeType {
    const val RECORD_TYPE = "RECORD_TYPE"
    const val QUICK_ACTION = "QUICK_ACTION"
    const val TASK_TEMPLATE = "TASK_TEMPLATE"
    const val MAINTENANCE_PRESET = "MAINTENANCE_PRESET"
    const val SERVICE_MILESTONE = "SERVICE_MILESTONE"
    const val EXPENSE_PRESET = "EXPENSE_PRESET"
}

@Entity(
    tableName = "expense_tag_default_mappings",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["scopeType", "scopeKey", "vehicleScopeId"], unique = true),
        Index(value = ["tagId"]),
        Index(value = ["vehicleId"])
    ]
)
data class ExpenseTagDefaultMappingEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val scopeType: String,
    val scopeKey: String,
    val tagId: Long,
    val vehicleId: Long? = null,
    val vehicleScopeId: Long = vehicleId ?: -1L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
