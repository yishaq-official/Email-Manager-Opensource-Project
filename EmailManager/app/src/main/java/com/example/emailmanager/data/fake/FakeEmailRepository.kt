package com.example.emailmanager.data.fake

import com.example.emailmanager.domain.model.ConnectionState
import com.example.emailmanager.domain.model.EmailAccount
import com.example.emailmanager.domain.model.EmailMessage
import com.example.emailmanager.domain.model.EmailProvider
import com.example.emailmanager.domain.model.SyncState
import com.example.emailmanager.domain.repository.EmailRepository

/** In-memory synthetic data source for UI development. It never accesses a network or real account. */
class FakeEmailRepository : EmailRepository {
    private val accounts = listOf(
        EmailAccount(
            id = SAMPLE_ACCOUNT_ID,
            address = "demo@example.test",
            displayName = "Sample account",
            provider = EmailProvider.GMAIL,
            connectionState = ConnectionState.NOT_CONNECTED
        )
    )

    private val messages = mutableListOf(
        EmailMessage(
            accountId = SAMPLE_ACCOUNT_ID,
            id = "sample-message-1",
            senderName = "Maya Chen",
            senderAddress = "maya@example.test",
            subject = "Project proposal review",
            snippet = "Could you take a look at the proposal before Friday?",
            bodyText = "Hi!\n\nCould you take a look at the project proposal before Friday? I would especially appreciate your thoughts on the timeline and the first milestone.\n\nThanks,\nMaya",
            receivedAt = "9:42 AM",
            isUnread = true,
            isFollowUp = true
        ),
        EmailMessage(
            accountId = SAMPLE_ACCOUNT_ID,
            id = "sample-message-2",
            senderName = "Northwind Library",
            senderAddress = "updates@example.test",
            subject = "Your hold is ready for pickup",
            snippet = "The book you requested is ready. Please pick it up by Thursday.",
            bodyText = "Hello,\n\nThe book you requested is ready for pickup. Please collect it by Thursday.\n\nThis is a sample message for the prototype.",
            receivedAt = "Yesterday",
            isUnread = true,
            isFollowUp = false
        ),
        EmailMessage(
            accountId = SAMPLE_ACCOUNT_ID,
            id = "sample-message-3",
            senderName = "Sam Rivera",
            senderAddress = "sam@example.test",
            subject = "Notes from our appointment",
            snippet = "Here are the notes and the next steps we discussed.",
            bodyText = "Hi,\n\nHere are the notes and next steps we discussed. Please review them when you have time.\n\nBest,\nSam",
            receivedAt = "Mon",
            isUnread = false,
            isFollowUp = false
        )
    )

    private val states = mutableMapOf(SAMPLE_ACCOUNT_ID to SyncState.Ready())

    override fun getAccounts(): List<EmailAccount> = accounts.toList()

    override fun getMessages(accountId: String): List<EmailMessage> =
        messages.filter { it.accountId == accountId }

    override fun getSyncState(accountId: String): SyncState =
        states[accountId] ?: SyncState.Idle

    override suspend fun refresh(accountId: String): Result<List<EmailMessage>> {
        if (accounts.none { it.id == accountId }) {
            return Result.failure(IllegalArgumentException("Unknown account"))
        }
        states[accountId] = SyncState.Ready(lastSuccessfulSync = "Sample data")
        return Result.success(getMessages(accountId))
    }

    override fun setFollowUp(accountId: String, messageId: String, isFollowUp: Boolean): Boolean {
        val index = messages.indexOfFirst { it.accountId == accountId && it.id == messageId }
        if (index < 0) return false
        messages[index] = messages[index].copy(isFollowUp = isFollowUp)
        return true
    }

    companion object {
        const val SAMPLE_ACCOUNT_ID = "sample-account"
    }
}
