package com.example.energymonitor.network

import android.content.Context

class TokenStorage(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("energy_monitor_auth", Context.MODE_PRIVATE)

    fun saveToken(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun clearToken() {
        prefs.edit().remove(KEY_TOKEN).apply()
    }

    companion object {
        private const val KEY_TOKEN = "jwt_token"
    }
}
