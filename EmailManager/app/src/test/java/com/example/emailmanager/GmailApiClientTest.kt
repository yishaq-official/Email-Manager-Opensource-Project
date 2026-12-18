package com.example.emailmanager

import com.example.emailmanager.data.gmail.GmailApiClient
import com.example.emailmanager.data.gmail.GmailApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

class GmailApiClientTest {
    @Test
    fun listsAndMapsMessageDetailsIntoAccountScopedModels() {
        val client = GmailApiClient("account-a", "fake-token") { url ->
            FakeConnection(url).apply {
                responseBody = when {
                    url.path.endsWith("/messages") -> """{"messages":[{"id":"message-1"}]}"""
                    else -> """{"id":"message-1","snippet":"Sample snippet","internalDate":"1700000000000","labelIds":["INBOX","UNREAD"],"payload":{"mimeType":"text/plain","headers":[{"name":"From","value":"Example Sender <sender@example.test>"},{"name":"Subject","value":"Synthetic subject"}],"body":{"data":"${base64("Synthetic message body")}"}}}"""
                }
            }
        }

        val message = client.listRecentMessages().single()

        assertEquals("account-a", message.accountId)
        assertEquals("message-1", message.id)
        assertEquals("Example Sender", message.senderName)
        assertEquals("sender@example.test", message.senderAddress)
        assertEquals("Synthetic subject", message.subject)
        assertEquals("Synthetic message body", message.bodyText)
        assertTrue(message.isUnread)
        assertFalse(message.isFollowUp)
    }

    @Test
    fun rejectsNonSuccessResponseWithoutExposingResponseBody() {
        val client = GmailApiClient("account-a", "fake-token") { url ->
            FakeConnection(url).apply {
                status = 401
                responseBody = "access_token=should-not-appear"
            }
        }

        val error = runCatching { client.listRecentMessages() }.exceptionOrNull()

        assertTrue(error is GmailApiException)
        assertEquals(401, (error as GmailApiException).statusCode)
        assertFalse(error.message.orEmpty().contains("should-not-appear"))
    }

    @Test
    fun enforcesBoundedPageSize() {
        val client = GmailApiClient("account-a", "fake-token")

        assertTrue(runCatching { client.listRecentMessages(0) }.isFailure)
        assertTrue(runCatching { client.listRecentMessages(GmailApiClient.MAX_PAGE_SIZE + 1) }.isFailure)
    }

    private fun base64(value: String) =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray())

    private class FakeConnection(url: URL) : HttpURLConnection(url) {
        var status = 200
        var responseBody = ""
        val requestHeaders = mutableMapOf<String, String>()
        var method: String? = null

        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun connect() = Unit
        override fun getResponseCode(): Int = status
        override fun getInputStream() = responseBody.byteInputStream()
        override fun getErrorStream() = responseBody.byteInputStream()
        override fun setRequestMethod(method: String) {
            this.method = method
        }
        override fun setRequestProperty(key: String, value: String) {
            requestHeaders[key] = value
        }
    }
}
