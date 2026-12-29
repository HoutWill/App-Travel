package com.example.travelapp.feature.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.ExploreRoute
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.GetRecommendedPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getPlacesUseCase: GetPlacesUseCase,
    private val getRecommendedPlacesUseCase: GetRecommendedPlacesUseCase,
    private val toggleFavoritePlaceUseCase: ToggleFavoritePlaceUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
) : ViewModel() {

    private val initialRoute = runCatching { savedStateHandle.toRoute<ExploreRoute>() }
        .getOrNull()

    private val criteriaFlow = MutableStateFlow(
        PlaceFilterCriteria(
            category = initialRoute?.initialCategory?.let { PlaceCategory.fromName(it) },
            provinceId = initialRoute?.initialProvinceId,
        )
    )
    private val filterSheetOpenFlow = MutableStateFlow(false)

    val uiState: StateFlow<ExploreUiState> = combine(
        getPlacesUseCase.observeAll(),
        getPlacesUseCase.observeProvinces(),
        getUserPreferencesUseCase(),
        criteriaFlow,
        filterSheetOpenFlow,
    ) { allPlaces, provinces, prefs, criteria, sheetOpen ->
        val filtered = getPlacesUseCase.filter(allPlaces, criteria, prefs.travelerMode)
        val recommended = getRecommendedPlacesUseCase.forYou(allPlaces, prefs.travelerMode, limit = 6)
        ExploreUiState(
            isLoading = false,
            travelerMode = prefs.travelerMode,
            userRole = prefs.userRole,
            showKhrPrimary = prefs.showKhrPrimary,
            currentUserName = prefs.currentUserName.takeIf { prefs.isSignedIn },
            savedCount = allPlaces.count { it.isFavorite },
            criteria = criteria,
            provinces = provinces,
            allPlaces = allPlaces,
            recommendedPlaces = recommended,
            places = filtered,
            isFilterSheetOpen = sheetOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExploreUiState(),
    )

    fun onQueryChange(query: String) {
        criteriaFlow.update { it.copy(query = query) }
    }

    fun onCategorySelect(category: PlaceCategory?) {
        criteriaFlow.update { it.copy(category = category) }
    }

    fun onSortSelect(sort: PlaceSortOption) {
        criteriaFlow.update { it.copy(sortBy = sort) }
    }

    fun onPriceFilterSelect(priceFilter: PriceFilter) {
        criteriaFlow.update { it.copy(priceFilter = priceFilter) }
    }

    fun onProvinceSelect(provinceId: Long?) {
        criteriaFlow.update { it.copy(provinceId = provinceId) }
    }

    fun onMinRatingSelect(minRating: Double?) {
        criteriaFlow.update { it.copy(minRating = minRating) }
    }

    fun countMatching(draft: PlaceFilterCriteria): Int {
        val current = uiState.value
        return getPlacesUseCase.filter(current.allPlaces, draft, current.travelerMode).size
    }

    fun onApplyFilters(criteria: PlaceFilterCriteria) {
        criteriaFlow.value = criteria
        filterSheetOpenFlow.value = false
    }

    fun onClearFilters() {
        criteriaFlow.value = PlaceFilterCriteria()
        filterSheetOpenFlow.value = false
    }

    fun onOpenFilterSheet() {
        filterSheetOpenFlow.value = true
    }

    fun onDismissFilterSheet() {
        filterSheetOpenFlow.value = false
    }

    fun onTravelerModeChange(mode: TravelerMode) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setTravelerMode(mode)
        }
    }

    fun onToggleFavorite(placeId: Long, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            toggleFavoritePlaceUseCase(placeId, isCurrentlyFavorite)
        }
    }
}
