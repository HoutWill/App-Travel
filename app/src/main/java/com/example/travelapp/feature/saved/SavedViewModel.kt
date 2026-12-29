package com.example.travelapp.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole
import com.example.travelapp.domain.usecase.place.DeletePlaceUseCase
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SavedViewModel @Inject constructor(
    getPlacesUseCase: GetPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
    private val toggleFavoritePlaceUseCase: ToggleFavoritePlaceUseCase,
    private val deletePlaceUseCase: DeletePlaceUseCase,
) : ViewModel() {

    private val tabFlow = MutableStateFlow(SavedTab.FAVORITES)
    private val placeToDeleteFlow = MutableStateFlow<Place?>(null)

    val uiState: StateFlow<SavedUiState> = combine(
        getPlacesUseCase.observeAll(),
        getUserPreferencesUseCase(),
        tabFlow,
        placeToDeleteFlow,
    ) { allPlaces, prefs, tab, deleteTarget ->
        val effectiveTab = if (prefs.userRole.isAdmin) tab else SavedTab.FAVORITES
        SavedUiState(
            selectedTab = effectiveTab,
            favorites = allPlaces.filter { it.isFavorite },
            allPlaces = allPlaces,
            travelerMode = prefs.travelerMode,
            themeMode = prefs.themeMode,
            userRole = prefs.userRole,
            showKhrPrimary = prefs.showKhrPrimary,
            currentUserName = prefs.currentUserName.takeIf { prefs.isSignedIn },
            defaultAuthorName = prefs.defaultAuthorName,
            placeToDelete = deleteTarget,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedUiState(),
    )

    fun onTabSelect(tab: SavedTab) {
        tabFlow.value = tab
    }

    fun onToggleFavorite(placeId: Long, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            toggleFavoritePlaceUseCase(placeId, isCurrentlyFavorite)
        }
    }

    fun onRequestDelete(place: Place) {
        placeToDeleteFlow.value = place
    }

    fun onDismissDelete() {
        placeToDeleteFlow.value = null
    }

    fun onConfirmDelete() {
        val target = placeToDeleteFlow.value ?: return
        viewModelScope.launch {
            deletePlaceUseCase(target.id)
            placeToDeleteFlow.value = null
        }
    }

    fun onTravelerModeChange(mode: TravelerMode) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setTravelerMode(mode)
        }
    }

    fun onThemeModeChange(mode: ThemeMode) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setThemeMode(mode)
        }
    }

    fun onUserRoleChange(role: UserRole) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setUserRole(role)
            if (!role.isAdmin) {
                tabFlow.value = SavedTab.FAVORITES
            }
        }
    }

    fun onCurrencyChange(showKhr: Boolean) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setShowKhrPrimary(showKhr)
        }
    }

    fun onDefaultAuthorChange(name: String) {
        viewModelScope.launch {
            updateUserPreferencesUseCase.setDefaultAuthorName(name)
        }
    }
}
