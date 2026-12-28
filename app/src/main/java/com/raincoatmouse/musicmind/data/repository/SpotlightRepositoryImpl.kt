package com.raincoatmouse.musicmind.data.repository

import com.raincoatmouse.musicmind.core.database.SeedAlbumDao
import com.raincoatmouse.musicmind.core.database.SeedAlbumEntity
import com.raincoatmouse.musicmind.core.database.SpotlightDao
import com.raincoatmouse.musicmind.core.database.SpotlightHistoryEntity
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.SpotlightStatus
import com.raincoatmouse.musicmind.domain.repository.SpotlightRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SpotlightRepositoryImpl(
    private val seedAlbumDao: SeedAlbumDao,
    private val spotlightDao: SpotlightDao,
) : SpotlightRepository {
    override fun observeTodaySpotlight(dateKey: String): Flow<Album?> =
        spotlightDao.observeActiveForDate(dateKey).map { entry ->
            entry?.let { seedAlbumDao.getById(it.albumId)?.toSpotlightAlbum() }
        }

    override suspend fun ensureDailySpotlight(dateKey: String): Result<Album?> =
        runCatching {
            val existing = spotlightDao.getActiveForDate(dateKey)
            if (existing != null) {
                return@runCatching seedAlbumDao.getById(existing.albumId)?.toSpotlightAlbum()
            }
            pickNextSpotlight(dateKey)
        }

    override suspend fun skipCurrentSpotlight(
        dateKey: String,
        currentAlbumId: String,
    ): Result<Album?> =
        runCatching {
            spotlightDao.updateStatus(
                dateKey = dateKey,
                albumId = currentAlbumId,
                status = SpotlightStatus.SKIPPED.name,
                updatedAt = System.currentTimeMillis(),
            )
            pickNextSpotlight(dateKey)
        }

    private suspend fun pickNextSpotlight(dateKey: String): Album? {
        val allSeed = seedAlbumDao.getAll()
        if (allSeed.isEmpty()) return null

        val seenToday = spotlightDao.getSeenAlbumIdsForDate(dateKey).toSet()
        val candidates = allSeed.filterNot { it.id in seenToday }.ifEmpty { allSeed }
        val chosen = candidates.random()

        spotlightDao.upsert(
            SpotlightHistoryEntity(
                dateKey = dateKey,
                albumId = chosen.id,
                status = SpotlightStatus.ACTIVE.name,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        return chosen.toSpotlightAlbum()
    }

    private fun SeedAlbumEntity.toSpotlightAlbum(): Album =
        Album(
            id = id,
            title = title,
            artistName = artist,
            releaseYear = year,
            coverUrl = coverUrl,
            genres = tagsCsv.split(",").map(String::trim).filter(String::isNotEmpty),
            curatorNote = curatorNote,
            story = story,
            listenFor = listenFor,
            bestMoment = bestMoment,
            recordedAt = recordedAt,
            scene = scene,
        )
}
