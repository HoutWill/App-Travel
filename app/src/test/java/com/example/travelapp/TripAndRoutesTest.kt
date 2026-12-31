package com.example.travelapp

import com.example.travelapp.data.local.routes.CambodiaRoutesData
import com.example.travelapp.domain.model.TransportMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripStop
import com.example.travelapp.domain.repository.TripRepository
import com.example.travelapp.domain.usecase.trip.AddTripStopUseCase
import com.example.travelapp.domain.usecase.trip.AddTripUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripStopUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FakeTripRepository : TripRepository {
    private val trips = MutableStateFlow<List<Trip>>(emptyList())
    private val stops = MutableStateFlow<List<TripStop>>(emptyList())
    private val expenses = MutableStateFlow<List<TripExpense>>(emptyList())
    private var nextTripId = 1L
    private var nextStopId = 1L
    private var nextExpenseId = 1L

    override fun observeTrips(): Flow<List<Trip>> = trips
    override fun observeTripById(tripId: Long): Flow<Trip?> = trips.map { l -> l.firstOrNull { it.id == tripId } }
    override fun observeStopsForTrip(tripId: Long): Flow<List<TripStop>> =
        stops.map { l -> l.filter { it.tripId == tripId } }

    override fun observeExpensesForTrip(tripId: Long): Flow<List<TripExpense>> =
        expenses.map { l -> l.filter { it.tripId == tripId } }

    override suspend fun addTrip(trip: Trip): Long {
        val id = nextTripId++
        trips.value = trips.value + trip.copy(id = id)
        return id
    }

    override suspend fun updateTrip(trip: Trip) {
        trips.value = trips.value.map { if (it.id == trip.id) trip else it }
    }

    override suspend fun deleteTrip(tripId: Long) {
        trips.value = trips.value.filterNot { it.id == tripId }
        stops.value = stops.value.filterNot { it.tripId == tripId }
        expenses.value = expenses.value.filterNot { it.tripId == tripId }
    }

    override suspend fun addTripStop(stop: TripStop): Long {
        val id = nextStopId++
        stops.value = stops.value + stop.copy(id = id)
        return id
    }

    override suspend fun deleteTripStop(stopId: Long) {
        stops.value = stops.value.filterNot { it.id == stopId }
    }

    override suspend fun addTripExpense(expense: TripExpense): Long {
        val id = nextExpenseId++
        expenses.value = expenses.value + expense.copy(id = id)
        return id
    }

    override suspend fun updateTripExpense(expense: TripExpense) {
        expenses.value = expenses.value.map { if (it.id == expense.id) expense else it }
    }

    override suspend fun deleteTripExpense(expenseId: Long) {
        expenses.value = expenses.value.filterNot { it.id == expenseId }
    }
}

class TripAndRoutesTest {
    @Test
    fun tripAndStopCrudLifecycleWorks() = runTest {
        val repo = FakeTripRepository()
        val addTrip = AddTripUseCase(repo)
        val deleteTrip = DeleteTripUseCase(repo)
        val addStop = AddTripStopUseCase(repo)
        val deleteStop = DeleteTripStopUseCase(repo)

        assertTrue(addTrip("", 3).isFailure)
        val tripId = addTrip("Siem Reap", 2).getOrThrow()
        val stopId = addStop(tripId, placeId = 1L, dayNumber = 1).getOrThrow()
        assertEquals(1, repo.observeStopsForTrip(tripId).first().size)

        assertTrue(deleteStop(stopId).isSuccess)
        assertTrue(repo.observeStopsForTrip(tripId).first().isEmpty())

        assertTrue(deleteTrip(tripId).isSuccess)
        assertTrue(repo.observeTrips().first().isEmpty())
    }

    @Test
    fun routesWorkBothWaysAndRejectSameCity() {
        val forward = CambodiaRoutesData.findRoute("Phnom Penh", "Siem Reap")
        val reverse = CambodiaRoutesData.findRoute("Siem Reap", "Phnom Penh")
        val same = CambodiaRoutesData.findRoute("Kampot", "Kampot")

        assertNotNull(forward)
        assertNotNull(reverse)
        assertEquals("Siem Reap", reverse?.fromCity)
        assertEquals("Phnom Penh", reverse?.toCity)
        assertNull(same)
    }

