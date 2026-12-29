package com.example.travelapp.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.travelapp.data.local.db.entity.ProvinceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProvinceDao {
    @Query("SELECT * FROM provinces ORDER BY name ASC")
    fun observeAll(): Flow<List<ProvinceEntity>>

    @Query("SELECT * FROM provinces WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ProvinceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(provinces: List<ProvinceEntity>)
}
