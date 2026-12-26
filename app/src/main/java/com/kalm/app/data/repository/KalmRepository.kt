package com.kalm.app.data.repository

import com.kalm.app.data.local.BlockedAppDao
import com.kalm.app.data.local.BlockedAppEntity
import com.kalm.app.data.local.ChannelWhitelistDao
import com.kalm.app.data.local.ChannelWhitelistEntity
import com.kalm.app.data.local.RecallNoteDao
import com.kalm.app.data.local.RecallNoteEntity
import com.kalm.app.data.local.StudySessionDao
import com.kalm.app.data.local.StudySessionRecord
import com.kalm.app.data.local.UserAccountDao
import com.kalm.app.data.local.UserAccountEntity
import com.kalm.app.data.preferences.KalmPreferences
import com.kalm.app.data.preferences.KalmSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.security.MessageDigest

class KalmRepository(
    private val channelDao: ChannelWhitelistDao,
    private val blockedAppDao: BlockedAppDao,
    private val userAccountDao: UserAccountDao,
    private val sessionDao: StudySessionDao,
    private val recallDao: RecallNoteDao,
    val preferences: KalmPreferences,
) {
    val channelsFlow: Flow<List<ChannelWhitelistEntity>> = channelDao.observeAll()
    val blockedAppsFlow: Flow<List<BlockedAppEntity>> = blockedAppDao.observeAll()
    val sessionsFlow: Flow<List<StudySessionRecord>> = sessionDao.observeAll()
    val recallNotesFlow: Flow<List<RecallNoteEntity>> = recallDao.observeAll()
    val settingsFlow: Flow<KalmSettings> = preferences.settingsFlow

    suspend fun ensureDefaultChannels() {
        val settings = preferences.getSettings()
        if (!settings.seededDefaultChannels && channelDao.count() == 0) {
            channelDao.insertAll(
                listOf(
                    ChannelWhitelistEntity(
                        channelName = "Physics Wallah",
                        keywords = "Physics Wallah, @PhysicsWallah, PW, Alakh Pandey",
                        handle = "@PhysicsWallah",
                        isEnabled = true,
                    ),
                    ChannelWhitelistEntity(
                        channelName = "Next Toppers",
                        keywords = "Next Toppers, @NextToppers23, NT",
                        handle = "@NextToppers23",
                        isEnabled = true,
                    ),
                ),
            )
            preferences.markDefaultChannelsSeeded()
        } else if (!settings.seededDefaultChannels) {
            preferences.markDefaultChannelsSeeded()
        }
    }

    suspend fun addChannel(
        name: String,
        keywords: String,
        handle: String = "",
        channelId: String = "",
        thumbnailUrl: String = "",
    ) {
        val keywordSet = linkedSetOf<String>()
        keywords.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { keywordSet.add(it) }
        if (name.isNotBlank()) keywordSet.add(name.trim())
        if (handle.isNotBlank()) keywordSet.add(handle.trim())
        if (channelId.isNotBlank()) keywordSet.add(channelId.trim())

        channelDao.insert(
            ChannelWhitelistEntity(
                channelName = name.trim(),
                keywords = keywordSet.joinToString(", "),
                handle = handle.trim(),
                channelId = channelId.trim(),
                thumbnailUrl = thumbnailUrl.trim(),
                isEnabled = true,
            ),
        )
    }

    suspend fun updateChannel(channel: ChannelWhitelistEntity) {
        channelDao.update(channel)
    }

    suspend fun deleteChannel(channel: ChannelWhitelistEntity) {
        channelDao.delete(channel)
    }

    suspend fun upsertBlockedApp(app: BlockedAppEntity) {
        blockedAppDao.upsert(app)
    }

    suspend fun deleteBlockedApp(app: BlockedAppEntity) {
        blockedAppDao.delete(app)
    }

    suspend fun recordBlockedAppUsage(packageName: String, addSeconds: Long, todayDate: String) {
        val existing = blockedAppDao.getByPackage(packageName) ?: return
        val isNewDay = existing.lastUsedDate != todayDate
        val updatedUsed = if (isNewDay) addSeconds else existing.usedSecondsToday + addSeconds
        blockedAppDao.update(
            existing.copy(
                usedSecondsToday = updatedUsed,
                lastUsedDate = todayDate,
                bonusMinutesToday = if (isNewDay) 0 else existing.bonusMinutesToday,
                extensionsUsedToday = if (existing.lastExtensionDate != todayDate) 0 else existing.extensionsUsedToday,
                lastExtensionDate = todayDate,
            ),
        )
    }

    suspend fun grantBlockedAppFiveMinExtension(packageName: String, todayDate: String): Boolean {
        val existing = blockedAppDao.getByPackage(packageName) ?: return false
        val usedExt = if (existing.lastExtensionDate == todayDate) existing.extensionsUsedToday else 0
        val bonus = if (existing.lastExtensionDate == todayDate) existing.bonusMinutesToday else 0
        if (usedExt >= existing.maxDailyExtensions) return false
        blockedAppDao.update(
            existing.copy(
                extensionsUsedToday = usedExt + 1,
                bonusMinutesToday = bonus + 5,
                lastExtensionDate = todayDate,
            ),
        )
        return true
    }

    suspend fun signInOrRegisterGmail(rawEmail: String, rawPassword: String): Result<UserAccountEntity> {
        val email = rawEmail.trim().lowercase()
        if (!email.endsWith("@gmail.com") || email.length < 11) {
            return Result.failure(IllegalArgumentException("Enter a valid @gmail.com address"))
        }
        if (rawPassword.length < 4) {
            return Result.failure(IllegalArgumentException("Password must be at least 4 characters"))
        }
        val hash = sha256(rawPassword)
        val existing = userAccountDao.getByEmail(email)
        return if (existing != null) {
            if (existing.passwordHash != hash) {
                Result.failure(IllegalArgumentException("Incorrect password for $email"))
            } else {
                restoreAccountToLocal(existing)
                preferences.setSignedInEmail(email)
                Result.success(existing)
            }
        } else {
            val current = preferences.getSettings()
            val newAccount = UserAccountEntity(
                email = email,
                passwordHash = hash,
                displayName = email.substringBefore("@"),
                streakDays = current.leisureStreakDays,
                settingsJson = serializeSettings(current),
            )
            userAccountDao.upsert(newAccount)
            preferences.setSignedInEmail(email)
            Result.success(newAccount)
        }
    }

    suspend fun syncCurrentAccount() {
        val settings = preferences.getSettings()
        val email = settings.signedInEmail
        if (email.isBlank()) return
        val existing = userAccountDao.getByEmail(email) ?: return
        userAccountDao.upsert(
            existing.copy(
                streakDays = settings.leisureStreakDays,
                settingsJson = serializeSettings(settings),
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun signOut() {
        syncCurrentAccount()
        preferences.setSignedInEmail("")
    }

    private suspend fun restoreAccountToLocal(account: UserAccountEntity) {
        if (account.settingsJson.isBlank()) return
        runCatching {
            val obj = JSONObject(account.settingsJson)
            preferences.restoreFromAccountSnapshot(
                dailyLeisureLimitMinutes = obj.optInt("dailyLeisureLimitMinutes", 30),
                leisureStreakDays = account.streakDays,
                shortBreakMinutes = obj.optInt("shortBreakMinutes", 5),
                longBreakMinutes = obj.optInt("longBreakMinutes", 15),
                studyGuardEnabled = obj.optBoolean("studyGuardEnabled", true),
            )
        }
    }

    private fun serializeSettings(s: KalmSettings): String = JSONObject().apply {
        put("dailyLeisureLimitMinutes", s.dailyLeisureLimitMinutes)
        put("shortBreakMinutes", s.shortBreakMinutes)
        put("longBreakMinutes", s.longBreakMinutes)
        put("studyGuardEnabled", s.studyGuardEnabled)
    }.toString()

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    suspend fun recordSession(session: StudySessionRecord): Long {
        return sessionDao.insert(session)
    }

    suspend fun getSessionById(id: Long): StudySessionRecord? {
        return sessionDao.getById(id)
    }

    suspend fun updateSession(session: StudySessionRecord) {
        sessionDao.update(session)
    }

    suspend fun deleteSession(session: StudySessionRecord) {
        sessionDao.delete(session)
    }

    suspend fun saveRecallNote(
        sessionId: Long?,
        promptOne: String,
        promptTwo: String,
        promptThree: String,
    ): Long {
        return recallDao.insert(
            RecallNoteEntity(
                sessionId = sessionId,
                promptOne = promptOne.trim(),
                promptTwo = promptTwo.trim(),
                promptThree = promptThree.trim(),
            ),
        )
    }

    suspend fun deleteRecallNote(note: RecallNoteEntity) {
        recallDao.delete(note)
    }
}
