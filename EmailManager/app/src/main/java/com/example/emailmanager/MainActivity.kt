package com.example.emailmanager

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible

private data class SampleMessage(
    val id: Int,
    val sender: String,
    val address: String,
    val subject: String,
    val snippet: String,
    val body: String,
    val time: String,
    val unread: Boolean,
    val followUp: Boolean
)

class MainActivity : AppCompatActivity() {
    private val messages = mutableListOf(
        SampleMessage(
            id = 1,
            sender = "Maya Chen",
            address = "maya@example.test",
            subject = "Project proposal review",
            snippet = "Could you take a look at the proposal before Friday?",
            body = "Hi!\n\nCould you take a look at the project proposal before Friday? I would especially appreciate your thoughts on the timeline and the first milestone.\n\nThanks,\nMaya",
            time = "9:42 AM",
            unread = true,
            followUp = true
        ),
        SampleMessage(
            id = 2,
            sender = "Northwind Library",
            address = "updates@example.test",
            subject = "Your hold is ready for pickup",
            snippet = "The book you requested is ready. Please pick it up by Thursday.",
            body = "Hello,\n\nThe book you requested is ready for pickup. Please collect it by Thursday.\n\nThis is a sample message for the prototype.",
            time = "Yesterday",
            unread = true,
            followUp = false
        ),
        SampleMessage(
            id = 3,
            sender = "Sam Rivera",
            address = "sam@example.test",
            subject = "Notes from our appointment",
            snippet = "Here are the notes and the next steps we discussed.",
            body = "Hi,\n\nHere are the notes and next steps we discussed. Please review them when you have time.\n\nBest,\nSam",
            time = "Mon",
            unread = false,
            followUp = false
        )
    )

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
            val message = messages.firstOrNull { it.id == selectedId }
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
            null -> messages.forEach { message -> addMessageCard(message) }
        }
        addStateButtons()
    }

    private fun renderImportant() {
        addText(getString(R.string.follow_up_explanation), style = R.style.BodyText)
        val saved = messages.filter { it.followUp }
        if (saved.isEmpty()) {
            addText(getString(R.string.no_important_messages), style = R.style.EmptyState)
        } else {
            saved.forEach { addMessageCard(it) }
        }
    }

    private fun renderMessageDetail(message: SampleMessage) {
        addButton(getString(R.string.back_to_messages)) {
            selectedMessageId = null
            renderCurrentPage()
        }
        addText(message.subject, style = R.style.DetailSubject)
        addText("${message.sender} <${message.address}>", style = R.style.BodyText)
        addText(message.time, style = R.style.CaptionText)
        addText(getString(R.string.sample_content_notice), style = R.style.CaptionText)
        addText(message.body, style = R.style.BodyText)
        addButton(
            if (message.followUp) getString(R.string.remove_follow_up)
            else getString(R.string.add_follow_up)
        ) {
            val index = messages.indexOfFirst { it.id == message.id }
            if (index >= 0) messages[index] = messages[index].copy(followUp = !message.followUp)
            renderCurrentPage()
        }
    }

    private fun renderAccount() {
        addText(getString(R.string.account_not_connected), style = R.style.SectionTitle)
        addText(getString(R.string.account_description), style = R.style.BodyText)
        addText(getString(R.string.account_prototype_note), style = R.style.CaptionText)
        addButton(getString(R.string.connect_google_account)) {
            addText(getString(R.string.connect_not_implemented), style = R.style.StatusText)
        }
    }

    private fun renderSettings() {
        addText(getString(R.string.privacy_heading), style = R.style.SectionTitle)
        addText(getString(R.string.privacy_description), style = R.style.BodyText)
        addText(getString(R.string.cache_heading), style = R.style.SectionTitle)
        addText(getString(R.string.cache_description), style = R.style.BodyText)
        addButton(getString(R.string.clear_sample_data)) {
            messages.indices.forEach { index ->
                messages[index] = messages[index].copy(followUp = false)
            }
            selectedMessageId = null
            addText(getString(R.string.sample_data_cleared), style = R.style.StatusText)
        }
        addText(getString(R.string.prototype_disclaimer), style = R.style.CaptionText)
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

    private fun addMessageCard(message: SampleMessage) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding), resources.getDimensionPixelSize(R.dimen.card_padding))
            setBackgroundResource(R.drawable.message_card_background)
            isFocusable = true
            isClickable = true
            contentDescription = getString(
                R.string.message_card_accessibility,
                message.sender,
                message.subject,
                if (message.unread) getString(R.string.unread_label) else getString(R.string.read_label),
                if (message.followUp) getString(R.string.follow_up_label) else ""
            )
            setOnClickListener {
                selectedMessageId = message.id
                renderCurrentPage()
            }
        }
        card.addView(TextView(this).apply {
            text = buildString {
                append(message.sender)
                if (message.unread) append(" · ${getString(R.string.unread_label)}")
                if (message.followUp) append(" · ${getString(R.string.follow_up_label)}")
            }
            setTextAppearance(R.style.MessageSender)
        })
        card.addView(TextView(this).apply {
            text = message.subject
            setTextAppearance(R.style.MessageSubject)
        })
        card.addView(TextView(this).apply {
            text = "${message.snippet}\n${message.time}"
            setTextAppearance(R.style.BodyText)
        })
        content.addView(card, pageItemLayoutParams())
        content.addView(Button(this).apply {
            text = if (message.followUp) getString(R.string.remove_follow_up) else getString(R.string.add_follow_up)
            contentDescription = getString(
                if (message.followUp) R.string.remove_follow_up_for else R.string.add_follow_up_for,
                message.subject
            )
            setOnClickListener {
                val index = messages.indexOfFirst { it.id == message.id }
                if (index >= 0) messages[index] = messages[index].copy(followUp = !message.followUp)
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
