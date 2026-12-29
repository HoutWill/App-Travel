package com.example.travelapp.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.travelapp.data.local.db.entity.TripExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TripExpenseDao {
    @Query(
        """
        SELECT * FROM trip_expenses
        WHERE trip_id = :tripId
        ORDER BY expense_date_epoch_day DESC, created_at DESC
        """
    )
    fun observeByTripId(tripId: Long): Flow<List<TripExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TripExpenseEntity): Long

    @Update
    suspend fun update(entity: TripExpenseEntity)

    @Query("DELETE FROM trip_expenses WHERE id = :expenseId")
    suspend fun deleteById(expenseId: Long)
}
