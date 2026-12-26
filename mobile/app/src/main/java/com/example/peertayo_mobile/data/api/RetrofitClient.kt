package com.example.peertayo_mobile.data.api

import android.content.Context
import com.example.peertayo_mobile.BuildConfig
import com.example.peertayo_mobile.data.local.SessionManager
import com.example.peertayo_mobile.data.repository.ApiException
import com.example.peertayo_mobile.data.repository.AuthRepository
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private lateinit var session: SessionManager

    /** Runs when the server no longer accepts this sign-in. */
    var onSessionExpired: () -> Unit = {}

    fun init(context: Context) {
        session = SessionManager(context.applicationContext)
    }

    /** The live server sleeps when nobody uses it. Asking for anything starts it, so ask as soon as the app opens. */
    fun wake() {
        client().newCall(Request.Builder().url(BuildConfig.API_URL).build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = Unit
            override fun onResponse(call: Call, response: Response) = response.close()
        })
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

            val answer = runBlocking { AuthRepository(refreshApi).refreshSilent(refreshToken) }
            val problem = answer.exceptionOrNull()
            // Only the server can end a sign-in. If it's asleep or out of reach, keep it and let this request fail.
            if (problem != null && (problem as? ApiException)?.refused != true) throw IOException(problem.message)
            val fresh = answer.getOrNull()
            if (fresh?.token == null) {
                session.clearSession()
                onSessionExpired()
                return@Authenticator null
            }
            session.save(fresh)
            response.request.signedWith(fresh.token)
        }
    }

    private fun client(configure: OkHttpClient.Builder.() -> Unit = {}) = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.MINUTES) // how long the live server can take to wake up
        .writeTimeout(30, TimeUnit.SECONDS)
        .apply(configure)
        .apply {
            // Addresses and status codes only: bodies hold passwords and sign-in tokens
            if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        }
        .build()

    private fun build(configure: OkHttpClient.Builder.() -> Unit = {}): Retrofit =
        Retrofit.Builder().baseUrl(BuildConfig.API_URL).client(client(configure)).addConverterFactory(GsonConverterFactory.create()).build()

    private val retrofit by lazy { build { addInterceptor(signRequests).authenticator(refreshSession) } }
    private val refreshApi by lazy { build().create(AuthApi::class.java) }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val evaluationApi: EvaluationApi by lazy { retrofit.create(EvaluationApi::class.java) }
}
