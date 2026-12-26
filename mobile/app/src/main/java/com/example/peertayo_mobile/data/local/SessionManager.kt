package com.example.peertayo_mobile.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.peertayo_mobile.data.model.AuthResponse
import com.example.peertayo_mobile.data.model.UserResponse

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "peertayo_session"
        private const val KEY_TOKEN = "jwt_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_FIRST_NAME = "first_name"
        private const val KEY_LAST_NAME = "last_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_ROLE = "role"
    }

    /** Keeps the user and tokens the server just sent. */
    fun save(auth: AuthResponse) {
        prefs.edit().apply {
            auth.token?.let { putString(KEY_TOKEN, it) }
            auth.refreshToken?.let { putString(KEY_REFRESH_TOKEN, it) }
        }.apply()
        auth.user?.let(::saveUser)
    }

    fun saveUser(user: UserResponse) {
        prefs.edit()
            .putLong(KEY_USER_ID, user.id)
            .putString(KEY_FIRST_NAME, user.firstName)
            .putString(KEY_LAST_NAME, user.lastName)
            .putString(KEY_EMAIL, user.email)
            .putString(KEY_ROLE, user.roles.orEmpty().joinToString(", "))
            .apply()
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, -1L)

    fun getFirstName(): String = prefs.getString(KEY_FIRST_NAME, "") ?: ""

    fun getLastName(): String = prefs.getString(KEY_LAST_NAME, "") ?: ""

    fun getFullName(): String = "${getFirstName()} ${getLastName()}".trim()

    fun getEmail(): String = prefs.getString(KEY_EMAIL, "") ?: ""

    fun getRole(): String = prefs.getString(KEY_ROLE, "RESPONDENT") ?: "RESPONDENT"

    fun isFacilitator(): Boolean = getRole().uppercase().contains("FACILITATOR")

    fun isLoggedIn(): Boolean = getToken() != null

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
