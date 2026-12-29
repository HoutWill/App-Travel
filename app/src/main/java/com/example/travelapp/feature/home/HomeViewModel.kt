package com.example.travelapp.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.GetRecommendedPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    getPlacesUseCase: GetPlacesUseCase,
    getRecommendedPlacesUseCase: GetRecommendedPlacesUseCase,
    getTripsUseCase: GetTripsUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
    private val toggleFavoritePlaceUseCase: ToggleFavoritePlaceUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        getPlacesUseCase.observeAll(),
        getPlacesUseCase.observeProvinces(),
        getTripsUseCase.observeAll(),
        getUserPreferencesUseCase(),
    ) { allPlaces, provinces, trips, prefs ->
        val seasonal = buildSeasonalPicks(allPlaces)
        HomeUiState(
            isLoading = false,
            travelerMode = prefs.travelerMode,
            userRole = prefs.userRole,
            showKhrPrimary = prefs.showKhrPrimary,
            autoSlideHero = prefs.autoSlideHero,
            savedCount = allPlaces.count { it.isFavorite },
            totalPlaces = allPlaces.size,
            totalProvinces = provinces.size,
            currentUserName = prefs.currentUserName.takeIf { prefs.isSignedIn },
            activeTrip = pickActiveTrip(trips),
            allPlaces = allPlaces,
            topPicks = getRecommendedPlacesUseCase.forYou(allPlaces, prefs.travelerMode, limit = 6),
            seasonalTitle = seasonal.title,
            seasonalSubtitle = seasonal.subtitle,
            seasonalPicks = seasonal.places,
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

    fun onToggleFavorite(placeId: Long, isCurrentlyFavorite: Boolean) {
        viewModelScope.launch {
            toggleFavoritePlaceUseCase(placeId, isCurrentlyFavorite)
        }
    }

    private fun pickActiveTrip(trips: List<Trip>): Trip? {
        if (trips.isEmpty()) return null
        val today = TripDateFormatter.todayEpochDay()
        val upcomingOrActive = trips
            .filter { t ->
                val start = t.startDateEpochDay ?: return@filter false
                val end = start + (t.days - 1).coerceAtLeast(0)
                end >= today
            }
            .minByOrNull { it.startDateEpochDay ?: Long.MAX_VALUE }
        return upcomingOrActive ?: trips.maxByOrNull { it.createdAt }
    }

    private data class SeasonalBundle(
        val title: String,
        val subtitle: String,
        val places: List<Place>,
    )

    private fun buildSeasonalPicks(allPlaces: List<Place>): SeasonalBundle {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1 // 1..12
        val monthName = SimpleDateFormat("MMMM", Locale.US).format(cal.time)

        val (subtitle, preferredIds) = when (month) {
            11, 12, 1, 2 -> "Cool dry skies for islands, ridges & Angkor" to listOf(11L, 12L, 21L, 1L, 13L, 16L)
            3, 4, 5 -> "Cool off at waterfalls, crater lakes & hills" to listOf(18L, 25L, 20L, 5L, 13L, 11L)
            else -> "Lush green hills, waterfalls & quiet temples" to listOf(21L, 23L, 24L, 3L, 18L, 19L)
        }

        val byId = allPlaces.associateBy { it.id }
        val picks = preferredIds.mapNotNull { byId[it] }
        return SeasonalBundle(
            title = "Best in $monthName",
            subtitle = subtitle,
            places = picks.ifEmpty { allPlaces.sortedByDescending { it.averageRating }.take(5) },
        )
    }
}
