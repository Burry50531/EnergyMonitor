
package com.example.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.energymonitor.data.EnergyMeasurement
import com.example.energymonitor.data.EnergyRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EnergyViewModel(
    private val repository: EnergyRepository
) : ViewModel() {

    // StateFlow автоматически передаёт изменения списка в UI.
    val measurements = repository.allMeasurements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addMeasurement(
        voltage: Double,
        current: Double,
        hours: Double
    ) {
        viewModelScope.launch {
            val power = voltage * current
            val energy = power * hours / 1000.0

            repository.insert(
                EnergyMeasurement(
                    voltage = voltage,
                    current = current,
                    power = power,
                    hours = hours,
                    energyKwh = energy
                )
            )
        }
    }

    fun updateMeasurement(
        id: Int,
        voltage: Double,
        current: Double,
        hours: Double
    ) {
        viewModelScope.launch {
            val power = voltage * current
            val energy = power * hours / 1000.0

            repository.update(
                EnergyMeasurement(
                    id = id,
                    voltage = voltage,
                    current = current,
                    power = power,
                    hours = hours,
                    energyKwh = energy
                )
            )
        }
    }

    fun deleteMeasurement(measurement: EnergyMeasurement) {
        viewModelScope.launch {
            repository.delete(measurement)
        }
    }
}
