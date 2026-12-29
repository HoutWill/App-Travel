package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.repository.PlaceRepository
import javax.inject.Inject

class DeletePlaceUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
) {
    suspend operator fun invoke(placeId: Long): Result<Unit> {
        if (placeId <= 0L) {
            return Result.failure(IllegalArgumentException("Place not found"))
        }
        placeRepository.deletePlace(placeId)
        return Result.success(Unit)
    }
}
