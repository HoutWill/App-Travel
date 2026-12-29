package com.example.travelapp.data.mapper

import com.example.travelapp.data.local.db.entity.PlaceEntity
import com.example.travelapp.data.local.db.entity.ProvinceEntity
import com.example.travelapp.data.local.db.entity.ReviewEntity
import com.example.travelapp.data.local.db.relation.PlaceWithStats
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.model.Province
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.TravelerMode

fun ProvinceEntity.toDomain(): Province = Province(
    id = id,
    name = name,
    nameKm = nameKm,
    region = region,
    description = description,
    descriptionKm = descriptionKm,
    centerLat = centerLat,
    centerLng = centerLng,
    bestTimeToVisit = bestTimeToVisit,
)

fun PlaceWithStats.toDomain(): Place = Place(
    id = place.id,
    provinceId = place.provinceId,
    provinceName = provinceName,
    name = place.name,
    nameKm = place.nameKm,
    category = PlaceCategory.fromName(place.category),
    description = place.description,
    descriptionKm = place.descriptionKm,
    address = place.address,
    latitude = place.latitude,
    longitude = place.longitude,
    visitorPriceUsd = place.visitorPriceUsd,
    localPriceUsd = place.localPriceUsd,
    priceNote = place.priceNote,
    openingHours = place.openingHours,
    dressCodeNote = place.dressCodeNote,
    visitorTip = place.visitorTip,
    imageUri = place.imageUri,
    isFavorite = place.isFavorite,
    isUserAdded = place.isUserAdded,
    createdAt = place.createdAt,
    averageRating = averageRating,
    reviewCount = reviewCount,
    localAverageRating = localAverageRating,
    visitorAverageRating = visitorAverageRating,
)

fun Place.toEntity(): PlaceEntity = PlaceEntity(
    id = id,
    provinceId = provinceId,
    name = name.trim(),
    nameKm = nameKm?.trim()?.ifBlank { null },
    category = category.name,
    description = description.trim(),
    descriptionKm = descriptionKm?.trim()?.ifBlank { null },
    address = address.trim(),
    latitude = latitude,
    longitude = longitude,
    visitorPriceUsd = visitorPriceUsd.coerceAtLeast(0.0),
    localPriceUsd = localPriceUsd.coerceAtLeast(0.0),
    priceNote = priceNote?.trim()?.ifBlank { null },
    openingHours = openingHours.trim(),
    dressCodeNote = dressCodeNote?.trim()?.ifBlank { null },
    visitorTip = visitorTip?.trim()?.ifBlank { null },
    imageUri = imageUri?.trim()?.ifBlank { null },
    isFavorite = isFavorite,
    isUserAdded = isUserAdded,
    createdAt = createdAt,
)

fun ReviewEntity.toDomain(): Review = Review(
    id = id,
    placeId = placeId,
    authorName = authorName,
    travelerType = TravelerMode.fromName(travelerType),
    rating = rating,
    comment = comment,
    createdAt = createdAt,
)

fun Review.toEntity(): ReviewEntity = ReviewEntity(
    id = id,
    placeId = placeId,
    authorName = authorName.trim(),
    travelerType = travelerType.name,
    rating = rating.coerceIn(1, 5),
    comment = comment.trim(),
    createdAt = createdAt,
)
