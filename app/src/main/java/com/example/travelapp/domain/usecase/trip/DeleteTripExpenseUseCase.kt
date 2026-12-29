package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class DeleteTripExpenseUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(expenseId: Long): Result<Unit> {
        tripRepository.deleteTripExpense(expenseId)
        return Result.success(Unit)
    }
}
