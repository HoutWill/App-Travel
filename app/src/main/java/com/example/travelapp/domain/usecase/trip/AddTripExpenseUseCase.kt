package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.repository.TripRepository
import javax.inject.Inject

class AddTripExpenseUseCase @Inject constructor(
    private val tripRepository: TripRepository,
) {
    suspend operator fun invoke(
        tripId: Long,
        title: String,
        amount: Double,
        currency: ExpenseCurrency,
        category: TripExpenseCategory,
        paymentMethod: PaymentMethod,
        paidBy: String?,
        expenseDateEpochDay: Long,
        note: String? = null,
    ): Result<Long> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter an expense title"))
        }
        if (amount <= 0.0 || amount.isNaN()) {
            return Result.failure(IllegalArgumentException("Enter an amount greater than 0"))
        }
        val amountUsd = when (currency) {
            ExpenseCurrency.USD -> amount
            ExpenseCurrency.KHR -> amount / CurrencyFormatter.activeKhrRate.coerceAtLeast(1.0)
        }
        val id = tripRepository.addTripExpense(
            TripExpense(
                tripId = tripId,
                title = cleanTitle,
                amountUsd = amountUsd,
                originalAmount = amount,
                currency = currency,
                category = category,
                paymentMethod = paymentMethod,
                paidBy = paidBy?.trim()?.ifBlank { null },
                expenseDateEpochDay = expenseDateEpochDay,
                note = note?.trim()?.ifBlank { null },
            )
        )
        return Result.success(id)
    }
}
