package com.example.travelapp.feature.auth

import com.example.travelapp.domain.model.UserAccount
import com.example.travelapp.domain.model.UserRole

enum class AuthMode(val label: String) {
    SIGN_IN("Sign in"),
    SIGN_UP("Sign up"),
}

data class AuthUiState(
    val isLoading: Boolean = true,
    val currentUser: UserAccount? = null,
    val userRole: UserRole = UserRole.USER,
    val authMode: AuthMode = AuthMode.SIGN_IN,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
)
