package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class UpdateTripUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(trip: Trip): Result<Unit> {
        if (trip.title.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a trip name"))
        }
        tripRepository.updateTrip(trip)
        return Result.success(Unit)
    }
}
