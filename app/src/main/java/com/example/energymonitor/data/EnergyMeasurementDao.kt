
package com.example.energymonitor.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyMeasurementDao {

    @Insert
    suspend fun insert(measurement: EnergyMeasurement)

    @Update
    suspend fun update(measurement: EnergyMeasurement)

    @Delete
    suspend fun delete(measurement: EnergyMeasurement)

    @Query(
        "SELECT * FROM energy_measurements ORDER BY timestamp DESC"
    )
    fun getAllMeasurements(): Flow<List<EnergyMeasurement>>

    @Query(
        "SELECT * FROM energy_measurements WHERE id = :id LIMIT 1"
    )
    suspend fun getMeasurementById(id: Int): EnergyMeasurement?
}
