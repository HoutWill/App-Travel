package com.example.travelapp.feature.explore

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole

data class ExploreUiState(
    val isLoading: Boolean = true,
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val currentUserName: String? = null,
    val criteria: PlaceFilterCriteria = PlaceFilterCriteria(),
    val provinces: List<Province> = emptyList(),
    val recommendedPlaces: List<RecommendedPlace> = emptyList(),
    val places: List<Place> = emptyList(),
    val isFilterSheetOpen: Boolean = false,
) {
    val showForYou: Boolean
        get() = criteria.query.isBlank() &&
            criteria.category == null &&
            criteria.provinceId == null &&
            recommendedPlaces.isNotEmpty()
}
