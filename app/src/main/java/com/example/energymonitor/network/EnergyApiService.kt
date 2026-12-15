package com.example.energymonitor.network

import retrofit2.http.GET

interface EnergyApiService {
    @GET("posts/1")
    suspend fun getDemoPost(): DemoPostDto
}
