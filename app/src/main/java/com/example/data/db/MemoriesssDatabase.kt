package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MemoryEntity::class,
        AlbumEntity::class,
        MemoryAlbumCrossRef::class,
        CustomPresetEntity::class,
        ChallengeLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MemoriesssDatabase : RoomDatabase() {
    abstract fun dao(): MemoriesssDao

    companion object {
        @Volatile
        private var INSTANCE: MemoriesssDatabase? = null

        fun getInstance(context: Context): MemoriesssDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MemoriesssDatabase::class.java,
                    "memoriesss.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
