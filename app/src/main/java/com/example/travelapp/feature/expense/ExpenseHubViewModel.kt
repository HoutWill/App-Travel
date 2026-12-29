package com.example.travelapp.feature.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.domain.engine.TripSplitCalculator
import com.example.travelapp.domain.model.ExpenseCurrency
import com.example.travelapp.domain.model.PaymentMethod
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripExpense
import com.example.travelapp.domain.model.TripExpenseCategory
import com.example.travelapp.domain.model.TripSplitSummary
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.AddTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.AddTripUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.EditTripExpenseUseCase
import com.example.travelapp.domain.usecase.trip.GetTripExpensesUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import com.example.travelapp.domain.usecase.trip.UpdateTripUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ExpenseHubTab(val label: String) {
    TRACKER("Tracker"),
    HISTORY("History"),
    ESTIMATOR("Estimator"),
}

data class ExpenseHistoryEntry(
    val expense: TripExpense,
    val tripTitle: String,
    val tripId: Long,
)

data class ExpenseHubUiState(
    val selectedTab: ExpenseHubTab = ExpenseHubTab.TRACKER,
    val trips: List<Trip> = emptyList(),
    val selectedTrip: Trip? = null,
    val expenses: List<TripExpense> = emptyList(),
    val allHistory: List<ExpenseHistoryEntry> = emptyList(),
    val splitSummary: TripSplitSummary? = null,
    val defaultMeName: String = "Me",
    val showExpenseSheet: Boolean = false,
    val editingExpense: TripExpense? = null,
    val expenseError: String? = null,
    val quickAddTitle: String = "",
    val quickAddCategory: TripExpenseCategory = TripExpenseCategory.FOOD,
)

