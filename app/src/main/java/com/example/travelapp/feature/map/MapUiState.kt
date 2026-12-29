package com.example.travelapp.feature.map

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole

data class MapPinPoint(
    val latitude: Double,
    val longitude: Double,
)

data class MapUiState(
    val query: String = "",
    val savedOnly: Boolean = false,
    val places: List<Place> = emptyList(),
    val searchSuggestions: List<Place> = emptyList(),
    val provinces: List<Province> = emptyList(),
    val selectedCategory: PlaceCategory? = null,
    val selectedProvince: Province? = null,
    val selectedPlace: Place? = null,
    val pendingAddPoint: MapPinPoint? = null,
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val offlineMapCache: Boolean = true,
)
