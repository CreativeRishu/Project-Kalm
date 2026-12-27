package com.kalm.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelWhitelistDao {
    @Query("SELECT * FROM channel_whitelist ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ChannelWhitelistEntity>>

    @Query("SELECT * FROM channel_whitelist WHERE isEnabled = 1")
    suspend fun getEnabledChannels(): List<ChannelWhitelistEntity>

    @Query("SELECT COUNT(*) FROM channel_whitelist")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(channel: ChannelWhitelistEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelWhitelistEntity>)

    @Update
    suspend fun update(channel: ChannelWhitelistEntity)

    @Delete
    suspend fun delete(channel: ChannelWhitelistEntity)
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): BlockedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: BlockedAppEntity)

    @Update
    suspend fun update(app: BlockedAppEntity)

    @Delete
    suspend fun delete(app: BlockedAppEntity)
}

@Dao
interface BlockedWebsiteDao {
    @Query("SELECT * FROM blocked_websites ORDER BY domain ASC")
    fun observeAll(): Flow<List<BlockedWebsiteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(site: BlockedWebsiteEntity)

    @Delete
    suspend fun delete(site: BlockedWebsiteEntity)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: UserAccountEntity)
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_session_records ORDER BY startTime DESC")
    fun observeAll(): Flow<List<StudySessionRecord>>

    @Query("SELECT * FROM study_session_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): StudySessionRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionRecord): Long

    @Update
    suspend fun update(session: StudySessionRecord)

    @Delete
    suspend fun delete(session: StudySessionRecord)
}

@Dao
interface RecallNoteDao {
    @Query("SELECT * FROM recall_notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecallNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: RecallNoteEntity): Long

    @Delete
    suspend fun delete(note: RecallNoteEntity)
}
