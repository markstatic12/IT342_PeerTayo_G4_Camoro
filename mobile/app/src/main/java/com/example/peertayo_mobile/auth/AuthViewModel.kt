package com.example.peertayo_mobile.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.peertayo_mobile.data.api.RetrofitClient
import com.example.peertayo_mobile.data.model.AuthResponse
import com.example.peertayo_mobile.data.model.LoginRequest
import com.example.peertayo_mobile.data.model.RegisterRequest
import com.example.peertayo_mobile.data.repository.AuthRepository
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Working : AuthState()
    data class SignedIn(val response: AuthResponse) : AuthState()
    data class Refused(val message: String) : AuthState()
}

/** Signing in and signing up both end with a session from the server, or a reason why not. */
class AuthViewModel : ViewModel() {
    private val repository = AuthRepository(RetrofitClient.authApi)
    private val _state = MutableLiveData<AuthState>(AuthState.Idle)
    val state: LiveData<AuthState> = _state

    fun login(email: String, password: String) = run { repository.login(LoginRequest(email, password)) }

    fun register(firstName: String, lastName: String, email: String, password: String) =
        run { repository.register(RegisterRequest(firstName, lastName, email, password)) }

    fun google(idToken: String) = run { repository.googleLogin(idToken) }

    fun refuse(message: String) { _state.value = AuthState.Refused(message) }

    private fun run(request: suspend () -> Result<AuthResponse?>) {
        if (_state.value == AuthState.Working) return
        _state.value = AuthState.Working
        viewModelScope.launch {
            val result = request()
            val response = result.getOrNull()
            _state.value = if (response?.token != null) AuthState.SignedIn(response)
            else AuthState.Refused(result.exceptionOrNull()?.message ?: "We couldn’t sign you in. Try again.")
        }
    }
}
