package com.example.travelapp

import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.PlaceCategory
import com.example.travelapp.domain.usecase.place.AddPlaceUseCase
import com.example.travelapp.domain.usecase.place.DeletePlaceUseCase
import com.example.travelapp.domain.usecase.place.EditPlaceUseCase
import com.example.travelapp.fakes.FakePlaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceCrudUseCasesTest {
    @Test
    fun addEditDeletePlaceLifecycleWorks() = runTest {
        val repo = FakePlaceRepository()
        val addPlace = AddPlaceUseCase(repo)
        val editPlace = EditPlaceUseCase(repo)
        val deletePlace = DeletePlaceUseCase(repo)

        // Blank name rejected
        val invalid = addPlace(
            Place(
                provinceId = 1, name = "", category = PlaceCategory.NATURE,
                description = "Nice waterfall", address = "", latitude = 12.0, longitude = 104.0,
            )
        )
        assertTrue(invalid.isFailure)

        // Add
        val newPlace = Place(
            provinceId = 4, name = "Secret Cave", category = PlaceCategory.HIDDEN_GEM,
            description = "Quiet limestone cave", address = "Kampot", latitude = 10.6, longitude = 104.2,
            visitorPriceUsd = 2.0, localPriceUsd = 0.0,
        )
        val newId = addPlace(newPlace).getOrThrow()
        assertEquals(1, repo.observePlaces().first().size)

        // Edit
        val saved = repo.observePlaceById(newId).first()!!
        assertTrue(editPlace(saved.copy(name = "Kampot Secret Cave")).isSuccess)
        assertEquals("Kampot Secret Cave", repo.observePlaceById(newId).first()?.name)

        // Delete
        assertTrue(deletePlace(newId).isSuccess)
        assertTrue(repo.observePlaces().first().isEmpty())
    }
}
