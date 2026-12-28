package com.raincoatmouse.musicmind.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 4,
    exportSchema = true,
)
abstract class MusicMindDatabase : RoomDatabase() {
    abstract fun seedAlbumDao(): SeedAlbumDao

    abstract fun spotlightDao(): SpotlightDao

    abstract fun userListDao(): UserListDao

    abstract fun albumCacheDao(): AlbumCacheDao

    companion object {
        private const val DB_NAME = "music_mind.db"

        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN story TEXT")
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN listen_for TEXT")
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN best_moment TEXT")
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN recorded_at TEXT")
                    db.execSQL("ALTER TABLE albums ADD COLUMN story TEXT")
                    db.execSQL("ALTER TABLE albums ADD COLUMN listen_for TEXT")
                    db.execSQL("ALTER TABLE albums ADD COLUMN best_moment TEXT")
                    db.execSQL("ALTER TABLE albums ADD COLUMN recorded_at TEXT")
                }
            }

        val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN cover_url TEXT")
                }
            }

        val MIGRATION_3_4 =
            object : Migration(3, 4) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE seed_albums ADD COLUMN scene TEXT")
                    db.execSQL("ALTER TABLE albums ADD COLUMN scene TEXT")
                }
            }

        fun create(context: Context): MusicMindDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MusicMindDatabase::class.java,
                DB_NAME,
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
