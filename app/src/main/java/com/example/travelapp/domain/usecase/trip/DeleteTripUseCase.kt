package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class DeleteTripUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(tripId: Long): Result<Unit> {
        if (tripId <= 0L) {
            return Result.failure(IllegalArgumentException("Trip not found"))
        }
        tripRepository.deleteTrip(tripId)
        return Result.success(Unit)
    }
}
