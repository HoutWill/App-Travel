package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.repository.PlaceRepository
import javax.inject.Inject

class ToggleFavoritePlaceUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
) {
    suspend operator fun invoke(placeId: Long, isCurrentlyFavorite: Boolean) {
        placeRepository.setFavorite(placeId, !isCurrentlyFavorite)
    }
}
