package com.example.travelapp.domain.engine

import com.example.travelapp.core.common.CurrencyFormatter
import com.example.travelapp.domain.model.MemberBalance
import com.example.travelapp.domain.model.SettlementTransfer
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripSplitSummary
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.min

/**
 * Pure offline trip expense summary and group bill splitter (inspired by Tracker-App).
 * Computes budget progress, per-category totals, member balances, and minimal who-owes-whom settlements.
 */
class TripSplitCalculator @Inject constructor() {

    fun calculate(trip: Trip, expenses: List<TripExpense>): TripSplitSummary {
        val totalSpent = expenses.sumOf { it.amountUsd }
        val budget = trip.budgetUsd.coerceAtLeast(0.0)
        val remaining = if (budget > 0.0) budget - totalSpent else 0.0
        val progress = if (budget > 0.0) (totalSpent / budget).toFloat().coerceIn(0f, 1f) else 0f
        val isOverBudget = budget > 0.0 && totalSpent > budget

        val categoryTotals = expenses
            .groupBy { it.category }
            .mapValues { (_, items) -> items.sumOf { it.amountUsd } }

        val effectivePeople = trip.effectivePeopleCount.coerceAtLeast(1)
        val fairShare = totalSpent / effectivePeople

        if (!trip.isSharedGroup) {
            return TripSplitSummary(
                totalSpentUsd = totalSpent,
                budgetUsd = budget,
                remainingUsd = remaining,
                progress = progress,
                isOverBudget = isOverBudget,
                perPersonShareUsd = fairShare,
                categoryTotalsUsd = categoryTotals,
            )
        }

        val members = trip.members
        val paidByMember = members.associateWith { 0.0 }.toMutableMap()
        expenses.forEach { expense ->
            val payer = expense.paidBy?.takeIf { it in paidByMember } ?: members.first()
            paidByMember[payer] = (paidByMember[payer] ?: 0.0) + expense.amountUsd
        }

        val balances = members.map { name ->
            val paid = paidByMember[name] ?: 0.0
            val net = paid - fairShare
            MemberBalance(
                name = name,
                paidUsd = paid,
                fairShareUsd = fairShare,
                netBalanceUsd = net,
                isSettled = name in trip.settledMembers || abs(net) < 0.01,
            )
        }

        // Greedy minimal transfer settlement between unsettled debtors and creditors.
        val debtors = balances
            .filter { it.netBalanceUsd < -0.01 && !it.isSettled }
            .map { it.name to abs(it.netBalanceUsd) }
            .sortedByDescending { it.second }
            .toMutableList()

        val creditors = balances
            .filter { it.netBalanceUsd > 0.01 }
            .map { it.name to it.netBalanceUsd }
            .sortedByDescending { it.second }
            .toMutableList()

        val settlements = mutableListOf<SettlementTransfer>()
        var di = 0
        var ci = 0
        while (di < debtors.size && ci < creditors.size) {
            val (debtor, owe) = debtors[di]
            val (creditor, receive) = creditors[ci]
            val transfer = min(owe, receive)
            if (transfer >= 0.01) {
                settlements.add(
                    SettlementTransfer(
                        fromMember = debtor,
                        toMember = creditor,
                        amountUsd = transfer,
                    )
                )
            }
            val newOwe = owe - transfer
            val newRec = receive - transfer
            if (newOwe < 0.01) di++ else debtors[di] = debtor to newOwe
            if (newRec < 0.01) ci++ else creditors[ci] = creditor to newRec
        }

        return TripSplitSummary(
            totalSpentUsd = totalSpent,
            budgetUsd = budget,
            remainingUsd = remaining,
            progress = progress,
            isOverBudget = isOverBudget,
            perPersonShareUsd = fairShare,
            categoryTotalsUsd = categoryTotals,
            memberBalances = balances,
            settlements = settlements,
        )
    }

    fun formatShareText(trip: Trip, summary: TripSplitSummary, expenses: List<TripExpense>): String {
        val sb = StringBuilder()
        sb.appendLine("${trip.title} — Trip Expenses")
        sb.appendLine("Total spent: ${formatMoney(summary.totalSpentUsd)} (${CurrencyFormatter.formatKhr(summary.totalSpentUsd)})")
        if (summary.budgetUsd > 0.0) {
            sb.appendLine("Budget: ${formatMoney(summary.budgetUsd)}")
        }
        sb.appendLine("Per person (${trip.effectivePeopleCount}): ${formatMoney(summary.perPersonShareUsd)}")
        if (summary.settlements.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Split summary:")
            summary.settlements.forEach { s ->
                sb.appendLine("- ${s.fromMember} pays ${s.toMember} ${formatMoney(s.amountUsd)}")
            }
        }
        if (expenses.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Items (${expenses.size}):")
            expenses.take(15).forEach { e ->
                val payer = e.paidBy?.let { " ($it)" } ?: ""
                sb.appendLine("- ${e.title}: ${formatMoney(e.amountUsd)}$payer")
            }
        }
        return sb.toString().trim()
    }

    private fun formatMoney(usd: Double): String =
        if (usd % 1.0 == 0.0) "$${usd.toInt()}" else String.format(Locale.US, "$%.2f", usd)
}
