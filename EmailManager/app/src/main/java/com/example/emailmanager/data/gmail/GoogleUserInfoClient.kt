package com.example.emailmanager.data.gmail

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Retrieves the identity associated with the exact short-lived access token granted for Gmail. */
class GoogleUserInfoClient(
    private val accessToken: String,
    private val connectionFactory: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
) {
    fun getEmailAddress(): String {
        val connection = connectionFactory(URL(USER_INFO_ENDPOINT))
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("Unable to identify the authorized Google account (HTTP $status).")
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(body).optString("email")
                .takeIf { it.isNotBlank() }
                ?: throw IOException("Google did not return an account email address.")
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Unable to identify the authorized Google account.", error)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val USER_INFO_ENDPOINT = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}
