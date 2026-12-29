package com.example.travelapp.domain.model

data class UserPreferences(
    val travelerMode: TravelerMode = TravelerMode.VISITOR,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val userRole: UserRole = UserRole.USER,
    val hasSeenIntro: Boolean = false,
    val showKhrPrimary: Boolean = false,
    val khrRate: Int = 4100,
    val largeTextEnabled: Boolean = false,
    val displayZoom: Float = 1.0f,
    val autoSlideHero: Boolean = true,
    val showKhmerNames: Boolean = true,
    val useMiles: Boolean = false,
    val offlineMapCache: Boolean = true,
    val defaultStartCity: String = "Phnom Penh",
    val defaultAuthorName: String = "",
    val currentUserId: Long = 0L,
    val currentUserName: String = "",
) {
    val isSignedIn: Boolean get() = currentUserId > 0L && currentUserName.isNotBlank()
}
