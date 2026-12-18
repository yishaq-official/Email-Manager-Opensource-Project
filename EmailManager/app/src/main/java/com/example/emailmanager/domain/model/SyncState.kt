package com.example.emailmanager.domain.model

/** Current data refresh state exposed to presentation code. */
sealed class SyncState {
    data object Idle : SyncState()
    data object Loading : SyncState()
    data class Ready(val lastSuccessfulSync: String? = null) : SyncState()
    data object Offline : SyncState()
    data class Failed(val message: String, val canRetry: Boolean) : SyncState()
}
