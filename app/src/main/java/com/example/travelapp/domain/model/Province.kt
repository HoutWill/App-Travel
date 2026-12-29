package com.example.travelapp.domain.model

data class Province(
    val id: Long,
    val name: String,
    val nameKm: String?,
    val region: String,
    val description: String,
    val descriptionKm: String?,
    val centerLat: Double,
    val centerLng: Double,
    val bestTimeToVisit: String,
)
