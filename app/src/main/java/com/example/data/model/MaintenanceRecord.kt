package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Historical record of maintenance, DIY care, fuel expense, insurance, or inspection.
 */
@Entity(
    tableName = "maintenance_records",
    indices = [
        Index("vehicleId"),
        Index("type"),
        Index("timestamp"),
        Index("deletedAt")
    ]
)
data class MaintenanceRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val taskTemplateId: Long? = null,
    val title: String,               // e.g. "Bảo dưỡng 10.000 km", "Đổ xăng RON 95", "Bảo hiểm thân vỏ"
    val type: String,                // "CAR_CARE", "SERVICE", "FUEL", "INSURANCE", "INSPECTION", "REPAIR", "OTHER"
    val iconKey: String = "wash",
    val cost: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val odometer: Int = 0,
    val itemsDone: String = "",      // Danh sách các hạng mục đã làm (VD: Thay nhớt, Lọc nhớt, Đảo lốp...)
    val notes: String = "",          // Ghi chú thêm
    val location: String = "",       // Nơi làm: Gara, Trạm xăng, Cty bảo hiểm, Tại nhà
    val expiryDate: Long? = null,    // Ngày hết hạn bảo hiểm hoặc hạn đăng kiểm

    // Fuel specific fields
    val fuelLiters: Double? = null,
    val fuelPricePerLiter: Double? = null,
    val isFullTank: Boolean = true,

    // Detailed service breakdown
    val partsCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val partBrandAndCode: String = "",
    val workType: String = "",           // "REPLACE", "INSPECT", "CLEAN", "REPAIR", "ROUTINE"
    val verificationSource: String = "", // Sách HDSD, Hóa đơn gara, Tự ghi nhận...
    val isCompleted: Boolean = true,
    val attachmentUri: String = "",
    val primaryExpenseTagId: Long? = null,
    val deletedAt: Long? = null
)
