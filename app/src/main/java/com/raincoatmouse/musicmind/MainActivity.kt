package com.raincoatmouse.musicmind

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.raincoatmouse.musicmind.core.player.PlaybackService
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import com.raincoatmouse.musicmind.ui.navigation.MusicMindApp
import com.raincoatmouse.musicmind.ui.theme.MusicMindTheme

class MainActivity : ComponentActivity() {
    private var openPlayerEvent by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumePlayerIntent(intent)

        val appContainer = (application as MusicMindApplication).appContainer

        setContent {
            val preferences by appContainer.preferencesDataStore.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            MusicMindTheme(themeMode = preferences.themeMode) {
                MusicMindApp(
                    appContainer = appContainer,
                    openPlayerEvent = openPlayerEvent,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumePlayerIntent(intent)
    }

    private fun consumePlayerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(PlaybackService.EXTRA_OPEN_PLAYER, false) == true) {
            openPlayerEvent += 1
            intent.removeExtra(PlaybackService.EXTRA_OPEN_PLAYER)
        }
    }
}
