package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeCurrentUser(): Flow<UserAccount?>
    suspend fun signUp(name: String, email: String, password: String): Result<UserAccount>
    suspend fun signIn(email: String, password: String): Result<UserAccount>
    suspend fun signOut()
}
