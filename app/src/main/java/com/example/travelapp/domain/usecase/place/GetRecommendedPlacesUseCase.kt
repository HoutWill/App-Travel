package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.engine.RecommendationEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import javax.inject.Inject

class GetRecommendedPlacesUseCase @Inject constructor(
    private val recommendationEngine: RecommendationEngine,
) {
    fun forYou(
        allPlaces: List<Place>,
        travelerMode: TravelerMode,
        limit: Int = 6,
    ): List<RecommendedPlace> = recommendationEngine.recommendForYou(allPlaces, travelerMode, limit)

    fun similarTo(
        target: Place,
        allPlaces: List<Place>,
        travelerMode: TravelerMode,
        limit: Int = 4,
    ): List<RecommendedPlace> = recommendationEngine.getSimilarPlaces(target, allPlaces, travelerMode, limit)
}
