package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import kotlinx.coroutines.flow.Flow

interface PlaceRepository {
    fun observeProvinces(): Flow<List<Province>>
    fun observePlaces(): Flow<List<Place>>
    fun observePlaceById(placeId: Long): Flow<Place?>
    suspend fun addPlace(place: Place): Long
    suspend fun editPlace(place: Place)
    suspend fun deletePlace(placeId: Long)
    suspend fun setFavorite(placeId: Long, isFavorite: Boolean)
}
