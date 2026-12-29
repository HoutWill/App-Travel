package com.example.travelapp.feature.tripdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.TripDetailRoute
import com.example.travelapp.domain.engine.TripSplitCalculator
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.AddTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.AddTripStopUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripStopUseCase
import com.example.travelapp.domain.usecase.trip.EditTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.GetTripExpensesUseCase
import com.example.travelapp.domain.usecase.trip.GetTripSuggestionsUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import com.example.travelapp.domain.usecase.trip.UpdateTripUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class TripDetailInteractionState(
    val selectedTab: TripDetailTab = TripDetailTab.PLAN,
    val selectedDay: Int = 1,
    val showAddStopSheet: Boolean = false,
    val showExpenseSheet: Boolean = false,
    val editingExpense: TripExpense? = null,
    val expenseError: String? = null,
)

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getTripsUseCase: GetTripsUseCase,
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    getTripExpensesUseCase: GetTripExpensesUseCase,
    private val getTripSuggestionsUseCase: GetTripSuggestionsUseCase,
    private val splitCalculator: TripSplitCalculator,
    private val addTripStopUseCase: AddTripStopUseCase,
    private val deleteTripStopUseCase: DeleteTripStopUseCase,
    private val updateTripUseCase: UpdateTripUseCase,
    private val addTripExpenseUseCase: AddTripExpenseUseCase,
    private val editTripExpenseUseCase: EditTripExpenseUseCase,
    private val deleteTripExpenseUseCase: DeleteTripExpenseUseCase,
) : ViewModel() {

    private val tripId: Long = savedStateHandle.toRoute<TripDetailRoute>().tripId
    private val interactionFlow = MutableStateFlow(TripDetailInteractionState())

    private val coreDataFlow = combine(
        getTripsUseCase.observeTrip(tripId),
        getTripsUseCase.observeStops(tripId),
        getTripExpensesUseCase(tripId),
        getPlacesUseCase.observeAll(),
        getPlacesUseCase.observeProvinces(),
    ) { trip, stops, expenses, allPlaces, provinces ->
        CoreTripBundle(trip, stops, expenses, allPlaces, provinces)
    }

    val uiState: StateFlow<TripDetailUiState> = combine(
        coreDataFlow,
        getUserPreferencesUseCase(),
        interactionFlow,
    ) { bundle, prefs, ui ->
        val trip = bundle.trip
        val safeDay = trip?.let { ui.selectedDay.coerceIn(1, it.days) } ?: 1
        val summary = if (trip != null) {
            splitCalculator.calculate(trip, bundle.expenses)
        } else {
            com.example.travelapp.domain.model.TripSplitSummary()
        }
        val destProvinceId = trip?.provinceId
            ?: bundle.stops.mapNotNull { it.place?.provinceId }.firstOrNull()
        val destProvince = bundle.provinces.firstOrNull { it.id == destProvinceId }
        val suggestions = if (trip != null) {
            getTripSuggestionsUseCase(
                trip = trip,
                existingStops = bundle.stops,
                selectedDay = safeDay,
                allPlaces = bundle.allPlaces,
                spentSoFarUsd = summary.totalSpentUsd,
                travelerMode = prefs.travelerMode,
                limit = 6,
            )
        } else {
            emptyList()
        }
        val meName = prefs.currentUserName.ifBlank { prefs.defaultAuthorName }.ifBlank { "Me" }
        TripDetailUiState(
            isLoading = false,
            trip = trip,
            destinationProvince = destProvince,
            selectedTab = ui.selectedTab,
            selectedDay = safeDay,
            stops = bundle.stops,
            allPlaces = bundle.allPlaces,
            suggestions = suggestions,
            expenses = bundle.expenses,
            splitSummary = summary,
            showAddStopSheet = ui.showAddStopSheet,
            showExpenseSheet = ui.showExpenseSheet,
            editingExpense = ui.editingExpense,
            expenseError = ui.expenseError,
            defaultMeName = meName,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripDetailUiState(),
    )

    fun onSelectTab(tab: TripDetailTab) {
        interactionFlow.update { it.copy(selectedTab = tab) }
    }

    fun onSelectDay(day: Int) {
        interactionFlow.update { it.copy(selectedDay = day) }
    }

    fun onOpenAddStop() {
        interactionFlow.update { it.copy(showAddStopSheet = true) }
    }

    fun onDismissAddStop() {
        interactionFlow.update { it.copy(showAddStopSheet = false) }
    }

    fun onAddStop(placeId: Long, note: String = "") {
        val day = uiState.value.selectedDay
        viewModelScope.launch {
            addTripStopUseCase(tripId, placeId, day, note)
            interactionFlow.update { it.copy(showAddStopSheet = false) }
        }
    }

    fun onDeleteStop(stopId: Long) {
        viewModelScope.launch {
            deleteTripStopUseCase(stopId)
        }
    }

    fun onOpenAddExpense() {
        interactionFlow.update {
            it.copy(showExpenseSheet = true, editingExpense = null, expenseError = null)
        }
    }

    fun onOpenEditExpense(expense: TripExpense) {
        interactionFlow.update {
            it.copy(showExpenseSheet = true, editingExpense = expense, expenseError = null)
        }
    }

    fun onDismissExpenseSheet() {
        interactionFlow.update {
            it.copy(showExpenseSheet = false, editingExpense = null, expenseError = null)
        }
    }

    fun onSaveExpense(
        title: String,
        amount: Double,
        currency: ExpenseCurrency,
        category: TripExpenseCategory,
        paymentMethod: PaymentMethod,
        paidBy: String?,
        expenseDateEpochDay: Long,
        note: String,
    ) {
        val editing = interactionFlow.value.editingExpense
        viewModelScope.launch {
            val result = if (editing == null) {
                addTripExpenseUseCase(
                    tripId = tripId,
                    title = title,
                    amount = amount,
                    currency = currency,
                    category = category,
                    paymentMethod = paymentMethod,
                    paidBy = paidBy,
                    expenseDateEpochDay = expenseDateEpochDay,
                    note = note,
                ).map { Unit }
            } else {
                editTripExpenseUseCase(
                    existing = editing,
                    title = title,
                    amount = amount,
                    currency = currency,
                    category = category,
                    paymentMethod = paymentMethod,
                    paidBy = paidBy,
                    expenseDateEpochDay = expenseDateEpochDay,
                    note = note,
                )
            }
            result.onSuccess {
                interactionFlow.update {
                    it.copy(showExpenseSheet = false, editingExpense = null, expenseError = null)
                }
            }.onFailure { err ->
                interactionFlow.update { it.copy(expenseError = err.message ?: "Invalid expense") }
            }
        }
    }

    fun onDeleteExpense(expenseId: Long) {
        viewModelScope.launch {
            deleteTripExpenseUseCase(expenseId)
        }
    }

    fun onAddMember(rawName: String) {
        val trip = uiState.value.trip ?: return
        val clean = rawName.trim()
        if (clean.isEmpty()) return
        val base = if (trip.members.isEmpty()) listOf(uiState.value.defaultMeName) else trip.members
        if (base.any { it.equals(clean, ignoreCase = true) }) return
        val updated = base + clean
        viewModelScope.launch {
            updateTripUseCase(
                trip.copy(
                    members = updated,
                    peopleCount = updated.size.coerceAtLeast(trip.peopleCount),
                )
            )
        }
    }

    fun onRemoveMember(name: String) {
        val trip = uiState.value.trip ?: return
        val remaining = trip.members.filterNot { it == name }
        viewModelScope.launch {
            updateTripUseCase(
                trip.copy(
                    members = if (remaining.size <= 1) emptyList() else remaining,
                    peopleCount = remaining.size.coerceAtLeast(1),
                    settledMembers = trip.settledMembers - name,
                )
            )
        }
    }

    fun onToggleMemberSettled(name: String) {
        val trip = uiState.value.trip ?: return
        val updated = if (name in trip.settledMembers) {
            trip.settledMembers - name
        } else {
            trip.settledMembers + name
        }
        viewModelScope.launch {
            updateTripUseCase(trip.copy(settledMembers = updated))
        }
    }

    fun onUpdateBudget(newBudgetUsd: Double) {
        val trip = uiState.value.trip ?: return
        viewModelScope.launch {
            updateTripUseCase(trip.copy(budgetUsd = newBudgetUsd.coerceAtLeast(0.0)))
        }
    }

    fun buildShareSummaryText(): String? {
        val state = uiState.value
        val trip = state.trip ?: return null
        return splitCalculator.formatShareText(trip, state.splitSummary, state.expenses)
    }
}

private data class CoreTripBundle(
    val trip: com.example.travelapp.domain.model.Trip?,
    val stops: List<com.example.travelapp.domain.model.TripStop>,
    val expenses: List<TripExpense>,
    val allPlaces: List<com.example.travelapp.domain.model.Place>,
    val provinces: List<com.example.travelapp.domain.model.Province>,
)