    @Test
    fun transferRouteAndBudgetEstimatorWork() {
        val transfer = CambodiaRoutesData.findRoute("Siem Reap", "Kampot")
        assertNotNull(transfer)
        assertTrue(transfer!!.isTransfer)
        assertEquals("Phnom Penh", transfer.viaCity)
        assertEquals(2, transfer.legSummaries.size)
        assertEquals(470, transfer.distanceKm)

        val direct = CambodiaRoutesData.findRoute("Phnom Penh", "Siem Reap")!!
        val bus = direct.options.first { it.mode.label == "Normal Bus" }
        val sleeper = direct.options.first { it.mode.label == "Sleeper Bus" }
        val van = direct.options.first { it.mode.label == "Express Van" }
        val taxi = direct.options.first { it.mode.label == "Private Taxi" }

        assertTrue(sleeper.minPriceUsd > bus.minPriceUsd)
        assertTrue(van.durationMinutes < bus.durationMinutes)

        // Bus is per-person; Low tier uses minPrice ($11)
        assertEquals(22.0, CambodiaRoutesData.estimateTotalCostUsd(bus, people = 2, roundTrip = false, budgetTierIndex = 0), 0.01)
        assertEquals(44.0, CambodiaRoutesData.estimateTotalCostUsd(bus, people = 2, roundTrip = true, budgetTierIndex = 0), 0.01)

        // Taxi is up to 4 people per car; 4 people = 1 car ($75), 5 people = 2 cars ($150)
        assertEquals(75.0, CambodiaRoutesData.estimateTotalCostUsd(taxi, people = 4, roundTrip = false, budgetTierIndex = 0), 0.01)
        assertEquals(150.0, CambodiaRoutesData.estimateTotalCostUsd(taxi, people = 5, roundTrip = false, budgetTierIndex = 0), 0.01)
    }

    @Test
    fun kohRongFerry_doesNotDoubleChargeRoundTrip() {
        val route = CambodiaRoutesData.findRoute("Sihanoukville", "Koh Rong")!!
        val ferry = route.options.first { it.mode == TransportMode.FERRY }

        assertEquals(12.5, CambodiaRoutesData.estimateTotalCostUsd(ferry, people = 1, roundTrip = false, budgetTierIndex = 0), 0.01)
        assertEquals(25.0, CambodiaRoutesData.estimateTotalCostUsd(ferry, people = 1, roundTrip = true, budgetTierIndex = 0), 0.01)
        assertEquals(28.0, CambodiaRoutesData.estimateTotalCostUsd(ferry, people = 1, roundTrip = true, budgetTierIndex = 2), 0.01)
    }

    @Test
    fun transferRoute_deduplicatesUnavailableModes() {
        // Kampong Speu -> Phnom Penh has MINIVAN/MOTORBIKE/TAXI; Phnom Penh -> Kep has MINIVAN/TAXI.
        val route = CambodiaRoutesData.findRoute("Kampong Speu", "Kep")!!
        assertTrue(route.isTransfer)
        val modes = route.options.map { it.mode }
        assertEquals(listOf(TransportMode.MINIVAN, TransportMode.TAXI), modes)
    }

    @Test
    fun mixedModeTransfer_pricesTaxiPerVehicleAndBusPerPerson() {
        // Siem Reap -> Phnom Penh has TAXI ($75 low, per-vehicle);
        // Phnom Penh -> Ratanakiri has BUS ($15 low, per-person) and no TAXI.
        val route = CambodiaRoutesData.findRoute("Siem Reap", "Ratanakiri")!!
        val mixedTaxi = route.options.first { it.mode == TransportMode.TAXI }

        // 1 person one-way low: $75 (1 car) + $15 (1 bus) = $90
        assertEquals(90.0, CambodiaRoutesData.estimateTotalCostUsd(mixedTaxi, people = 1, roundTrip = false, budgetTierIndex = 0), 0.01)
        // 4 people one-way low: $75 (1 car) + $15 * 4 (4 bus tickets) = $135
        assertEquals(135.0, CambodiaRoutesData.estimateTotalCostUsd(mixedTaxi, people = 4, roundTrip = false, budgetTierIndex = 0), 0.01)
        // 5 people one-way low: $75 * 2 (2 cars) + $15 * 5 (5 bus tickets) = $225
        assertEquals(225.0, CambodiaRoutesData.estimateTotalCostUsd(mixedTaxi, people = 5, roundTrip = false, budgetTierIndex = 0), 0.01)
    }
}
