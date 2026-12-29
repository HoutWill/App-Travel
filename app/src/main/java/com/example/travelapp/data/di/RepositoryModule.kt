package com.example.travelapp.data.di

import com.example.travelapp.data.repository.AuthRepositoryImpl
import com.example.travelapp.data.repository.PlaceRepositoryImpl
import com.example.travelapp.data.repository.PreferencesRepositoryImpl
import com.example.travelapp.data.repository.ReviewRepositoryImpl
import com.example.travelapp.data.repository.TripRepositoryImpl
import com.example.travelapp.domain.repository.AuthRepository
import com.example.travelapp.domain.repository.PlaceRepository
import com.example.travelapp.domain.repository.PreferencesRepository
import com.example.travelapp.domain.repository.ReviewRepository
import com.example.travelapp.domain.repository.TripRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindPlaceRepository(impl: PlaceRepositoryImpl): PlaceRepository

    @Binds
    @Singleton
    abstract fun bindReviewRepository(impl: ReviewRepositoryImpl): ReviewRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository
}
