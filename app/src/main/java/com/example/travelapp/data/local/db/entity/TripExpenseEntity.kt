package com.example.travelapp.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trip_expenses",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("trip_id"),
    ],
)
data class TripExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "trip_id") val tripId: Long,
    val title: String,
    @ColumnInfo(name = "amount_usd") val amountUsd: Double,
    @ColumnInfo(name = "original_amount") val originalAmount: Double,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    val category: String,
    @ColumnInfo(name = "payment_method") val paymentMethod: String,
    @ColumnInfo(name = "paid_by") val paidBy: String? = null,
    @ColumnInfo(name = "expense_date_epoch_day") val expenseDateEpochDay: Long,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)
