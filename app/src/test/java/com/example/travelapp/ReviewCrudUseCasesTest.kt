package com.example.travelapp

import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.model.TravelerMode
import com.example.travelapp.domain.usecase.review.AddReviewUseCase
import com.example.travelapp.domain.usecase.review.DeleteReviewUseCase
import com.example.travelapp.domain.usecase.review.EditReviewUseCase
import com.example.travelapp.fakes.FakeReviewRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewCrudUseCasesTest {
    @Test
    fun addEditDeleteReviewLifecycleWorks() = runTest {
        val repo = FakeReviewRepository()
        val addReview = AddReviewUseCase(repo)
        val editReview = EditReviewUseCase(repo)
        val deleteReview = DeleteReviewUseCase(repo)

        // Invalid rating rejected
        val badRating = addReview(
            Review(placeId = 1, authorName = "Dara", travelerType = TravelerMode.LOCAL, rating = 6, comment = "Great")
        )
        assertTrue(badRating.isFailure)

        // Add
        val id = addReview(
            Review(placeId = 1, authorName = "Dara", travelerType = TravelerMode.LOCAL, rating = 4, comment = "Nice spot")
        ).getOrThrow()
        assertEquals(1, repo.currentAll().size)

        // Edit
        val original = repo.currentAll().first()
        assertTrue(editReview(original.copy(rating = 5, comment = "Even better at sunrise")).isSuccess)
        assertEquals(5, repo.currentAll().first().rating)

        // Delete
        assertTrue(deleteReview(id).isSuccess)
        assertTrue(repo.currentAll().isEmpty())
    }
}
