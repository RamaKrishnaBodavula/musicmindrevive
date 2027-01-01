package com.raincoatmouse.musicmind.data.repository

import com.raincoatmouse.musicmind.core.database.AlbumCacheDao
import com.raincoatmouse.musicmind.core.database.AlbumEntity
import com.raincoatmouse.musicmind.core.database.CreditEntity
import com.raincoatmouse.musicmind.core.database.LyricsEntity
import com.raincoatmouse.musicmind.core.database.SeedAlbumDao
import com.raincoatmouse.musicmind.core.database.TrackEntity
import com.raincoatmouse.musicmind.core.network.CoverArtUrls
import com.raincoatmouse.musicmind.core.network.LrcLibApi
import com.raincoatmouse.musicmind.core.network.MusicBrainzApi
import com.raincoatmouse.musicmind.domain.model.Album
import com.raincoatmouse.musicmind.domain.model.Credit
import com.raincoatmouse.musicmind.domain.model.Lyrics
import com.raincoatmouse.musicmind.domain.model.Track
import com.raincoatmouse.musicmind.domain.repository.AlbumRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Offline-first composite repository combining seed catalog metadata,
 * MusicBrainz (release-group + release tracklist & credits),
 * Cover Art Archive URLs, and LRCLIB lyrics with Room caching.
 */