private data class ExpenseHubLocalState(
    val selectedTab: ExpenseHubTab = ExpenseHubTab.TRACKER,
    val selectedTripId: Long? = null,
    val showExpenseSheet: Boolean = false,
    val editingExpense: TripExpense? = null,
    val expenseError: String? = null,
    val quickAddTitle: String = "",
    val quickAddCategory: TripExpenseCategory = TripExpenseCategory.FOOD,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExpenseHubViewModel @Inject constructor(
    private val getTripsUseCase: GetTripsUseCase,
    getTripExpensesUseCase: GetTripExpensesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val addTripUseCase: AddTripUseCase,
    private val updateTripUseCase: UpdateTripUseCase,
    private val addTripExpenseUseCase: AddTripExpenseUseCase,
    private val editTripExpenseUseCase: EditTripExpenseUseCase,
    private val deleteTripExpenseUseCase: DeleteTripExpenseUseCase,
    private val tripSplitCalculator: TripSplitCalculator,
) : ViewModel() {

    private val local = MutableStateFlow(ExpenseHubLocalState())

    private val selectedTripFlow = combine(
        getTripsUseCase.observeAll(),
        local,
    ) { trips, st ->
        val active = trips.firstOrNull { it.id == st.selectedTripId } ?: trips.firstOrNull()
        trips to active
    }

    private val expensesFlow = selectedTripFlow.flatMapLatest { (_, activeTrip) ->
        if (activeTrip == null) flowOf(emptyList()) else getTripExpensesUseCase(activeTrip.id)
    }

    private val allHistoryFlow = getTripsUseCase.observeAll().flatMapLatest { trips ->
        if (trips.isEmpty()) {
            flowOf(emptyList())
        } else {
            val tripFlows = trips.map { trip ->
                getTripExpensesUseCase(trip.id).let { flow ->
                    combine(flowOf(trip), flow) { t, list ->
                        list.map { exp ->
                            ExpenseHistoryEntry(
                                expense = exp,
                                tripTitle = t.title,
                                tripId = t.id,
                            )
                        }
                    }
                }
            }
            combine(tripFlows) { arrays ->
                arrays.flatMap { it }
                    .sortedWith(
                        compareByDescending<ExpenseHistoryEntry> { it.expense.expenseDateEpochDay }
                            .thenByDescending { it.expense.id },
                    )
            }
        }
    }

    val uiState: StateFlow<ExpenseHubUiState> = combine(
        selectedTripFlow,
        expensesFlow,
        allHistoryFlow,
        getUserPreferencesUseCase(),
        local,
    ) { (trips, activeTrip), expenses, history, prefs, st ->
        val summary = activeTrip?.let { tripSplitCalculator.calculate(it, expenses) }
        val meName = prefs.currentUserName.ifBlank { prefs.defaultAuthorName }.ifBlank { "Me" }
        ExpenseHubUiState(
            selectedTab = st.selectedTab,
            trips = trips,
            selectedTrip = activeTrip,
            expenses = expenses,
            allHistory = history,
            splitSummary = summary,
            defaultMeName = meName,
            showExpenseSheet = st.showExpenseSheet,
            editingExpense = st.editingExpense,
            expenseError = st.expenseError,
            quickAddTitle = st.quickAddTitle,
            quickAddCategory = st.quickAddCategory,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseHubUiState(),
    )

    fun onSelectTab(tab: ExpenseHubTab) {
        local.update { it.copy(selectedTab = tab) }
    }

    fun onSelectTrip(tripId: Long) {
        local.update { it.copy(selectedTripId = tripId) }
    }

    fun onCreateQuickWallet(
        initialTitle: String = "",
        initialCategory: TripExpenseCategory = TripExpenseCategory.FOOD,
    ) {
        viewModelScope.launch {
            val me = uiState.value.defaultMeName
            addTripUseCase(
                title = "Cambodia Trip Budget",
                days = 3,
                provinceId = 11L,
                startDateEpochDay = TripDateFormatter.todayEpochDay(),
                peopleCount = 1,
                roomsCount = 1,
                budgetUsd = 200.0,
                members = listOf(me),
            ).onSuccess { newId ->
                local.update {
                    it.copy(
                        selectedTripId = newId,
                        showExpenseSheet = true,
                        editingExpense = null,
                        expenseError = null,
                        quickAddTitle = initialTitle,
                        quickAddCategory = initialCategory,
                    )
                }
            }
        }
    }

    fun onOpenAddExpense() {
        if (uiState.value.selectedTrip == null) {
            onCreateQuickWallet()
            return
        }
        local.update {
            it.copy(
                showExpenseSheet = true,
                editingExpense = null,
                expenseError = null,
                quickAddTitle = "",
                quickAddCategory = TripExpenseCategory.FOOD,
            )
        }
    }

    fun onOpenAddExpenseWithShortcut(label: String, category: TripExpenseCategory) {
        if (uiState.value.selectedTrip == null) {
            onCreateQuickWallet(initialTitle = label, initialCategory = category)
            return
        }
        local.update {
            it.copy(
                showExpenseSheet = true,
                editingExpense = null,
                expenseError = null,
                quickAddTitle = label,
                quickAddCategory = category,
            )
        }
    }

    /**
     * Used by the quick-add expense shortcut so we wait for the initial DB emission
     * before deciding whether to create a quick wallet on cold start.
     */
    fun onRequestQuickAddExpense() {
        local.update { it.copy(selectedTab = ExpenseHubTab.TRACKER) }
        viewModelScope.launch {
            val trips = getTripsUseCase.observeAll().first()
            if (trips.isEmpty()) {
                onCreateQuickWallet()
            } else {
                local.update { st ->
                    val targetTripId = trips.firstOrNull { it.id == st.selectedTripId }?.id ?: trips.first().id
                    st.copy(
                        selectedTripId = targetTripId,
                        showExpenseSheet = true,
                        editingExpense = null,
                        expenseError = null,
                        quickAddTitle = "",
                        quickAddCategory = TripExpenseCategory.FOOD,
                    )
                }
            }
        }
    }

    fun onOpenEditExpense(expense: TripExpense) {
        local.update {
            it.copy(
                showExpenseSheet = true,
                editingExpense = expense,
                expenseError = null,
                quickAddTitle = "",
                quickAddCategory = expense.category,
            )
        }
    }

    fun onDismissExpenseSheet() {
        local.update {
            it.copy(
                showExpenseSheet = false,
                editingExpense = null,
                expenseError = null,
                quickAddTitle = "",
                quickAddCategory = TripExpenseCategory.FOOD,
            )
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
        val trip = uiState.value.selectedTrip ?: return
        val editing = local.value.editingExpense
        viewModelScope.launch {
            val result = if (editing == null) {
                addTripExpenseUseCase(
                    tripId = trip.id,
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
                local.update { it.copy(showExpenseSheet = false, editingExpense = null, expenseError = null) }
            }.onFailure { err ->
                local.update { it.copy(expenseError = err.message ?: "Invalid expense") }
            }
        }
    }

    fun onDeleteExpense(expenseId: Long) {
        viewModelScope.launch { deleteTripExpenseUseCase(expenseId) }
    }

    fun onUpdateBudget(budgetUsd: Double) {
        val trip = uiState.value.selectedTrip ?: return
        viewModelScope.launch {
            updateTripUseCase(trip.copy(budgetUsd = budgetUsd.coerceAtLeast(0.0)))
        }
    }

    fun onAddMember(rawName: String) {
        val trip = uiState.value.selectedTrip ?: return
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
                ),
            )
        }
    }

    fun onToggleMemberSettled(member: String) {
        val trip = uiState.value.selectedTrip ?: return
        val updated = if (member in trip.settledMembers) {
            trip.settledMembers - member
        } else {
            trip.settledMembers + member
        }
        viewModelScope.launch { updateTripUseCase(trip.copy(settledMembers = updated)) }
    }

    fun buildShareSummaryText(): String? {
        val trip = uiState.value.selectedTrip ?: return null
        val summary = uiState.value.splitSummary ?: return null
        return tripSplitCalculator.formatShareText(trip, summary, uiState.value.expenses)
    }
}
