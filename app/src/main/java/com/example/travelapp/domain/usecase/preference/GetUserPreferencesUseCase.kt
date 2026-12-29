package com.example.travelapp.domain.usecase.preference

import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetUserPreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
) {
    operator fun invoke(): Flow<UserPreferences> = preferencesRepository.observePreferences()
}
