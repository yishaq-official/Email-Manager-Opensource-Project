package com.example.emailmanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleMessageTest {
    @Test
    fun followUpMarkerIsIndependentFromUnreadState() {
        val message = SampleMessageFixture.message(unread = true, followUp = false)

        val marked = message.copy(followUp = true)

        assertTrue(marked.followUp)
        assertTrue(marked.unread)
        assertFalse(message.followUp)
    }

    @Test
    fun followUpListContainsOnlyAppMarkedMessages() {
        val messages = listOf(
            SampleMessageFixture.message(id = 1, followUp = true),
            SampleMessageFixture.message(id = 2, followUp = false),
            SampleMessageFixture.message(id = 3, followUp = true)
        )

        val followUps = messages.filter { it.followUp }

        assertEquals(listOf(1, 3), followUps.map { it.id })
    }

    @Test
    fun fixturesUseNonDeliverableExampleAddresses() {
        assertTrue(SampleMessageFixture.message().address.endsWith(".test"))
    }
}

private object SampleMessageFixture {
    fun message(
        id: Int = 1,
        unread: Boolean = false,
        followUp: Boolean = false
    ) = SampleMessage(
        id = id,
        sender = "Example Sender",
        address = "sender@example.test",
        subject = "Synthetic subject",
        snippet = "Synthetic snippet",
        body = "Synthetic body",
        time = "Today",
        unread = unread,
        followUp = followUp
    )
}
