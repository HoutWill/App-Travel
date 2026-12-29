package com.example.travelapp.feature.home

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.UserRole

data class HomeUiState(
    val isLoading: Boolean = true,
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val autoSlideHero: Boolean = true,
    val savedCount: Int = 0,
    val totalPlaces: Int = 0,
    val totalProvinces: Int = 0,
    val currentUserName: String? = null,
    val activeTrip: Trip? = null,
    val allPlaces: List<Place> = emptyList(),
    val topPicks: List<RecommendedPlace> = emptyList(),
    val seasonalTitle: String = "",
    val seasonalSubtitle: String = "",
    val seasonalPicks: List<Place> = emptyList(),
    val provinces: List<Province> = emptyList(),
)
