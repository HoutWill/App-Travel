package com.example.travelapp.data.repository

import com.example.travelapp.data.local.db.dao.PlaceDao
import com.example.travelapp.data.local.db.dao.TripDao
import com.example.travelapp.data.local.db.dao.TripExpenseDao
import com.example.travelapp.data.local.db.entity.TripEntity
import com.example.travelapp.data.local.db.entity.TripExpenseEntity
import com.example.travelapp.data.local.db.entity.TripStopEntity
import com.example.travelapp.data.mapper.toDomain
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.model.TripStop
import com.example.travelapp.domain.repository.TripRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TripRepositoryImpl @Inject constructor(
    private val tripDao: TripDao,
    private val tripExpenseDao: TripExpenseDao,
    private val placeDao: PlaceDao,
) : TripRepository {

    override fun observeTrips(): Flow<List<Trip>> =
        tripDao.observeAllWithCount().map { list ->
            list.map { item -> item.trip.toDomain(item.stopCount) }
        }

    override fun observeTripById(tripId: Long): Flow<Trip?> =
        tripDao.observeByIdWithCount(tripId).map { item ->
            item?.let { it.trip.toDomain(it.stopCount) }
        }

    override fun observeStopsForTrip(tripId: Long): Flow<List<TripStop>> = combine(
        tripDao.observeStopsForTrip(tripId),
        placeDao.observeAllWithStats(),
    ) { stops, places ->
        val placeMap = places.associate { it.place.id to it.toDomain() }
        stops.map { stop ->
            TripStop(
                id = stop.id,
                tripId = stop.tripId,
                placeId = stop.placeId,
                dayNumber = stop.dayNumber,
                stopOrder = stop.stopOrder,
                note = stop.note,
                place = placeMap[stop.placeId],
            )
        }
    }

    override fun observeExpensesForTrip(tripId: Long): Flow<List<TripExpense>> =
        tripExpenseDao.observeByTripId(tripId).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun addTrip(trip: Trip): Long =
        tripDao.insertTrip(trip.toEntity())

    override suspend fun updateTrip(trip: Trip) {
        tripDao.updateTrip(trip.toEntity())
    }

    override suspend fun deleteTrip(tripId: Long) {
        tripDao.deleteTripById(tripId)
    }

    override suspend fun addTripStop(stop: TripStop): Long {
        val nextOrder = tripDao.getMaxOrderForDay(stop.tripId, stop.dayNumber) + 1
        return tripDao.insertStop(
            TripStopEntity(
                tripId = stop.tripId,
                placeId = stop.placeId,
                dayNumber = stop.dayNumber,
                stopOrder = nextOrder,
                note = stop.note?.trim()?.ifBlank { null },
            )
        )
    }

    override suspend fun deleteTripStop(stopId: Long) {
        tripDao.deleteStopById(stopId)
    }

    override suspend fun addTripExpense(expense: TripExpense): Long =
        tripExpenseDao.insert(expense.toEntity())

    override suspend fun updateTripExpense(expense: TripExpense) {
        tripExpenseDao.update(expense.toEntity())
    }

    override suspend fun deleteTripExpense(expenseId: Long) {
        tripExpenseDao.deleteById(expenseId)
    }

    private fun TripEntity.toDomain(stopCount: Int): Trip = Trip(
        id = id,
        title = title,
        days = days,
        createdAt = createdAt,
        stopCount = stopCount,
        provinceId = provinceId,
        startDateEpochDay = startDateEpochDay,
        peopleCount = peopleCount.coerceAtLeast(1),
        roomsCount = roomsCount.coerceAtLeast(1),
        budgetUsd = budgetUsd.coerceAtLeast(0.0),
        members = parseCsv(membersCsv),
        settledMembers = parseCsv(settledMembersCsv).toSet(),
    )

    private fun Trip.toEntity(): TripEntity = TripEntity(
        id = id,
        title = title.trim(),
        days = days.coerceIn(1, 30),
        createdAt = createdAt,
        provinceId = provinceId,
        startDateEpochDay = startDateEpochDay,
        peopleCount = peopleCount.coerceIn(1, 20),
        roomsCount = roomsCount.coerceIn(1, 10),
        budgetUsd = budgetUsd.coerceAtLeast(0.0),
        membersCsv = members.map(::sanitizeMemberName).filter { it.isNotEmpty() }.distinct().joinToString(","),
        settledMembersCsv = settledMembers.map(::sanitizeMemberName).filter { it.isNotEmpty() }.distinct().joinToString(","),
    )

    private fun TripExpenseEntity.toDomain(): TripExpense = TripExpense(
        id = id,
        tripId = tripId,
        title = title,
        amountUsd = amountUsd,
        originalAmount = originalAmount,
        currency = ExpenseCurrency.fromCode(currencyCode),
        category = TripExpenseCategory.fromName(category),
        paymentMethod = PaymentMethod.fromLabel(paymentMethod),
        paidBy = paidBy,
        expenseDateEpochDay = expenseDateEpochDay,
        note = note,
        createdAt = createdAt,
    )

    private fun TripExpense.toEntity(): TripExpenseEntity = TripExpenseEntity(
        id = id,
        tripId = tripId,
        title = title.trim(),
        amountUsd = amountUsd,
        originalAmount = originalAmount,
        currencyCode = currency.code,
        category = category.name,
        paymentMethod = paymentMethod.label,
        paidBy = paidBy?.let(::sanitizeMemberName)?.ifBlank { null },
        expenseDateEpochDay = expenseDateEpochDay,
        note = note?.trim()?.ifBlank { null },
        createdAt = createdAt,
    )

    private fun sanitizeMemberName(name: String): String =
        name.replace(",", " ").replace(Regex("\\s+"), " ").trim()

    private fun parseCsv(csv: String): List<String> =
        csv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
