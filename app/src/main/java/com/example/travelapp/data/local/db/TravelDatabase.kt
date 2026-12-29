package com.example.travelapp.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.travelapp.data.local.db.dao.PlaceDao
import com.example.travelapp.data.local.db.dao.ProvinceDao
import com.example.travelapp.data.local.db.dao.ReviewDao
import com.example.travelapp.data.local.db.dao.TripDao
import com.example.travelapp.data.local.db.dao.TripExpenseDao
import com.example.travelapp.data.local.db.dao.UserAccountDao
import com.example.travelapp.data.local.db.entity.PlaceEntity
import com.example.travelapp.data.local.db.entity.ProvinceEntity
import com.example.travelapp.data.local.db.entity.ReviewEntity
import com.example.travelapp.data.local.db.entity.TripEntity
import com.example.travelapp.data.local.db.entity.TripExpenseEntity
import com.example.travelapp.data.local.db.entity.TripStopEntity
import com.example.travelapp.data.local.db.entity.UserAccountEntity

@Database(
    entities = [
        ProvinceEntity::class,
        PlaceEntity::class,
        ReviewEntity::class,
        TripEntity::class,
        TripStopEntity::class,
        UserAccountEntity::class,
        TripExpenseEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class TravelDatabase : RoomDatabase() {
    abstract fun provinceDao(): ProvinceDao
    abstract fun placeDao(): PlaceDao
    abstract fun reviewDao(): ReviewDao
    abstract fun tripDao(): TripDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun tripExpenseDao(): TripExpenseDao
}
