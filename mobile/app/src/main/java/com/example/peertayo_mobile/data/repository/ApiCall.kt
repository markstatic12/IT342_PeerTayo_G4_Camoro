package com.example.peertayo_mobile.data.repository

import com.example.peertayo_mobile.data.model.ApiResponse
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/** What went wrong, in words the person can act on. */
class ApiException(message: String, private val status: Int? = null) : Exception(message) {
    /** The server answered and said no. Not the same as being asleep, busy or out of reach. */
    val refused get() = status != null && status in 400..499 && status !in BUSY
}

/** What the live server answers while it's starting or has too much to do. */
private val BUSY = setOf(408, 429, 502, 503, 504)
private const val STARTING = "PeerTayo is still starting up. Try again in a minute."

/** Runs one request. A failure carries the server's own explanation when it has one, or [fallback]. */
suspend fun <T> apiCall(fallback: String, request: suspend () -> Response<ApiResponse<T>>): Result<T?> = try {
    val response = request()
    if (response.isSuccessful) Result.success(response.body()?.data)
    else Result.failure(ApiException(if (response.code() in BUSY) STARTING else serverMessage(response) ?: fallback, response.code()))
} catch (e: CancellationException) {
    throw e
} catch (e: SocketTimeoutException) {
    Result.failure(ApiException("PeerTayo is taking too long to answer. Check your connection, or try again in a minute."))
} catch (e: IOException) {
    Result.failure(ApiException("We couldn’t reach PeerTayo. Check your connection, then try again."))
} catch (e: Exception) {
    Result.failure(ApiException(fallback))
}

private fun serverMessage(response: Response<*>): String? {
    if (response.code() >= 500) return null
    val error = runCatching { Gson().fromJson(response.errorBody()?.string(), ApiResponse::class.java).error }.getOrNull()
    val firstDetail = (error?.details as? Map<*, *>)?.values?.firstOrNull() as? String
    return firstDetail ?: error?.message
}
