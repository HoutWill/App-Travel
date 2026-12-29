package com.example.travelapp.data.repository

import com.example.travelapp.data.local.prefs.UserPreferencesDataStore
import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.model.UserRole
import com.example.travelapp.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: UserPreferencesDataStore,
) : PreferencesRepository {

    override fun observePreferences(): Flow<UserPreferences> = dataStore.preferences

    override suspend fun setTravelerMode(mode: TravelerMode) {
        dataStore.setTravelerMode(mode)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.setThemeMode(mode)
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.setAppLanguage(language)
    }

    override suspend fun setUserRole(role: UserRole) {
        dataStore.setUserRole(role)
    }

    override suspend fun setHasSeenIntro(seen: Boolean) {
        dataStore.setHasSeenIntro(seen)
    }

    override suspend fun setShowKhrPrimary(showKhr: Boolean) {
        dataStore.setShowKhrPrimary(showKhr)
    }

    override suspend fun setKhrRate(rate: Int) {
        dataStore.setKhrRate(rate)
    }

    override suspend fun setLargeTextEnabled(enabled: Boolean) {
        dataStore.setLargeTextEnabled(enabled)
    }

    override suspend fun setDisplayZoom(zoom: Float) {
        dataStore.setDisplayZoom(zoom)
    }

    override suspend fun setAutoSlideHero(enabled: Boolean) {
        dataStore.setAutoSlideHero(enabled)
    }

    override suspend fun setShowKhmerNames(enabled: Boolean) {
        dataStore.setShowKhmerNames(enabled)
    }

    override suspend fun setUseMiles(useMiles: Boolean) {
        dataStore.setUseMiles(useMiles)
    }

    override suspend fun setOfflineMapCache(enabled: Boolean) {
        dataStore.setOfflineMapCache(enabled)
    }

    override suspend fun setDefaultStartCity(city: String) {
        dataStore.setDefaultStartCity(city)
    }

    override suspend fun setDefaultAuthorName(name: String) {
        dataStore.setDefaultAuthorName(name)
    }

    override suspend fun resetSettings() {
        dataStore.resetSettings()
    }
}
