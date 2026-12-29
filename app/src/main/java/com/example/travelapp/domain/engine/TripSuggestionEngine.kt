package com.example.travelapp.domain.engine

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripStop
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Offline smart "Where to go next" engine linked to a specific Trip.
 * Ranks unadded places using:
 * 1. Trip destination province match
 * 2. Category balance (surfaces Food / Hidden Gems when missing from the itinerary)
 * 3. Distance from the last stop on the selected day
 * 4. Remaining budget fit
 * 5. Bayesian review rating quality
 */
class TripSuggestionEngine @Inject constructor() {

    fun suggestNextStops(
        trip: Trip,
        existingStops: List<TripStop>,
        selectedDay: Int,
        allPlaces: List<Place>,
        spentSoFarUsd: Double,
        travelerMode: TravelerMode,
        limit: Int = 6,
    ): List<RecommendedPlace> {
        val addedIds = existingStops.map { it.placeId }.toSet()
        val candidates = allPlaces.filterNot { it.id in addedIds }
        if (candidates.isEmpty()) return emptyList()

        val targetProvinceId = trip.provinceId
            ?: existingStops.mapNotNull { it.place?.provinceId }.firstOrNull()

        val dayStops = existingStops.filter { it.dayNumber == selectedDay }
        val lastStopPlace = dayStops.lastOrNull()?.place ?: existingStops.lastOrNull()?.place
        val existingCategories = existingStops.mapNotNull { it.place?.category }.toSet()
        val dayHasFood = dayStops.any { it.place?.category == PlaceCategory.FOOD }

        val remainingBudget = if (trip.budgetUsd > 0.0) {
            (trip.budgetUsd - spentSoFarUsd).coerceAtLeast(0.0)
        } else {
            null
        }
        val tightBudget = remainingBudget != null && remainingBudget <= 25.0

        val rated = allPlaces.filter { it.reviewCount > 0 }
        val globalMean = if (rated.isNotEmpty()) rated.sumOf { it.averageRating } / rated.size else 4.2

        return candidates.map { place ->
            val bayesian = (place.averageRating * place.reviewCount + globalMean * 2.0) /
                (place.reviewCount + 2.0)
            var score = bayesian * 1.8
            var bestReason = "Top rated"

            val sameProvince = targetProvinceId != null && place.provinceId == targetProvinceId
            if (sameProvince) {
                score += 6.0
                bestReason = "In ${place.provinceName}"
            }

            val distanceKm = lastStopPlace?.let {
                haversineKm(it.latitude, it.longitude, place.latitude, place.longitude)
            }
            if (distanceKm != null) {
                when {
                    distanceKm <= 8.0 -> {
                        score += 3.2
                        bestReason = if (place.category == PlaceCategory.FOOD && !dayHasFood) {
                            "Nearby food"
                        } else {
                            "Very close"
                        }
                    }
                    distanceKm <= 35.0 -> {
                        score += 1.8
                        if (bestReason == "Top rated") bestReason = "Nearby stop"
                    }
                }
            }

            if (!dayHasFood && place.category == PlaceCategory.FOOD && (sameProvince || (distanceKm ?: 999.0) <= 30.0)) {
                score += 2.6
                bestReason = "Food stop"
            } else if (place.category !in existingCategories && sameProvince) {
                score += 1.4
                if (place.category == PlaceCategory.HIDDEN_GEM) {
                    bestReason = "Hidden gem"
                }
            }

            val entryPrice = place.priceFor(travelerMode)
            if (tightBudget) {
                if (entryPrice <= 0.0) {
                    score += 2.4
                    bestReason = "Free entry"
                } else if (entryPrice <= 5.0) {
                    score += 1.0
                    if (bestReason == "Top rated") bestReason = "Fits budget"
                } else if (entryPrice > remainingBudget) {
                    score -= 2.5
                }
            } else if (entryPrice <= 0.0 && bestReason == "Top rated") {
                bestReason = "Free entry"
            }

            RecommendedPlace(place = place, score = score, reason = bestReason)
        }
            .sortedByDescending { it.score }
            .take(limit)
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
