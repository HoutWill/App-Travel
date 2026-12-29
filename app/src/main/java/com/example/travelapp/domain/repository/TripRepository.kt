package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripStop
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    fun observeTrips(): Flow<List<Trip>>
    fun observeTripById(tripId: Long): Flow<Trip?>
    fun observeStopsForTrip(tripId: Long): Flow<List<TripStop>>
    fun observeExpensesForTrip(tripId: Long): Flow<List<TripExpense>>
    suspend fun addTrip(trip: Trip): Long
    suspend fun updateTrip(trip: Trip)
    suspend fun deleteTrip(tripId: Long)
    suspend fun addTripStop(stop: TripStop): Long
    suspend fun deleteTripStop(stopId: Long)
    suspend fun addTripExpense(expense: TripExpense): Long
    suspend fun updateTripExpense(expense: TripExpense)
    suspend fun deleteTripExpense(expenseId: Long)
}
