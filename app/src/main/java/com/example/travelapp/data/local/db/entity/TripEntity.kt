package com.example.travelapp.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val days: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "province_id") val provinceId: Long? = null,
    @ColumnInfo(name = "start_date_epoch_day") val startDateEpochDay: Long? = null,
    @ColumnInfo(name = "people_count") val peopleCount: Int = 1,
    @ColumnInfo(name = "rooms_count") val roomsCount: Int = 1,
    @ColumnInfo(name = "budget_usd") val budgetUsd: Double = 0.0,
    @ColumnInfo(name = "members_csv") val membersCsv: String = "",
    @ColumnInfo(name = "settled_members_csv") val settledMembersCsv: String = "",
)
