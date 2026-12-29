package com.example.travelapp.domain.engine

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.PlaceSortOption
import com.example.travelapp.domain.model.PriceFilter
import com.example.travelapp.domain.model.TravelerMode
import javax.inject.Inject

/**
 * Pure offline search, filter, relevance, and sorting engine.
 * Works across English/Khmer names, province, category, description, address, and tips.
 */
class SearchFilterEngine @Inject constructor(
    private val recommendationEngine: RecommendationEngine,
) {
    fun filterAndSort(
        places: List<Place>,
        criteria: PlaceFilterCriteria,
        travelerMode: TravelerMode,
    ): List<Place> {
        val tokens = tokenize(criteria.query)

        val filtered = places.filter { place ->
            matchesCategory(place, criteria) &&
                matchesProvince(place, criteria) &&
                matchesPrice(place, criteria.priceFilter, travelerMode) &&
                matchesRating(place, criteria.minRating) &&
                (!criteria.favoritesOnly || place.isFavorite) &&
                matchesTokens(place, tokens)
        }

        return sortPlaces(
            places = filtered,
            tokens = tokens,
            sortBy = criteria.sortBy,
            travelerMode = travelerMode,
            allPlaces = places,
        )
    }

    private fun tokenize(query: String): List<String> =
        query.trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

    private fun matchesCategory(place: Place, criteria: PlaceFilterCriteria): Boolean =
        criteria.category == null || place.category == criteria.category

    private fun matchesProvince(place: Place, criteria: PlaceFilterCriteria): Boolean =
        criteria.provinceId == null || place.provinceId == criteria.provinceId

    private fun matchesPrice(
        place: Place,
        priceFilter: PriceFilter,
        travelerMode: TravelerMode,
    ): Boolean {
        val price = place.priceFor(travelerMode)
        return when (priceFilter) {
            PriceFilter.ALL -> true
            PriceFilter.FREE_ONLY -> price <= 0.0
            PriceFilter.UNDER_10 -> price < 10.0
            PriceFilter.UNDER_25 -> price < 25.0
        }
    }

    private fun matchesRating(place: Place, minRating: Double?): Boolean =
        minRating == null || (place.reviewCount > 0 && place.averageRating >= minRating)

    private fun matchesTokens(place: Place, tokens: List<String>): Boolean {
        if (tokens.isEmpty()) return true
        val haystack = buildSearchableText(place)
        return tokens.all { token -> haystack.contains(token) }
    }

    private fun buildSearchableText(place: Place): String = buildString {
        append(place.name).append(' ')
        place.nameKm?.let { append(it).append(' ') }
        append(place.provinceName).append(' ')
        append(place.category.label).append(' ')
        append(place.description).append(' ')
        append(place.address).append(' ')
        place.visitorTip?.let { append(it) }
    }.lowercase()

    private fun relevanceScore(place: Place, tokens: List<String>): Int {
        val nameLower = place.name.lowercase()
        val nameKmLower = place.nameKm?.lowercase().orEmpty()
        val provinceLower = place.provinceName.lowercase()
        val categoryLower = place.category.label.lowercase()

        var score = 0
        val joined = tokens.joinToString(" ")
        if (nameLower == joined) score += 100
        if (nameLower.startsWith(joined)) score += 60

        for (token in tokens) {
            when {
                nameLower.startsWith(token) -> score += 30
                nameLower.contains(token) -> score += 20
                nameKmLower.contains(token) -> score += 20
                provinceLower.contains(token) -> score += 15
                categoryLower.contains(token) -> score += 12
                else -> score += 5
            }
        }
        return score
    }

    private fun sortPlaces(
        places: List<Place>,
        tokens: List<String>,
        sortBy: PlaceSortOption,
        travelerMode: TravelerMode,
        allPlaces: List<Place>,
    ): List<Place> = when (sortBy) {
        PlaceSortOption.BEST_MATCH -> {
            if (tokens.isNotEmpty()) {
                places.sortedWith(
                    compareByDescending<Place> { relevanceScore(it, tokens) }
                        .thenByDescending { it.averageRating }
                        .thenBy { it.name }
                )
            } else {
                val scores = recommendationEngine.scoreAll(allPlaces, travelerMode)
                places.sortedWith(
                    compareByDescending<Place> { scores[it.id]?.score ?: 0.0 }
                        .thenBy { it.name }
                )
            }
        }

        PlaceSortOption.RATING_HIGH -> places.sortedWith(
            compareByDescending<Place> { it.averageRating }
                .thenByDescending { it.reviewCount }
                .thenBy { it.name }
        )

        PlaceSortOption.PRICE_LOW -> places.sortedWith(
            compareBy<Place> { it.priceFor(travelerMode) }
                .thenByDescending { it.averageRating }
        )

        PlaceSortOption.PRICE_HIGH -> places.sortedWith(
            compareByDescending<Place> { it.priceFor(travelerMode) }
                .thenByDescending { it.averageRating }
        )

        PlaceSortOption.NAME_AZ -> places.sortedBy { it.name.lowercase() }

        PlaceSortOption.NEWEST -> places.sortedByDescending { it.createdAt }
    }
}
