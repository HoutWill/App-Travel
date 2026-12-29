package com.example.travelapp.feature.tripmap

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.TripMapRoute
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TripMapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getTripsUseCase: GetTripsUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<TripMapRoute>()
    private val selectedDayFlow = MutableStateFlow(route.dayNumber.coerceAtLeast(1))
    private val selectedStopIdFlow = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<TripMapUiState> = combine(
        getTripsUseCase.observeTrip(route.tripId),
        getTripsUseCase.observeStops(route.tripId),
        getUserPreferencesUseCase(),
        selectedDayFlow,
        selectedStopIdFlow,
    ) { trip, stops, prefs, day, stopId ->
        val safeDay = trip?.let { day.coerceIn(1, it.days) } ?: 1
        TripMapUiState(
            trip = trip,
            selectedDay = safeDay,
            allStops = stops,
            selectedStopId = stopId,
            themeMode = prefs.themeMode,
            showKhrPrimary = prefs.showKhrPrimary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripMapUiState(selectedDay = route.dayNumber.coerceAtLeast(1)),
    )

    fun onSelectDay(day: Int) {
        selectedDayFlow.value = day
        selectedStopIdFlow.value = null
    }

    fun onSelectStop(stopId: Long?) {
        selectedStopIdFlow.value = stopId
    }
}
