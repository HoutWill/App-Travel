package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.engine.SearchFilterEngine
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceFilterCriteria
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetPlacesUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
    private val searchFilterEngine: SearchFilterEngine,
) {
    fun observeAll(): Flow<List<Place>> = placeRepository.observePlaces()

    fun observeProvinces(): Flow<List<Province>> = placeRepository.observeProvinces()

    fun observeFiltered(
        criteria: PlaceFilterCriteria,
        travelerMode: TravelerMode,
    ): Flow<List<Place>> = placeRepository.observePlaces().map { places ->
        searchFilterEngine.filterAndSort(places, criteria, travelerMode)
    }

    fun filter(
        places: List<Place>,
        criteria: PlaceFilterCriteria,
        travelerMode: TravelerMode,
    ): List<Place> = searchFilterEngine.filterAndSort(places, criteria, travelerMode)
}
