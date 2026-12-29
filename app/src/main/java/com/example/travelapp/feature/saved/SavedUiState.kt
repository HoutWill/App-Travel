package com.example.travelapp.feature.saved

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole

enum class SavedTab(val label: String) {
    FAVORITES("Saved"),
    MANAGE("Manage"),
}

data class SavedUiState(
    val selectedTab: SavedTab = SavedTab.FAVORITES,
    val favorites: List<Place> = emptyList(),
    val allPlaces: List<Place> = emptyList(),
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val currentUserName: String? = null,
    val defaultAuthorName: String = "",
    val placeToDelete: Place? = null,
)
