
package com.example.energymonitor.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "energy_measurements")
data class EnergyMeasurement(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val voltage: Double,
    val current: Double,
    val power: Double,
    val hours: Double,
    val energyKwh: Double,
    val timestamp: Long = System.currentTimeMillis()
)
