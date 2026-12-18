package com.example.emailmanager

import com.example.emailmanager.data.gmail.GoogleUserInfoClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class GoogleUserInfoClientTest {
    @Test
    fun returnsEmailFromGoogleUserInfoResponse() {
        val client = GoogleUserInfoClient("fake-token") { url ->
            FakeUserInfoConnection(url).apply {
                body = """{"email":"user@example.test","verified_email":true}"""
            }
        }

        assertEquals("user@example.test", client.getEmailAddress())
    }

    @Test
    fun failureDoesNotIncludeResponseBody() {
        val client = GoogleUserInfoClient("fake-token") { url ->
            FakeUserInfoConnection(url).apply {
                status = 401
                body = "secret-token-details"
            }
        }

        val error = runCatching { client.getEmailAddress() }.exceptionOrNull()

        assertTrue(error is java.io.IOException)
        assertTrue(error?.message.orEmpty().contains("HTTP 401"))
        assertTrue(!error?.message.orEmpty().contains("secret-token-details"))
    }

    private class FakeUserInfoConnection(url: URL) : HttpURLConnection(url) {
        var status = 200
        var body = ""

        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun connect() = Unit
        override fun getResponseCode(): Int = status
        override fun getInputStream() = body.byteInputStream()
        override fun getErrorStream() = body.byteInputStream()
    }
}
