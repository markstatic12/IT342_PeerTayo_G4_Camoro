package com.example.peertayo_mobile.data

import com.example.peertayo_mobile.data.model.ApiResponse
import com.example.peertayo_mobile.data.repository.ApiException
import com.example.peertayo_mobile.data.repository.apiCall
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/** Only a real "no" from the server may end a sign-in. */
class ApiCallTest {
    private fun problem(request: () -> Response<ApiResponse<String>>) =
        runBlocking { apiCall("Didn’t work.") { request() } }.exceptionOrNull() as ApiException

    private fun answer(status: Int, body: String = "") = problem { Response.error(status, body.toResponseBody()) }

    @Test fun `a refusal carries the server's words`() {
        val e = answer(401, """{"success":false,"error":{"code":"AUTH-001","message":"Invalid email or password"}}""")
        assertTrue(e.refused)
        assertEquals("Invalid email or password", e.message)
    }

    @Test fun `a server that's starting or busy hasn't refused`() = listOf(429, 502, 503, 504).forEach {
        val e = answer(it, "<html>")
        assertFalse(e.refused)
        assertTrue(e.message!!.contains("starting up"))
    }

    @Test fun `a server error hasn't refused either`() = answer(500).let {
        assertFalse(it.refused)
        assertEquals("Didn’t work.", it.message)
    }

    @Test fun `neither has silence`() {
        assertFalse(problem { throw SocketTimeoutException() }.refused)
        assertFalse(problem { throw IOException() }.refused)
    }
}
