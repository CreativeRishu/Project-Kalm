package com.kalm.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChannelWhitelistEntity::class,
        BlockedAppEntity::class,
        BlockedWebsiteEntity::class,
        UserAccountEntity::class,
        StudySessionRecord::class,
        RecallNoteEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class KalmDatabase : RoomDatabase() {
    abstract fun channelWhitelistDao(): ChannelWhitelistDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun blockedWebsiteDao(): BlockedWebsiteDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun recallNoteDao(): RecallNoteDao

    companion object {
        @Volatile
        private var INSTANCE: KalmDatabase? = null

        fun getInstance(context: Context): KalmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KalmDatabase::class.java,
                    "kalm_database",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
