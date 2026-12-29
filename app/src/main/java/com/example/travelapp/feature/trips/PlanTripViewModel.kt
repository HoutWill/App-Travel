package com.example.travelapp.feature.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.AddTripStopUseCase
import com.example.travelapp.domain.usecase.trip.AddTripUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PlanTripUiState(
    val provinces: List<Province> = emptyList(),
    val allPlaces: List<Place> = emptyList(),
    val defaultMeName: String = "Me",
    val isSaving: Boolean = false,
    val error: String? = null,
    val createdTripId: Long? = null,
)

@HiltViewModel
class PlanTripViewModel @Inject constructor(
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val addTripUseCase: AddTripUseCase,
    private val addTripStopUseCase: AddTripStopUseCase,
) : ViewModel() {

    private val savingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val createdIdFlow = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<PlanTripUiState> = combine(
        getPlacesUseCase.observeProvinces(),
        getPlacesUseCase.observeAll(),
        getUserPreferencesUseCase(),
        savingFlow,
        combine(errorFlow, createdIdFlow) { err, id -> err to id },
    ) { provinces, places, prefs, saving, (error, createdId) ->
        val meName = prefs.currentUserName.ifBlank { prefs.defaultAuthorName }.ifBlank { "Me" }
        PlanTripUiState(
            provinces = provinces,
            allPlaces = places,
            defaultMeName = meName,
            isSaving = saving,
            error = error,
            createdTripId = createdId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlanTripUiState(),
    )

    fun onCreateTrip(
        title: String,
        provinceId: Long?,
        startDateEpochDay: Long?,
        days: Int,
        peopleCount: Int,
        roomsCount: Int,
        budgetUsd: Double,
        members: List<String>,
        autoSeedTopStops: Boolean,
    ) {
        if (savingFlow.value) return
        viewModelScope.launch {
            savingFlow.value = true
            errorFlow.value = null
            addTripUseCase(
                title = title,
                days = days,
                provinceId = provinceId,
                startDateEpochDay = startDateEpochDay,
                peopleCount = peopleCount,
                roomsCount = roomsCount,
                budgetUsd = budgetUsd,
                members = members,
            ).onSuccess { newTripId ->
                if (autoSeedTopStops && provinceId != null) {
                    val topInProvince = uiState.value.allPlaces
                        .filter { it.provinceId == provinceId }
                        .sortedByDescending { it.averageRating }
                        .take((days * 2).coerceAtMost(4))
                    topInProvince.forEachIndexed { index, place ->
                        val day = ((index / 2) + 1).coerceAtMost(days)
                        addTripStopUseCase(newTripId, place.id, day)
                    }
                }
                createdIdFlow.value = newTripId
            }.onFailure { err ->
                errorFlow.value = err.message ?: "Could not create trip"
            }
            savingFlow.value = false
        }
    }

    fun onCreatedNavigated() {
        createdIdFlow.value = null
    }
}
