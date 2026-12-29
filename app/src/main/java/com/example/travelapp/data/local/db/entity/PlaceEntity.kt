package com.example.travelapp.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "places",
    foreignKeys = [
        ForeignKey(
            entity = ProvinceEntity::class,
            parentColumns = ["id"],
            childColumns = ["province_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("province_id"),
        Index("category"),
        Index("is_favorite"),
    ],
)
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "province_id") val provinceId: Long,
    val name: String,
    @ColumnInfo(name = "name_km") val nameKm: String? = null,
    val category: String,
    val description: String,
    @ColumnInfo(name = "description_km") val descriptionKm: String? = null,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(name = "visitor_price_usd") val visitorPriceUsd: Double = 0.0,
    @ColumnInfo(name = "local_price_usd") val localPriceUsd: Double = 0.0,
    @ColumnInfo(name = "price_note") val priceNote: String? = null,
    @ColumnInfo(name = "opening_hours") val openingHours: String = "",
    @ColumnInfo(name = "dress_code_note") val dressCodeNote: String? = null,
    @ColumnInfo(name = "visitor_tip") val visitorTip: String? = null,
    @ColumnInfo(name = "image_uri") val imageUri: String? = null,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @ColumnInfo(name = "is_user_added") val isUserAdded: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)
