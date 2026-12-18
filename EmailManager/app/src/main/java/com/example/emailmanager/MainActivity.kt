package com.example.emailmanager


import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.example.emailmanager.data.fake.FakeEmailRepository
import com.example.emailmanager.data.gmail.GmailEmailRepository
import com.example.emailmanager.data.gmail.GoogleAuthorizationManager
import com.example.emailmanager.data.gmail.GoogleUserInfoClient
import com.example.emailmanager.data.local.EmailCacheStore
import com.example.emailmanager.domain.model.EmailMessage
import com.example.emailmanager.domain.model.SyncState
import com.example.emailmanager.domain.repository.EmailRepository
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private val fakeRepository = FakeEmailRepository()
    private lateinit var gmailRepository: GmailEmailRepository
    private var useGmailRepository = false
    private val emailRepository: EmailRepository
        get() = if (useGmailRepository) gmailRepository else fakeRepository
    private val accountId: String
        get() = if (useGmailRepository) gmailRepository.getAccounts().firstOrNull()?.id.orEmpty()
        else FakeEmailRepository.SAMPLE_ACCOUNT_ID
    private lateinit var authorizationManager: GoogleAuthorizationManager

    private var transientStatus: String? = null

    private val authorizationLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data
            if (data != null) completeAuthorization(data)
            else showStatus(getString(R.string.authorization_cancelled))
        } else {
            showStatus(getString(R.string.authorization_cancelled))
        }
    }

    private lateinit var content: LinearLayout
    private lateinit var pageTitle: TextView
    private lateinit var navigation: LinearLayout
    private var currentPage = Page.INBOX
    private var selectedMessageId: Int? = null
    private var previewState: PreviewState? = null

    private enum class Page { INBOX, IMPORTANT, ACCOUNT, SETTINGS }
    private enum class PreviewState { OFFLINE, ERROR, EMPTY }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val root = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        authorizationManager = GoogleAuthorizationManager(this)
        gmailRepository = GmailEmailRepository(EmailCacheStore(this))
        content = findViewById(R.id.page_content)
        pageTitle = findViewById(R.id.page_title)
        navigation = findViewById(R.id.bottom_navigation)

        findViewById<Button>(R.id.nav_inbox).setOnClickListener { showPage(Page.INBOX) }
        findViewById<Button>(R.id.nav_important).setOnClickListener { showPage(Page.IMPORTANT) }
        findViewById<Button>(R.id.nav_account).setOnClickListener { showPage(Page.ACCOUNT) }
        findViewById<Button>(R.id.nav_settings).setOnClickListener { showPage(Page.SETTINGS) }
        showPage(Page.INBOX)
    }

    override fun onBackPressed() {
        if (selectedMessageId != null) {
            selectedMessageId = null
            renderCurrentPage()
        } else if (currentPage != Page.INBOX) {
            showPage(Page.INBOX)
        } else {
            super.onBackPressed()
        }
    }

    private fun showPage(page: Page) {
        currentPage = page
        selectedMessageId = null
        previewState = null
        renderCurrentPage()
    }

    private fun renderCurrentPage() {
        content.removeAllViews()
        navigation.isVisible = selectedMessageId == null

        val selectedId = selectedMessageId
        if (selectedId != null) {
            val message = emailRepository.getMessages(accountId).firstOrNull { it.id == selectedId }
            if (message != null) renderMessageDetail(message) else renderInbox()
            return
        }

        when (currentPage) {
            Page.INBOX -> {
                pageTitle.text = getString(R.string.inbox_title)
                renderInbox()
            }
            Page.IMPORTANT -> {
                pageTitle.text = getString(R.string.important_title)
                renderImportant()
            }
            Page.ACCOUNT -> {
                pageTitle.text = getString(R.string.account_title)
                renderAccount()
            }
            Page.SETTINGS -> {
                pageTitle.text = getString(R.string.settings_title)
                renderSettings()
            }
        }
    }

    private fun renderInbox() {
        if (useGmailRepository) {
            val account = gmailRepository.getAccounts().firstOrNull()
            if (account == null) {
                pageTitle.setText(R.string.inbox_title)
                addText(getString(R.string.account_not_connected), style = R.style.SectionTitle)
                addText(getString(R.string.gmail_configuration_help), style = R.style.BodyText)
                addButton(getString(R.string.connect_google_account)) { beginAuthorization() }
                transientStatus?.let { addText(it, style = R.style.StatusText) }
                return
            }
            addText(getString(R.string.gmail_connected_as, account.address), style = R.style.BodyText)
            addText(getString(R.string.gmail_access_disclosure), style = R.style.CaptionText)
            addButton(getString(R.string.gmail_refresh)) { refreshGmailMessages() }
            val lastSync = (gmailRepository.getSyncState(account.id) as? SyncState.Ready)?.lastSuccessfulSync
            if (lastSync != null) addText(getString(R.string.last_synced_at, lastSync), style = R.style.CaptionText)
            else if (gmailRepository.getSyncState(account.id) is SyncState.Idle) {
                addText(getString(R.string.never_synced), style = R.style.CaptionText)
            }
            when (val state = gmailRepository.getSyncState(account.id)) {
                SyncState.Loading -> addText(getString(R.string.gmail_loading), style = R.style.StatusText)
                SyncState.Offline -> addText(getString(R.string.offline_state), style = R.style.StatusText)
                is SyncState.Failed -> {
                    val cachedMessages = gmailRepository.getMessages(account.id)
                    if (cachedMessages.isNotEmpty()) {
                        addText(
                            getString(R.string.cached_data_available, lastSync ?: getString(R.string.never_synced)),
                            style = R.style.StatusText
                        )
                    } else {
                        addText(state.message, style = R.style.StatusText)
                    }
                }
                else -> Unit
            }
            val loadedMessages = gmailRepository.getMessages(account.id)
            if (loadedMessages.isEmpty()) {
                addText(getString(R.string.gmail_message_empty), style = R.style.EmptyState)
            } else {
                loadedMessages.forEach { addMessageCard(it) }
            }
            transientStatus?.let { addText(it, style = R.style.StatusText) }
            return
        }

        addText(getString(R.string.sample_data_notice), style = R.style.BodyText)
        addText(getString(R.string.sample_state_title), style = R.style.SectionTitle)
        addText(getString(R.string.sample_state_description), style = R.style.BodyText)
        when (previewState) {
            PreviewState.OFFLINE -> addText(getString(R.string.offline_state), style = R.style.StatusText)
            PreviewState.ERROR -> addText(getString(R.string.error_state), style = R.style.StatusText)
            PreviewState.EMPTY -> {
                addText(getString(R.string.empty_inbox_title), style = R.style.EmptyState)
                addText(getString(R.string.empty_inbox_description), style = R.style.BodyText)
            }
            null -> emailRepository.getMessages(accountId).forEach { message -> addMessageCard(message) }
        }
        addStateButtons()
    }

    private fun renderImportant() {
        addText(getString(R.string.follow_up_explanation), style = R.style.BodyText)
        val saved = emailRepository.getMessages(accountId).filter { it.isFollowUp }
        if (saved.isEmpty()) {
            addText(getString(R.string.no_important_messages), style = R.style.EmptyState)
        } else {
            saved.forEach { addMessageCard(it) }
        }
    }

    private fun renderMessageDetail(message: EmailMessage) {
        addButton(getString(R.string.back_to_messages)) {
            selectedMessageId = null
            renderCurrentPage()
        }
        addText(message.subject, style = R.style.DetailSubject)
        addText("${message.senderName} <${message.senderAddress}>", style = R.style.BodyText)
        addText(message.receivedAt, style = R.style.CaptionText)
        addText(
            getString(if (useGmailRepository) R.string.gmail_content_warning else R.string.sample_content_notice),
            style = R.style.CaptionText
        )
        addText(message.bodyText, style = R.style.BodyText)
        addButton(
            if (message.isFollowUp) getString(R.string.remove_follow_up)
            else getString(R.string.add_follow_up)
        ) {
            emailRepository.setFollowUp(accountId, message.id, !message.isFollowUp)
            renderCurrentPage()
        }
    }

    private fun renderAccount() {
        val account = if (useGmailRepository) gmailRepository.getAccounts().firstOrNull() else null
        if (account == null) {
            addText(getString(R.string.account_not_connected), style = R.style.SectionTitle)
            addText(getString(R.string.account_description), style = R.style.BodyText)
            addText(getString(R.string.gmail_access_disclosure), style = R.style.BodyText)
            addText(getString(R.string.gmail_configuration_help), style = R.style.CaptionText)
            addButton(getString(R.string.connect_google_account)) { beginAuthorization() }
        } else {
            addText(getString(R.string.gmail_connected_as, account.address), style = R.style.SectionTitle)
            addText(getString(R.string.gmail_access_disclosure), style = R.style.BodyText)
            addButton(getString(R.string.clear_email_cache)) { confirmClearEmailCache() }
            addButton(getString(R.string.gmail_disconnect)) { confirmDisconnectGmail() }
        }
        transientStatus?.let { addText(it, style = R.style.StatusText) }
    }

    private fun renderSettings() {
        addText(getString(R.string.privacy_heading), style = R.style.SectionTitle)
        addText(getString(R.string.privacy_description), style = R.style.BodyText)
        addText(getString(R.string.cache_heading), style = R.style.SectionTitle)
        addText(getString(R.string.cache_description), style = R.style.BodyText)
        if (useGmailRepository && gmailRepository.getAccounts().isNotEmpty()) {
            addText(getString(R.string.gmail_access_disclosure), style = R.style.BodyText)
            addButton(getString(R.string.clear_email_cache)) { confirmClearEmailCache() }
            addButton(getString(R.string.gmail_disconnect)) { confirmDisconnectGmail() }
        } else {
            addButton(getString(R.string.clear_sample_data)) {
                emailRepository.getMessages(accountId)
                    .filter { it.isFollowUp }
                    .forEach { emailRepository.setFollowUp(accountId, it.id, false) }
                transientStatus = getString(R.string.sample_data_cleared)
                renderCurrentPage()
            }
        }
        addText(getString(R.string.prototype_disclaimer), style = R.style.CaptionText)
        transientStatus?.let { addText(it, style = R.style.StatusText) }
    }

    private fun beginAuthorization() {
        transientStatus = null
        content.removeAllViews()
        addText(getString(R.string.gmail_access_disclosure), style = R.style.BodyText)
        addText(getString(R.string.gmail_loading), style = R.style.StatusText)
        authorizationManager.authorize(
            onSuccess = ::finishAuthorization,
            onResolutionRequired = { pendingIntent ->
                try {
                    authorizationLauncher.launch(
                        IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                    )
                } catch (error: Exception) {
                    showStatus(getString(R.string.authorization_failed, error.localizedMessage.orEmpty()))
                }
            },
            onFailure = { error ->
                showStatus(getString(R.string.authorization_failed, safeErrorMessage(error)))
            }
        )
    }

    private fun completeAuthorization(data: Intent) {
        try {
            finishAuthorization(authorizationManager.authorizationFromIntent(data))
        } catch (error: ApiException) {
            showStatus(getString(R.string.authorization_failed, safeErrorMessage(error)))
        }
    }

    private fun finishAuthorization(result: AuthorizationResult) {
        val token = result.accessToken
        val grantedScopes = result.grantedScopes.toSet()
        val requiredScopes = setOf(
            GoogleAuthorizationManager.GMAIL_READONLY_SCOPE,
            GoogleAuthorizationManager.OPENID_SCOPE,
            GoogleAuthorizationManager.USERINFO_EMAIL_SCOPE
        )
        if (!grantedScopes.containsAll(requiredScopes)) {
            if (!token.isNullOrBlank()) authorizationManager.clearCachedToken(token) { }
            showStatus(getString(R.string.authorization_failed, "Required read-only Gmail/account scopes were not granted."))
            return
        }
        if (token.isNullOrBlank()) {
            showStatus(getString(R.string.authorization_failed, "Google did not return an access token."))
            return
        }
        lifecycleScope.launch {
            val email = runCatching {
                withContext(Dispatchers.IO) { GoogleUserInfoClient(token).getEmailAddress() }
            }.getOrElse { error ->
                authorizationManager.clearCachedToken(token) { }
                showStatus(getString(R.string.authorization_failed, safeErrorMessage(error)))
                return@launch
            }
            useGmailRepository = true
            gmailRepository.setAuthorization(email, token)
            transientStatus = null
            showPage(Page.INBOX)
            refreshGmailMessages()
        }
    }


    private fun refreshGmailMessages() {
        val accountId = gmailRepository.getAccounts().firstOrNull()?.id ?: return
        lifecycleScope.launch {
            gmailRepository.setSyncState(accountId, SyncState.Loading)
            renderCurrentPage()
            val result = withContext(Dispatchers.IO) { gmailRepository.refresh(accountId) }
            transientStatus = result.exceptionOrNull()?.let {
                getString(R.string.gmail_refresh_error, safeErrorMessage(it))
            }
            renderCurrentPage()
        }
    }

    private fun confirmClearEmailCache() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.cache_clear_confirmation_title)
            .setMessage(R.string.cache_clear_confirmation_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.clear) { _, _ ->
                val id = gmailRepository.getAccounts().firstOrNull()?.id ?: return@setPositiveButton
                gmailRepository.clearCachedMessages(id)
                transientStatus = getString(R.string.email_cache_cleared)
                renderCurrentPage()
            }
            .show()
    }

    private fun confirmDisconnectGmail() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.disconnect_confirmation_title)
            .setMessage(R.string.disconnect_confirmation_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.gmail_disconnect) { _, _ -> disconnectGmail() }
            .show()
    }

    private fun disconnectGmail() {
        val token = gmailRepository.currentAccessToken()
        if (token != null) {
            authorizationManager.clearCachedToken(token) { error ->
                transientStatus = if (error != null) getString(
                    R.string.authorization_failed,
                    safeErrorMessage(error)
                ) else getString(R.string.account_disconnected)
                gmailRepository.disconnect()
                useGmailRepository = false
                renderCurrentPage()
            }
        } else {
            gmailRepository.disconnect()
            useGmailRepository = false
            transientStatus = getString(R.string.account_disconnected)
            renderCurrentPage()
        }
    }

    private fun safeErrorMessage(error: Throwable): String =
        error.message?.takeIf { it.isNotBlank() } ?: getString(R.string.generic_error)

    private fun showStatus(message: String) {
        transientStatus = message
        renderCurrentPage()
    }

    private fun addStateButtons() {
        addButton(getString(R.string.show_offline_state)) {
            previewState = PreviewState.OFFLINE
            renderCurrentPage()
        }
        addButton(getString(R.string.show_error_state)) {
            previewState = PreviewState.ERROR
            renderCurrentPage()
        }
        addButton(getString(R.string.show_empty_state)) {
            previewState = PreviewState.EMPTY
            renderCurrentPage()
        }
        if (previewState != null) {
            addButton(getString(R.string.show_sample_messages)) {
                previewState = null
                renderCurrentPage()
            }
        }
    }

    private fun addMessageCard(message: EmailMessage) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding))
            setBackgroundResource(R.drawable.message_card_background)
            isFocusable = true
            isClickable = true
            contentDescription = getString(
                R.string.message_card_accessibility,
                message.senderName,
                message.subject,
                if (message.isUnread) getString(R.string.unread_label) else getString(R.string.read_label),
                if (message.isFollowUp) getString(R.string.follow_up_label) else ""
            )
            setOnClickListener {
                selectedMessageId = message.id
                renderCurrentPage()
            }
        }
        card.addView(TextView(this).apply {
            text = buildString {
                append(message.senderName)
                if (message.isUnread) append(" · ${getString(R.string.unread_label)}")
                if (message.isFollowUp) append(" · ${getString(R.string.follow_up_label)}")
            }
            setTextAppearance(R.style.MessageSender)
        })
        card.addView(TextView(this).apply {
            text = message.subject
            setTextAppearance(R.style.MessageSubject)
        })
        card.addView(TextView(this).apply {
            text = "${message.snippet}\n${message.receivedAt}"
            setTextAppearance(R.style.BodyText)
        })
        content.addView(card, pageItemLayoutParams())
        content.addView(Button(this).apply {
            text = if (message.isFollowUp) getString(R.string.remove_follow_up) else getString(R.string.add_follow_up)
            contentDescription = getString(
                if (message.isFollowUp) R.string.remove_follow_up_for else R.string.add_follow_up_for,
                message.subject
            )
            setOnClickListener {
                emailRepository.setFollowUp(accountId, message.id, !message.isFollowUp)
                renderCurrentPage()
            }
        }, pageItemLayoutParams())
    }

    private fun addText(textValue: String, style: Int) {
        content.addView(TextView(this).apply {
            text = textValue
            setTextAppearance(style)
            textSize = when (style) {
                R.style.SectionTitle -> 20f
                R.style.DetailSubject -> 24f
                R.style.EmptyState -> 20f
                R.style.CaptionText -> 14f
                else -> 16f
            }
            setPadding(0, resources.getDimensionPixelSize(R.dimen.text_vertical_padding), 0, resources.getDimensionPixelSize(R.dimen.text_vertical_padding))
        }, pageItemLayoutParams())
    }

    private fun addButton(label: String, action: () -> Unit) {
        content.addView(Button(this).apply {
            text = label
            minHeight = resources.getDimensionPixelSize(R.dimen.minimum_touch_target)
            setOnClickListener { action() }
        }, pageItemLayoutParams())
    }

    private fun pageItemLayoutParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        bottomMargin = resources.getDimensionPixelSize(R.dimen.item_spacing)
    }
}
