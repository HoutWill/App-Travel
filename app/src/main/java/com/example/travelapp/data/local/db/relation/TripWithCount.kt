package com.example.travelapp.data.local.db.relation

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.example.travelapp.data.local.db.entity.TripEntity

data class TripWithCount(
    @Embedded val trip: TripEntity,
    @ColumnInfo(name = "stop_count") val stopCount: Int,
)
