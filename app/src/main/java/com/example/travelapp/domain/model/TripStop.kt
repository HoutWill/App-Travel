package com.example.travelapp.domain.model

data class TripStop(
    val id: Long = 0L,
    val tripId: Long,
    val placeId: Long,
    val dayNumber: Int,
    val stopOrder: Int,
    val note: String? = null,
    val place: Place? = null,
)
