package com.example.travelapp.data.repository

import com.example.travelapp.data.local.db.dao.UserAccountDao
import com.example.travelapp.data.local.db.entity.UserAccountEntity
import com.example.travelapp.data.local.prefs.UserPreferencesDataStore
import com.example.travelapp.data.local.security.PasswordHasher
import com.example.travelapp.domain.model.UserAccount
import com.example.travelapp.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val userAccountDao: UserAccountDao,
    private val dataStore: UserPreferencesDataStore,
    private val passwordHasher: PasswordHasher,
) : AuthRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeCurrentUser(): Flow<UserAccount?> =
        dataStore.preferences.flatMapLatest { prefs ->
            if (prefs.currentUserId <= 0L) {
                flowOf(null)
            } else {
                userAccountDao.observeById(prefs.currentUserId).map { entity ->
                    entity?.toDomain()
                }
            }
        }

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ): Result<UserAccount> {
        val existing = userAccountDao.findByEmail(email)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists."))
        }
        val (salt, hash) = withContext(Dispatchers.Default) {
            val generatedSalt = passwordHasher.generateSalt()
            generatedSalt to passwordHasher.hash(password, generatedSalt)
        }
        val createdAt = System.currentTimeMillis()
        val entity = UserAccountEntity(
            name = name,
            email = email,
            passwordSalt = salt,
            passwordHash = hash,
            createdAt = createdAt,
        )
        val newId = userAccountDao.insert(entity)
        dataStore.setLoggedInUser(newId, name)
        return Result.success(entity.copy(id = newId).toDomain())
    }

    override suspend fun signIn(email: String, password: String): Result<UserAccount> {
        val existing = userAccountDao.findByEmail(email)
            ?: return Result.failure(IllegalArgumentException("No account found for this email."))
        val valid = withContext(Dispatchers.Default) {
            passwordHasher.verify(password, existing.passwordSalt, existing.passwordHash)
        }
        if (!valid) {
            return Result.failure(IllegalArgumentException("Wrong password. Please try again."))
        }
        dataStore.setLoggedInUser(existing.id, existing.name)
        return Result.success(existing.toDomain())
    }

    override suspend fun signOut() {
        dataStore.clearLoggedInUser()
    }

    private fun UserAccountEntity.toDomain() = UserAccount(
        id = id,
        name = name,
        email = email,
        createdAt = createdAt,
    )
}
