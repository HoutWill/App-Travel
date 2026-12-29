package com.example.travelapp.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "provinces")
data class ProvinceEntity(
    @PrimaryKey val id: Long,
    val name: String,
    @ColumnInfo(name = "name_km") val nameKm: String?,
    val region: String,
    val description: String,
    @ColumnInfo(name = "description_km") val descriptionKm: String?,
    @ColumnInfo(name = "center_lat") val centerLat: Double,
    @ColumnInfo(name = "center_lng") val centerLng: Double,
    @ColumnInfo(name = "best_time_to_visit") val bestTimeToVisit: String,
)
