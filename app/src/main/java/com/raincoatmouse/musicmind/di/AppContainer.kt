package com.raincoatmouse.musicmind.di

import android.content.Context
import com.raincoatmouse.musicmind.BuildConfig
import com.raincoatmouse.musicmind.core.common.RateLimiterInterceptor
import com.raincoatmouse.musicmind.core.database.MusicMindDatabase
import com.raincoatmouse.musicmind.core.datastore.UserPreferencesDataStore
import com.raincoatmouse.musicmind.core.network.LrcLibApi
import com.raincoatmouse.musicmind.core.network.MusicBrainzApi
import com.raincoatmouse.musicmind.core.network.SeedCatalogApi
import com.raincoatmouse.musicmind.data.repository.SeedCatalogRepositoryImpl
import com.raincoatmouse.musicmind.data.repository.SpotlightRepositoryImpl
import com.raincoatmouse.musicmind.data.repository.UserListRepositoryImpl
import com.raincoatmouse.musicmind.domain.repository.SeedCatalogRepository
import com.raincoatmouse.musicmind.domain.repository.SpotlightRepository
import com.raincoatmouse.musicmind.domain.repository.UserListRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Manual DI container scoped to the application lifecycle.
 */
class AppContainer(context: Context) {
    private val json: Json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val jsonMediaType = "application/json".toMediaType()

    private val baseOkHttpClient: OkHttpClient =
        OkHttpClient.Builder()
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                        },
                    )
                }
            }
            .build()

    private val musicBrainzOkHttpClient: OkHttpClient =
        baseOkHttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(6))
            .readTimeout(java.time.Duration.ofSeconds(8))
            .addInterceptor(
                RateLimiterInterceptor(
                    minIntervalMs = 1_100L,
                    userAgent = BuildConfig.MUSICBRAINZ_USER_AGENT,
                ),
            )
            .build()

    private val seedCatalogApi: SeedCatalogApi =
        Retrofit.Builder()
            .baseUrl("https://raw.githubusercontent.com/")
            .client(baseOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(SeedCatalogApi::class.java)

    val musicBrainzApi: MusicBrainzApi =
        Retrofit.Builder()
            .baseUrl("https://musicbrainz.org/ws/2/")
            .client(musicBrainzOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(MusicBrainzApi::class.java)

    val lrcLibApi: LrcLibApi =
        Retrofit.Builder()
            .baseUrl("https://lrclib.net/")
            .client(baseOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(LrcLibApi::class.java)

    val database: MusicMindDatabase = MusicMindDatabase.create(context)
    val preferencesDataStore: UserPreferencesDataStore = UserPreferencesDataStore(context)

    val seedCatalogRepository: SeedCatalogRepository =
        SeedCatalogRepositoryImpl(
            context = context,
            seedAlbumDao = database.seedAlbumDao(),
            seedCatalogApi = seedCatalogApi,
            remoteCatalogUrl = BuildConfig.SEED_CATALOG_URL,
            json = json,
        )

    val spotlightRepository: SpotlightRepository =
        SpotlightRepositoryImpl(
            seedAlbumDao = database.seedAlbumDao(),
            spotlightDao = database.spotlightDao(),
        )

    val userListRepository: UserListRepository =
        UserListRepositoryImpl(
            userListDao = database.userListDao(),
        )

    val odesliApi: com.raincoatmouse.musicmind.core.network.OdesliApi =
        Retrofit.Builder()
            .baseUrl("https://api.song.link/")
            .client(baseOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(com.raincoatmouse.musicmind.core.network.OdesliApi::class.java)

    val iTunesApi: com.raincoatmouse.musicmind.core.network.ITunesApi =
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(baseOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(com.raincoatmouse.musicmind.core.network.ITunesApi::class.java)

    val lastFmApi: com.raincoatmouse.musicmind.core.network.LastFmApi =
        Retrofit.Builder()
            .baseUrl("https://ws.audioscrobbler.com/")
            .client(baseOkHttpClient)
            .addConverterFactory(json.asConverterFactory(jsonMediaType))
            .build()
            .create(com.raincoatmouse.musicmind.core.network.LastFmApi::class.java)

    val albumRepository: com.raincoatmouse.musicmind.domain.repository.AlbumRepository =
        com.raincoatmouse.musicmind.data.repository.AlbumRepositoryImpl(
            seedAlbumDao = database.seedAlbumDao(),
            albumCacheDao = database.albumCacheDao(),
            musicBrainzApi = musicBrainzApi,
            lrcLibApi = lrcLibApi,
            odesliApi = odesliApi,
            iTunesApi = iTunesApi,
            lastFmApi = lastFmApi,
            lastFmApiKey = BuildConfig.LASTFM_API_KEY,
        )

    val localAudioPlayer: com.raincoatmouse.musicmind.core.player.LocalAudioPlayerController =
        com.raincoatmouse.musicmind.core.player.LocalAudioPlayerController(context)

    val firebaseManager: com.raincoatmouse.musicmind.core.firebase.FirebaseManager =
        com.raincoatmouse.musicmind.core.firebase.FirebaseManager(context)

    val firestoreSyncManager: com.raincoatmouse.musicmind.core.firebase.FirestoreSyncManager =
        com.raincoatmouse.musicmind.core.firebase.FirestoreSyncManager(
            context = context,
            userListDao = database.userListDao(),
        )

    val vinylCafeManager: com.raincoatmouse.musicmind.core.firebase.VinylCafeManager =
        com.raincoatmouse.musicmind.core.firebase.VinylCafeManager(context)
}
