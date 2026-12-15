
package com.example.energymonitor.data

import kotlinx.coroutines.flow.Flow

class EnergyRepository(
    private val dao: EnergyMeasurementDao
) {
    val allMeasurements: Flow<List<EnergyMeasurement>> =
        dao.getAllMeasurements()

    suspend fun insert(measurement: EnergyMeasurement) {
        dao.insert(measurement)
    }

    suspend fun update(measurement: EnergyMeasurement) {
        dao.update(measurement)
    }

    suspend fun delete(measurement: EnergyMeasurement) {
        dao.delete(measurement)
    }

    suspend fun getById(id: Int): EnergyMeasurement? {
        return dao.getMeasurementById(id)
    }
}
