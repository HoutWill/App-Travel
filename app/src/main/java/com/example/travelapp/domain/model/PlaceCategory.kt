package com.example.travelapp.domain.model

enum class PlaceCategory(val label: String) {
    TEMPLE("Temple"),
    BEACH("Beach"),
    NATURE("Nature"),
    CULTURE("Culture"),
    FOOD("Food"),
    HIDDEN_GEM("Hidden gem");

    companion object {
        fun fromName(name: String): PlaceCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CULTURE
    }
}
