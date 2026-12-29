package com.example.travelapp.feature.placedetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.travelapp.core.navigation.PlaceDetailRoute
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.usecase.place.DeletePlaceUseCase
import com.example.travelapp.domain.usecase.place.GetPlaceDetailUseCase
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.GetRecommendedPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import com.example.travelapp.domain.usecase.review.AddReviewUseCase
import com.example.travelapp.domain.usecase.review.DeleteReviewUseCase
import com.example.travelapp.domain.usecase.review.EditReviewUseCase
import com.example.travelapp.domain.usecase.trip.AddTripStopUseCase
import com.example.travelapp.domain.usecase.trip.AddTripUseCase
import com.example.travelapp.domain.usecase.trip.GetTripsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class PlaceDetailDialogState(
    val showAddReviewSheet: Boolean = false,
    val showPickTripSheet: Boolean = false,
    val reviewToEdit: Review? = null,
    val reviewToDelete: Review? = null,
    val showDeletePlaceDialog: Boolean = false,
    val reviewError: String? = null,
    val statusMessage: String? = null,
    val isDeleted: Boolean = false,
)

private data class PlaceDetailContent(
    val place: Place?,
    val reviews: List<Review>,
    val allPlaces: List<Place>,
    val trips: List<Trip>,
    val prefs: UserPreferences,
)

