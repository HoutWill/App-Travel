package com.example.travelapp.data.local.db.relation

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.example.travelapp.data.local.db.entity.PlaceEntity

data class PlaceWithStats(
    @Embedded val place: PlaceEntity,
    @ColumnInfo(name = "province_name") val provinceName: String,
    @ColumnInfo(name = "average_rating") val averageRating: Double,
    @ColumnInfo(name = "review_count") val reviewCount: Int,
    @ColumnInfo(name = "local_average_rating") val localAverageRating: Double,
    @ColumnInfo(name = "visitor_average_rating") val visitorAverageRating: Double,
)
