package com.example.travelapp.domain.model

enum class TransportMode(
    val label: String,
    val priceTierLabel: String,
    val shortHint: String,
    val isIntercityBooking: Boolean,
) {
    BUS("Normal Bus", "Low", "Daytime AC coach, big luggage", isIntercityBooking = true),
    SLEEPER_BUS("Sleeper Bus", "Low", "Overnight lie-flat bed, saves a hotel night", isIntercityBooking = true),
    MINIVAN("Express Van", "Normal", "Faster 11-15 seat van, frequent departures", isIntercityBooking = true),
    MOTORBIKE("Motorbike", "Low", "Self-ride freedom & scenic stops", isIntercityBooking = false),
    FERRY("Speed Boat", "Normal", "Fast ferry to the islands", isIntercityBooking = true),
    TAXI("Private Taxi", "High", "AC car door-to-door, up to 4 people", isIntercityBooking = true),
    FLIGHT("Flight", "High", "Fastest domestic airport hop", isIntercityBooking = true),
}

data class TransportOption(
    val mode: TransportMode,
    val duration: String,
    val priceUsdRange: String,
    val minPriceUsd: Double,
    val tip: String,
    val operators: String = "",
    val maxPriceUsd: Double = minPriceUsd,
    val durationMinutes: Int = 0,
    val isPerVehicle: Boolean = false,
) {
    val estimatedAvgUsd: Double
        get() = (minPriceUsd + maxPriceUsd) / 2.0
}

data class CityRoute(
    val fromCity: String,
    val toCity: String,
    val distanceKm: Int,
    val options: List<TransportOption>,
    val viaCity: String? = null,
    val legSummaries: List<String> = emptyList(),
) {
    val isTransfer: Boolean
        get() = viaCity != null
}
