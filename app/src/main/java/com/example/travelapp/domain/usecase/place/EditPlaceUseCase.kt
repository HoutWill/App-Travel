package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.repository.PlaceRepository
import javax.inject.Inject

class EditPlaceUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
) {
    suspend operator fun invoke(place: Place): Result<Unit> {
        if (place.id <= 0L) {
            return Result.failure(IllegalArgumentException("Place not found"))
        }
        if (place.name.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a place name"))
        }
        if (place.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Add a short description"))
        }
        if (place.provinceId <= 0L) {
            return Result.failure(IllegalArgumentException("Choose a province"))
        }
        if (place.visitorPriceUsd < 0.0 || place.localPriceUsd < 0.0) {
            return Result.failure(IllegalArgumentException("Price cannot be negative"))
        }
        if (place.latitude !in -90.0..90.0 || place.longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Enter valid coordinates"))
        }
        placeRepository.editPlace(place)
        return Result.success(Unit)
    }
}
