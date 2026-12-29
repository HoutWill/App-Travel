package com.example.travelapp.domain.usecase.place

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Review
import com.example.travelapp.domain.repository.PlaceRepository
import com.example.travelapp.domain.repository.ReviewRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetPlaceDetailUseCase @Inject constructor(
    private val placeRepository: PlaceRepository,
    private val reviewRepository: ReviewRepository,
) {
    fun observePlace(placeId: Long): Flow<Place?> = placeRepository.observePlaceById(placeId)

    fun observeReviews(placeId: Long): Flow<List<Review>> = reviewRepository.observeReviewsForPlace(placeId)
}
