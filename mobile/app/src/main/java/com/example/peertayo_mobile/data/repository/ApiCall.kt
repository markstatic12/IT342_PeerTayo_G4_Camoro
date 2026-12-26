package com.example.peertayo_mobile.data.repository

import com.example.peertayo_mobile.data.model.ApiResponse
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/** What went wrong, in words the person can act on. */
class ApiException(message: String) : Exception(message)

/** Runs one request. A failure carries the server's own explanation when it has one, or [fallback]. */
suspend fun <T> apiCall(fallback: String, request: suspend () -> Response<ApiResponse<T>>): Result<T?> = try {
    val response = request()
    if (response.isSuccessful) Result.success(response.body()?.data)
    else Result.failure(ApiException(serverMessage(response) ?: fallback))
} catch (e: CancellationException) {
    throw e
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
