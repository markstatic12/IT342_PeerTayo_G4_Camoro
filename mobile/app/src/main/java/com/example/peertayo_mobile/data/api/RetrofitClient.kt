package com.example.peertayo_mobile.data.api

import android.content.Context
import android.os.Build
import com.example.peertayo_mobile.BuildConfig
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.data.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    /** The virtual phone reaches this computer at 10.0.2.2. A real phone uses the address found at build time. */
    private val onVirtualPhone = Build.HARDWARE.contains("ranchu") || Build.HARDWARE.contains("goldfish")
    private val baseUrl = "http://${if (onVirtualPhone) "10.0.2.2" else BuildConfig.API_HOST}:8080/api/v1/"

    private lateinit var session: SessionManager

    /** Runs when the server no longer accepts this sign-in. */
    var onSessionExpired: () -> Unit = {}

    fun init(context: Context) {
        session = SessionManager(context.applicationContext)
    }

    private fun Request.signedWith(token: String) = newBuilder().header("Authorization", "Bearer $token").build()

    private val signRequests = Interceptor { chain ->
        val token = session.getToken()
        chain.proceed(if (token == null) chain.request() else chain.request().signedWith(token))
    }

    /** On a 401, trade the refresh token for a new sign-in once, then repeat the request. */
    private val refreshSession = Authenticator { _, response ->
        val refreshToken = session.getRefreshToken()
        if (refreshToken.isNullOrEmpty() || response.priorResponse != null) return@Authenticator null
        synchronized(this) {
            val sent = response.request.header("Authorization")
            val current = session.getToken()
            // Another request already refreshed it
            if (current != null && sent != "Bearer $current") return@Authenticator response.request.signedWith(current)

            val fresh = runBlocking { AuthRepository(refreshApi).refreshSilent(refreshToken) }.getOrNull()
            if (fresh?.token == null) {
                session.clearSession()
                onSessionExpired()
                return@Authenticator null
            }
            session.save(fresh)
            response.request.signedWith(fresh.token)
        }
    }

    private fun build(configure: OkHttpClient.Builder.() -> Unit = {}): Retrofit {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .apply(configure)
            .apply {
                // Addresses and status codes only: bodies hold passwords and sign-in tokens
                if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
            .build()
        return Retrofit.Builder().baseUrl(baseUrl).client(client).addConverterFactory(GsonConverterFactory.create()).build()
    }

    private val retrofit by lazy { build { addInterceptor(signRequests).authenticator(refreshSession) } }
    private val refreshApi by lazy { build().create(AuthApi::class.java) }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val evaluationApi: EvaluationApi by lazy { retrofit.create(EvaluationApi::class.java) }
}
