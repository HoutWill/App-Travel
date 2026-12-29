package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class AddTripUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(
        title: String,
        days: Int,
        provinceId: Long? = null,
        startDateEpochDay: Long? = null,
        peopleCount: Int = 1,
        roomsCount: Int = 1,
        budgetUsd: Double = 0.0,
        members: List<String> = emptyList(),
    ): Result<Long> {
        if (title.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a trip name"))
        }
        if (days !in 1..30) {
            return Result.failure(IllegalArgumentException("Choose 1 to 30 days"))
        }
        val cleanMembers = members.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return Result.success(
            tripRepository.addTrip(
                Trip(
                    title = title.trim(),
                    days = days,
                    provinceId = provinceId,
                    startDateEpochDay = startDateEpochDay,
                    peopleCount = peopleCount.coerceIn(1, 20),
                    roomsCount = roomsCount.coerceIn(1, 10),
                    budgetUsd = budgetUsd.coerceAtLeast(0.0),
                    members = cleanMembers,
                )
            )
        )
    }
}
