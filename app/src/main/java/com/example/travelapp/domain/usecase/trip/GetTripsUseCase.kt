package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripStop
import com.example.travelapp.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetTripsUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    fun observeAll(): Flow<List<Trip>> = tripRepository.observeTrips()

    fun observeTrip(tripId: Long): Flow<Trip?> = tripRepository.observeTripById(tripId)

    fun observeStops(tripId: Long): Flow<List<TripStop>> = tripRepository.observeStopsForTrip(tripId)
}
