package com.example.emailmanager

import com.example.emailmanager.data.gmail.GmailApiClient
import com.example.emailmanager.data.gmail.GmailEmailRepository
import com.example.emailmanager.domain.model.SyncState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GmailEmailRepositoryTest {
    @Test
    fun requiresConnectedAccountBeforeRefresh() = runBlocking {
        val repository = GmailEmailRepository()

        val result = repository.refresh("person@example.test")

        assertTrue(result.isFailure)
    }

    @Test
    fun refreshMapsMessagesAndDisconnectClearsTokenAndMessages() = runBlocking {
        val repository = GmailEmailRepository { accountId, token ->
            assertEquals("person@example.test", accountId)
            assertEquals("temporary-token", token)
            FakeGmailClient(accountId)
        }
        repository.setAuthorization("person@example.test", "temporary-token")

        val result = repository.refresh("person@example.test")

        assertTrue(result.isSuccess)
        assertEquals(1, repository.getMessages("person@example.test").size)
        assertTrue(repository.getSyncState("person@example.test") is SyncState.Ready)

        repository.disconnect()

        assertNull(repository.currentAccessToken())
        assertTrue(repository.getAccounts().isEmpty())
        assertTrue(repository.getMessages("person@example.test").isEmpty())
        assertEquals(SyncState.Idle, repository.getSyncState("person@example.test"))
    }

    @Test
    fun unauthorizedResponseSetsNonRetryableState() = runBlocking {
        val repository = GmailEmailRepository { _, _ ->
            FakeGmailClient("person@example.test", failWithUnauthorized = true)
        }
        repository.setAuthorization("person@example.test", "temporary-token")

        val result = repository.refresh("person@example.test")
        val state = repository.getSyncState("person@example.test") as SyncState.Failed

        assertTrue(result.isFailure)
        assertFalse(state.canRetry)
    }

    private class FakeGmailClient(
        private val accountId: String,
        private val failWithUnauthorized: Boolean = false
    ) : GmailApiClient(accountId, "fake") {
        override fun listRecentMessages(maxResults: Int) = if (failWithUnauthorized) {
            throw com.example.emailmanager.data.gmail.GmailApiException(401, "expired")
        } else {
            listOf(
                com.example.emailmanager.domain.model.EmailMessage(
                    accountId = accountId,
                    id = "message-1",
                    senderName = "Synthetic Sender",
                    senderAddress = "sender@example.test",
                    subject = "Synthetic subject",
                    snippet = "Synthetic snippet",
                    bodyText = "Synthetic body",
                    receivedAt = "Today",
                    isUnread = false,
                    isFollowUp = false
                )
            )
        }
    }
}
