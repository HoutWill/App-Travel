package com.example.travelapp.domain.model

data class UserPreferences(
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val userRole: UserRole = UserRole.USER,
    val hasSeenIntro: Boolean = false,
    val showKhrPrimary: Boolean = false,
    val defaultAuthorName: String = "",
    val currentUserId: Long = 0L,
    val currentUserName: String = "",
) {
    val isSignedIn: Boolean get() = currentUserId > 0L && currentUserName.isNotBlank()
}
