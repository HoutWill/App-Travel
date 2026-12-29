package com.example.travelapp.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.travelapp.data.local.db.entity.TripEntity
import com.example.travelapp.data.local.db.entity.TripStopEntity
import com.example.travelapp.data.local.db.relation.TripWithCount
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {
    @Query(
        """
        SELECT t.*, COUNT(s.id) AS stop_count
        FROM trips t
        LEFT JOIN trip_stops s ON s.trip_id = t.id
        GROUP BY t.id
        ORDER BY t.created_at DESC
        """
    )
    fun observeAllWithCount(): Flow<List<TripWithCount>>

    @Query(
        """
        SELECT t.*, COUNT(s.id) AS stop_count
        FROM trips t
        LEFT JOIN trip_stops s ON s.trip_id = t.id
        WHERE t.id = :tripId
        GROUP BY t.id
        LIMIT 1
        """
    )
    fun observeByIdWithCount(tripId: Long): Flow<TripWithCount?>

    @Query(
        """
        SELECT * FROM trip_stops
        WHERE trip_id = :tripId
        ORDER BY day_number ASC, stop_order ASC, id ASC
        """
    )
    fun observeStopsForTrip(tripId: Long): Flow<List<TripStopEntity>>

    @Query("SELECT COALESCE(MAX(stop_order), 0) FROM trip_stops WHERE trip_id = :tripId AND day_number = :dayNumber")
    suspend fun getMaxOrderForDay(tripId: Long, dayNumber: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStop(stop: TripStopEntity): Long

    @Query("DELETE FROM trip_stops WHERE id = :stopId")
    suspend fun deleteStopById(stopId: Long)
}
