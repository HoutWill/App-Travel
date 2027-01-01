package com.example.travelapp.core.navigation

import kotlinx.serialization.Serializable

@Serializable
data object IntroRoute

@Serializable
data object HomeRoute

@Serializable
data class ExploreRoute(
    val initialCategory: String? = null,
    val initialProvinceId: Long? = null,
)

@Serializable
data object MapRoute

@Serializable
data class FeaturedArea3DRoute(
    val initialPlaceId: Long? = null,
    val initialLat: Double? = null,
    val initialLng: Double? = null,
    val autoOrbit: Boolean = false,
    val areaId: String? = null,
)

@Serializable
data object PhnomKulenTerrainRoute

@Serializable
data object SavedRoute

@Serializable
data object SettingsRoute

@Serializable
data class RoutesRoute(
    val initialToCity: String? = null,
)

@Serializable
data object TripsRoute

@Serializable
data class PlanTripRoute(
    val initialBudgetUsd: Double? = null,
    val initialStartDateEpochDay: Long? = null,
    val initialProvinceId: Long? = null,
)

@Serializable
data class TripDetailRoute(val tripId: Long)

@Serializable
data class TripMapRoute(
    val tripId: Long,
    val dayNumber: Int = 1,
)

@Serializable
data class PlaceDetailRoute(val placeId: Long)

@Serializable
data class AddPlaceRoute(
    val initialLat: Double? = null,
    val initialLng: Double? = null,
)

@Serializable
data class EditPlaceRoute(val placeId: Long)

@Serializable
data object ProfileRoute

@Serializable
data class ExpenseRoute(
    val openAddExpense: Boolean = false,
)

@Serializable
data object RentRoute

@Serializable
data object SosRoute

@Serializable
data object CalendarRoute

@Serializable
data object SocialRoute

@Serializable
data class HistoryRoute(
    val initialProvinceId: Long? = null,
)

@Serializable
data object FoodRoute

@Serializable
data object TipsRoute

@Serializable
data object PlatformsRoute
