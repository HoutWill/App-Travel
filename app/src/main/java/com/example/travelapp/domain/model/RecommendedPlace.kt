package com.example.travelapp.domain.model

data class RecommendedPlace(
    val place: Place,
    val score: Double,
    val reason: String,
)
