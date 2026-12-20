package com.spark.app.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.spark.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google Sign-In manager backed by Android Credential Manager with a Firebase [OAuthProvider]
 * fallback for Play Services reauth/credential failures (such as `[16] Account reauth failed`).
 */
@Singleton
class GoogleAuthManager @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val credentialManager: CredentialManager,
    private val webClientIdProvider: WebClientIdProvider,
) : AuthManager {

    override val currentUserFlow: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toAuthUser())
        }
        trySend(firebaseAuth.currentUser?.toAuthUser())
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> {
        val webClientId = webClientIdProvider.getWebClientId()
        if (webClientId.isNullOrBlank()) {
            return Result.failure(
                IllegalStateException(
                    "Google Sign-In is not configured (missing default_web_client_id from google-services.json).",
                ),
            )
        }

        val activity = activityContext.findActivity()
            ?: return Result.failure(
                IllegalStateException(
                    "Google Sign-In requires an Activity context (received ${activityContext.javaClass.simpleName}).",
                ),
            )

        return try {
            val idToken = requestGoogleIdToken(
                activity = activity,
                webClientId = webClientId,
            )
            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user?.toAuthUser()
                ?: return Result.failure(
                    IllegalStateException("Google Sign-In succeeded but Firebase returned no user."),
                )
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            if (shouldFallbackToOAuthProvider(e)) {
                runOAuthProviderFallback(activity = activity, primaryError = e)
            } else {
                mapCredentialError(e)
            }
        } catch (e: GoogleIdTokenParsingException) {
            if (shouldFallbackToOAuthProvider(e)) {
                runOAuthProviderFallback(activity = activity, primaryError = e)
            } else {
                Result.failure(
                    IllegalStateException(
                        formatErrorMessage("Unable to read Google sign-in token.", e),
                        e,
                    ),
                )
            }
        } catch (e: Exception) {
            mapGenericError(e)
        }
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun runOAuthProviderFallback(
        activity: Activity,
        primaryError: Throwable,
    ): Result<AuthUser> = try {
        val provider = OAuthProvider.newBuilder("google.com").build()
        val authResult = firebaseAuth
            .startActivityForSignInWithProvider(activity, provider)
            .await()
        val user = authResult.user?.toAuthUser()
            ?: return Result.failure(
                IllegalStateException("Google Sign-In succeeded but Firebase returned no user."),
            )
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthException) {
        e.addSuppressed(primaryError)
        val userMessage = if (e.errorCode == WEB_CONTEXT_CANCELLED_ERROR_CODE) {
            SIGN_IN_CANCELLED_MESSAGE
        } else {
            e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to complete sign-in. Check your connection and try again."
        }
        Result.failure(IllegalStateException(formatErrorMessage(userMessage, e), e))
    } catch (e: Exception) {
        e.addSuppressed(primaryError)
        mapGenericError(e)
    }

    private fun mapCredentialError(e: GetCredentialException): Result<AuthUser> = when (e) {
        is GetCredentialCancellationException -> Result.failure(
            IllegalStateException(formatErrorMessage(SIGN_IN_CANCELLED_MESSAGE, e), e),
        )
        is NoCredentialException -> {
            val userMessage = if (BuildConfig.DEBUG) {
                "No Google credential returned."
            } else {
                "No Google account available on this device. Add a Google account in Settings and try again."
            }
            Result.failure(IllegalStateException(formatErrorMessage(userMessage, e), e))
        }
        else -> {
            val userMessage = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In failed. Please try again."
            Result.failure(IllegalStateException(formatErrorMessage(userMessage, e), e))
        }
    }

    private fun mapGenericError(e: Exception): Result<AuthUser> {
        val userMessage = e.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to complete sign-in. Check your connection and try again."
        return Result.failure(
            IllegalStateException(formatErrorMessage(userMessage, e), e),
        )
    }

    private suspend fun requestGoogleIdToken(
        activity: Activity,
        webClientId: String,
    ): String {
        val response = credentialManager.getCredential(
            context = activity,
            request = buildSignInWithGoogleRequest(webClientId = webClientId),
        )

        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }

        throw IllegalStateException("Unexpected credential type received from Google Sign-In.")
    }

    private fun buildSignInWithGoogleRequest(webClientId: String): GetCredentialRequest {
        // Omit nonce when exchanging the ID token via Firebase GoogleAuthProvider.getCredential(idToken, null).
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()

        return GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()
    }

    private fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        displayName = displayName?.trim().orEmpty(),
        email = email,
        photoUrl = photoUrl?.toString(),
    )

    private companion object {
        const val SIGN_IN_CANCELLED_MESSAGE = "Sign-in cancelled. Tap below to try again."
        const val WEB_CONTEXT_CANCELLED_ERROR_CODE = "ERROR_WEB_CONTEXT_CANCELED"
    }
}

internal fun shouldFallbackToOAuthProvider(error: Throwable): Boolean = when (error) {
    is CancellationException -> false
    is GetCredentialCancellationException -> {
        val detail = extractErrorDetail(error).orEmpty()
        detail.contains("[16]") ||
            detail.contains("reauth", ignoreCase = true) ||
            detail.contains("[28444]") ||
            detail.contains("developer console", ignoreCase = true)
    }
    is NoCredentialException -> true
    is GetCredentialException -> true
    is GoogleIdTokenParsingException -> true
    else -> false
}

internal fun extractErrorDetail(error: Throwable): String? {
    val credentialErrorMessage = (error as? GetCredentialException)
        ?.errorMessage
        ?.toString()
        ?.takeIf { it.isNotBlank() }
    val exceptionMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
        ?: error.message?.takeIf { it.isNotBlank() }
    return when {
        credentialErrorMessage != null &&
            exceptionMessage != null &&
            credentialErrorMessage != exceptionMessage -> "$credentialErrorMessage | $exceptionMessage"
        else -> credentialErrorMessage ?: exceptionMessage
    }
}

internal fun formatErrorMessage(
    userMessage: String,
    error: Throwable,
    isDebug: Boolean = BuildConfig.DEBUG,
): String {
    if (!isDebug) return userMessage
    val detail = extractErrorDetail(error)
    val diagnostic = if (detail != null) {
        "${error.javaClass.simpleName}: $detail"
    } else {
        error.javaClass.simpleName
    }
    return if (detail != null && userMessage == detail) {
        diagnostic
    } else {
        "$userMessage ($diagnostic)"
    }
}
