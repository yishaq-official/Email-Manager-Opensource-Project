package com.example.emailmanager

import com.example.emailmanager.data.fake.FakeEmailRepository
import com.example.emailmanager.domain.model.ConnectionState
import com.example.emailmanager.domain.model.EmailProvider
import com.example.emailmanager.domain.model.SyncState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailRepositoryTest {
    @Test
    fun fakeRepositoryProvidesSampleAccountAndMessages() {
        val repository = FakeEmailRepository()

        val account = repository.getAccounts().single()
        val messages = repository.getMessages(FakeEmailRepository.SAMPLE_ACCOUNT_ID)

        assertEquals(ConnectionState.NOT_CONNECTED, account.connectionState)
        assertEquals(EmailProvider.GMAIL, account.provider)
        assertTrue(account.address.endsWith(".test"))
        assertEquals(3, messages.size)
        assertTrue(messages.all { it.accountId == account.id })
        assertTrue(messages.all { it.senderAddress.endsWith(".test") })
    }

    @Test
    fun followUpUpdatesOnlyTheMatchingAccountMessage() {
        val repository = FakeEmailRepository()
        val accountId = FakeEmailRepository.SAMPLE_ACCOUNT_ID
        val message = repository.getMessages(accountId).first()

        assertTrue(repository.setFollowUp(accountId, message.id, false))
        assertFalse(repository.getMessages(accountId).first { it.id == message.id }.isFollowUp)
        assertFalse(repository.setFollowUp("unknown-account", message.id, true))
        assertFalse(repository.setFollowUp(accountId, "unknown-message", true))
    }

    @Test
    fun refreshReturnsMessagesAndUnknownAccountFails() = runBlocking {
        val repository = FakeEmailRepository()
        val accountId = FakeEmailRepository.SAMPLE_ACCOUNT_ID

        val result = repository.refresh(accountId)
        val unknownAccountResult = repository.refresh("unknown-account")

        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull()?.size)
        assertTrue(unknownAccountResult.isFailure)
        assertNotNull(repository.getSyncState(accountId) as? SyncState.Ready)
    }

    @Test
    fun unknownAccountHasIdleSyncStateAndNoMessages() {
        val repository = FakeEmailRepository()

        assertEquals(SyncState.Idle, repository.getSyncState("unknown-account"))
        assertTrue(repository.getMessages("unknown-account").isEmpty())
    }
}
