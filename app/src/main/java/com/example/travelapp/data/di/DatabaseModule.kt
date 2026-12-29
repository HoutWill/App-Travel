package com.example.travelapp.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.travelapp.data.local.db.CambodiaSeedData
import com.example.travelapp.data.local.db.TravelDatabase
import com.example.travelapp.data.local.db.dao.PlaceDao
import com.example.travelapp.data.local.db.dao.ProvinceDao
import com.example.travelapp.data.local.db.dao.ReviewDao
import com.example.travelapp.data.local.db.dao.TripDao
import com.example.travelapp.data.local.db.dao.TripExpenseDao
import com.example.travelapp.data.local.db.dao.UserAccountDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Provider
import javax.inject.Singleton

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `trips` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `days` INTEGER NOT NULL,
                `created_at` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `trip_stops` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `trip_id` INTEGER NOT NULL,
                `place_id` INTEGER NOT NULL,
                `day_number` INTEGER NOT NULL,
                `stop_order` INTEGER NOT NULL,
                `note` TEXT,
                FOREIGN KEY(`trip_id`) REFERENCES `trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                FOREIGN KEY(`place_id`) REFERENCES `places`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_stops_trip_id` ON `trip_stops` (`trip_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_stops_place_id` ON `trip_stops` (`place_id`)")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        CambodiaSeedData.provinces.filter { it.id >= 11L }.forEach { p ->
            db.execSQL(
                "INSERT OR IGNORE INTO provinces (id, name, name_km, region, description, description_km, center_lat, center_lng, best_time_to_visit) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(p.id, p.name, p.nameKm, p.region, p.description, p.descriptionKm, p.centerLat, p.centerLng, p.bestTimeToVisit),
            )
        }
        CambodiaSeedData.places.filter { it.id >= 21L }.forEach { p ->
            db.execSQL(
                "INSERT OR IGNORE INTO places (id, province_id, name, name_km, category, description, description_km, address, latitude, longitude, visitor_price_usd, local_price_usd, price_note, opening_hours, dress_code_note, visitor_tip, image_uri, is_favorite, is_user_added, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(p.id, p.provinceId, p.name, p.nameKm, p.category, p.description, p.descriptionKm, p.address, p.latitude, p.longitude, p.visitorPriceUsd, p.localPriceUsd, p.priceNote, p.openingHours, p.dressCodeNote, p.visitorTip, p.imageUri, if (p.isFavorite) 1 else 0, if (p.isUserAdded) 1 else 0, p.createdAt),
            )
        }
        CambodiaSeedData.reviews.filter { it.id >= 21L }.forEach { r ->
            db.execSQL(
                "INSERT OR IGNORE INTO reviews (id, place_id, author_name, traveler_type, rating, comment, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(r.id, r.placeId, r.authorName, r.travelerType, r.rating, r.comment, r.createdAt),
            )
        }
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `users` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `email` TEXT NOT NULL,
                `password_salt` TEXT NOT NULL,
                `password_hash` TEXT NOT NULL,
                `created_at` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE trips ADD COLUMN province_id INTEGER")
        db.execSQL("ALTER TABLE trips ADD COLUMN start_date_epoch_day INTEGER")
        db.execSQL("ALTER TABLE trips ADD COLUMN people_count INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE trips ADD COLUMN rooms_count INTEGER NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE trips ADD COLUMN budget_usd REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE trips ADD COLUMN members_csv TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE trips ADD COLUMN settled_members_csv TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `trip_expenses` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `trip_id` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `amount_usd` REAL NOT NULL,
                `original_amount` REAL NOT NULL,
                `currency_code` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `payment_method` TEXT NOT NULL,
                `paid_by` TEXT,
                `expense_date_epoch_day` INTEGER NOT NULL,
                `note` TEXT,
                `created_at` INTEGER NOT NULL,
                FOREIGN KEY(`trip_id`) REFERENCES `trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_expenses_trip_id` ON `trip_expenses` (`trip_id`)")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        CambodiaSeedData.places.filter { it.id >= 27L }.forEach { p ->
            db.execSQL(
                "INSERT OR IGNORE INTO places (id, province_id, name, name_km, category, description, description_km, address, latitude, longitude, visitor_price_usd, local_price_usd, price_note, opening_hours, dress_code_note, visitor_tip, image_uri, is_favorite, is_user_added, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(p.id, p.provinceId, p.name, p.nameKm, p.category, p.description, p.descriptionKm, p.address, p.latitude, p.longitude, p.visitorPriceUsd, p.localPriceUsd, p.priceNote, p.openingHours, p.dressCodeNote, p.visitorTip, p.imageUri, if (p.isFavorite) 1 else 0, if (p.isUserAdded) 1 else 0, p.createdAt),
            )
        }
        CambodiaSeedData.reviews.filter { it.id >= 27L }.forEach { r ->
            db.execSQL(
                "INSERT OR IGNORE INTO reviews (id, place_id, author_name, traveler_type, rating, comment, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(r.id, r.placeId, r.authorName, r.travelerType, r.rating, r.comment, r.createdAt),
            )
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideTravelDatabase(
        @ApplicationContext context: Context,
        dbProvider: Provider<TravelDatabase>,
    ): TravelDatabase {
        val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        return Room.databaseBuilder(
            context,
            TravelDatabase::class.java,
            "cambodia_travel.db",
        )
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    seedScope.launch {
                        val database = dbProvider.get()
                        database.provinceDao().insertAll(CambodiaSeedData.provinces)
                        database.placeDao().insertAll(CambodiaSeedData.places)
                        database.reviewDao().insertAll(CambodiaSeedData.reviews)
                    }
                }
            })
            .build()
    }

    @Provides
    fun provideProvinceDao(database: TravelDatabase): ProvinceDao = database.provinceDao()

    @Provides
    fun providePlaceDao(database: TravelDatabase): PlaceDao = database.placeDao()

    @Provides
    fun provideReviewDao(database: TravelDatabase): ReviewDao = database.reviewDao()

    @Provides
    fun provideTripDao(database: TravelDatabase): TripDao = database.tripDao()

    @Provides
    fun provideUserAccountDao(database: TravelDatabase): UserAccountDao = database.userAccountDao()

    @Provides
    fun provideTripExpenseDao(database: TravelDatabase): TripExpenseDao = database.tripExpenseDao()
}
