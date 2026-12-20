package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Inspection checklist run log.
 */
@Entity(
    tableName = "vehicle_checklist_logs",
    indices = [
        Index("vehicleId"),
        Index("timestamp")
    ]
)
data class VehicleChecklistLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val checklistType: String,      // "WEEKLY", "LONG_TRIP", "ABNORMAL", "GARAGE"
    val timestamp: Long = System.currentTimeMillis(),
    val odometer: Int = 0,
    val passedItemsCount: Int = 0,
    val totalItemsCount: Int = 0,
    val itemsSummary: String = "",   // JSON or comma separated passed/warned items
    val notes: String = "",
    val abnormalFindings: String = "",
    val isGarageCertified: Boolean = false // Phân biệt kiểm tra mắt thường vs gara chuyên môn
)
