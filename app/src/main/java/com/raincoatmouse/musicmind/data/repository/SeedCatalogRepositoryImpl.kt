package com.raincoatmouse.musicmind.data.repository

import android.content.Context
import com.raincoatmouse.musicmind.core.database.SeedAlbumDao
import com.raincoatmouse.musicmind.core.database.SeedAlbumEntity
import com.raincoatmouse.musicmind.core.network.SeedCatalogApi
import com.raincoatmouse.musicmind.domain.model.SeedAlbum
import com.raincoatmouse.musicmind.domain.model.SeedCatalog
import com.raincoatmouse.musicmind.domain.repository.SeedCatalogRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class SeedCatalogRepositoryImpl(
    private val context: Context,
    private val seedAlbumDao: SeedAlbumDao,
    private val seedCatalogApi: SeedCatalogApi,
    private val remoteCatalogUrl: String,
    private val json: Json,
) : SeedCatalogRepository {
    override fun observeSeedAlbums(): Flow<List<SeedAlbum>> = seedAlbumDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun refreshCatalog(): Result<List<SeedAlbum>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val catalog =
                    runCatching {
                        seedCatalogApi.fetchCatalog(remoteCatalogUrl)
                    }.getOrElse {
                        loadBundledFallback()
                    }
                seedAlbumDao.upsertAll(catalog.albums.map { it.toEntity() })
                catalog.albums
            }
        }

    private fun loadBundledFallback(): SeedCatalog {
        val raw = context.assets.open("seed_albums.json").bufferedReader().use { it.readText() }
        return json.decodeFromString<SeedCatalog>(raw)
    }

    private fun SeedAlbumEntity.toDomain(): SeedAlbum =
        SeedAlbum(
            id = id,
            title = title,
            artist = artist,
            year = year,
            tags = tagsCsv.split(",").map(String::trim).filter(String::isNotEmpty),
            curatorNote = curatorNote,
            story = story,
            listenFor = listenFor,
            bestMoment = bestMoment,
            recordedAt = recordedAt,
            streamingUrl = streamingUrl,
            coverUrl = coverUrl,
            scene = scene,
        )

    private fun SeedAlbum.toEntity(): SeedAlbumEntity =
        SeedAlbumEntity(
            id = id,
            title = title,
            artist = artist,
            year = year,
            tagsCsv = tags.joinToString(","),
            curatorNote = curatorNote,
            story = story,
            listenFor = listenFor,
            bestMoment = bestMoment,
            recordedAt = recordedAt,
            streamingUrl = streamingUrl,
            coverUrl = coverUrl,
            scene = scene,
        )
}
