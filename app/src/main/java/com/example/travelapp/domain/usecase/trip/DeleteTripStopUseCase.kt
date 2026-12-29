package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class DeleteTripStopUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(stopId: Long): Result<Unit> {
        if (stopId <= 0L) {
            return Result.failure(IllegalArgumentException("Stop not found"))
        }
        tripRepository.deleteTripStop(stopId)
        return Result.success(Unit)
    }
}
