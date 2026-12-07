package com.amanai.app

import androidx.compose.runtime.Composable
import com.amanai.app.navigation.AppNavGraph
import com.amanai.app.theme.AmanAiTheme

import com.amanai.data.local.PreferenceManager

@Composable
fun AmanAiApp(preferenceManager: PreferenceManager, startRoute: String? = null) {
    AmanAiTheme {
        AppNavGraph(
            preferenceManager = preferenceManager,
            startDestination = startRoute ?: com.amanai.app.navigation.Routes.SPLASH
        )
    }
}
