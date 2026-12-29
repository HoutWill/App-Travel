package com.example.travelapp.domain.model

data class Review(
    val id: Long = 0L,
    val placeId: Long,
    val authorName: String,
    val travelerType: TravelerMode,
    val rating: Int,
    val comment: String,
    val createdAt: Long = System.currentTimeMillis(),
)