@HiltViewModel
class PlaceDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getPlaceDetailUseCase: GetPlaceDetailUseCase,
    getPlacesUseCase: GetPlacesUseCase,
    getRecommendedPlacesUseCase: GetRecommendedPlacesUseCase,
    getUserPreferencesUseCase: GetUserPreferencesUseCase,
    getTripsUseCase: GetTripsUseCase,
    private val updateUserPreferencesUseCase: UpdateUserPreferencesUseCase,
    private val toggleFavoritePlaceUseCase: ToggleFavoritePlaceUseCase,
    private val deletePlaceUseCase: DeletePlaceUseCase,
    private val addReviewUseCase: AddReviewUseCase,
    private val editReviewUseCase: EditReviewUseCase,
    private val deleteReviewUseCase: DeleteReviewUseCase,
    private val addTripUseCase: AddTripUseCase,
    private val addTripStopUseCase: AddTripStopUseCase,
) : ViewModel() {

    private val placeId: Long = savedStateHandle.toRoute<PlaceDetailRoute>().placeId
    private val dialogState = MutableStateFlow(PlaceDetailDialogState())

    private val contentFlow = combine(
        getPlaceDetailUseCase.observePlace(placeId),
        getPlaceDetailUseCase.observeReviews(placeId),
        getPlacesUseCase.observeAll(),
        getTripsUseCase.observeAll(),
        getUserPreferencesUseCase(),
    ) { place, reviews, allPlaces, trips, prefs ->
        PlaceDetailContent(place, reviews, allPlaces, trips, prefs)
    }

    val uiState: StateFlow<PlaceDetailUiState> = combine(
        contentFlow,
        dialogState,
    ) { content, dialogs ->
        val similar = if (content.place != null) {
            getRecommendedPlacesUseCase.similarTo(
                content.place,
                content.allPlaces,
                content.prefs.travelerMode,
                limit = 4,
            )
        } else {
            emptyList()
        }
        PlaceDetailUiState(
            isLoading = false,
            place = content.place,
            reviews = content.reviews,
            similarPlaces = similar,
            trips = content.trips,
            travelerMode = content.prefs.travelerMode,
            userRole = content.prefs.userRole,
            showKhrPrimary = content.prefs.showKhrPrimary,
            showKhmerNames = content.prefs.showKhmerNames,
            defaultAuthorName = content.prefs.defaultAuthorName,
            showAddReviewSheet = dialogs.showAddReviewSheet,
            showPickTripSheet = dialogs.showPickTripSheet,
            reviewToEdit = dialogs.reviewToEdit,
            reviewToDelete = dialogs.reviewToDelete,
            showDeletePlaceDialog = dialogs.showDeletePlaceDialog,
            reviewError = dialogs.reviewError,
            statusMessage = dialogs.statusMessage,
            isDeleted = dialogs.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlaceDetailUiState(),
    )

    fun onToggleFavorite() {
        val current = uiState.value.place ?: return
        viewModelScope.launch {
            toggleFavoritePlaceUseCase(current.id, current.isFavorite)
        }
    }

    // Add to Trip
    fun onOpenPickTrip() {
        dialogState.update { it.copy(showPickTripSheet = true) }
    }

    fun onDismissPickTrip() {
        dialogState.update { it.copy(showPickTripSheet = false) }
    }

    fun onAddToTrip(tripId: Long, tripTitle: String, dayNumber: Int) {
        viewModelScope.launch {
            addTripStopUseCase(tripId, placeId, dayNumber).onSuccess {
                dialogState.update {
                    it.copy(
                        showPickTripSheet = false,
                        statusMessage = "Added to $tripTitle Day $dayNumber",
                    )
                }
            }
        }
    }

    fun onCreateQuickTripAndAdd() {
        val place = uiState.value.place ?: return
        val title = "${place.provinceName} trip"
        viewModelScope.launch {
            addTripUseCase(title, days = 2).onSuccess { tripId ->
                addTripStopUseCase(tripId, place.id, dayNumber = 1)
                dialogState.update {
                    it.copy(
                        showPickTripSheet = false,
                        statusMessage = "Added to $title Day 1",
                    )
                }
            }
        }
    }

    fun onStatusMessageShown() {
        dialogState.update { it.copy(statusMessage = null) }
    }

    // Place Delete
    fun onOpenDeletePlaceDialog() {
        dialogState.update { it.copy(showDeletePlaceDialog = true) }
    }

    fun onDismissDeletePlaceDialog() {
        dialogState.update { it.copy(showDeletePlaceDialog = false) }
    }

    fun onConfirmDeletePlace() {
        viewModelScope.launch {
            deletePlaceUseCase(placeId).onSuccess {
                dialogState.update { it.copy(showDeletePlaceDialog = false, isDeleted = true) }
            }
        }
    }

    // Review Create
    fun onOpenAddReview() {
        dialogState.update { it.copy(showAddReviewSheet = true, reviewError = null) }
    }

    fun onDismissAddReview() {
        dialogState.update { it.copy(showAddReviewSheet = false, reviewError = null) }
    }

    fun onSubmitAddReview(authorName: String, travelerType: TravelerMode, rating: Int, comment: String) {
        viewModelScope.launch {
            val review = Review(
                placeId = placeId,
                authorName = authorName,
                travelerType = travelerType,
                rating = rating,
                comment = comment,
            )
            addReviewUseCase(review)
                .onSuccess {
                    updateUserPreferencesUseCase.setDefaultAuthorName(authorName)
                    dialogState.update { it.copy(showAddReviewSheet = false, reviewError = null) }
                }
                .onFailure { error ->
                    dialogState.update { it.copy(reviewError = error.message) }
                }
        }
    }

    // Review Edit
    fun onOpenEditReview(review: Review) {
        dialogState.update { it.copy(reviewToEdit = review, reviewError = null) }
    }

    fun onDismissEditReview() {
        dialogState.update { it.copy(reviewToEdit = null, reviewError = null) }
    }

    fun onSubmitEditReview(
        original: Review,
        authorName: String,
        travelerType: TravelerMode,
        rating: Int,
        comment: String,
    ) {
        viewModelScope.launch {
            val updated = original.copy(
                authorName = authorName,
                travelerType = travelerType,
                rating = rating,
                comment = comment,
            )
            editReviewUseCase(updated)
                .onSuccess {
                    dialogState.update { it.copy(reviewToEdit = null, reviewError = null) }
                }
                .onFailure { error ->
                    dialogState.update { it.copy(reviewError = error.message) }
                }
        }
    }

    // Review Delete
    fun onOpenDeleteReview(review: Review) {
        dialogState.update { it.copy(reviewToDelete = review) }
    }

    fun onDismissDeleteReview() {
        dialogState.update { it.copy(reviewToDelete = null) }
    }

    fun onConfirmDeleteReview() {
        val target = dialogState.value.reviewToDelete ?: return
        viewModelScope.launch {
            deleteReviewUseCase(target.id).onSuccess {
                dialogState.update { it.copy(reviewToDelete = null) }
            }
        }
    }
}
