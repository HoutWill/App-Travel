package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun setTravelerMode(mode: TravelerMode)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAppLanguage(language: AppLanguage)
    suspend fun setUserRole(role: UserRole)
    suspend fun setHasSeenIntro(seen: Boolean)
    suspend fun setShowKhrPrimary(showKhr: Boolean)
    suspend fun setKhrRate(rate: Int)
    suspend fun setLargeTextEnabled(enabled: Boolean)
    suspend fun setDisplayZoom(zoom: Float)
    suspend fun setAutoSlideHero(enabled: Boolean)
    suspend fun setShowKhmerNames(enabled: Boolean)
    suspend fun setUseMiles(useMiles: Boolean)
    suspend fun setOfflineMapCache(enabled: Boolean)
    suspend fun setDefaultStartCity(city: String)
    suspend fun setDefaultAuthorName(name: String)
    suspend fun resetSettings()
}
