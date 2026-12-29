package com.example.travelapp.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.model.UserRole
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "travel_user_prefs"
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private object Keys {
        val TRAVELER_MODE = stringPreferencesKey("traveler_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USER_ROLE = stringPreferencesKey("user_role")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
        val SHOW_KHR_PRIMARY = booleanPreferencesKey("show_khr_primary")
        val DEFAULT_AUTHOR = stringPreferencesKey("default_author")
        val LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val LOGGED_IN_USER_NAME = stringPreferencesKey("logged_in_user_name")
    }

    val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            travelerMode = TravelerMode.fromName(prefs[Keys.TRAVELER_MODE]),
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            userRole = UserRole.fromName(prefs[Keys.USER_ROLE]),
            hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: false,
            showKhrPrimary = prefs[Keys.SHOW_KHR_PRIMARY] ?: false,
            defaultAuthorName = prefs[Keys.DEFAULT_AUTHOR] ?: "",
            currentUserId = prefs[Keys.LOGGED_IN_USER_ID] ?: 0L,
            currentUserName = prefs[Keys.LOGGED_IN_USER_NAME] ?: "",
        )
    }

    suspend fun setTravelerMode(mode: TravelerMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.TRAVELER_MODE] = mode.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setUserRole(role: UserRole) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.USER_ROLE] = role.name
        }
    }

    suspend fun setHasSeenIntro(seen: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_INTRO] = seen
        }
    }

    suspend fun setShowKhrPrimary(showKhr: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHOW_KHR_PRIMARY] = showKhr
        }
    }

    suspend fun setDefaultAuthorName(name: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_AUTHOR] = name.trim()
        }
    }

    suspend fun setLoggedInUser(userId: Long, userName: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.LOGGED_IN_USER_ID] = userId
            prefs[Keys.LOGGED_IN_USER_NAME] = userName.trim()
            if (userName.isNotBlank()) {
                prefs[Keys.DEFAULT_AUTHOR] = userName.trim()
            }
        }
    }

    suspend fun clearLoggedInUser() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.LOGGED_IN_USER_ID)
            prefs.remove(Keys.LOGGED_IN_USER_NAME)
        }
    }
}
