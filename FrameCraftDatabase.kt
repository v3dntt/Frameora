package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ChallengeProgressEntity
import com.example.data.model.CustomPresetEntity
import com.example.data.model.PhotoEntity

@Database(
    entities = [
        PhotoEntity::class,
        ChallengeProgressEntity::class,
        CustomPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FrameCraftDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun challengeDao(): ChallengeDao
    abstract fun customPresetDao(): CustomPresetDao

    companion object {
        @Volatile
        private var instance: FrameCraftDatabase? = null

        fun getInstance(context: Context): FrameCraftDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FrameCraftDatabase::class.java,
                    "framecraft_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
