package com.example.travelapp.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.travelapp.data.local.db.entity.PlaceEntity
import com.example.travelapp.data.local.db.relation.PlaceWithStats
import kotlinx.coroutines.flow.Flow

private const val PLACE_WITH_STATS_QUERY = """
    SELECT
        p.*,
        pr.name AS province_name,
        COALESCE(AVG(r.rating), 0.0) AS average_rating,
        COUNT(r.id) AS review_count,
        COALESCE(AVG(CASE WHEN r.traveler_type = 'LOCAL' THEN r.rating END), 0.0) AS local_average_rating,
        COALESCE(AVG(CASE WHEN r.traveler_type = 'VISITOR' THEN r.rating END), 0.0) AS visitor_average_rating
    FROM places p
    INNER JOIN provinces pr ON pr.id = p.province_id
    LEFT JOIN reviews r ON r.place_id = p.id
"""

@Dao
interface PlaceDao {
    @Query("$PLACE_WITH_STATS_QUERY GROUP BY p.id ORDER BY p.name ASC")
    fun observeAllWithStats(): Flow<List<PlaceWithStats>>

    @Query("$PLACE_WITH_STATS_QUERY WHERE p.id = :placeId GROUP BY p.id LIMIT 1")
    fun observeByIdWithStats(placeId: Long): Flow<PlaceWithStats?>

    @Query("SELECT * FROM places WHERE id = :placeId LIMIT 1")
    suspend fun getEntityById(placeId: Long): PlaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(place: PlaceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(places: List<PlaceEntity>)

    @Update
    suspend fun update(place: PlaceEntity)

    @Query("UPDATE places SET is_favorite = :isFavorite WHERE id = :placeId")
    suspend fun updateFavorite(placeId: Long, isFavorite: Boolean)

    @Query("DELETE FROM places WHERE id = :placeId")
    suspend fun deleteById(placeId: Long)
}
