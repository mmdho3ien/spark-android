package com.spark.app.data.auth

import android.content.Context
import kotlinx.coroutines.flow.Flow

/**
 * Authentication contract implemented by [GoogleAuthManager].
 */
interface AuthManager {
    val currentUserFlow: Flow<AuthUser?>

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser>

    suspend fun signOut()
}
