package com.example.emailmanager.data.gmail

import com.example.emailmanager.data.local.EmailCacheStore
import com.example.emailmanager.domain.model.ConnectionState
import com.example.emailmanager.domain.model.EmailAccount
import com.example.emailmanager.domain.model.EmailMessage
import com.example.emailmanager.domain.model.EmailProvider
import com.example.emailmanager.domain.model.SyncState
import com.example.emailmanager.domain.repository.EmailRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Gmail repository backed by an on-device bounded cache; OAuth tokens remain memory-only. */
class GmailEmailRepository(
    private val cacheStore: EmailCacheStore,
    private val apiClientFactory: (String, String) -> GmailApiClient = { accountId, token ->
        GmailApiClient(accountId, token)
    }
) : EmailRepository {
    @Volatile
    private var account: EmailAccount? = null

    @Volatile
    private var activeAccessToken: String? = null

    private val memoryMessages = ConcurrentHashMap<String, EmailMessage>()
    private val states = ConcurrentHashMap<String, SyncState>()

    override fun getAccounts(): List<EmailAccount> = listOfNotNull(account)

    override fun getMessages(accountId: String): List<EmailMessage> =
        if (account?.id == accountId) cacheStore.getMessages(accountId) else emptyList()

    override fun getSyncState(accountId: String): SyncState {
        val current = states[accountId]
        if (current != null && current !is SyncState.Idle) return current
        val lastSync = cacheStore.lastSuccessfulSync(accountId)?.let(::formatSyncTime)
        return if (lastSync == null) SyncState.Idle else SyncState.Ready(lastSuccessfulSync = lastSync)
    }

    fun setAuthorization(emailAddress: String, accessToken: String) {
        val normalizedAddress = emailAddress.trim()
        require(normalizedAddress.isNotBlank()) { "Google account email is required" }
        require(accessToken.isNotBlank()) { "Authorization token is required" }
        account = EmailAccount(
            id = normalizedAddress.lowercase(Locale.ROOT),
            address = normalizedAddress,
            displayName = normalizedAddress,
            provider = EmailProvider.GMAIL,
            connectionState = ConnectionState.CONNECTED
        )
        activeAccessToken = accessToken
        states[normalizedAddress.lowercase(Locale.ROOT)] = SyncState.Idle
    }

    fun currentAccessToken(): String? = activeAccessToken

    fun setSyncState(accountId: String, state: SyncState) {
        states[accountId] = state
    }

    fun clearCachedMessages(accountId: String) {
        memoryMessages.clear()
        cacheStore.clearAccount(accountId)
        states[accountId] = SyncState.Idle
    }

    fun disconnect() {
        account?.id?.let { accountId ->
            cacheStore.clearAccount(accountId)
            states.remove(accountId)
        }
        memoryMessages.clear()
        account = null
        activeAccessToken = null
    }

    override suspend fun refresh(accountId: String): Result<List<EmailMessage>> {
        val currentAccount = account
            ?: return Result.failure(IllegalStateException("No Gmail account is connected"))
        if (currentAccount.id != accountId) {
            return Result.failure(IllegalArgumentException("Unknown Gmail account"))
        }
        val token = activeAccessToken
            ?: return Result.failure(IllegalStateException("Gmail authorization has expired"))
        states[accountId] = SyncState.Loading
        return runCatching {
            val fetched = apiClientFactory(accountId, token).listRecentMessages()
            cacheStore.replaceMessages(accountId, fetched)
            fetched.forEach { memoryMessages[it.id] = it }
            val result = cacheStore.getMessages(accountId)
            states[accountId] = SyncState.Ready(lastSuccessfulSync = formatSyncTime(System.currentTimeMillis()))
            result
        }.onFailure { error ->
            states[accountId] = if (error is GmailApiException && error.statusCode == 401) {
                SyncState.Failed("Authorization expired. Reconnect your account.", canRetry = false)
            } else {
                SyncState.Failed(error.message ?: "Unable to refresh Gmail.", canRetry = true)
            }
        }
    }

    override fun setFollowUp(accountId: String, messageId: String, isFollowUp: Boolean): Boolean =
        cacheStore.setFollowUp(accountId, messageId, isFollowUp)

    private fun formatSyncTime(timestamp: Long): String =
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestamp))
}
