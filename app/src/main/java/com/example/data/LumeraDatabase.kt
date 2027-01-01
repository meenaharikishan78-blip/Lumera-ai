package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        GeneratedImageEntity::class,
        VideoStoryboardEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LumeraDatabase : RoomDatabase() {
    abstract fun lumeraDao(): LumeraDao

    companion object {
        @Volatile
        private var INSTANCE: LumeraDatabase? = null

        fun getInstance(context: Context): LumeraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumeraDatabase::class.java,
                    "lumera_ai.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
