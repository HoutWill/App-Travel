package com.example.travelapp.domain.usecase.review

import com.example.travelapp.domain.repository.ReviewRepository
import javax.inject.Inject

class DeleteReviewUseCase @Inject constructor(
    private val reviewRepository: ReviewRepository,
) {
    suspend operator fun invoke(reviewId: Long): Result<Unit> {
        if (reviewId <= 0L) {
            return Result.failure(IllegalArgumentException("Review not found"))
        }
        reviewRepository.deleteReview(reviewId)
        return Result.success(Unit)
    }
}
