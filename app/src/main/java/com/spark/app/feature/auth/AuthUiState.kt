package com.spark.app.feature.auth

import androidx.compose.runtime.Immutable

@Immutable
data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
