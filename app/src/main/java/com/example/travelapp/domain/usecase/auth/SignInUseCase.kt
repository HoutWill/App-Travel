package com.example.travelapp.domain.usecase.auth

import com.example.travelapp.domain.model.UserAccount
import com.example.travelapp.domain.repository.AuthRepository
import javax.inject.Inject

class SignInUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): Result<UserAccount> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your password."))
        }
        return authRepository.signIn(cleanEmail, password)
    }
}
