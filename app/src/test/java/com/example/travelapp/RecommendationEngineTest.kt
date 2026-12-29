package com.example.travelapp

import com.example.travelapp.domain.engine.RecommendationEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.TravelerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RecommendationEngineTest {
    private val engine = RecommendationEngine()

    private val places = listOf(
        Place(
            id = 1, provinceId = 1, provinceName = "Siem Reap", name = "Angkor Wat",
            category = PlaceCategory.TEMPLE, description = "", address = "",
            latitude = 13.41, longitude = 103.86, visitorPriceUsd = 37.0, localPriceUsd = 0.0,
            isFavorite = true, averageRating = 4.9, reviewCount = 10,
            localAverageRating = 5.0, visitorAverageRating = 4.9,
        ),
        Place(
            id = 2, provinceId = 1, provinceName = "Siem Reap", name = "Bayon Temple",
            category = PlaceCategory.TEMPLE, description = "", address = "",
            latitude = 13.44, longitude = 103.85, visitorPriceUsd = 37.0, localPriceUsd = 0.0,
            isFavorite = false, averageRating = 4.8, reviewCount = 5,
            localAverageRating = 4.9, visitorAverageRating = 4.8,
        ),
        Place(
            id = 3, provinceId = 4, provinceName = "Kampot", name = "Bokor Park",
            category = PlaceCategory.NATURE, description = "", address = "",
            latitude = 10.62, longitude = 104.02, visitorPriceUsd = 0.5, localPriceUsd = 0.5,
            isFavorite = false, averageRating = 4.6, reviewCount = 4,
        ),
        Place(
            id = 4, provinceId = 5, provinceName = "Kep", name = "Kep Crab Market",
            category = PlaceCategory.FOOD, description = "", address = "",
            latitude = 10.48, longitude = 104.29, visitorPriceUsd = 0.0, localPriceUsd = 0.0,
            isFavorite = false, averageRating = 4.7, reviewCount = 3,
        ),
        Place(
            id = 5, provinceId = 3, provinceName = "Sihanoukville", name = "Koh Rong",
            category = PlaceCategory.BEACH, description = "", address = "",
            latitude = 10.71, longitude = 103.24, visitorPriceUsd = 0.0, localPriceUsd = 0.0,
            isFavorite = false, averageRating = 4.8, reviewCount = 4,
        ),
    )

    @Test
    fun forYouExcludesFavoritesWhenAlternativesExist() {
        val picks = engine.recommendForYou(places, TravelerMode.VISITOR, limit = 3)
        assertFalse(picks.any { it.place.id == 1L })
        assertEquals(2L, picks.first().place.id)
        assertEquals("Near saved", picks.first().reason)
    }

    @Test
    fun similarPlacesExcludesTargetAndRanksSameCategoryAndProvinceFirst() {
        val target = places.first()
        val similar = engine.getSimilarPlaces(target, places, TravelerMode.VISITOR, limit = 3)
        assertFalse(similar.any { it.place.id == target.id })
        assertEquals(2L, similar.first().place.id)
        assertEquals("Same area", similar.first().reason)
    }
}
