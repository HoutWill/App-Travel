package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.model.TripStop
import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class AddTripStopUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(
        tripId: Long,
        placeId: Long,
        dayNumber: Int,
        note: String? = null,
    ): Result<Long> {
        if (tripId <= 0L || placeId <= 0L) {
            return Result.failure(IllegalArgumentException("Select a trip and place"))
        }
        if (dayNumber < 1) {
            return Result.failure(IllegalArgumentException("Choose a valid day"))
        }
        return Result.success(
            tripRepository.addTripStop(
                TripStop(
                    tripId = tripId,
                    placeId = placeId,
                    dayNumber = dayNumber,
                    stopOrder = 0,
                    note = note?.trim()?.ifBlank { null },
                )
            )
        )
    }
}
