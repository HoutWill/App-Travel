package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetTripExpensesUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    operator fun invoke(tripId: Long): Flow<List<TripExpense>> =
        tripRepository.observeExpensesForTrip(tripId)
}
