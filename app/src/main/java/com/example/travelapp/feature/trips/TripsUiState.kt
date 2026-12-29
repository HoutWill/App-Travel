package com.example.travelapp.feature.trips

import com.example.travelapp.domain.model.Trip

data class TripsUiState(
    val trips: List<Trip> = emptyList(),
    val autoSlideHero: Boolean = true,
    val showAddDialog: Boolean = false,
    val tripToDelete: Trip? = null,
    val error: String? = null,
    val createdTripId: Long? = null,
)
