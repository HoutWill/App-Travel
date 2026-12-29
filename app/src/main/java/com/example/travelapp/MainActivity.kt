package com.example.travelapp

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.travelapp.core.designsystem.theme.TravelAppTheme
import com.example.travelapp.core.navigation.TravelNavHost
import com.example.travelapp.domain.model.ThemeMode
import com.example.travelapp.domain.model.UserPreferences
import com.example.travelapp.domain.repository.PreferencesRepository
import com.example.travelapp.feature.intro.IntroScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_ADD_EXPENSE = "com.example.travelapp.action.ADD_EXPENSE"
    }

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    private var pendingShortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            val prefsOrNull by preferencesRepository.observePreferences()
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = prefsOrNull ?: UserPreferences()

            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            var isReplayingIntro by rememberSaveable { mutableStateOf(false) }

            TravelAppTheme(darkTheme = darkTheme) {
                val loadedPrefs = prefsOrNull
                if (loadedPrefs != null) {
                    if (!loadedPrefs.hasSeenIntro || isReplayingIntro) {
                        IntroScreen(
                            onFinish = { isReplayingIntro = false },
                        )
                    } else {
                        TravelNavHost(
                            onReplayIntro = { isReplayingIntro = true },
                            openAddExpenseRequested = pendingShortcutAction == ACTION_ADD_EXPENSE,
                            onConsumeShortcut = { pendingShortcutAction = null },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        if (intent?.action == ACTION_ADD_EXPENSE) {
            pendingShortcutAction = ACTION_ADD_EXPENSE
        }
    }
}
