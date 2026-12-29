package com.example.travelapp.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class MapFilterSelection(
    val query: String = "",
    val savedOnly: Boolean = false,
    val category: PlaceCategory? = null,
    val provinceId: Long? = null,
    val selectedPlaceId: Long? = null,
    val pendingAddPoint: MapPinPoint? = null,
)

@HiltViewModel
class MapViewModel @Inject constructor(
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val toggleFavoritePlaceUseCase: ToggleFavoritePlaceUseCase,
) : ViewModel() {

    private val selectionFlow = MutableStateFlow(MapFilterSelection())

    val uiState: StateFlow<MapUiState> = combine(
        getPlacesUseCase.observeAll(),
        getPlacesUseCase.observeProvinces(),
        getUserPreferencesUseCase(),
        selectionFlow,
    ) { allPlaces, provinces, prefs, selection ->
        val q = selection.query.trim().lowercase()
        val selectedProvince: Province? = selection.provinceId?.let { id ->
            provinces.firstOrNull { it.id == id }
        }
        val filtered = allPlaces.filter { place ->
            val catOk = selection.category == null || place.category == selection.category
            val provOk = selectedProvince == null || place.provinceId == selectedProvince.id
            val savedOk = !selection.savedOnly || place.isFavorite
            val queryOk = q.isBlank() ||
                place.name.lowercase().contains(q) ||
                (place.nameKm?.contains(q, ignoreCase = true) == true) ||
                place.provinceName.lowercase().contains(q) ||
                place.category.label.lowercase().contains(q)
            catOk && provOk && savedOk && queryOk
        }
        val suggestions = if (q.isNotBlank()) {
            allPlaces.filter { place ->
                place.name.lowercase().contains(q) ||
                    (place.nameKm?.contains(q, ignoreCase = true) == true) ||
                    place.provinceName.lowercase().contains(q)
            }.take(5)
        } else {
            emptyList()
        }
        val selectedPlace: Place? = allPlaces.firstOrNull { it.id == selection.selectedPlaceId }
        MapUiState(
            query = selection.query,
            savedOnly = selection.savedOnly,
            places = filtered,
            searchSuggestions = suggestions,
            provinces = provinces,
            selectedCategory = selection.category,
            selectedProvince = selectedProvince,
            selectedPlace = selectedPlace,
            pendingAddPoint = if (prefs.userRole.isAdmin) selection.pendingAddPoint else null,
            travelerMode = prefs.travelerMode,
            themeMode = prefs.themeMode,
            userRole = prefs.userRole,
            showKhrPrimary = prefs.showKhrPrimary,
            offlineMapCache = prefs.offlineMapCache,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState(),
    )

    fun onQueryChange(query: String) {
        selectionFlow.value = selectionFlow.value.copy(query = query)
    }

    fun onToggleSavedOnly() {
        selectionFlow.value = selectionFlow.value.copy(savedOnly = !selectionFlow.value.savedOnly)
    }

    fun onCategorySelect(category: PlaceCategory?) {
        selectionFlow.value = selectionFlow.value.copy(category = category)
    }

    fun onProvinceSelect(provinceId: Long?) {
        selectionFlow.value = selectionFlow.value.copy(
            provinceId = provinceId,
            selectedPlaceId = null,
        )
    }

    fun onSelectPlace(placeId: Long?) {
        selectionFlow.value = selectionFlow.value.copy(
            selectedPlaceId = placeId,
            pendingAddPoint = if (placeId != null) null else selectionFlow.value.pendingAddPoint,
        )
    }

    fun onJumpToPlace(place: Place) {
        selectionFlow.value = selectionFlow.value.copy(
            query = "",
            selectedPlaceId = place.id,
            pendingAddPoint = null,
        )
    }

    fun onLongPressMap(latitude: Double, longitude: Double) {
        selectionFlow.value = selectionFlow.value.copy(
            selectedPlaceId = null,
            pendingAddPoint = MapPinPoint(latitude, longitude),
        )
    }

    fun onDismissPendingPoint() {
        selectionFlow.value = selectionFlow.value.copy(pendingAddPoint = null)
    }

    fun onToggleFavorite(placeId: Long, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            toggleFavoritePlaceUseCase(placeId, isCurrentlyFavorite)
        }
    }
}
