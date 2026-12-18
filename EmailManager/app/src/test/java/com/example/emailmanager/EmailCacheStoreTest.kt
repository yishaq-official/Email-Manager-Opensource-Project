package com.example.emailmanager

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.emailmanager.data.local.EmailCacheStore
import com.example.emailmanager.domain.model.EmailMessage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmailCacheStoreTest {
    private lateinit var context: Context
    private lateinit var store: EmailCacheStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase("email_cache.db")
        store = EmailCacheStore(context)
    }

    @After
    fun tearDown() {
        store.close()
        context.deleteDatabase("email_cache.db")
    }

    @Test
    fun replacesAccountWindowAndPreservesAppOwnedFollowUp() {
        val first = message(id = "message-1", followUp = true)
        store.replaceMessages("account-a", listOf(first))
        assertTrue(store.setFollowUp("account-a", "message-1", false))

        store.replaceMessages("account-a", listOf(first.copy(isFollowUp = false), message(id = "message-2")))

        val cached = store.getMessages("account-a")
        assertEquals(2, cached.size)
        assertFalse(cached.first { it.id == "message-1" }.isFollowUp)
        assertTrue(cached.all { it.accountId == "account-a" })
    }

    @Test
    fun clearAccountRemovesOnlyThatAccountsData() {
        store.replaceMessages("account-a", listOf(message("a-message", accountId = "account-a")))
        store.replaceMessages("account-b", listOf(message("b-message", accountId = "account-b")))

        store.clearAccount("account-a")

        assertTrue(store.getMessages("account-a").isEmpty())
        assertEquals(1, store.getMessages("account-b").size)
    }

    @Test
    fun syncTimestampExistsOnlyWhenDataWasCached() {
        org.junit.Assert.assertNull(store.lastSuccessfulSync("account-a"))
        store.markSyncSucceeded("account-a")
        assertTrue(store.lastSuccessfulSync("account-a") != null)
    }

    private fun message(
        id: String,
        accountId: String = "account-a",
        followUp: Boolean = false
    ) = EmailMessage(
        accountId = accountId,
        id = id,
        senderName = "Sample Sender",
        senderAddress = "sender@example.test",
        subject = "Sample subject",
        snippet = "Sample snippet",
        bodyText = "Sample plain-text body",
        receivedAt = "Today",
        isUnread = true,
        isFollowUp = followUp
    )
}
