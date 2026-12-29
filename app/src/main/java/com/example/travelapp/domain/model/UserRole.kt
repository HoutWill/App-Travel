package com.example.travelapp.domain.model

enum class UserRole(val label: String) {
    USER("User"),
    ADMIN("Admin");

    val isAdmin: Boolean
        get() = this == ADMIN

    companion object {
        fun fromName(name: String?): UserRole =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: USER
    }
}
