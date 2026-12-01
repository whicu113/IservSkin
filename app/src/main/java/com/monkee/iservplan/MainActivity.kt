package com.monkee.iservplan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import com.monkee.iservplan.data.PrefsManager
import com.monkee.iservplan.ui.screens.MainScreen
import com.monkee.iservplan.ui.screens.SetupScreen
import com.monkee.iservplan.ui.theme.IServPlanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefsManager = PrefsManager(applicationContext)

        setContent {
            IServPlanTheme(darkTheme = isSystemInDarkTheme()) {
                AppNavigation(prefsManager)
            }
        }
    }
}

/**
 * Simple two-screen navigation:
 *   - SetupScreen (course entry) → shown on first launch or when editing courses
 *   - MainScreen (WebView with IServ) → main view after setup
 */
@Composable
private fun AppNavigation(prefsManager: PrefsManager) {
    var currentScreen by remember {
        mutableStateOf(
            if (prefsManager.isSetupComplete && prefsManager.courses.isNotEmpty())
                Screen.Main
            else
                Screen.Setup
        )
    }

    when (currentScreen) {
        Screen.Setup -> {
            SetupScreen(
                initialCourses = prefsManager.courses,
                isFirstSetup = !prefsManager.isSetupComplete,
                suggestedEntries = prefsManager.getCourseSuggestions(),
                onComplete = { courses ->
                    prefsManager.courses = courses
                    prefsManager.isSetupComplete = true
                    currentScreen = Screen.Main
                }
            )
        }

        Screen.Main -> {
            MainScreen(
                prefsManager = prefsManager,
                onNavigateToSetup = {
                    currentScreen = Screen.Setup
                }
            )
        }
    }
}

private enum class Screen {
    Setup,
    Main
}
