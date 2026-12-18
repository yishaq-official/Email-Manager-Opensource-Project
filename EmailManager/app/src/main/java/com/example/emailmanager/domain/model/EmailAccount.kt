package com.example.emailmanager.domain.model

/** App-owned account identity; it deliberately contains no credential or provider SDK types. */
data class EmailAccount(
    val id: String,
    val address: String,
    val displayName: String,
    val provider: EmailProvider,
    val connectionState: ConnectionState
)

enum class EmailProvider {
    GMAIL
}

enum class ConnectionState {
    NOT_CONNECTED,
    CONNECTED,
    REQUIRES_AUTHORIZATION
}
