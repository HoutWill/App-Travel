package com.example.travelapp.fakes

import com.example.travelapp.domain.model.AppLanguage
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.model.UserRole
import com.example.travelapp.domain.repository.PlaceRepository
import com.example.travelapp.domain.repository.PreferencesRepository
import com.example.travelapp.domain.repository.ReviewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakePlaceRepository(
    initialPlaces: List<Place> = emptyList(),
    initialProvinces: List<Province> = emptyList(),
) : PlaceRepository {
    private val placesFlow = MutableStateFlow(initialPlaces)
    private val provincesFlow = MutableStateFlow(initialProvinces)
    private var nextId = (initialPlaces.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeProvinces(): Flow<List<Province>> = provincesFlow
    override fun observePlaces(): Flow<List<Place>> = placesFlow
    override fun observePlaceById(placeId: Long): Flow<Place?> =
        placesFlow.map { list -> list.firstOrNull { it.id == placeId } }

    override suspend fun addPlace(place: Place): Long {
        val assigned = place.copy(id = nextId++, isUserAdded = true)
        placesFlow.value = placesFlow.value + assigned
        return assigned.id
    }

    override suspend fun editPlace(place: Place) {
        placesFlow.value = placesFlow.value.map { if (it.id == place.id) place else it }
    }

    override suspend fun deletePlace(placeId: Long) {
        placesFlow.value = placesFlow.value.filterNot { it.id == placeId }
    }

    override suspend fun setFavorite(placeId: Long, isFavorite: Boolean) {
        placesFlow.value = placesFlow.value.map {
            if (it.id == placeId) it.copy(isFavorite = isFavorite) else it
        }
    }
}

class FakeReviewRepository(
    initialReviews: List<Review> = emptyList(),
) : ReviewRepository {
    private val reviewsFlow = MutableStateFlow(initialReviews)
    private var nextId = (initialReviews.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeReviewsForPlace(placeId: Long): Flow<List<Review>> =
        reviewsFlow.map { list -> list.filter { it.placeId == placeId } }

    override suspend fun addReview(review: Review): Long {
        val assigned = review.copy(id = nextId++)
        reviewsFlow.value = reviewsFlow.value + assigned
        return assigned.id
    }

    override suspend fun editReview(review: Review) {
        reviewsFlow.value = reviewsFlow.value.map { if (it.id == review.id) review else it }
    }

    override suspend fun deleteReview(reviewId: Long) {
        reviewsFlow.value = reviewsFlow.value.filterNot { it.id == reviewId }
    }

    fun currentAll(): List<Review> = reviewsFlow.value
}

class FakePreferencesRepository(
    initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {
    private val prefsFlow = MutableStateFlow(initial)

    override fun observePreferences(): Flow<UserPreferences> = prefsFlow

    override suspend fun setTravelerMode(mode: TravelerMode) {
        prefsFlow.value = prefsFlow.value.copy(travelerMode = mode)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        prefsFlow.value = prefsFlow.value.copy(themeMode = mode)
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        prefsFlow.value = prefsFlow.value.copy(appLanguage = language)
    }

    override suspend fun setUserRole(role: UserRole) {
        prefsFlow.value = prefsFlow.value.copy(userRole = role)
    }

    override suspend fun setHasSeenIntro(seen: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(hasSeenIntro = seen)
    }

    override suspend fun setShowKhrPrimary(showKhr: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(showKhrPrimary = showKhr)
    }

    override suspend fun setKhrRate(rate: Int) {
        prefsFlow.value = prefsFlow.value.copy(khrRate = rate)
    }

    override suspend fun setLargeTextEnabled(enabled: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(largeTextEnabled = enabled)
    }

    override suspend fun setDisplayZoom(zoom: Float) {
        prefsFlow.value = prefsFlow.value.copy(displayZoom = zoom.coerceIn(0.85f, 1.25f))
    }

    override suspend fun setAutoSlideHero(enabled: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(autoSlideHero = enabled)
    }

    override suspend fun setShowKhmerNames(enabled: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(showKhmerNames = enabled)
    }

    override suspend fun setUseMiles(useMiles: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(useMiles = useMiles)
    }

    override suspend fun setOfflineMapCache(enabled: Boolean) {
        prefsFlow.value = prefsFlow.value.copy(offlineMapCache = enabled)
    }

    override suspend fun setDefaultStartCity(city: String) {
        prefsFlow.value = prefsFlow.value.copy(defaultStartCity = city)
    }

    override suspend fun setDefaultAuthorName(name: String) {
        prefsFlow.value = prefsFlow.value.copy(defaultAuthorName = name)
    }

    override suspend fun resetSettings() {
        prefsFlow.value = UserPreferences(
            hasSeenIntro = prefsFlow.value.hasSeenIntro,
            currentUserId = prefsFlow.value.currentUserId,
            currentUserName = prefsFlow.value.currentUserName,
        )
    }
}
