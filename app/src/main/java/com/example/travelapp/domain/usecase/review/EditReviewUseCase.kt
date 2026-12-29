package com.example.travelapp.domain.usecase.review

import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.repository.ReviewRepository
import javax.inject.Inject

class EditReviewUseCase @Inject constructor(
    private val reviewRepository: ReviewRepository,
) {
    suspend operator fun invoke(review: Review): Result<Unit> {
        if (review.id <= 0L) {
            return Result.failure(IllegalArgumentException("Review not found"))
        }
        if (review.authorName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your name"))
        }
        if (review.rating !in 1..5) {
            return Result.failure(IllegalArgumentException("Choose 1 to 5 stars"))
        }
        if (review.comment.isBlank()) {
            return Result.failure(IllegalArgumentException("Write a short comment"))
        }
        reviewRepository.editReview(review)
        return Result.success(Unit)
    }
}
