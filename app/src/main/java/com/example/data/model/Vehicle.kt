package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,                     // e.g. "Honda City RS"
    val plateNumber: String,              // e.g. "92A-316.87"
    val brand: String = "",               // e.g. "Honda"
    val model: String = "",               // e.g. "City RS 1.5L CVT"
    val year: Int = 2023,
    val currentOdo: Int = 0,              // km
    val lastOdoUpdatedAt: Long = System.currentTimeMillis(),
    val fuelType: String = "Xăng RON 95", // Xăng RON 95, Xăng E5, Diesel, Điện EV
    val transmission: String = "",        // e.g. "CVT", "AT", "MT", "EV"
    val engineSpec: String = "",          // e.g. "1.5L DOHC i-VTEC"
    val colorHex: Long = 0xFF0284C7,      // Display color
    val tankCapacityLiters: Double = 40.0,
    val note: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val currencyCode: String = "VND",
    val distanceUnit: String = "KM",
    val volumeUnit: String = "LITERS",
    val powertrain: String = "GAS"
) {
    fun isElectric(): Boolean =
        VehiclePowertrain.fromCode(powertrain) == VehiclePowertrain.EV ||
            VolumeUnit.fromCode(volumeUnit) == VolumeUnit.KWH

    fun unitConfig(): VehicleUnitConfig = VehicleUnitConfig.fromVehicle(this)
}
