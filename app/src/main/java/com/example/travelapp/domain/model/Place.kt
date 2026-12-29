package com.example.travelapp.domain.model

data class Place(
    val id: Long = 0L,
    val provinceId: Long,
    val provinceName: String = "",
    val name: String,
    val nameKm: String? = null,
    val category: PlaceCategory,
    val description: String,
    val descriptionKm: String? = null,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val visitorPriceUsd: Double = 0.0,
    val localPriceUsd: Double = 0.0,
    val priceNote: String? = null,
    val openingHours: String = "",
    val dressCodeNote: String? = null,
    val visitorTip: String? = null,
    val imageUri: String? = null,
    val isFavorite: Boolean = false,
    val isUserAdded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val localAverageRating: Double = 0.0,
    val visitorAverageRating: Double = 0.0,
) {
    fun priceFor(mode: TravelerMode): Double = when (mode) {
        TravelerMode.VISITOR -> visitorPriceUsd
        TravelerMode.LOCAL -> localPriceUsd
    }
}
