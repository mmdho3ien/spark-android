package com.spark.app.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One-Tap Google Sign-In manager backed by Android Credential Manager and [FirebaseAuth].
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

        return try {
            val idToken = requestGoogleIdToken(
                activityContext = activityContext,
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
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in cancelled. Tap below to try again."))
        } catch (_: NoCredentialException) {
            Result.failure(
                IllegalStateException(
                    "No Google account available on this device. Add a Google account in Settings and try again.",
                ),
            )
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(
                IllegalStateException("Unable to read Google sign-in token.", e),
            )
        } catch (e: GetCredentialException) {
            Result.failure(
                IllegalStateException(
                    e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In failed. Please try again.",
                    e,
                ),
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to complete sign-in. Check your connection and try again.",
                    e,
                ),
            )
        }
    }

    override suspend fun signOut() {
        firebaseAuth.signOut()
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun requestGoogleIdToken(
        activityContext: Context,
        webClientId: String,
    ): String {
        val response = try {
            credentialManager.getCredential(
                context = activityContext,
                request = buildGoogleCredentialRequest(
                    webClientId = webClientId,
                    filterByAuthorizedAccounts = true,
                ),
            )
        } catch (_: NoCredentialException) {
            // Fall back to full Google account picker when no previously authorized account exists.
            credentialManager.getCredential(
                context = activityContext,
                request = buildGoogleCredentialRequest(
                    webClientId = webClientId,
                    filterByAuthorizedAccounts = false,
                ),
            )
        }

        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }

        throw IllegalStateException("Unexpected credential type received from Google Sign-In.")
    }

    private fun buildGoogleCredentialRequest(
        webClientId: String,
        filterByAuthorizedAccounts: Boolean,
    ): GetCredentialRequest {
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(filterByAuthorizedAccounts)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(filterByAuthorizedAccounts)
            .build()

        return GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
    }

    private fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
        uid = uid,
        displayName = displayName?.trim().orEmpty(),
        email = email,
        photoUrl = photoUrl?.toString(),
    )
}
