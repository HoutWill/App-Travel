package com.example.travelapp.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trip_stops",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PlaceEntity::class,
            parentColumns = ["id"],
            childColumns = ["place_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("trip_id"),
        Index("place_id"),
    ],
)
data class TripStopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    @ColumnInfo(name = "place_id") val placeId: Long,
    @ColumnInfo(name = "day_number") val dayNumber: Int,
    @ColumnInfo(name = "stop_order") val stopOrder: Int,
    val note: String? = null,
)
