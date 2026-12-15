
package com.example.energymonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.energymonitor.data.EnergyMeasurement
import com.example.energymonitor.data.EnergyRepository
import com.example.energymonitor.network.DemoPostDto
import com.example.energymonitor.network.MockAuthRepository
import com.example.energymonitor.network.NetworkResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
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

    // Авторизація користувача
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

    // Вихід із системи
    fun logout() {
        authRepository.logout()
        _isAuthenticated.value = false
        _authError.value = null
        _remoteState.value = null
    }

    // Очищення помилки авторизації
    fun clearAuthError() {
        _authError.value = null
    }

    // Отримання даних через REST API
    fun refreshRemoteData() {
        viewModelScope.launch {
            _remoteState.value = null

            _remoteState.value =
                repository.fetchRemoteDemoData()
        }
    }

    // Додавання нового вимірювання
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

    // Редагування вимірювання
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

    // Видалення вимірювання
    fun deleteMeasurement(
        measurement: EnergyMeasurement
    ) {
        viewModelScope.launch {
            repository.delete(measurement)
        }
    }
}
