package com.example.travelapp.feature.home

import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole

data class HomeUiState(
    val isLoading: Boolean = true,
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val totalPlaces: Int = 0,
    val totalProvinces: Int = 0,
    val currentUserName: String? = null,
    val topPicks: List<RecommendedPlace> = emptyList(),
    val provinces: List<Province> = emptyList(),
)
