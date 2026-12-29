package com.example.travelapp

import com.example.travelapp.domain.engine.RecommendationEngine
import com.example.travelapp.domain.engine.SearchFilterEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import com.example.travelapp.domain.model.TravelerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFilterEngineTest {
    private val engine = SearchFilterEngine(RecommendationEngine())

    private val samplePlaces = listOf(
        Place(
            id = 1, provinceId = 1, provinceName = "Siem Reap", name = "Angkor Wat",
            nameKm = "អង្គរវត្ត", category = PlaceCategory.TEMPLE,
            description = "Ancient stone temple", address = "Angkor Park",
            latitude = 13.41, longitude = 103.86, visitorPriceUsd = 37.0, localPriceUsd = 0.0,
            averageRating = 4.9, reviewCount = 3,
        ),
        Place(
            id = 2, provinceId = 2, provinceName = "Phnom Penh", name = "Royal Palace",
            category = PlaceCategory.CULTURE, description = "Golden roof palace",
            address = "Riverside", latitude = 11.56, longitude = 104.93,
            visitorPriceUsd = 10.0, localPriceUsd = 1.0, averageRating = 4.7, reviewCount = 2,
        ),
        Place(
            id = 3, provinceId = 3, provinceName = "Sihanoukville", name = "Koh Rong",
            category = PlaceCategory.BEACH, description = "Quiet island beach",
            address = "Koh Rong", latitude = 10.71, longitude = 103.24,
            visitorPriceUsd = 0.0, localPriceUsd = 0.0, averageRating = 4.8, reviewCount = 1,
        ),
    )

    @Test
    fun tokenizedQueryMatchesAcrossNameAndProvince() {
        val result = engine.filterAndSort(
            places = samplePlaces,
            criteria = PlaceFilterCriteria(query = "siem temple"),
            travelerMode = TravelerMode.VISITOR,
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun khmerNameIsSearchable() {
        val result = engine.filterAndSort(
            places = samplePlaces,
            criteria = PlaceFilterCriteria(query = "អង្គរ"),
            travelerMode = TravelerMode.LOCAL,
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun freeFilterRespectsTravelerMode() {
        val visitorFree = engine.filterAndSort(
            places = samplePlaces,
            criteria = PlaceFilterCriteria(priceFilter = PriceFilter.FREE_ONLY),
            travelerMode = TravelerMode.VISITOR,
        )
        val localFree = engine.filterAndSort(
            places = samplePlaces,
            criteria = PlaceFilterCriteria(priceFilter = PriceFilter.FREE_ONLY),
            travelerMode = TravelerMode.LOCAL,
        )
        assertEquals(listOf(3L), visitorFree.map { it.id })
        assertTrue(localFree.map { it.id }.containsAll(listOf(1L, 3L)))
    }

    @Test
    fun ratingAndSortWorkTogether() {
        val result = engine.filterAndSort(
            places = samplePlaces,
            criteria = PlaceFilterCriteria(minRating = 4.8, sortBy = PlaceSortOption.RATING_HIGH),
            travelerMode = TravelerMode.VISITOR,
        )
        assertEquals(listOf(1L, 3L), result.map { it.id })
    }
}
