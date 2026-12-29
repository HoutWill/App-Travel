package com.example.travelapp.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CalendarUiState(
    val trips: List<Trip> = emptyList(),
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    getTripsUseCase: GetTripsUseCase,
) : ViewModel() {

    val uiState: StateFlow<CalendarUiState> = getTripsUseCase.observeAll()
        .map { CalendarUiState(trips = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState(),
        )
}
