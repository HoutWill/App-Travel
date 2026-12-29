package com.example.travelapp.domain.usecase.preference

import com.example.travelapp.domain.model.AppLanguage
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

    suspend fun setAppLanguage(language: AppLanguage) {
        preferencesRepository.setAppLanguage(language)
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

    suspend fun setKhrRate(rate: Int) {
        preferencesRepository.setKhrRate(rate)
    }

    suspend fun setLargeTextEnabled(enabled: Boolean) {
        preferencesRepository.setLargeTextEnabled(enabled)
    }

    suspend fun setDisplayZoom(zoom: Float) {
        preferencesRepository.setDisplayZoom(zoom)
    }

    suspend fun setAutoSlideHero(enabled: Boolean) {
        preferencesRepository.setAutoSlideHero(enabled)
    }

    suspend fun setShowKhmerNames(enabled: Boolean) {
        preferencesRepository.setShowKhmerNames(enabled)
    }

    suspend fun setUseMiles(useMiles: Boolean) {
        preferencesRepository.setUseMiles(useMiles)
    }

    suspend fun setOfflineMapCache(enabled: Boolean) {
        preferencesRepository.setOfflineMapCache(enabled)
    }

    suspend fun setDefaultStartCity(city: String) {
        preferencesRepository.setDefaultStartCity(city)
    }

    suspend fun setDefaultAuthorName(name: String) {
        preferencesRepository.setDefaultAuthorName(name)
    }

    suspend fun resetSettings() {
        preferencesRepository.resetSettings()
    }
}
