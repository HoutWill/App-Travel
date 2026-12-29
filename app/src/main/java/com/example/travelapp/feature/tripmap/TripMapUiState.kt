package com.example.travelapp.feature.tripmap

import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripStop

data class TripMapUiState(
    val trip: Trip? = null,
    val selectedDay: Int = 1,
    val allStops: List<TripStop> = emptyList(),
    val selectedStopId: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showKhrPrimary: Boolean = false,
) {
    val dayStops: List<TripStop>
        get() = allStops.filter { it.dayNumber == selectedDay && it.place != null }

    val selectedStop: TripStop?
        get() = dayStops.firstOrNull { it.id == selectedStopId }
}
