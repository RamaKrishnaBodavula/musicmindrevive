package com.raincoatmouse.musicmind.core.network

import com.raincoatmouse.musicmind.domain.model.SeedCatalog
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface SeedCatalogApi {
    @GET
    suspend fun fetchCatalog(
        @Url url: String,
    ): SeedCatalog
}

interface MusicBrainzApi {
    @GET("release-group/{id}?fmt=json&inc=artist-credits+releases+tags")
    suspend fun getReleaseGroup(
        @Path("id") mbid: String,
    ): MusicBrainzReleaseGroupResponse

    @GET("release/{id}?fmt=json&inc=recordings+artist-credits+artist-rels")
    suspend fun getRelease(
        @Path("id") releaseId: String,
    ): MusicBrainzReleaseResponse

    @GET("release-group/?fmt=json&limit=3")
    suspend fun searchReleaseGroup(
        @Query("query") query: String,
    ): MusicBrainzReleaseGroupSearchResponse
}

interface LrcLibApi {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") durationSeconds: Int? = null,
    ): LrcLibResponse
}

interface OdesliApi {
    @GET("v1-alpha.1/links")
    suspend fun getLinks(
        @Query("url") sourceUrl: String,
    ): OdesliResponse
}

interface ITunesApi {
    @GET("search")
    suspend fun searchAlbum(
        @Query("term") term: String,
        @Query("entity") entity: String = "album",
        @Query("limit") limit: Int = 1,
    ): ITunesSearchResponse

    @GET("lookup")
    suspend fun lookupTracks(
        @Query("id") collectionId: Long,
        @Query("entity") entity: String = "song",
    ): ITunesSearchResponse
}
