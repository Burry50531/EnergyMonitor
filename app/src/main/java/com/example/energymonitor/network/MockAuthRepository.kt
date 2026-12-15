package com.example.energymonitor.network

import android.util.Base64

class MockAuthRepository(private val tokenStorage: TokenStorage) {
    fun login(email: String, password: String): Result<String> {
        if (!email.contains("@") || password.length < 6) {
            return Result.failure(
                IllegalArgumentException("Перевірте email і пароль (не менше 6 символів).")
            )
        }

        val header = "{\"alg\":\"none\",\"typ\":\"JWT\"}"
        val payload = "{\"sub\":\"$email\",\"role\":\"user\",\"demo\":true}"
        val token = "${encode(header)}.${encode(payload)}.demo-signature"
        tokenStorage.saveToken(token)
        return Result.success(token)
    }

    fun logout() = tokenStorage.clearToken()
    fun currentToken(): String? = tokenStorage.getToken()

    private fun encode(value: String): String =
        Base64.encodeToString(
            value.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
}
