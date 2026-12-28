package com.raincoatmouse.musicmind.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.raincoatmouse.musicmind.domain.model.StreamingPlatform
import com.raincoatmouse.musicmind.domain.model.ThemeMode
import com.raincoatmouse.musicmind.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "music_mind_preferences",
)

class UserPreferencesDataStore(
    private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERRED_STREAMING = stringPreferencesKey("preferred_streaming_platform")
        val DYNAMIC_ARTWORK_TINT = booleanPreferencesKey("dynamic_artwork_tint_enabled")
        val VINYL_CRACKLE = booleanPreferencesKey("vinyl_crackle_enabled")
        val LAST_SPOTLIGHT_DATE = stringPreferencesKey("last_spotlight_date")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_csv")
    }

    val preferences: Flow<UserPreferences> =
        context.userPreferencesDataStore.data.map { prefs ->
            UserPreferences(
                themeMode =
                    prefs[Keys.THEME_MODE]
                        ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                        ?: ThemeMode.DARK_VINYL,
                preferredStreamingPlatform =
                    prefs[Keys.PREFERRED_STREAMING]
                        ?.let { runCatching { StreamingPlatform.valueOf(it) }.getOrNull() }
                        ?: StreamingPlatform.ASK,
                dynamicArtworkTintEnabled = prefs[Keys.DYNAMIC_ARTWORK_TINT] ?: true,
                vinylCrackleEnabled = prefs[Keys.VINYL_CRACKLE] ?: false,
                lastSpotlightDate = prefs[Keys.LAST_SPOTLIGHT_DATE],
            )
        }

    val recentSearches: Flow<List<String>> =
        context.userPreferencesDataStore.data.map { prefs ->
            prefs[Keys.RECENT_SEARCHES]
                ?.split("||")
                ?.map(String::trim)
                ?.filter(String::isNotEmpty)
                ?: emptyList()
        }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        context.userPreferencesDataStore.edit { prefs ->
            val current =
                prefs[Keys.RECENT_SEARCHES]
                    ?.split("||")
                    ?.map(String::trim)
                    ?.filter { it.isNotEmpty() && !it.equals(trimmed, ignoreCase = true) }
                    ?: emptyList()
            prefs[Keys.RECENT_SEARCHES] = (listOf(trimmed) + current).take(8).joinToString("||")
        }
    }

    suspend fun clearRecentSearches() {
        context.userPreferencesDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPreferredStreaming(platform: StreamingPlatform) {
        context.userPreferencesDataStore.edit { it[Keys.PREFERRED_STREAMING] = platform.name }
    }

    suspend fun setDynamicArtworkTint(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.DYNAMIC_ARTWORK_TINT] = enabled }
    }

    suspend fun setVinylCrackle(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.VINYL_CRACKLE] = enabled }
    }

    suspend fun setLastSpotlightDate(dateKey: String) {
        context.userPreferencesDataStore.edit { it[Keys.LAST_SPOTLIGHT_DATE] = dateKey }
    }
}
