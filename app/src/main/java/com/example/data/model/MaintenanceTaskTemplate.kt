package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Template for DIY or routine car maintenance tasks that user can trigger
 * with a quick 1-tap button or customize.
 */
@Entity(tableName = "maintenance_task_templates")
data class MaintenanceTaskTemplate(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long? = null,        // null means available for all vehicles
    val title: String,                 // e.g. "Rửa xe", "Dưỡng nhựa", "Dưỡng lốp", "Bơm hơi", "Dưỡng ghế da", "Thổi bụi"
    val category: String = "CAR_CARE", // CAR_CARE, SERVICE, SELF_MAINTENANCE, REPAIR
    val iconKey: String = "wash",      // wash, tire_pressure, tire_shine, plastic_care, leather_care, vacuum, wiper, windshield_fluid, oil_change, air_filter
    val intervalDays: Int = 30,        // Remind / recommended frequency in days
    val intervalKm: Int = 0,           // Recommended frequency in km (0 if not km-based)
    val defaultCost: Double = 0.0,     // Default cost in VND (0 for DIY)
    val description: String = "",      // Tips or instructions
    val lastPerformedAt: Long? = null, // Timestamp of last execution
    val lastPerformedOdo: Int? = null, // Odometer at last execution
    val isPinnedToQuickActions: Boolean = true, // Show in top quick button grid
    val sortOrder: Int = 0,
    val groupKey: String = CareTaskGroups.inferGroupKey(title, iconKey),
    val isReminderEnabled: Boolean = true,
    val isArchived: Boolean = false
)
