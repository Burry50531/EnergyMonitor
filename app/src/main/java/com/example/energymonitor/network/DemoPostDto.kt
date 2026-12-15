package com.example.energymonitor.network

import com.google.gson.annotations.SerializedName

data class DemoPostDto(
    @SerializedName("userId") val userId: Int,
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("body") val body: String
)
