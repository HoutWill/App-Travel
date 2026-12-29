package com.example.travelapp.domain.model

enum class TripExpenseCategory(val label: String) {
    FOOD("Food"),
    HOTEL("Hotel"),
    TRANSPORT("Transport"),
    MOTORBIKE("Bike"),
    TICKETS("Tickets"),
    SHOPPING("Shop"),
    OTHER("Other");

    companion object {
        fun fromName(name: String?): TripExpenseCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}

enum class ExpenseCurrency(val code: String, val symbol: String) {
    USD("USD", "$"),
    KHR("KHR", "៛");

    companion object {
        fun fromCode(code: String?): ExpenseCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK("Bank");

    companion object {
        fun fromLabel(label: String?): PaymentMethod =
            entries.firstOrNull {
                it.label.equals(label, ignoreCase = true) || it.name.equals(label, ignoreCase = true)
            } ?: CASH
    }
}

data class TripExpense(
    val id: Long = 0L,
    val tripId: Long,
    val title: String,
    val amountUsd: Double,
    val originalAmount: Double,
    val currency: ExpenseCurrency = ExpenseCurrency.USD,
    val category: TripExpenseCategory = TripExpenseCategory.FOOD,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paidBy: String? = null,
    val expenseDateEpochDay: Long,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

data class MemberBalance(
    val name: String,
    val paidUsd: Double,
    val fairShareUsd: Double,
    val netBalanceUsd: Double,
    val isSettled: Boolean,
)

data class SettlementTransfer(
    val fromMember: String,
    val toMember: String,
    val amountUsd: Double,
)

data class TripSplitSummary(
    val totalSpentUsd: Double = 0.0,
    val budgetUsd: Double = 0.0,
    val remainingUsd: Double = 0.0,
    val progress: Float = 0f,
    val isOverBudget: Boolean = false,
    val perPersonShareUsd: Double = 0.0,
    val categoryTotalsUsd: Map<TripExpenseCategory, Double> = emptyMap(),
    val memberBalances: List<MemberBalance> = emptyList(),
    val settlements: List<SettlementTransfer> = emptyList(),
)