class AlbumRepositoryImpl(
    private val seedAlbumDao: SeedAlbumDao,
    private val albumCacheDao: AlbumCacheDao,
    private val musicBrainzApi: MusicBrainzApi,
    private val lrcLibApi: LrcLibApi,
    private val odesliApi: com.raincoatmouse.musicmind.core.network.OdesliApi? = null,
    private val iTunesApi: com.raincoatmouse.musicmind.core.network.ITunesApi? = null,
    private val lastFmApi: com.raincoatmouse.musicmind.core.network.LastFmApi? = null,
    private val lastFmApiKey: String = "",
) : AlbumRepository {
    override suspend fun getAlbumDetail(
        albumId: String,
        forceRefresh: Boolean,
    ): Result<Album> =
        withContext(Dispatchers.IO) {
            val seed = seedAlbumDao.getById(albumId)
            val cachedAlbum = albumCacheDao.getAlbum(albumId)
            val cachedTracks = albumCacheDao.getTracks(albumId)
            val cachedCredits = albumCacheDao.getCredits(albumId)

            if (!forceRefresh && cachedAlbum != null && cachedTracks.isNotEmpty()) {
                return@withContext Result.success(
                    cachedAlbum.toDomain(
                        tracks = cachedTracks.map { it.toDomain() },
                        credits = cachedCredits.map { it.toDomain() },
                    ),
                )
            }

            // Attempt live MusicBrainz enrichment (auto-resolving non-UUID seed IDs via search)
            val enriched =
                runCatching {
                    val resolvedMbid =
                        if (isUuid(albumId)) {
                            albumId
                        } else if (seed != null) {
                            val query = "releasegroup:\"${seed.title}\" AND artist:\"${seed.artist}\""
                            musicBrainzApi.searchReleaseGroup(query).releaseGroups.firstOrNull()?.id ?: albumId
                        } else {
                            albumId
                        }
                    val rg = musicBrainzApi.getReleaseGroup(resolvedMbid)
                    val officialReleaseId =
                        rg.releases
                            .firstOrNull { it.status.equals("Official", ignoreCase = true) }?.id
                            ?: rg.releases.firstOrNull()?.id

                    val release = officialReleaseId?.let { musicBrainzApi.getRelease(it) }
                    val primaryArtist = rg.artistCredit.firstOrNull()
                    val releaseYear =
                        rg.firstReleaseDate
                            ?.take(4)
                            ?.toIntOrNull()
                            ?: seed?.year

                    val tags =
                        rg.tags
                            .sortedByDescending { it.count }
                            .take(5)
                            .map { it.name }
                            .ifEmpty {
                                seed?.tagsCsv?.split(",")?.map(String::trim)?.filter(String::isNotEmpty)
                                    ?: emptyList()
                            }

                    val coverUrl =
                        seed?.coverUrl?.takeIf { it.isNotBlank() }
                            ?: CoverArtUrls.releaseGroupFront500(rg.id)
                    val resolvedArtistName = primaryArtist?.name ?: seed?.artist ?: "Unknown Artist"
                    val lastFmAlbum =
                        if (lastFmApi != null && lastFmApiKey.isNotBlank()) {
                            runCatching {
                                lastFmApi.getAlbumInfo(
                                    artist = resolvedArtistName,
                                    album = rg.title,
                                    apiKey = lastFmApiKey,
                                ).album
                            }.getOrNull()
                        } else {
                            null
                        }
                    val mergedTags =
                        tags.ifEmpty {
                            lastFmAlbum?.tags?.tag
                                ?.map { it.name.trim() }
                                ?.filter { it.isNotEmpty() }
                                ?.take(5)
                                ?: emptyList()
                        }
                    val resolvedAbout =
                        seed?.curatorNote?.takeIf { it.isNotBlank() }
                            ?: com.raincoatmouse.musicmind.core.network.cleanLastFmSummary(lastFmAlbum?.wiki?.summary)
                    val now = System.currentTimeMillis()

                    val albumEntity =
                        AlbumEntity(
                            id = albumId,
                            title = rg.title,
                            artistId = primaryArtist?.artist?.id,
                            artistName = resolvedArtistName,
                            releaseYear = releaseYear,
                            coverUrl = coverUrl,
                            about = resolvedAbout,
                            genresCsv = mergedTags.joinToString(","),
                            curatorNote = seed?.curatorNote,
                            story = seed?.story,
                            listenFor = seed?.listenFor,
                            bestMoment = seed?.bestMoment,
                            recordedAt = seed?.recordedAt,
                            lastFetchedAt = now,
                        )

                    val trackEntities =
                        release?.media
                            ?.sortedBy { it.position }
                            ?.flatMap { media ->
                                media.tracks.mapIndexed { idx, t ->
                                    TrackEntity(
                                        id = t.id,
                                        albumId = albumId,
                                        number = t.position.takeIf { it > 0 } ?: (idx + 1),
                                        title = t.title,
                                        durationMs = t.length,
                                        hasLyrics = false,
                                    )
                                }
                            }
                            ?: emptyList()

                    val creditEntities =
                        release?.relations
                            ?.mapNotNull { rel ->
                                val artistName = rel.artist?.name ?: return@mapNotNull null
                                CreditEntity(
                                    albumId = albumId,
                                    role = rel.type.replaceFirstChar { it.uppercase() },
                                    personName = artistName,
                                    artistId = rel.artist.id,
                                )
                            }
                            ?.distinctBy { "${it.role}:${it.personName}" }
                            ?: emptyList()

                    if (trackEntities.isNotEmpty()) {
                        albumCacheDao.upsertAlbum(albumEntity)
                        albumCacheDao.deleteTracksForAlbum(albumId)
                        albumCacheDao.insertTracks(trackEntities)
                        if (creditEntities.isNotEmpty()) {
                            albumCacheDao.deleteCreditsForAlbum(albumId)
                            albumCacheDao.insertCredits(creditEntities)
                        }
                    }

                    albumEntity.toDomain(
                        tracks = trackEntities.map { it.toDomain() },
                        credits = creditEntities.map { it.toDomain() },
                    )
                }

            val mbAlbum = enriched.getOrNull()
            if (mbAlbum != null && mbAlbum.tracks.isNotEmpty()) {
                return@withContext Result.success(mbAlbum)
            }

            // Fast reliable fallback: iTunes Search + Lookup for tracklist
            if (iTunesApi != null && seed != null) {
                val iTunesTracks =
                    runCatching {
                        val searchRes = iTunesApi.searchAlbum("${seed.title} ${seed.artist}")
                        val collectionId = searchRes.results.firstOrNull()?.collectionId ?: return@runCatching emptyList()
                        val lookupRes = iTunesApi.lookupTracks(collectionId)
                        lookupRes.results
                            .filter { it.wrapperType == "track" && !it.trackName.isNullOrBlank() }
                            .sortedWith(compareBy({ it.discNumber ?: 1 }, { it.trackNumber ?: 0 }))
                            .mapIndexed { idx, t ->
                                TrackEntity(
                                    id = "itunes-${t.trackId ?: "$albumId-$idx"}",
                                    albumId = albumId,
                                    number = t.trackNumber?.takeIf { it > 0 } ?: (idx + 1),
                                    title = t.trackName.orEmpty(),
                                    durationMs = t.trackTimeMillis,
                                    hasLyrics = false,
                                )
                            }
                    }.getOrDefault(emptyList())

                if (iTunesTracks.isNotEmpty()) {
                    val coverUrl =
                        seed.coverUrl?.takeIf { it.isNotBlank() }
                            ?: if (isUuid(seed.id)) CoverArtUrls.releaseGroupFront500(seed.id) else null
                    val albumEntity =
                        AlbumEntity(
                            id = albumId,
                            title = mbAlbum?.title ?: seed.title,
                            artistId = mbAlbum?.artistId,
                            artistName = mbAlbum?.artistName ?: seed.artist,
                            releaseYear = mbAlbum?.releaseYear ?: seed.year,
                            coverUrl = coverUrl,
                            about = seed.curatorNote,
                            genresCsv = seed.tagsCsv,
                            curatorNote = seed.curatorNote,
                            story = seed.story,
                            listenFor = seed.listenFor,
                            bestMoment = seed.bestMoment,
                            recordedAt = seed.recordedAt,
                            lastFetchedAt = System.currentTimeMillis(),
                        )
                    albumCacheDao.upsertAlbum(albumEntity)
                    albumCacheDao.deleteTracksForAlbum(albumId)
                    albumCacheDao.insertTracks(iTunesTracks)
                    val credits = mbAlbum?.credits ?: cachedCredits.map { it.toDomain() }
                    return@withContext Result.success(
                        albumEntity.toDomain(
                            tracks = iTunesTracks.map { it.toDomain() },
                            credits = credits,
                        ),
                    )
                }
            }

            if (mbAlbum != null) return@withContext Result.success(mbAlbum)

            // Graceful offline fallback: cached album or seed metadata
            if (cachedAlbum != null) {
                return@withContext Result.success(
                    cachedAlbum.toDomain(
                        tracks = cachedTracks.map { it.toDomain() },
                        credits = cachedCredits.map { it.toDomain() },
                    ),
                )
            }

            if (seed != null) {
                return@withContext Result.success(
                    Album(
                        id = seed.id,
                        title = seed.title,
                        artistName = seed.artist,
                        releaseYear = seed.year,
                        coverUrl =
                            seed.coverUrl?.takeIf { it.isNotBlank() }
                                ?: if (isUuid(seed.id)) CoverArtUrls.releaseGroupFront500(seed.id) else null,
                        genres = seed.tagsCsv.split(",").map(String::trim).filter(String::isNotEmpty),
                        curatorNote = seed.curatorNote,
                        story = seed.story,
                        listenFor = seed.listenFor,
                        bestMoment = seed.bestMoment,
                        recordedAt = seed.recordedAt,
                    ),
                )
            }

            Result.failure(enriched.exceptionOrNull() ?: IllegalStateException("Album not found"))
        }

    override suspend fun getLyrics(
        track: Track,
        artistName: String,
        albumTitle: String,
    ): Result<Lyrics> =
        withContext(Dispatchers.IO) {
            val cached = albumCacheDao.getLyrics(track.id)
            if (cached != null && (!cached.plainLyrics.isNullOrBlank() || !cached.syncedLyrics.isNullOrBlank())) {
                return@withContext Result.success(
                    Lyrics(
                        trackId = cached.trackId,
                        plainLyrics = cached.plainLyrics,
                        syncedLyrics = cached.syncedLyrics,
                        source = cached.source,
                    ),
                )
            }

            runCatching {
                val response =
                    lrcLibApi.getLyrics(
                        trackName = track.title,
                        artistName = artistName,
                        albumName = albumTitle,
                        durationSeconds = track.durationMs?.div(1000L)?.toInt(),
                    )
                val entity =
                    LyricsEntity(
                        trackId = track.id,
                        plainLyrics = response.plainLyrics,
                        syncedLyrics = response.syncedLyrics,
                        source = "LRCLIB",
                    )
                albumCacheDao.upsertLyrics(entity)
                Lyrics(
                    trackId = entity.trackId,
                    plainLyrics = entity.plainLyrics,
                    syncedLyrics = entity.syncedLyrics,
                    source = entity.source,
                )
            }
        }

    override suspend fun resolveStreamingLinks(album: Album): List<com.raincoatmouse.musicmind.domain.model.StreamingLink> =
        withContext(Dispatchers.IO) {
            val seedUrl = seedAlbumDao.getById(album.id)?.streamingUrl
            val directSpotifyUrl = seedUrl?.takeIf { it.contains("open.spotify.com/") }
            val directAppleMusicUrl =
                if (iTunesApi != null) {
                    runCatching {
                        val res =
                            iTunesApi.searchAlbum(
                                term = "${album.title} ${album.artistName}",
                                limit = 5,
                            )
                        com.raincoatmouse.musicmind.core.network.StreamingLinkResolver.findMatchingAppleMusicAlbumUrl(
                            results = res.results,
                            albumTitle = album.title,
                            artistName = album.artistName,
                        )
                    }.getOrNull()
                } else {
                    null
                }
            com.raincoatmouse.musicmind.core.network.StreamingLinkResolver.buildLinks(
                albumTitle = album.title,
                artistName = album.artistName,
                directSpotifyUrl = directSpotifyUrl,
                directAppleMusicUrl = directAppleMusicUrl,
            )
        }

    private fun AlbumEntity.toDomain(
        tracks: List<Track>,
        credits: List<Credit>,
    ): Album =
        Album(
            id = id,
            title = title,
            artistId = artistId,
            artistName = artistName,
            releaseYear = releaseYear,
            coverUrl = coverUrl,
            about = about,
            genres = genresCsv.split(",").map(String::trim).filter(String::isNotEmpty),
            curatorNote = curatorNote,
            story = story,
            listenFor = listenFor,
            bestMoment = bestMoment,
            recordedAt = recordedAt,
            scene = scene,
            tracks = tracks,
            credits = credits,
        )

    private fun TrackEntity.toDomain(): Track =
        Track(
            id = id,
            albumId = albumId,
            number = number,
            title = title,
            durationMs = durationMs,
            hasLyrics = hasLyrics,
        )

    private fun CreditEntity.toDomain(): Credit =
        Credit(
            role = role,
            personName = personName,
            artistId = artistId,
        )

    private fun isUuid(value: String): Boolean =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
            .matches(value)
}
