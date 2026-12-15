package com.example.energymonitor.datasource

import com.example.energymonitor.network.DemoPostDto
import com.example.energymonitor.network.EnergyApiService
import com.example.energymonitor.network.NetworkResult
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

class EnergyRemoteDataSource(private val api: EnergyApiService) {
    suspend fun fetchDemoData(): NetworkResult<DemoPostDto> {
        return try {
            NetworkResult.Success(api.getDemoPost())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            NetworkResult.Error("Немає інтернету або перевищено час очікування.")
        } catch (e: HttpException) {
            val message = when (e.code()) {
                in 400..499 -> "Помилка запиту клієнта (HTTP ${e.code()})."
                in 500..599 -> "Помилка сервера (HTTP ${e.code()})."
                else -> "HTTP-помилка ${e.code()}."
            }
            NetworkResult.Error(message, e.code())
        } catch (e: Exception) {
            NetworkResult.Error("Невідома помилка: ${e.localizedMessage ?: "спробуйте пізніше"}.")
        }
    }
}
