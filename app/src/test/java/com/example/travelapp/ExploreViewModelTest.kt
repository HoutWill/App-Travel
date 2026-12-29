package com.example.travelapp

import androidx.lifecycle.SavedStateHandle
import com.example.travelapp.domain.engine.RecommendationEngine
import com.example.travelapp.domain.engine.SearchFilterEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.UserRole
import com.example.travelapp.domain.usecase.place.GetPlacesUseCase
import com.example.travelapp.domain.usecase.place.GetRecommendedPlacesUseCase
import com.example.travelapp.domain.usecase.place.ToggleFavoritePlaceUseCase
import com.example.travelapp.domain.usecase.preference.GetUserPreferencesUseCase
import com.example.travelapp.domain.usecase.preference.UpdateUserPreferencesUseCase
import com.example.travelapp.fakes.FakePlaceRepository
import com.example.travelapp.fakes.FakePreferencesRepository
import com.example.travelapp.feature.explore.ExploreViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun searchCategoryAndTravelerModeUpdateUiState() = runTest {
        val placeRepo = FakePlaceRepository(
            initialPlaces = listOf(
                Place(
                    id = 1, provinceId = 1, provinceName = "Siem Reap", name = "Angkor Wat",
                    category = PlaceCategory.TEMPLE, description = "Temple", address = "SR",
                    latitude = 13.41, longitude = 103.86, visitorPriceUsd = 37.0, localPriceUsd = 0.0,
                    averageRating = 4.9, reviewCount = 3,
                ),
                Place(
                    id = 2, provinceId = 3, provinceName = "Sihanoukville", name = "Koh Rong",
                    category = PlaceCategory.BEACH, description = "Island", address = "SHV",
                    latitude = 10.71, longitude = 103.24, visitorPriceUsd = 0.0, localPriceUsd = 0.0,
                    averageRating = 4.8, reviewCount = 2,
                ),
            )
        )
        val prefsRepo = FakePreferencesRepository()
        val recEngine = RecommendationEngine()
        val viewModel = ExploreViewModel(
            savedStateHandle = SavedStateHandle(),
            getPlacesUseCase = GetPlacesUseCase(placeRepo, SearchFilterEngine(recEngine)),
            getRecommendedPlacesUseCase = GetRecommendedPlacesUseCase(recEngine),
            toggleFavoritePlaceUseCase = ToggleFavoritePlaceUseCase(placeRepo),
            getUserPreferencesUseCase = GetUserPreferencesUseCase(prefsRepo),
            updateUserPreferencesUseCase = UpdateUserPreferencesUseCase(prefsRepo),
        )

        val collector = launch { viewModel.uiState.collect {} }
        advanceUntilIdle()
        assertEquals(2, viewModel.uiState.value.places.size)
        assertEquals(UserRole.USER, viewModel.uiState.value.userRole)

        viewModel.onCategorySelect(PlaceCategory.BEACH)
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.uiState.value.places.map { it.id })

        viewModel.onTravelerModeChange(TravelerMode.LOCAL)
        advanceUntilIdle()
        assertEquals(TravelerMode.LOCAL, viewModel.uiState.value.travelerMode)
        assertEquals(TravelerMode.LOCAL, prefsRepo.observePreferences().first().travelerMode)

        collector.cancel()
    }
}
