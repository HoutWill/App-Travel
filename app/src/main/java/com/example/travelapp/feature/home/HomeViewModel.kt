package com.example.travelapp.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.GetRecommendedPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    getPlacesUseCase: GetPlacesUseCase,
    getRecommendedPlacesUseCase: GetRecommendedPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        getPlacesUseCase.observeAll(),
        getPlacesUseCase.observeProvinces(),
        getUserPreferencesUseCase(),
    ) { allPlaces, provinces, prefs ->
        HomeUiState(
            isLoading = false,
            travelerMode = prefs.travelerMode,
            userRole = prefs.userRole,
            showKhrPrimary = prefs.showKhrPrimary,
            totalPlaces = allPlaces.size,
            totalProvinces = provinces.size,
            currentUserName = prefs.currentUserName.takeIf { prefs.isSignedIn },
            topPicks = getRecommendedPlacesUseCase.forYou(allPlaces, prefs.travelerMode, limit = 6),
            provinces = provinces,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun onTravelerModeChange(mode: TravelerMode) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setTravelerMode(mode)
        }
    }
}
