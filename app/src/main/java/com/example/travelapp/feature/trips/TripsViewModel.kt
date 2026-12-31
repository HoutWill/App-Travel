package com.example.travelapp.feature.trips

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.travelapp.R
import com.example.travelapp.core.common.TripDateFormatter
import com.example.travelapp.core.designsystem.component.HeroTripSlide
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.trip.AddTripStopUseCase
import com.example.travelapp.domain.usecase.trip.AddTripUseCase
import com.example.travelapp.domain.usecase.trip.DeleteTripUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StarterTripTemplate(
    val id: String,
    val title: String,
    val provinceName: String,
    val subtitle: String,
    val tag: String,
    val days: Int,
    val provinceId: Long,
    val budgetUsd: Double,
    @param:DrawableRes val coverRes: Int,
    val stopsByDay: List<Pair<Int, Long>>,
) {
    fun toHeroSlide(): HeroTripSlide = HeroTripSlide(
        id = id,
        kicker = provinceName,
        title = title,
        subtitle = subtitle,
        badgeText = "${days}d  $${budgetUsd.toInt()}",
        imageRes = coverRes,
    )
}

val CAMBODIA_STARTER_TRIPS = listOf(
    StarterTripTemplate(
        id = "khnang_phsa",
        title = "Khnang Phsa Cloud Trek",
        provinceName = "Kampong Speu",
        subtitle = "Misty sea of clouds, pine plateau & highland ridge",
        tag = "Highland",
        days = 2,
        provinceId = 11L,
        budgetUsd = 140.0,
        coverRes = R.drawable.mountain_khnang_phsa,
        stopsByDay = listOf(1 to 21L, 1 to 23L, 2 to 22L),
    ),
    StarterTripTemplate(
        id = "koh_rong",
        title = "Koh Rong Island Escape",
        provinceName = "Sihanoukville",
        subtitle = "Turquoise bays, white sand beaches & glowing nights",
        tag = "Islands",
        days = 3,
        provinceId = 3L,
        budgetUsd = 210.0,
        coverRes = R.drawable.beach_koh_rong,
        stopsByDay = listOf(1 to 11L, 2 to 12L),
    ),
    StarterTripTemplate(
        id = "siem_reap",
        title = "Siem Reap Temple Circuit",
        provinceName = "Siem Reap",
        subtitle = "Angkor sunrise, jungle ruins, mountain waterfall & night market",
        tag = "Heritage",
        days = 3,
        provinceId = 1L,
        budgetUsd = 220.0,
        coverRes = R.drawable.temple_angkor_wat,
        stopsByDay = listOf(1 to 1L, 1 to 2L, 1 to 6L, 2 to 3L, 2 to 4L, 3 to 5L),
    ),
    StarterTripTemplate(
        id = "kampot_kep",
        title = "Kampot & Kep Coast Loop",
        provinceName = "Kampot",
        subtitle = "Bokor mountain roads, organic pepper farms & fresh crab",
        tag = "Coast",
        days = 3,
        provinceId = 4L,
        budgetUsd = 165.0,
        coverRes = R.drawable.mountain_bokor_park,
        stopsByDay = listOf(1 to 13L, 1 to 14L, 2 to 15L, 3 to 16L),
    ),
    StarterTripTemplate(
        id = "cardamom_eco",
        title = "Cardamom Jungle & Falls",
        provinceName = "Koh Kong",
        subtitle = "Rainforest eco-trails, Tatai waterfall & mangrove walkways",
        tag = "Eco-Trail",
        days = 3,
        provinceId = 12L,
        budgetUsd = 175.0,
        coverRes = R.drawable.nature_peam_krasop,
        stopsByDay = listOf(1 to 24L, 2 to 25L, 3 to 26L),
    ),
    StarterTripTemplate(
        id = "mondulkiri_highlands",
        title = "Mondulkiri Highlands",
        provinceName = "Mondulkiri",
        subtitle = "Cool rolling hills, Bou Sra waterfall & river dolphins",
        tag = "Nature",
        days = 3,
        provinceId = 7L,
        budgetUsd = 185.0,
        coverRes = R.drawable.waterfall_bou_sra,
        stopsByDay = listOf(1 to 18L, 2 to 19L),
    ),
    StarterTripTemplate(
        id = "phnom_penh_city",
        title = "Phnom Penh Heritage & Food",
        provinceName = "Phnom Penh",
        subtitle = "Royal Palace, museums, riverside cafés & Central Market",
        tag = "City",
        days = 2,
        provinceId = 2L,
        budgetUsd = 120.0,
        coverRes = R.drawable.culture_royal_palace,
        stopsByDay = listOf(1 to 7L, 1 to 8L, 2 to 9L, 2 to 10L),
    ),
    StarterTripTemplate(
        id = "ratanakiri_crater",
        title = "Ratanakiri Crater Adventure",
        provinceName = "Ratanakiri",
        subtitle = "Volcanic Yeak Laom emerald lake & northeastern trails",
        tag = "Wild North",
        days = 3,
        provinceId = 9L,
        budgetUsd = 170.0,
        coverRes = R.drawable.lake_yeak_laom,
        stopsByDay = listOf(1 to 20L, 2 to 18L),
    ),
    StarterTripTemplate(
        id = "koh_kong_krao",
        title = "Koh Kong Krao Island Escape",
        provinceName = "Koh Kong",
        subtitle = "Untouched beaches, fishing village & Srae Ambel estuary",
        tag = "Eco-Island",
        days = 2,
        provinceId = 12L,
        budgetUsd = 99.0,
        coverRes = R.drawable.beach_koh_kong_island_2,
        stopsByDay = listOf(1 to 30L, 2 to 27L, 2 to 29L),
    ),
    StarterTripTemplate(
        id = "stung_popok_camp",
        title = "Stung Popok River Camp",
        provinceName = "Koh Kong",
        subtitle = "Misty Cardamom river camping & Nesat beach sunset",
        tag = "Camping",
        days = 2,
        provinceId = 12L,
        budgetUsd = 85.0,
        coverRes = R.drawable.river_sdeng_popol_2,
        stopsByDay = listOf(1 to 28L, 2 to 27L),
    ),
)

