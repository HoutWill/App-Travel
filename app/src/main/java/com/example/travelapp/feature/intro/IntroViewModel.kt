package com.example.travelapp.feature.intro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class IntroViewModel @Inject constructor(
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
) : ViewModel() {

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setAppLanguage(language)
        }
    }

    fun completeIntro(onDone: () -> Unit) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setHasSeenIntro(true)
            onDone()
        }
    }
}
