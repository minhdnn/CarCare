package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "odo_checkpoints",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("vehicleId"),
        Index("timestamp"),
        Index("odometer")
    ]
)
data class OdoCheckpointEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val vehicleId: Long,
    val odometer: Int,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String? = null,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "record_task_cross_ref",
    primaryKeys = ["recordId", "taskTemplateId"],
    foreignKeys = [
        ForeignKey(
            entity = MaintenanceRecord::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("recordId"),
        Index("taskTemplateId")
    ]
)
data class RecordTaskCrossRef(
    val recordId: Long,
    val taskTemplateId: Long,
    val allocatedCost: Double? = null
)
