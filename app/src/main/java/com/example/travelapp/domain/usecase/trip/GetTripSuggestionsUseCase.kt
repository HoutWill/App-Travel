package com.example.travelapp.domain.usecase.trip

import com.example.travelapp.domain.engine.TripSuggestionEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.RecommendedPlace
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.model.Trip
import com.example.travelapp.domain.model.TripStop
import javax.inject.Inject

class GetTripSuggestionsUseCase @Inject constructor(
    private val engine: TripSuggestionEngine,
) {
    operator fun invoke(
        trip: Trip,
        existingStops: List<TripStop>,
        selectedDay: Int,
        allPlaces: List<Place>,
        spentSoFarUsd: Double,
        travelerMode: TravelerMode,
        limit: Int = 6,
    ): List<RecommendedPlace> = engine.suggestNextStops(
        trip = trip,
        existingStops = existingStops,
        selectedDay = selectedDay,
        allPlaces = allPlaces,
        spentSoFarUsd = spentSoFarUsd,
        travelerMode = travelerMode,
        limit = limit,
    )
}
