package com.example.travelapp.feature.tripdetail

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripSplitSummary
import com.example.travelapp.domain.model.TripStop

enum class TripDetailTab(val label: String) {
    PLAN("Plan"),
    EXPENSES("Expenses"),
    AREA("Area"),
}

data class TripDetailUiState(
    val isLoading: Boolean = true,
    val trip: Trip? = null,
    val destinationProvince: Province? = null,
    val selectedTab: TripDetailTab = TripDetailTab.PLAN,
    val selectedDay: Int = 1,
    val stops: List<TripStop> = emptyList(),
    val allPlaces: List<Place> = emptyList(),
    val suggestions: List<RecommendedPlace> = emptyList(),
    val expenses: List<TripExpense> = emptyList(),
    val splitSummary: TripSplitSummary = TripSplitSummary(),
    val showAddStopSheet: Boolean = false,
    val showExpenseSheet: Boolean = false,
    val editingExpense: TripExpense? = null,
    val expenseError: String? = null,
    val defaultMeName: String = "Me",
) {
    val stopsForSelectedDay: List<TripStop>
        get() = stops.filter { it.dayNumber == selectedDay }
}
