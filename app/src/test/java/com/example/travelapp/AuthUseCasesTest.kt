package com.example.travelapp

import com.example.travelapp.domain.model.UserAccount
import com.example.travelapp.domain.repository.AuthRepository
import com.example.travelapp.domain.usecase.auth.SignInUseCase
import com.example.travelapp.domain.usecase.auth.SignOutUseCase
import com.example.travelapp.domain.usecase.auth.SignUpUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeAuthRepository : AuthRepository {
    private val accounts = mutableMapOf<String, Pair<UserAccount, String>>()
    private val currentUser = MutableStateFlow<UserAccount?>(null)
    private var nextId = 1L

    override fun observeCurrentUser(): Flow<UserAccount?> = currentUser

    override suspend fun signUp(name: String, email: String, password: String): Result<UserAccount> {
        if (accounts.containsKey(email)) {
            return Result.failure(IllegalArgumentException("Email already exists"))
        }
        val user = UserAccount(id = nextId++, name = name, email = email, createdAt = 100L)
        accounts[email] = user to password
        currentUser.value = user
        return Result.success(user)
    }

    override suspend fun signIn(email: String, password: String): Result<UserAccount> {
        val pair = accounts[email] ?: return Result.failure(IllegalArgumentException("Not found"))
        if (pair.second != password) return Result.failure(IllegalArgumentException("Wrong password"))
        currentUser.value = pair.first
        return Result.success(pair.first)
    }

    override suspend fun signOut() {
        currentUser.value = null
    }
}

class AuthUseCasesTest {

    @Test
    fun signUp_validatesFieldsAndCreatesSession() = runTest {
        val repo = FakeAuthRepository()
        val signUp = SignUpUseCase(repo)

        assertTrue(signUp("A", "test@mail.com", "secret1").isFailure)
        assertTrue(signUp("Sokha", "bad-email", "secret1").isFailure)
        assertTrue(signUp("Sokha", "sokha@mail.com", "123").isFailure)

        val ok = signUp("Sokha", "SOKHA@mail.com", "secret1")
        assertTrue(ok.isSuccess)
        assertEquals("sokha@mail.com", ok.getOrNull()?.email)
        assertNotNull(repo.observeCurrentUser().first())
    }

    @Test
    fun signInAndSignOut_managesSession() = runTest {
        val repo = FakeAuthRepository()
        val signUp = SignUpUseCase(repo)
        val signIn = SignInUseCase(repo)
        val signOut = SignOutUseCase(repo)

        signUp("Dara", "dara@mail.com", "pass123")
        signOut()
        assertNull(repo.observeCurrentUser().first())

        assertTrue(signIn("dara@mail.com", "wrong").isFailure)
        assertTrue(signIn("dara@mail.com", "pass123").isSuccess)
        assertEquals("Dara", repo.observeCurrentUser().first()?.name)
    }
}
