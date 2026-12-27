
package com.example.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.energymonitor.data.EnergyMeasurement
import com.example.energymonitor.data.EnergyRepository
import com.example.energymonitor.data.EnergyFacility
import com.example.energymonitor.data.FacilitySort
import com.example.energymonitor.data.demoEnergyFacilities
import com.example.energymonitor.network.DemoPostDto
import com.example.energymonitor.network.MockAuthRepository
import com.example.energymonitor.network.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EnergyViewModel(
    private val repository: EnergyRepository,
    private val authRepository: MockAuthRepository
) : ViewModel() {

    val measurements = repository.allMeasurements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _authError = MutableStateFlow<String?>(null)
    val authError = _authError.asStateFlow()

    private val _isAuthenticated =
        MutableStateFlow(authRepository.currentToken() != null)

    val isAuthenticated = _isAuthenticated.asStateFlow()

    private val _remoteState =
        MutableStateFlow<NetworkResult<DemoPostDto>?>(null)

    val remoteState = _remoteState.asStateFlow()

    private val facilityQuery = MutableStateFlow("")
    private val facilityType = MutableStateFlow("Усі типи")
    private val facilitySort = MutableStateFlow(FacilitySort.NAME)

    val facilities = combine(
        facilityQuery,
        facilityType,
        facilitySort
    ) { query, type, sort ->

        demoEnergyFacilities
            .filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.address.contains(query, ignoreCase = true)
            }
            .filter {
                type == "Усі типи" || it.type == type
            }
            .let { items ->
                when (sort) {
                    FacilitySort.NAME ->
                        items.sortedBy { it.name }

                    FacilitySort.POWER ->
                        items.sortedByDescending { it.powerKw }

                    FacilitySort.CONSUMPTION ->
                        items.sortedByDescending {
                            it.dailyConsumptionKwh
                        }
                }
            }

    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = demoEnergyFacilities
    )

    fun setFacilityQuery(value: String) {
        facilityQuery.value = value
    }

    fun setFacilityType(value: String) {
        facilityType.value = value
    }

    fun setFacilitySort(value: FacilitySort) {
        facilitySort.value = value
    }

    fun login(email: String, password: String): Boolean {
        return authRepository.login(email, password).fold(
            onSuccess = {
                _authError.value = null
                _isAuthenticated.value = true
                true
            },
            onFailure = {
                _authError.value =
                    it.message ?: "Не вдалося виконати вхід."
                false
            }
        )
    }

    fun logout() {
        authRepository.logout()
        _isAuthenticated.value = false
        _authError.value = null
        _remoteState.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun refreshRemoteData() {
        viewModelScope.launch {
            _remoteState.value = null
            _remoteState.value =
                repository.fetchRemoteDemoData()
        }
    }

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

    fun deleteMeasurement(
        measurement: EnergyMeasurement
    ) {
        viewModelScope.launch {
            repository.delete(measurement)
        }
    }

    // Імпорт одного вимірювання з CSV або JSON.
    // id = 0 дає Room змогу створити новий ідентифікатор.
    fun importMeasurement(measurement: EnergyMeasurement) {
        viewModelScope.launch {
            repository.insert(
                measurement.copy(id = 0)
            )
        }
    }

    // Імпорт списку вимірювань.
    fun importMeasurements(
        importedMeasurements: List<EnergyMeasurement>
    ) {
        viewModelScope.launch {
            importedMeasurements.forEach { measurement ->
                repository.insert(
                    measurement.copy(id = 0)
                )
            }
        }
    }
}
