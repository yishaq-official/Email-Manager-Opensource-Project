package com.example.emailmanager.domain.repository

import com.example.emailmanager.domain.model.EmailAccount
import com.example.emailmanager.domain.model.EmailMessage
import com.example.emailmanager.domain.model.SyncState

/** Read-oriented contract used by the prototype UI. Implementations own provider and storage details. */
interface EmailRepository {
    fun getAccounts(): List<EmailAccount>

    fun getMessages(accountId: String): List<EmailMessage>

    fun getSyncState(accountId: String): SyncState

    /** Refreshes read-only message data for an account. */
    suspend fun refresh(accountId: String): Result<List<EmailMessage>>

    /** Updates only this app's local follow-up marker; it must not modify provider data. */
    fun setFollowUp(accountId: String, messageId: String, isFollowUp: Boolean): Boolean
}
