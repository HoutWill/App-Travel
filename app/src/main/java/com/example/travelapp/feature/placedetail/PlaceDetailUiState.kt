package com.example.travelapp.feature.placedetail

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.UserRole

data class PlaceDetailUiState(
    val isLoading: Boolean = true,
    val place: Place? = null,
    val reviews: List<Review> = emptyList(),
    val similarPlaces: List<RecommendedPlace> = emptyList(),
    val trips: List<Trip> = emptyList(),
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val userRole: UserRole = UserRole.USER,
    val showKhrPrimary: Boolean = false,
    val showKhmerNames: Boolean = true,
    val defaultAuthorName: String = "",
    val showAddReviewSheet: Boolean = false,
    val showPickTripSheet: Boolean = false,
    val reviewToEdit: Review? = null,
    val reviewToDelete: Review? = null,
    val showDeletePlaceDialog: Boolean = false,
    val reviewError: String? = null,
    val statusMessage: String? = null,
    val isDeleted: Boolean = false,
)
