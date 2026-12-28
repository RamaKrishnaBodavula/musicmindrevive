package com.raincoatmouse.musicmind.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SeedAlbumEntity::class,
        AlbumEntity::class,
        TrackEntity::class,
        CreditEntity::class,
        LyricsEntity::class,
        SpotlightHistoryEntity::class,
        UserListEntity::class,
        UserListItemEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MusicMindDatabase : RoomDatabase() {
    abstract fun seedAlbumDao(): SeedAlbumDao
    abstract fun spotlightDao(): SpotlightDao
    abstract fun userListDao(): UserListDao
    abstract fun albumCacheDao(): AlbumCacheDao

    companion object {
        private const val DB_NAME = "music_mind.db"

        fun create(context: Context): MusicMindDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MusicMindDatabase::class.java,
                DB_NAME,
            ).build()
    }
}
