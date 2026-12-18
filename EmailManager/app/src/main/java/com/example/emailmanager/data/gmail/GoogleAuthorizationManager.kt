package com.example.emailmanager.data.gmail

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationClient
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope

/** Handles Gmail authorization separately from app authentication, following Google Identity guidance. */
class GoogleAuthorizationManager(activity: Activity) {
    private val client: AuthorizationClient = Identity.getAuthorizationClient(activity)

    fun authorize(
        onSuccess: (AuthorizationResult) -> Unit,
        onResolutionRequired: (PendingIntent) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope(GMAIL_READONLY_SCOPE),
                    Scope(OPENID_SCOPE),
                    Scope(USERINFO_EMAIL_SCOPE)
                )
            )
            .build()
        client.authorize(request)
            .addOnSuccessListener { result ->
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    onResolutionRequired(pendingIntent)
                } else {
                    onSuccess(result)
                }
            }
            .addOnFailureListener(onFailure)
    }

    fun authorizationFromIntent(data: Intent): AuthorizationResult =
        client.getAuthorizationResultFromIntent(data)

    fun clearCachedToken(accessToken: String, onComplete: (Throwable?) -> Unit) {
        client.clearToken(
            ClearTokenRequest.builder()
                .setToken(accessToken)
                .build()
        ).addOnCompleteListener { task -> onComplete(task.exception) }
    }

    companion object {
        const val GMAIL_READONLY_SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
        const val OPENID_SCOPE = "openid"
        const val USERINFO_EMAIL_SCOPE = "https://www.googleapis.com/auth/userinfo.email"
    }
}
