package com.example.travelapp.feature.editplace

import com.example.travelapp.core.designsystem.component.PlaceFormValues
import com.example.travelapp.domain.model.Place
import com.example.travelapp.domain.model.Province

data class EditPlaceUiState(
    val isLoading: Boolean = true,
    val originalPlace: Place? = null,
    val values: PlaceFormValues = PlaceFormValues(),
    val provinces: List<Province> = emptyList(),
    val nameError: String? = null,
    val descriptionError: String? = null,
    val submitError: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
)
