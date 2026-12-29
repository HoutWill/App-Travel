package com.example.travelapp

import com.example.travelapp.domain.engine.TripSuggestionEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripStop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripSuggestionEngineTest {

    private val engine = TripSuggestionEngine()

    private fun samplePlace(
        id: Long,
        provinceId: Long,
        provinceName: String,
        name: String,
        category: PlaceCategory,
        lat: Double,
        lng: Double,
        price: Double,
        rating: Double = 4.7,
    ) = Place(
        id = id,
        provinceId = provinceId,
        provinceName = provinceName,
        name = name,
        nameKm = null,
        category = category,
        description = "Test place",
        address = provinceName,
        latitude = lat,
        longitude = lng,
        visitorPriceUsd = price,
        localPriceUsd = price,
        priceNote = null,
        openingHours = "All day",
        dressCodeNote = null,
        visitorTip = null,
        imageUri = null,
        isFavorite = false,
        isUserAdded = false,
        averageRating = rating,
        reviewCount = 4,
    )

    @Test
    fun prioritizesDestinationProvinceAndMissingFoodCategory() {
        val angkor = samplePlace(1L, 1L, "Siem Reap", "Angkor Wat", PlaceCategory.TEMPLE, 13.4125, 103.8670, 37.0)
        val pubStreet = samplePlace(2L, 1L, "Siem Reap", "Pub Street Market", PlaceCategory.FOOD, 13.3547, 103.8548, 0.0)
        val kohRong = samplePlace(3L, 3L, "Sihanoukville", "Koh Rong", PlaceCategory.BEACH, 10.7131, 103.2494, 0.0, rating = 5.0)

        val trip = Trip(id = 1L, title = "Siem Reap", days = 2, provinceId = 1L, budgetUsd = 100.0)
        val stops = listOf(TripStop(1L, 1L, 1L, dayNumber = 1, stopOrder = 1, place = angkor))

        val result = engine.suggestNextStops(
            trip = trip,
            existingStops = stops,
            selectedDay = 1,
            allPlaces = listOf(angkor, pubStreet, kohRong),
            spentSoFarUsd = 40.0,
            travelerMode = TravelerMode.VISITOR,
        )

        assertTrue(result.none { it.place.id == 1L })
        assertEquals(2L, result.first().place.id)
    }

    @Test
    fun boostsFreeSpotsWhenRemainingBudgetIsTight() {
        val paid = samplePlace(10L, 4L, "Kampot", "Paid Tour", PlaceCategory.CULTURE, 10.61, 104.18, 45.0, rating = 4.9)
        val free = samplePlace(11L, 4L, "Kampot", "Pepper Farm", PlaceCategory.FOOD, 10.64, 104.28, 0.0, rating = 4.6)

        val trip = Trip(id = 2L, title = "Kampot", days = 2, provinceId = 4L, budgetUsd = 60.0)

        val result = engine.suggestNextStops(
            trip = trip,
            existingStops = emptyList(),
            selectedDay = 1,
            allPlaces = listOf(paid, free),
            spentSoFarUsd = 50.0,
            travelerMode = TravelerMode.VISITOR,
        )

        assertEquals(11L, result.first().place.id)
        assertEquals("Free entry", result.first().reason)
    }
}
