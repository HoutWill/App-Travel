package com.example.travelapp.feature.addplace

import com.example.travelapp.core.designsystem.component.PlaceFormValues
import com.example.travelapp.domain.model.Province

data class AddPlaceUiState(
    val values: PlaceFormValues = PlaceFormValues(),
    val provinces: List<Province> = emptyList(),
    val nameError: String? = null,
    val descriptionError: String? = null,
    val submitError: String? = null,
    val isSaving: Boolean = false,
    val savedPlaceId: Long? = null,
    val hasCustomCoordinates: Boolean = false,
)
