package com.example.emailmanager.data.gmail

import android.util.Base64
import com.example.emailmanager.domain.model.EmailMessage
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Minimal Gmail REST client. It only issues GET requests and never logs credentials or mail. */
open class GmailApiClient(
    private val accountId: String,
    private val accessToken: String,
    private val connectionFactory: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
) {
    open fun listRecentMessages(maxResults: Int = DEFAULT_PAGE_SIZE): List<EmailMessage> {
        require(maxResults in 1..MAX_PAGE_SIZE) { "maxResults must be between 1 and $MAX_PAGE_SIZE" }
        val response = getJson(
            "https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=$maxResults"
        )
        val ids = response.optJSONArray("messages") ?: JSONArray()
        return (0 until ids.length()).mapNotNull { index ->
            val id = ids.optJSONObject(index)?.optString("id")?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            getMessage(id)
        }
    }

    private fun getMessage(id: String): EmailMessage {
        val encodedId = java.net.URLEncoder.encode(id, Charsets.UTF_8.name())
        val message = getJson(
            "https://gmail.googleapis.com/gmail/v1/users/me/messages/$encodedId?format=full"
        )
        val payload = message.optJSONObject("payload") ?: JSONObject()
        val headers = payload.optJSONArray("headers") ?: JSONArray()
        val headerMap = buildMap {
            for (index in 0 until headers.length()) {
                val header = headers.optJSONObject(index) ?: continue
                put(header.optString("name").lowercase(Locale.ROOT), header.optString("value"))
            }
        }
        val from = parseFrom(headerMap["from"].orEmpty())
        val labelIds = message.optJSONArray("labelIds") ?: JSONArray()
        val unread = (0 until labelIds.length()).any { labelIds.optString(it) == "UNREAD" }
        val internalDate = message.optString("internalDate").toLongOrNull()
        val receivedAt = internalDate?.let {
            SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
        }.orEmpty()

        return EmailMessage(
            accountId = accountId,
            id = message.optString("id", id),
            senderName = from.first,
            senderAddress = from.second,
            subject = headerMap["subject"].orEmpty().ifBlank { "(No subject)" },
            snippet = message.optString("snippet"),
            bodyText = extractPlainText(payload),
            receivedAt = receivedAt,
            isUnread = unread,
            isFollowUp = false
        )
    }

    private fun getJson(endpoint: String): JSONObject {
        val connection = connectionFactory(URL(endpoint))
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                throw GmailApiException(status, safeErrorMessage(status))
            }
            return JSONObject(body)
        } catch (exception: GmailApiException) {
            throw exception
        } catch (exception: Exception) {
            throw IOException("Unable to reach Gmail. Check your connection and try again.", exception)
        } finally {
            connection.disconnect()
        }
    }

    private fun extractPlainText(part: JSONObject): String {
        val mimeType = part.optString("mimeType")
        if (mimeType == "text/plain") {
            val data = part.optJSONObject("body")?.optString("data").orEmpty()
            if (data.isNotBlank()) {
                return runCatching {
                    String(Base64.decode(data, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
                }.getOrDefault("")
            }
        }
        val children = part.optJSONArray("parts") ?: return ""
        for (index in 0 until children.length()) {
            val text = extractPlainText(children.optJSONObject(index) ?: continue)
            if (text.isNotBlank()) return text
        }
        return ""
    }

    private fun parseFrom(value: String): Pair<String, String> {
        val match = FROM_PATTERN.matchEntire(value.trim())
        return if (match != null) {
            val name = match.groupValues[1].trim().trim('"')
            name.ifBlank { match.groupValues[2] } to match.groupValues[2]
        } else {
            value.trim() to value.trim()
        }
    }

    private fun safeErrorMessage(status: Int): String = when (status) {
        401 -> "Gmail authorization expired. Reconnect your Google account."
        403 -> "Gmail access was denied or the API quota was reached."
        404 -> "The requested Gmail message could not be found."
        429 -> "Gmail is temporarily rate-limiting requests. Try again shortly."
        in 500..599 -> "Gmail is temporarily unavailable. Try again later."
        else -> "Gmail request failed (HTTP $status)."
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 25
        const val MAX_PAGE_SIZE = 100
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        private val FROM_PATTERN = Regex("^(.*?)\\s*<([^<>]+)>$")
    }
}

class GmailApiException(val statusCode: Int, message: String) : IOException(message)
