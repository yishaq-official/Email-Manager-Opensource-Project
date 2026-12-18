package com.example.emailmanager.domain.model

/** Message data needed by the app, independent of any email provider's API representation. */
data class EmailMessage(
    val accountId: String,
    val id: String,
    val senderName: String,
    val senderAddress: String,
    val subject: String,
    val snippet: String,
    val bodyText: String,
    val receivedAt: String,
    val isUnread: Boolean,
    val isFollowUp: Boolean
)
