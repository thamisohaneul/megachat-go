package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatThreadEntity::class,
        ChatMessageEntity::class,
        StoryEntity::class,
        ChannelEntity::class,
        PeepEntity::class,
        UpdatePostEntity::class
    ],
    version = 17,
    exportSchema = false
)
abstract class MegaDatabase : RoomDatabase() {
    abstract fun megaDao(): MegaDao

    companion object {
        @Volatile
        private var INSTANCE: MegaDatabase? = null

        fun getInstance(context: Context): MegaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MegaDatabase::class.java,
                    "megachat_go.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
