package com.example.travelapp.domain.model

enum class TransportMode(val label: String, val priceTierLabel: String) {
    BUS("Bus", "Low"),
    MINIVAN("Van", "Normal"),
    MOTORBIKE("Motorbike", "Low"),
    FERRY("Boat", "Normal"),
    TAXI("Taxi", "High"),
    FLIGHT("Flight", "High"),
}

data class TransportOption(
    val mode: TransportMode,
    val duration: String,
    val priceUsdRange: String,
    val minPriceUsd: Double,
    val tip: String,
)

data class CityRoute(
    val fromCity: String,
    val toCity: String,
    val distanceKm: Int,
    val options: List<TransportOption>,
)
