package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun setTravelerMode(mode: TravelerMode)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUserRole(role: UserRole)
    suspend fun setHasSeenIntro(seen: Boolean)
    suspend fun setShowKhrPrimary(showKhr: Boolean)
    suspend fun setDefaultAuthorName(name: String)
}
