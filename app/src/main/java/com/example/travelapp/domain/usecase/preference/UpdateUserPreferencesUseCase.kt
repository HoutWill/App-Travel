package com.example.travelapp.domain.usecase.preference

import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole
import com.example.travelapp.domain.repository.PreferencesRepository
import javax.inject.Inject

class UpdateUserPreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    suspend fun setTravelerMode(mode: TravelerMode) {
        preferencesRepository.setTravelerMode(mode)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    suspend fun setUserRole(role: UserRole) {
        preferencesRepository.setUserRole(role)
    }

    suspend fun setHasSeenIntro(seen: Boolean) {
        preferencesRepository.setHasSeenIntro(seen)
    }

    suspend fun setShowKhrPrimary(showKhr: Boolean) {
        preferencesRepository.setShowKhrPrimary(showKhr)
    }

    suspend fun setDefaultAuthorName(name: String) {
        preferencesRepository.setDefaultAuthorName(name)
    }
}
