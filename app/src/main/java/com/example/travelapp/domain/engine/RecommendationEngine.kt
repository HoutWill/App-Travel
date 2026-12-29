package com.example.travelapp.domain.engine

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import javax.inject.Inject
import kotlin.math.abs

/**
 * Pure offline, explainable recommendation engine.
 * Combines Bayesian rating confidence, Visitor/Local match, budget value,
 * and private affinity learned from the user's saved Favorites.
 */
class RecommendationEngine @Inject constructor() {

    fun scoreAll(
        allPlaces: List<Place>,
        travelerMode: TravelerMode,
    ): Map<Long, RecommendedPlace> {
        if (allPlaces.isEmpty()) return emptyMap()

        val favorites = allPlaces.filter { it.isFavorite }
        val favoriteCategories = favorites.groupingBy { it.category }.eachCount()
        val favoriteProvinces = favorites.groupingBy { it.provinceId }.eachCount()

        val ratedPlaces = allPlaces.filter { it.reviewCount > 0 }
        val globalMean = if (ratedPlaces.isNotEmpty()) {
            ratedPlaces.sumOf { it.averageRating } / ratedPlaces.size
        } else {
            4.2
        }

        return allPlaces.associate { place ->
            val (score, reason) = computeScoreAndReason(
                place = place,
                travelerMode = travelerMode,
                globalMean = globalMean,
                favoriteCategories = favoriteCategories,
                favoriteProvinces = favoriteProvinces,
            )
            place.id to RecommendedPlace(place = place, score = score, reason = reason)
        }
    }

    fun recommendForYou(
        allPlaces: List<Place>,
        travelerMode: TravelerMode,
        limit: Int = 6,
    ): List<RecommendedPlace> {
        val scored = scoreAll(allPlaces, travelerMode).values
            .sortedByDescending { it.score }

        val nonFavorites = scored.filterNot { it.place.isFavorite }
        val pool = if (nonFavorites.size >= 3) nonFavorites else scored
        return pool.take(limit)
    }

    fun getSimilarPlaces(
        target: Place,
        allPlaces: List<Place>,
        travelerMode: TravelerMode,
        limit: Int = 4,
    ): List<RecommendedPlace> {
        val targetPrice = target.priceFor(travelerMode)
        return allPlaces
            .asSequence()
            .filter { it.id != target.id }
            .map { candidate ->
                var score = candidate.averageRating * 0.6
                var reason = "Popular pick"

                if (candidate.category == target.category && candidate.provinceId == target.provinceId) {
                    score += 5.0
                    reason = "Same area"
                } else if (candidate.category == target.category) {
                    score += 3.2
                    reason = "Similar spot"
                } else if (candidate.provinceId == target.provinceId) {
                    score += 2.6
                    reason = "In ${candidate.provinceName}"
                }

                val priceDiff = abs(candidate.priceFor(travelerMode) - targetPrice)
                if (priceDiff <= 5.0) score += 0.8

                RecommendedPlace(place = candidate, score = score, reason = reason)
            }
            .sortedByDescending { it.score }
            .take(limit)
            .toList()
    }

    private fun computeScoreAndReason(
        place: Place,
        travelerMode: TravelerMode,
        globalMean: Double,
        favoriteCategories: Map<PlaceCategory, Int>,
        favoriteProvinces: Map<Long, Int>,
    ): Pair<Double, String> {
        // Bayesian weighted average so 1 review doesn't outrank many strong reviews.
        val minReviewsWeight = 2.0
        val weightedRating = (
            (place.averageRating * place.reviewCount) + (globalMean * minReviewsWeight)
            ) / (place.reviewCount + minReviewsWeight)

        var score = weightedRating * 2.0

        val modePrice = place.priceFor(travelerMode)
        val priceBoost = when {
            modePrice <= 0.0 -> 1.4
            modePrice <= 5.0 -> 0.8
            modePrice <= 15.0 -> 0.3
            else -> 0.0
        }
        score += priceBoost

        if (place.reviewCount >= 2) score += 0.5

        // Affinity from saved Favorites (stays private on-device).
        val categoryAffinity = favoriteCategories[place.category] ?: 0
        val provinceAffinity = favoriteProvinces[place.provinceId] ?: 0
        val affinityBoost = (categoryAffinity * 1.1).coerceAtMost(3.3) +
            (provinceAffinity * 0.9).coerceAtMost(2.7)
        score += affinityBoost

        val reason = when {
            provinceAffinity > 0 && !place.isFavorite -> "Near saved"
            categoryAffinity > 0 && !place.isFavorite -> "Matches saved"
            modePrice <= 0.0 -> "Free entry"
            place.averageRating >= 4.8 && place.reviewCount > 0 -> "Top rated"
            else -> "Popular pick"
        }
        return score to reason
    }
}
