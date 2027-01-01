package com.example.travelapp.feature.settings

import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val showKhrPrimary: Boolean = false,
    val khrRate: Int = 4100,
    val largeTextEnabled: Boolean = false,
    val displayZoom: Float = 1.0f,
    val autoSlideHero: Boolean = true,
    val showKhmerNames: Boolean = true,
    val useMiles: Boolean = false,
    val offlineMapCache: Boolean = true,
    val defaultStartCity: String = "Phnom Penh",
    val defaultAuthorName: String = "",
    val currentUserName: String? = null,
    val savedCount: Int = 0,
    val totalPlaces: Int = 0,
    val tripsCount: Int = 0,
    val cacheSizeLabel: String = "0.0 MB",
    val rentalHistoryCount: Int = 0,
    val showDrivingSigns: Boolean = false,
    val showStreetSigns: Boolean = true,
)
