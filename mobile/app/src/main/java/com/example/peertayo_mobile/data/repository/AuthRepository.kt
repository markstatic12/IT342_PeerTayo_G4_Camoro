package com.example.peertayo_mobile.data.repository

import com.example.peertayo_mobile.data.api.AuthApi
import com.example.peertayo_mobile.data.model.AuthResponse
import com.example.peertayo_mobile.data.model.LoginRequest
import com.example.peertayo_mobile.data.model.RegisterRequest

class AuthRepository(private val api: AuthApi) {
    suspend fun login(request: LoginRequest): Result<AuthResponse?> =
        apiCall("We couldn’t sign you in. Try again.") { api.login(request) }

    suspend fun googleLogin(idToken: String): Result<AuthResponse?> =
        apiCall("Google sign-in didn’t work. Try again.") { api.googleLogin(mapOf("idToken" to idToken)) }

    suspend fun register(request: RegisterRequest): Result<AuthResponse?> =
        apiCall("We couldn’t create your account. Try again.") { api.register(request) }

    suspend fun refreshSilent(refreshToken: String): Result<AuthResponse?> =
        apiCall("Your sign-in has expired.") { api.refreshSilent(mapOf("refreshToken" to refreshToken)) }

    suspend fun promoteToFacilitator(): Result<AuthResponse?> =
        apiCall("That didn’t go through. Try again.") { api.promoteToFacilitator() }

    suspend fun logout(): Result<Any?> = apiCall("") { api.logout() }
}
