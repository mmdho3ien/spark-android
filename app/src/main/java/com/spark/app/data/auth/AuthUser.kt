package com.spark.app.data.auth

import androidx.compose.runtime.Immutable

/**
 * Authenticated user snapshot exposed by [AuthManager].
 */
@Immutable
data class AuthUser(
    val uid: String,
    val displayName: String,
    val email: String? = null,
    val photoUrl: String? = null,
)