private data class TripsDialogState(
    val showAddDialog: Boolean = false,
    val tripToDelete: Trip? = null,
    val error: String? = null,
    val createdTripId: Long? = null,
)

@HiltViewModel
class TripsViewModel @Inject constructor(
    getTripsUseCase: GetTripsUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val getPlacesUseCase: GetPlacesUseCase,
    private val addTripUseCase: AddTripUseCase,
    private val deleteTripUseCase: DeleteTripUseCase,
    private val addTripStopUseCase: AddTripStopUseCase,
) : ViewModel() {

    private val dialogState = MutableStateFlow(TripsDialogState())

    val uiState: StateFlow<TripsUiState> = combine(
        getTripsUseCase.observeAll(),
        getUserPreferencesUseCase(),
        dialogState,
    ) { trips, prefs, dialogs ->
        TripsUiState(
            trips = trips,
            autoSlideHero = prefs.autoSlideHero,
            showAddDialog = dialogs.showAddDialog,
            tripToDelete = dialogs.tripToDelete,
            error = dialogs.error,
            createdTripId = dialogs.createdTripId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripsUiState(),
    )

    fun onOpenAddDialog() {
        dialogState.update { it.copy(showAddDialog = true, error = null) }
    }

    fun onDismissAddDialog() {
        dialogState.update { it.copy(showAddDialog = false, error = null) }
    }

    fun onCreateTrip(title: String, days: Int) {
        viewModelScope.launch {
            addTripUseCase(title, days)
                .onSuccess { newId ->
                    dialogState.update { it.copy(showAddDialog = false, error = null, createdTripId = newId) }
                }
                .onFailure { err ->
                    dialogState.update { it.copy(error = err.message) }
                }
        }
    }

    fun onCreateStarterTrip(template: StarterTripTemplate = CAMBODIA_STARTER_TRIPS.first()) {
        viewModelScope.launch {
            val validIds = getPlacesUseCase.observeAll().first().map { it.id }.toSet()
            addTripUseCase(
                title = template.title,
                days = template.days,
                provinceId = template.provinceId,
                startDateEpochDay = TripDateFormatter.todayEpochDay(),
                peopleCount = 2,
                roomsCount = 1,
                budgetUsd = template.budgetUsd,
            ).onSuccess { tripId ->
                template.stopsByDay.forEach { (day, placeId) ->
                    if (placeId in validIds) {
                        addTripStopUseCase(tripId, placeId, day)
                    }
                }
                dialogState.update { it.copy(createdTripId = tripId) }
            }
        }
    }

    fun onCreatedNavigated() {
        dialogState.update { it.copy(createdTripId = null) }
    }

    fun onRequestDelete(trip: Trip) {
        dialogState.update { it.copy(tripToDelete = trip) }
    }

    fun onDismissDelete() {
        dialogState.update { it.copy(tripToDelete = null) }
    }

    fun onConfirmDelete() {
        val target = dialogState.value.tripToDelete ?: return
        viewModelScope.launch {
            deleteTripUseCase(target.id)
            dialogState.update { it.copy(tripToDelete = null) }
        }
    }
}
