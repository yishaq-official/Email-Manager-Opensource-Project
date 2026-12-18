package com.example.emailmanager

import com.example.emailmanager.data.fake.FakeEmailRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleMessageTest {
    @Test
    fun fakeFollowUpCanBeMarkedWithoutChangingUnreadState() {
        val repository = FakeEmailRepository()
        val accountId = FakeEmailRepository.SAMPLE_ACCOUNT_ID
        val message = repository.getMessages(accountId).first { it.isUnread }

        assertTrue(repository.setFollowUp(accountId, message.id, true))

        val updated = repository.getMessages(accountId).first { it.id == message.id }
        assertTrue(updated.isFollowUp)
        assertTrue(updated.isUnread)
    }

    @Test
    fun followUpListContainsOnlyAppMarkedMessages() {
        val repository = FakeEmailRepository()
        val accountId = FakeEmailRepository.SAMPLE_ACCOUNT_ID

        val followUps = repository.getMessages(accountId).filter { it.isFollowUp }

        assertEquals(listOf("sample-message-1"), followUps.map { it.id })
    }

    @Test
    fun fixturesUseNonDeliverableExampleAddresses() {
        val repository = FakeEmailRepository()

        assertTrue(repository.getAccounts().all { it.address.endsWith(".test") })
        assertTrue(repository.getMessages(FakeEmailRepository.SAMPLE_ACCOUNT_ID)
            .all { it.senderAddress.endsWith(".test") })
    }
}
