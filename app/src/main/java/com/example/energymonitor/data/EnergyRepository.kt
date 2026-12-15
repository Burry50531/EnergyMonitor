
package com.example.energymonitor.data

import com.example.energymonitor.datasource.EnergyRemoteDataSource
import com.example.energymonitor.network.DemoPostDto
import com.example.energymonitor.network.NetworkResult
import kotlinx.coroutines.flow.Flow

class EnergyRepository(
    private val dao: EnergyMeasurementDao,
    private val remoteDataSource: EnergyRemoteDataSource? = null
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

    suspend fun fetchRemoteDemoData(): NetworkResult<DemoPostDto> {
        val source = remoteDataSource
            ?: return NetworkResult.Error(
                "Віддалене джерело даних не налаштоване."
            )

        return source.fetchDemoData()
    }
}
