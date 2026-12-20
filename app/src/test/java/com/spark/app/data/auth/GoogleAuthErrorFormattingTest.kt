package com.spark.app.data.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleAuthErrorFormattingTest {

    @Test
    fun `debug includes exception class and message for NoCredentialException`() {
        val error = NoCredentialException("Cannot find a matching credential.")
        val formatted = formatErrorMessage(
            userMessage = "No Google credential returned.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "No Google credential returned. (NoCredentialException: Cannot find a matching credential.)",
            formatted,
        )
    }

    @Test
    fun `debug omits duplication when userMessage matches localizedMessage`() {
        val error = GetCredentialCustomException(
            type = "androidx.credentials.TYPE_CUSTOM",
            errorMessage = "[28444] Developer console is not set up correctly.",
        )
        val formatted = formatErrorMessage(
            userMessage = "[28444] Developer console is not set up correctly.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "GetCredentialCustomException: [28444] Developer console is not set up correctly.",
            formatted,
        )
    }

    @Test
    fun `debug includes exception class when message is absent`() {
        val error = NoCredentialException(null)
        val formatted = formatErrorMessage(
            userMessage = "No Google credential returned.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "No Google credential returned. (NoCredentialException)",
            formatted,
        )
    }

    @Test
    fun `debug includes Play Services reason for GetCredentialCancellationException`() {
        val error = GetCredentialCancellationException("[28444] Developer console is not set up correctly.")
        val formatted = formatErrorMessage(
            userMessage = "Sign-in cancelled. Tap below to try again.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "Sign-in cancelled. Tap below to try again. (GetCredentialCancellationException: [28444] Developer console is not set up correctly.)",
            formatted,
        )
    }

    @Test
    fun `debug includes code 16 message for GetCredentialCancellationException`() {
        val error = GetCredentialCancellationException("[16] Account reauth failed.")
        val formatted = formatErrorMessage(
            userMessage = "Sign-in cancelled. Tap below to try again.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "Sign-in cancelled. Tap below to try again. (GetCredentialCancellationException: [16] Account reauth failed.)",
            formatted,
        )
    }

    @Test
    fun `debug includes class name when GetCredentialCancellationException has no message`() {
        val error = GetCredentialCancellationException(null)
        val formatted = formatErrorMessage(
            userMessage = "Sign-in cancelled. Tap below to try again.",
            error = error,
            isDebug = true,
        )
        assertEquals(
            "Sign-in cancelled. Tap below to try again. (GetCredentialCancellationException)",
            formatted,
        )
    }

    @Test
    fun `release hides diagnostic detail for GetCredentialCancellationException`() {
        val error = GetCredentialCancellationException("[28444] Developer console is not set up correctly.")
        val formatted = formatErrorMessage(
            userMessage = "Sign-in cancelled. Tap below to try again.",
            error = error,
            isDebug = false,
        )
        assertEquals(
            "Sign-in cancelled. Tap below to try again.",
            formatted,
        )
    }

    @Test
    fun `release returns user message without exception details`() {
        val error = IllegalStateException("Sensitive internal detail")
        val formatted = formatErrorMessage(
            userMessage = "Unable to complete sign-in. Check your connection and try again.",
            error = error,
            isDebug = false,
        )
        assertEquals(
            "Unable to complete sign-in. Check your connection and try again.",
            formatted,
        )
    }

    @Test
    fun `fallback triggers on GetCredentialCancellationException with code 16 reauth failure`() {
        assertTrue(
            shouldFallbackToOAuthProvider(
                GetCredentialCancellationException("[16] Account reauth failed."),
            ),
        )
    }

    @Test
    fun `fallback triggers on GetCredentialCancellationException with code 28444 developer console error`() {
        assertTrue(
            shouldFallbackToOAuthProvider(
                GetCredentialCancellationException("[28444] Developer console is not set up correctly."),
            ),
        )
    }

    @Test
    fun `fallback triggers on NoCredentialException and other Credential Manager errors`() {
        assertTrue(shouldFallbackToOAuthProvider(NoCredentialException("No credential")))
        assertTrue(shouldFallbackToOAuthProvider(GetCredentialUnknownException("Unknown failure")))
        assertTrue(
            shouldFallbackToOAuthProvider(
                GetCredentialCustomException("androidx.credentials.TYPE_CUSTOM", "Custom failure"),
            ),
        )
        assertTrue(shouldFallbackToOAuthProvider(GoogleIdTokenParsingException(null)))
    }

    @Test
    fun `fallback does not trigger on genuine user cancellation or coroutine cancellation`() {
        assertFalse(shouldFallbackToOAuthProvider(GetCredentialCancellationException(null)))
        assertFalse(
            shouldFallbackToOAuthProvider(
                GetCredentialCancellationException("activity is cancelled by the user."),
            ),
        )
        assertFalse(shouldFallbackToOAuthProvider(CancellationException("Scope cancelled")))
    }
}
