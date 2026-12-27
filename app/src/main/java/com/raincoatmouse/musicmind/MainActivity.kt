package com.raincoatmouse.musicmind

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.ui.navigation.MusicMindApp
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as MusicMindApplication).appContainer

        setContent {
            val preferences by appContainer.preferencesDataStore.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            MusicMindTheme(themeMode = preferences.themeMode) {
                MusicMindApp(appContainer = appContainer)
            }
        }
    }
}
