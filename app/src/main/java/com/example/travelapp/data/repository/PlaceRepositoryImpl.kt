package com.example.travelapp.data.repository

import com.example.travelapp.data.local.db.dao.PlaceDao
import com.example.travelapp.data.local.db.dao.ProvinceDao
import com.example.travelapp.data.mapper.toDomain
import com.example.travelapp.data.mapper.toEntity
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.repository.PlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class PlaceRepositoryImpl @Inject constructor(
    private val provinceDao: ProvinceDao,
    private val placeDao: PlaceDao,
) : PlaceRepository {

    override fun observeProvinces(): Flow<List<Province>> =
        provinceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override fun observePlaces(): Flow<List<Place>> =
        placeDao.observeAllWithStats().map { items -> items.map { it.toDomain() } }

    override fun observePlaceById(placeId: Long): Flow<Place?> =
        placeDao.observeByIdWithStats(placeId).map { it?.toDomain() }

    override suspend fun addPlace(place: Place): Long =
        placeDao.insert(place.copy(id = 0L, isUserAdded = true).toEntity())

    override suspend fun editPlace(place: Place) {
        placeDao.update(place.toEntity())
    }

    override suspend fun deletePlace(placeId: Long) {
        placeDao.deleteById(placeId)
    }

    override suspend fun setFavorite(placeId: Long, isFavorite: Boolean) {
        placeDao.updateFavorite(placeId, isFavorite)
    }
}
