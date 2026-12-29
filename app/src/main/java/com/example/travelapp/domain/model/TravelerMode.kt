package com.example.travelapp.domain.model

enum class TravelerMode(val label: String) {
    VISITOR("Visitor"),
    LOCAL("Local");

    companion object {
        fun fromName(name: String?): TravelerMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: VISITOR
    }
}
