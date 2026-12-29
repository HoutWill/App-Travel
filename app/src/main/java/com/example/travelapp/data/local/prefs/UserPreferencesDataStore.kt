package com.example.travelapp.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.travelapp.domain.model.AppLanguage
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
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val USER_ROLE = stringPreferencesKey("user_role")
        val HAS_SEEN_INTRO = booleanPreferencesKey("has_seen_intro")
        val SHOW_KHR_PRIMARY = booleanPreferencesKey("show_khr_primary")
        val KHR_RATE = intPreferencesKey("khr_rate")
        val LARGE_TEXT = booleanPreferencesKey("large_text_enabled")
        val DISPLAY_ZOOM = floatPreferencesKey("display_zoom")
        val AUTO_SLIDE_HERO = booleanPreferencesKey("auto_slide_hero")
        val SHOW_KHMER_NAMES = booleanPreferencesKey("show_khmer_names")
        val USE_MILES = booleanPreferencesKey("use_miles")
        val OFFLINE_MAP_CACHE = booleanPreferencesKey("offline_map_cache")
        val DEFAULT_START_CITY = stringPreferencesKey("default_start_city")
        val DEFAULT_AUTHOR = stringPreferencesKey("default_author")
        val LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val LOGGED_IN_USER_NAME = stringPreferencesKey("logged_in_user_name")
    }

    val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            travelerMode = TravelerMode.fromName(prefs[Keys.TRAVELER_MODE]),
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
            userRole = UserRole.fromName(prefs[Keys.USER_ROLE]),
            hasSeenIntro = prefs[Keys.HAS_SEEN_INTRO] ?: false,
            showKhrPrimary = prefs[Keys.SHOW_KHR_PRIMARY] ?: false,
            khrRate = prefs[Keys.KHR_RATE] ?: 4100,
            largeTextEnabled = prefs[Keys.LARGE_TEXT] ?: false,
            displayZoom = (prefs[Keys.DISPLAY_ZOOM] ?: 1.0f).coerceIn(0.85f, 1.25f),
            autoSlideHero = prefs[Keys.AUTO_SLIDE_HERO] ?: true,
            showKhmerNames = prefs[Keys.SHOW_KHMER_NAMES] ?: true,
            useMiles = prefs[Keys.USE_MILES] ?: false,
            offlineMapCache = prefs[Keys.OFFLINE_MAP_CACHE] ?: true,
            defaultStartCity = prefs[Keys.DEFAULT_START_CITY]?.ifBlank { "Phnom Penh" } ?: "Phnom Penh",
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

    suspend fun setAppLanguage(language: AppLanguage) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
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

    suspend fun setKhrRate(rate: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.KHR_RATE] = rate.coerceIn(3800, 4500)
        }
    }

    suspend fun setLargeTextEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.LARGE_TEXT] = enabled
        }
    }

    suspend fun setDisplayZoom(zoom: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_ZOOM] = zoom.coerceIn(0.85f, 1.25f)
        }
    }

    suspend fun setAutoSlideHero(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_SLIDE_HERO] = enabled
        }
    }

    suspend fun setShowKhmerNames(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SHOW_KHMER_NAMES] = enabled
        }
    }

    suspend fun setUseMiles(useMiles: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.USE_MILES] = useMiles
        }
    }

    suspend fun setOfflineMapCache(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_MAP_CACHE] = enabled
        }
    }

    suspend fun setDefaultStartCity(city: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_START_CITY] = city.trim().ifBlank { "Phnom Penh" }
        }
    }

    suspend fun resetSettings() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs.remove(Keys.TRAVELER_MODE)
            prefs.remove(Keys.THEME_MODE)
            prefs.remove(Keys.APP_LANGUAGE)
            prefs.remove(Keys.USER_ROLE)
            prefs.remove(Keys.SHOW_KHR_PRIMARY)
            prefs.remove(Keys.KHR_RATE)
            prefs.remove(Keys.LARGE_TEXT)
            prefs.remove(Keys.DISPLAY_ZOOM)
            prefs.remove(Keys.AUTO_SLIDE_HERO)
            prefs.remove(Keys.SHOW_KHMER_NAMES)
            prefs.remove(Keys.USE_MILES)
            prefs.remove(Keys.OFFLINE_MAP_CACHE)
            prefs.remove(Keys.DEFAULT_START_CITY)
        }
    }
}
