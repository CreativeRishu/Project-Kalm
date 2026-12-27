package com.kalm.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channel_whitelist")
data class ChannelWhitelistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelName: String,
    val keywords: String,
    val handle: String = "",
    val channelId: String = "",
    val thumbnailUrl: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun parsedKeywords(): List<String> =
        keywords.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val dailyLimitMinutes: Int = 30,
    val usedSecondsToday: Long = 0L,
    val lastUsedDate: String = "",
    val maxDailyExtensions: Int = 2,
    val extensionsUsedToday: Int = 0,
    val bonusMinutesToday: Int = 0,
    val lastExtensionDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "blocked_websites")
data class BlockedWebsiteEntity(
    @PrimaryKey val domain: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val email: String,
    val passwordHash: String,
    val displayName: String,
    val streakDays: Int = 0,
    val settingsJson: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_session_records")
data class StudySessionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val durationMinutes: Int,
    val targetMinutes: Int,
    val mode: String,
    val subjectTag: String,
    val subjectColorHex: String,
    val status: String,
    val strictModeUsed: Boolean,
    val distractionsBlocked: Int = 0,
    val whatIDid: String = "",
    val channelsVisited: String = "",
)

@Entity(tableName = "recall_notes")
data class RecallNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long? = null,
    val promptOne: String,
    val promptTwo: String,
    val promptThree: String,
    val createdAt: Long = System.currentTimeMillis(),
)
