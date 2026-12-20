package com.spark.app.data.auth

import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.NoCredentialException
import org.junit.Assert.assertEquals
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
}
