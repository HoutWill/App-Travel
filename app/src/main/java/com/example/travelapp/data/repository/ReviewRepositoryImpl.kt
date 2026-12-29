package com.example.travelapp.data.repository

import com.example.travelapp.data.local.db.dao.ReviewDao
import com.example.travelapp.data.mapper.toDomain
import com.example.travelapp.data.mapper.toEntity
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.repository.ReviewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val reviewDao: ReviewDao,
) : ReviewRepository {

    override fun observeReviewsForPlace(placeId: Long): Flow<List<Review>> =
        reviewDao.observeForPlace(placeId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun addReview(review: Review): Long =
        reviewDao.insert(review.copy(id = 0L).toEntity())

    override suspend fun editReview(review: Review) {
        reviewDao.update(review.toEntity())
    }

    override suspend fun deleteReview(reviewId: Long) {
        reviewDao.deleteById(reviewId)
    }
}
