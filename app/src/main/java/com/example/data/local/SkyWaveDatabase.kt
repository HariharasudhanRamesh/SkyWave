package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LikedTrackEntity::class,
        HistoryTrackEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        DownloadedTrackEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SkyWaveDatabase : RoomDatabase() {
    abstract fun skyWaveDao(): SkyWaveDao

    companion object {
        @Volatile
        private var INSTANCE: SkyWaveDatabase? = null

        fun getInstance(context: Context): SkyWaveDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SkyWaveDatabase::class.java,
                    "skywave.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
