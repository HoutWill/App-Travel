package com.example.travelapp.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.repository.AuthRepository
import com.example.travelapp.domain.usecase.auth.SignInUseCase
import com.example.travelapp.domain.usecase.auth.SignOutUseCase
import com.example.travelapp.domain.usecase.auth.SignUpUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    authRepository: AuthRepository,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val signInUseCase: SignInUseCase,
    private val signUpUseCase: SignUpUseCase,
    private val signOutUseCase: SignOutUseCase,
) : ViewModel() {

    private val modeFlow = MutableStateFlow(AuthMode.SIGN_IN)
    private val submittingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AuthUiState> = combine(
        authRepository.observeCurrentUser(),
        getUserPreferencesUseCase(),
        modeFlow,
        submittingFlow,
        errorFlow,
    ) { user, prefs, mode, submitting, error ->
        AuthUiState(
            isLoading = false,
            currentUser = user,
            userRole = prefs.userRole,
            authMode = mode,
            isSubmitting = submitting,
            errorMessage = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuthUiState(),
    )

    fun onModeChange(mode: AuthMode) {
        modeFlow.value = mode
        errorFlow.value = null
    }

    fun onClearError() {
        errorFlow.value = null
    }

    fun onSignIn(email: String, password: String) {
        if (submittingFlow.value) return
        viewModelScope.launch {
            submittingFlow.value = true
            errorFlow.value = null
            val result = signInUseCase(email, password)
            result.onFailure { error ->
                errorFlow.value = error.message ?: "Could not sign in."
            }
            submittingFlow.value = false
        }
    }

    fun onSignUp(name: String, email: String, password: String) {
        if (submittingFlow.value) return
        viewModelScope.launch {
            submittingFlow.value = true
            errorFlow.value = null
            val result = signUpUseCase(name, email, password)
            result.onFailure { error ->
                errorFlow.value = error.message ?: "Could not create account."
            }
            submittingFlow.value = false
        }
    }

    fun onSignOut() {
        viewModelScope.launch {
            signOutUseCase()
            errorFlow.value = null
            modeFlow.value = AuthMode.SIGN_IN
        }
    }
}
