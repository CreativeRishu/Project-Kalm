package com.kalm.app.data.repository

import com.kalm.app.data.local.BlockedAppDao
import com.kalm.app.data.local.BlockedAppEntity
import com.kalm.app.data.local.BlockedWebsiteDao
import com.kalm.app.data.local.BlockedWebsiteEntity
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
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

class KalmRepository(
    private val channelDao: ChannelWhitelistDao,
    private val blockedAppDao: BlockedAppDao,
    private val blockedWebsiteDao: BlockedWebsiteDao,
    private val userAccountDao: UserAccountDao,
    private val sessionDao: StudySessionDao,
    private val recallDao: RecallNoteDao,
    val preferences: KalmPreferences,
) {
    val channelsFlow: Flow<List<ChannelWhitelistEntity>> = channelDao.observeAll()
    val blockedAppsFlow: Flow<List<BlockedAppEntity>> = blockedAppDao.observeAll()
    val blockedWebsitesFlow: Flow<List<BlockedWebsiteEntity>> = blockedWebsiteDao.observeAll()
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

    suspend fun upsertBlockedWebsite(site: BlockedWebsiteEntity) {
        val cleanDomain = site.domain.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
        if (cleanDomain.isNotEmpty()) {
            blockedWebsiteDao.upsert(site.copy(domain = cleanDomain))
        }
    }

    suspend fun deleteBlockedWebsite(site: BlockedWebsiteEntity) {
        blockedWebsiteDao.delete(site)
    }

    suspend fun recordBlockedAppUsage(packageName: String, addSeconds: Long, todayDate: String) {
        val existing = blockedAppDao.getByPackage(packageName) ?: return
        val isNewUsageDay = existing.lastUsedDate != todayDate
        val isNewExtDay = existing.lastExtensionDate != todayDate
        val updatedUsed = if (isNewUsageDay) addSeconds else existing.usedSecondsToday + addSeconds
        blockedAppDao.update(
            existing.copy(
                usedSecondsToday = updatedUsed,
                lastUsedDate = todayDate,
                maxDailyExtensions = if (isNewExtDay) 1 else existing.maxDailyExtensions,
                bonusMinutesToday = if (isNewExtDay) 0 else existing.bonusMinutesToday,
                extensionsUsedToday = if (isNewExtDay) 0 else existing.extensionsUsedToday,
                lastExtensionDate = todayDate,
            ),
        )
    }

    suspend fun grantBlockedAppFiveMinExtension(packageName: String, todayDate: String): Boolean {
        val existing = blockedAppDao.getByPackage(packageName) ?: return false
        val isNewExtDay = existing.lastExtensionDate != todayDate
        val maxExt = if (isNewExtDay) 1 else existing.maxDailyExtensions
        val usedExt = if (isNewExtDay) 0 else existing.extensionsUsedToday
        val bonus = if (isNewExtDay) 0 else existing.bonusMinutesToday
        if (usedExt >= maxExt) return false
        blockedAppDao.update(
            existing.copy(
                maxDailyExtensions = maxExt,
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

    suspend fun exportFullBackupJson(): String {
        val s = preferences.getSettings()
        val channels = channelsFlow.first()
        val apps = blockedAppsFlow.first()
        val sessions = sessionsFlow.first()

        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("signedInEmail", s.signedInEmail)
            put("settings", JSONObject().apply {
                put("dailyLeisureLimitMinutes", s.dailyLeisureLimitMinutes)
                put("leisureLimitEnabled", s.leisureLimitEnabled)
                put("leisureStreakDays", s.leisureStreakDays)
                put("leisureMaxDailyExtensions", s.leisureMaxDailyExtensions)
                put("shortBreakMinutes", s.shortBreakMinutes)
                put("longBreakMinutes", s.longBreakMinutes)
                put("cyclesBeforeLongBreak", s.cyclesBeforeLongBreak)
                put("studyGuardEnabled", s.studyGuardEnabled)
                put("overlayHeading", s.overlayHeading)
                put("overlayMessage", s.overlayMessage)
            })
            put("channels", JSONArray().apply {
                channels.forEach { ch ->
                    put(JSONObject().apply {
                        put("channelName", ch.channelName)
                        put("keywords", ch.keywords)
                        put("handle", ch.handle)
                        put("channelId", ch.channelId)
                        put("thumbnailUrl", ch.thumbnailUrl)
                        put("isEnabled", ch.isEnabled)
                    })
                }
            })
            put("blockedApps", JSONArray().apply {
                apps.forEach { app ->
                    put(JSONObject().apply {
                        put("packageName", app.packageName)
                        put("appName", app.appName)
                        put("isEnabled", app.isEnabled)
                        put("dailyLimitMinutes", app.dailyLimitMinutes)
                        put("maxDailyExtensions", app.maxDailyExtensions)
                    })
                }
            })
            put("sessions", JSONArray().apply {
                sessions.take(200).forEach { rec ->
                    put(JSONObject().apply {
                        put("startTime", rec.startTime)
                        put("endTime", rec.endTime)
                        put("durationMinutes", rec.durationMinutes)
                        put("targetMinutes", rec.targetMinutes)
                        put("mode", rec.mode)
                        put("subjectTag", rec.subjectTag)
                        put("subjectColorHex", rec.subjectColorHex)
                        put("status", rec.status)
                        put("strictModeUsed", rec.strictModeUsed)
                        put("distractionsBlocked", rec.distractionsBlocked)
                        put("whatIDid", rec.whatIDid)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importFullBackupJson(jsonString: String): Result<String> = runCatching {
        val root = JSONObject(jsonString)
        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null) {
            preferences.restoreFromAccountSnapshot(
                dailyLeisureLimitMinutes = settingsObj.optInt("dailyLeisureLimitMinutes", 30),
                leisureStreakDays = settingsObj.optInt("leisureStreakDays", 0),
                shortBreakMinutes = settingsObj.optInt("shortBreakMinutes", 5),
                longBreakMinutes = settingsObj.optInt("longBreakMinutes", 15),
                studyGuardEnabled = settingsObj.optBoolean("studyGuardEnabled", true),
            )
            preferences.setLeisureMaxExtensions(settingsObj.optInt("leisureMaxDailyExtensions", 2))
            val heading = settingsObj.optString("overlayHeading", KalmSettings.DEFAULT_OVERLAY_HEADING)
            val msg = settingsObj.optString("overlayMessage", KalmSettings.DEFAULT_OVERLAY_MESSAGE)
            preferences.setOverlayText(heading, msg)
        }
        val email = root.optString("signedInEmail", "")
        if (email.isNotBlank()) {
            preferences.setSignedInEmail(email)
        }

        val chArray = root.optJSONArray("channels")
        var importedCount = 0
        if (chArray != null) {
            for (i in 0 until chArray.length()) {
                val obj = chArray.optJSONObject(i) ?: continue
                addChannel(
                    name = obj.optString("channelName"),
                    keywords = obj.optString("keywords"),
                    handle = obj.optString("handle"),
                    channelId = obj.optString("channelId"),
                    thumbnailUrl = obj.optString("thumbnailUrl"),
                )
                importedCount++
            }
        }

        val appsArray = root.optJSONArray("blockedApps")
        if (appsArray != null) {
            for (i in 0 until appsArray.length()) {
                val obj = appsArray.optJSONObject(i) ?: continue
                upsertBlockedApp(
                    BlockedAppEntity(
                        packageName = obj.optString("packageName"),
                        appName = obj.optString("appName"),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        dailyLimitMinutes = obj.optInt("dailyLimitMinutes", 30),
                        maxDailyExtensions = obj.optInt("maxDailyExtensions", 2),
                    ),
                )
                importedCount++
            }
        }

        val sessArray = root.optJSONArray("sessions")
        if (sessArray != null) {
            for (i in 0 until sessArray.length()) {
                val obj = sessArray.optJSONObject(i) ?: continue
                recordSession(
                    StudySessionRecord(
                        startTime = obj.optLong("startTime"),
                        endTime = obj.optLong("endTime"),
                        durationMinutes = obj.optInt("durationMinutes"),
                        targetMinutes = obj.optInt("targetMinutes"),
                        mode = obj.optString("mode"),
                        subjectTag = obj.optString("subjectTag"),
                        subjectColorHex = obj.optString("subjectColorHex", "#88B09E"),
                        status = obj.optString("status", "Completed"),
                        strictModeUsed = obj.optBoolean("strictModeUsed", false),
                        distractionsBlocked = obj.optInt("distractionsBlocked", 0),
                        whatIDid = obj.optString("whatIDid", ""),
                    ),
                )
                importedCount++
            }
        }

        "Restored $importedCount items from backup"
    }
}
