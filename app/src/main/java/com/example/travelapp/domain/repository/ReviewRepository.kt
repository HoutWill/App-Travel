package com.example.travelapp.domain.repository

import com.example.travelapp.domain.model.Review
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    fun observeReviewsForPlace(placeId: Long): Flow<List<Review>>
    suspend fun addReview(review: Review): Long
    suspend fun editReview(review: Review)
    suspend fun deleteReview(reviewId: Long)
}
