package com.example.travelapp

import com.example.travelapp.domain.engine.TripSplitCalculator
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.usecase.trip.AddTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.EditTripExpenseUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSplitAndExpenseTest {

    private val calculator = TripSplitCalculator()

    @Test
    fun soloTripTracksBudgetAndOverrun() {
        val trip = Trip(id = 1L, title = "Kampot Solo", days = 2, peopleCount = 1, budgetUsd = 50.0)
        val expenses = listOf(
            TripExpense(1L, 1L, "Hotel", 30.0, 30.0, ExpenseCurrency.USD, TripExpenseCategory.HOTEL, PaymentMethod.CASH, null, 20000L),
            TripExpense(2L, 1L, "Dinner", 25.0, 25.0, ExpenseCurrency.USD, TripExpenseCategory.FOOD, PaymentMethod.BANK, null, 20000L),
        )

        val summary = calculator.calculate(trip, expenses)
        assertEquals(55.0, summary.totalSpentUsd, 0.01)
        assertTrue(summary.isOverBudget)
        assertEquals(-5.0, summary.remainingUsd, 0.01)
        assertTrue(summary.settlements.isEmpty())
    }

    @Test
    fun sharedGroupCalculatesFairSplitAndSettlements() {
        val trip = Trip(
            id = 2L,
            title = "Khnang Phsa",
            days = 2,
            peopleCount = 3,
            budgetUsd = 200.0,
            members = listOf("Me", "Sokha", "Dara"),
        )
        val expenses = listOf(
            TripExpense(1L, 2L, "Van", 60.0, 60.0, ExpenseCurrency.USD, TripExpenseCategory.TRANSPORT, PaymentMethod.CASH, "Me", 20000L),
            TripExpense(2L, 2L, "Dinner", 30.0, 30.0, ExpenseCurrency.USD, TripExpenseCategory.FOOD, PaymentMethod.CASH, "Sokha", 20000L),
        )

        val summary = calculator.calculate(trip, expenses)
        assertEquals(90.0, summary.totalSpentUsd, 0.01)
        assertEquals(30.0, summary.perPersonShareUsd, 0.01)
        assertFalse(summary.isOverBudget)
        assertEquals(1, summary.settlements.size)
        val transfer = summary.settlements.first()
        assertEquals("Dara", transfer.fromMember)
        assertEquals("Me", transfer.toMember)
        assertEquals(30.0, transfer.amountUsd, 0.01)
    }

    @Test
    fun expenseCrudConvertsKhrAndValidates() = runTest {
        val repo = FakeTripRepository()
        val add = AddTripExpenseUseCase(repo)
        val edit = EditTripExpenseUseCase(repo)
        val delete = DeleteTripExpenseUseCase(repo)

        assertTrue(add(1L, "", 10.0, ExpenseCurrency.USD, TripExpenseCategory.FOOD, PaymentMethod.CASH, null, 20000L).isFailure)
        assertTrue(add(1L, "Coffee", 0.0, ExpenseCurrency.USD, TripExpenseCategory.FOOD, PaymentMethod.CASH, null, 20000L).isFailure)

        val id = add(1L, "Iced coffee", 8200.0, ExpenseCurrency.KHR, TripExpenseCategory.FOOD, PaymentMethod.CASH, "Me", 20000L).getOrThrow()
        val saved = repo.observeExpensesForTrip(1L).first().first()
        assertEquals(2.0, saved.amountUsd, 0.01)

        edit(saved, "Iced coffee x2", 16400.0, ExpenseCurrency.KHR, TripExpenseCategory.FOOD, PaymentMethod.BANK, "Me", 20000L).getOrThrow()
        assertEquals(4.0, repo.observeExpensesForTrip(1L).first().first().amountUsd, 0.01)

        delete(id).getOrThrow()
        assertTrue(repo.observeExpensesForTrip(1L).first().isEmpty())
    }
}
