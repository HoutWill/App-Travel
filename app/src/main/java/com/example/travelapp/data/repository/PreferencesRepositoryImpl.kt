package com.example.travelapp.data.repository

import com.example.travelapp.data.local.prefs.UserPreferencesDataStore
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

    override suspend fun setUserRole(role: UserRole) {
        dataStore.setUserRole(role)
    }

    override suspend fun setHasSeenIntro(seen: Boolean) {
        dataStore.setHasSeenIntro(seen)
    }

    override suspend fun setShowKhrPrimary(showKhr: Boolean) {
        dataStore.setShowKhrPrimary(showKhr)
    }

    override suspend fun setDefaultAuthorName(name: String) {
        dataStore.setDefaultAuthorName(name)
    }
}
