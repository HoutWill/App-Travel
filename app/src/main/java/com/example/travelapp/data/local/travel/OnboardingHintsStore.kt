package com.example.travelapp.data.local.travel

import android.content.Context

/**
 * Tracks one-time dismissible first-time user hints across key screens.
 */
object OnboardingHintsStore {
    private const val PREFS_NAME = "onboarding_hints_prefs"

    const val KEY_HOME_START_HERE = "hint_home_start_here"

    fun shouldShow(context: Context, key: String): Boolean =
        !context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(key, false)

    fun dismiss(context: Context, key: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, true)
            .apply()
    }

    fun resetAll(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
