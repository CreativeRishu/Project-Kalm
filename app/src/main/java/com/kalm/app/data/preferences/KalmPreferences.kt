package com.kalm.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.kalmDataStore: DataStore<Preferences> by preferencesDataStore(name = "kalm_settings")

enum class BreathingRhythm(val label: String, val inhaleSec: Int, val holdSec: Int, val exhaleSec: Int) {
    FOUR_SEVEN_EIGHT("4-7-8", 4, 7, 8),
    FOUR_FOUR_FOUR("4-4-4", 4, 4, 4),
}

enum class UnlockTaskType(val label: String) {
    RANDOM("Random"),
    MINDFUL_TYPING("Mindful Typing"),
    PAUSE_BREATHE("Pause & Breathe"),
    QUICK_MATH("Quick Math Chain"),
    MEMORY_PATTERN("Memory Pattern Tap"),
}

data class KalmSettings(
    val studyGuardEnabled: Boolean = true,
    val strictModeEnabled: Boolean = false,
    val selectedDurationMinutes: Int = 25,
    val selectedModeName: String = "Pomodoro",
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val autoStartNext: Boolean = false,
    val overlayHeading: String = DEFAULT_OVERLAY_HEADING,
    val overlayMessage: String = DEFAULT_OVERLAY_MESSAGE,
    val blockShorts: Boolean = true,
    val blockNonWhitelistedChannels: Boolean = true,
    val blockSettingsInStrictMode: Boolean = true,
    val breathingRhythm: BreathingRhythm = BreathingRhythm.FOUR_SEVEN_EIGHT,
    val hapticFeedbackEnabled: Boolean = true,
    val customPin: String = "0000",
    val unlockTaskType: UnlockTaskType = UnlockTaskType.RANDOM,
    val pauseBreatheSeconds: Int = 60,
    val youtubeApiKey: String = "",
    val selectedSubjectTag: String = "Study",
    val selectedSubjectColorHex: String = "#88B09E",
    val dailyLeisureLimitMinutes: Int = 30,
    val leisureLimitEnabled: Boolean = true,
    val leisureUsedSecondsToday: Long = 0L,
    val leisureLastDate: String = "",
    val leisureStreakDays: Int = 0,
    val leisureMaxDailyExtensions: Int = 2,
    val leisureExtensionsUsedToday: Int = 0,
    val leisureBonusMinutesToday: Int = 0,
    val leisureExtensionDate: String = "",
    val signedInEmail: String = "",
    val activeRecallPromptEnabled: Boolean = false,
    val floatingTimerEnabled: Boolean = false,
    val seededDefaultChannels: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    companion object {
        const val DEFAULT_OVERLAY_HEADING = "Hold on"
        const val DEFAULT_OVERLAY_MESSAGE = "This isn't on your study list"

        /** Study day rolls over at 3:00 AM instead of midnight. */
        fun studyDayKey(nowMs: Long = System.currentTimeMillis()): String {
            val shifted = nowMs - 3L * 3_600_000L
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(shifted))
        }
    }
}

class KalmPreferences(private val context: Context) {

    private object Keys {
        val STUDY_GUARD_ENABLED = booleanPreferencesKey("study_guard_enabled")
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val SELECTED_DURATION_MINUTES = intPreferencesKey("selected_duration_minutes")
        val SELECTED_MODE_NAME = stringPreferencesKey("selected_mode_name")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val CYCLES_BEFORE_LONG_BREAK = intPreferencesKey("cycles_before_long_break")
        val AUTO_START_NEXT = booleanPreferencesKey("auto_start_next")
        val OVERLAY_HEADING = stringPreferencesKey("overlay_heading")
        val OVERLAY_MESSAGE = stringPreferencesKey("overlay_message")
        val BLOCK_SHORTS = booleanPreferencesKey("block_shorts")
        val BLOCK_NON_WHITELISTED = booleanPreferencesKey("block_non_whitelisted")
        val BLOCK_SETTINGS_STRICT = booleanPreferencesKey("block_settings_strict")
        val BREATHING_RHYTHM = stringPreferencesKey("breathing_rhythm")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val CUSTOM_PIN = stringPreferencesKey("custom_pin")
        val UNLOCK_TASK_TYPE = stringPreferencesKey("unlock_task_type")
        val PAUSE_BREATHE_SECONDS = intPreferencesKey("pause_breathe_seconds")
        val YOUTUBE_API_KEY = stringPreferencesKey("youtube_api_key")
        val SELECTED_SUBJECT_TAG = stringPreferencesKey("selected_subject_tag")
        val SELECTED_SUBJECT_COLOR_HEX = stringPreferencesKey("selected_subject_color_hex")
        val DAILY_LEISURE_LIMIT_MIN = intPreferencesKey("daily_leisure_limit_min")
        val LEISURE_LIMIT_ENABLED = booleanPreferencesKey("leisure_limit_enabled")
        val LEISURE_USED_SEC_TODAY = longPreferencesKey("leisure_used_sec_today")
        val LEISURE_LAST_DATE = stringPreferencesKey("leisure_last_date")
        val LEISURE_STREAK_DAYS = intPreferencesKey("leisure_streak_days")
        val LEISURE_MAX_EXTENSIONS = intPreferencesKey("leisure_max_extensions")
        val LEISURE_EXTENSIONS_USED = intPreferencesKey("leisure_extensions_used")
        val LEISURE_BONUS_MINUTES = intPreferencesKey("leisure_bonus_minutes")
        val LEISURE_EXTENSION_DATE = stringPreferencesKey("leisure_extension_date")
        val SIGNED_IN_EMAIL = stringPreferencesKey("signed_in_email")
        val ACTIVE_RECALL_PROMPT = booleanPreferencesKey("active_recall_prompt")
        val FLOATING_TIMER_ENABLED = booleanPreferencesKey("floating_timer_enabled")
        val SEEDED_DEFAULT_CHANNELS = booleanPreferencesKey("seeded_default_channels")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<KalmSettings> = context.kalmDataStore.data.map { prefs ->
        val rhythmName = prefs[Keys.BREATHING_RHYTHM]
        val rhythm = BreathingRhythm.entries.firstOrNull { it.name == rhythmName }
            ?: BreathingRhythm.FOUR_SEVEN_EIGHT

        val taskName = prefs[Keys.UNLOCK_TASK_TYPE]
        val unlockTask = UnlockTaskType.entries.firstOrNull { it.name == taskName }
            ?: UnlockTaskType.RANDOM

        KalmSettings(
            studyGuardEnabled = prefs[Keys.STUDY_GUARD_ENABLED] ?: true,
            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
            selectedDurationMinutes = (prefs[Keys.SELECTED_DURATION_MINUTES] ?: 25).coerceIn(1, 180),
            selectedModeName = prefs[Keys.SELECTED_MODE_NAME] ?: "Pomodoro",
            shortBreakMinutes = (prefs[Keys.SHORT_BREAK_MINUTES] ?: 5).coerceIn(1, 30),
            longBreakMinutes = (prefs[Keys.LONG_BREAK_MINUTES] ?: 15).coerceIn(5, 60),
            cyclesBeforeLongBreak = (prefs[Keys.CYCLES_BEFORE_LONG_BREAK] ?: 4).coerceIn(2, 8),
            autoStartNext = prefs[Keys.AUTO_START_NEXT] ?: false,
            overlayHeading = prefs[Keys.OVERLAY_HEADING] ?: KalmSettings.DEFAULT_OVERLAY_HEADING,
            overlayMessage = prefs[Keys.OVERLAY_MESSAGE] ?: KalmSettings.DEFAULT_OVERLAY_MESSAGE,
            blockShorts = prefs[Keys.BLOCK_SHORTS] ?: true,
            blockNonWhitelistedChannels = prefs[Keys.BLOCK_NON_WHITELISTED] ?: true,
            blockSettingsInStrictMode = prefs[Keys.BLOCK_SETTINGS_STRICT] ?: true,
            breathingRhythm = rhythm,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            customPin = prefs[Keys.CUSTOM_PIN] ?: "0000",
            unlockTaskType = unlockTask,
            pauseBreatheSeconds = prefs[Keys.PAUSE_BREATHE_SECONDS] ?: 60,
            youtubeApiKey = prefs[Keys.YOUTUBE_API_KEY] ?: "",
            selectedSubjectTag = prefs[Keys.SELECTED_SUBJECT_TAG] ?: "Study",
            selectedSubjectColorHex = prefs[Keys.SELECTED_SUBJECT_COLOR_HEX] ?: "#88B09E",
            dailyLeisureLimitMinutes = (prefs[Keys.DAILY_LEISURE_LIMIT_MIN] ?: 30).coerceIn(5, 240),
            leisureLimitEnabled = prefs[Keys.LEISURE_LIMIT_ENABLED] ?: true,
            leisureUsedSecondsToday = prefs[Keys.LEISURE_USED_SEC_TODAY] ?: 0L,
            leisureLastDate = prefs[Keys.LEISURE_LAST_DATE] ?: "",
            leisureStreakDays = prefs[Keys.LEISURE_STREAK_DAYS] ?: 0,
            leisureMaxDailyExtensions = (prefs[Keys.LEISURE_MAX_EXTENSIONS] ?: 2).coerceIn(1, 6),
            leisureExtensionsUsedToday = prefs[Keys.LEISURE_EXTENSIONS_USED] ?: 0,
            leisureBonusMinutesToday = prefs[Keys.LEISURE_BONUS_MINUTES] ?: 0,
            leisureExtensionDate = prefs[Keys.LEISURE_EXTENSION_DATE] ?: "",
            signedInEmail = prefs[Keys.SIGNED_IN_EMAIL] ?: "",
            activeRecallPromptEnabled = prefs[Keys.ACTIVE_RECALL_PROMPT] ?: false,
            floatingTimerEnabled = prefs[Keys.FLOATING_TIMER_ENABLED] ?: false,
            seededDefaultChannels = prefs[Keys.SEEDED_DEFAULT_CHANNELS] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    suspend fun getSettings(): KalmSettings = settingsFlow.first()

    suspend fun setStudyGuardEnabled(enabled: Boolean) {
        context.kalmDataStore.edit { it[Keys.STUDY_GUARD_ENABLED] = enabled }
    }

    suspend fun setStrictModeEnabled(enabled: Boolean) {
        context.kalmDataStore.edit { it[Keys.STRICT_MODE_ENABLED] = enabled }
    }

    suspend fun setFocusPreset(modeName: String, durationMinutes: Int) {
        context.kalmDataStore.edit {
            it[Keys.SELECTED_MODE_NAME] = modeName
            it[Keys.SELECTED_DURATION_MINUTES] = durationMinutes.coerceIn(1, 180)
        }
    }

    suspend fun updatePomodoroDefaults(
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        cyclesBeforeLongBreak: Int,
        autoStartNext: Boolean,
    ) {
        context.kalmDataStore.edit {
            it[Keys.SELECTED_DURATION_MINUTES] = focusMinutes.coerceIn(1, 180)
            it[Keys.SHORT_BREAK_MINUTES] = shortBreakMinutes.coerceIn(1, 30)
            it[Keys.LONG_BREAK_MINUTES] = longBreakMinutes.coerceIn(5, 60)
            it[Keys.CYCLES_BEFORE_LONG_BREAK] = cyclesBeforeLongBreak.coerceIn(2, 8)
            it[Keys.AUTO_START_NEXT] = autoStartNext
        }
    }

    suspend fun setOverlayText(heading: String, message: String) {
        context.kalmDataStore.edit {
            it[Keys.OVERLAY_HEADING] = heading.trim().ifEmpty { KalmSettings.DEFAULT_OVERLAY_HEADING }
            it[Keys.OVERLAY_MESSAGE] = message.trim().ifEmpty { KalmSettings.DEFAULT_OVERLAY_MESSAGE }
        }
    }

    suspend fun setOverlayMessage(message: String) {
        context.kalmDataStore.edit {
            it[Keys.OVERLAY_MESSAGE] = message.trim().ifEmpty { KalmSettings.DEFAULT_OVERLAY_MESSAGE }
        }
    }

    suspend fun updateBlockRules(
        blockShorts: Boolean,
        blockNonWhitelistedChannels: Boolean,
        blockSettingsInStrictMode: Boolean,
    ) {
        context.kalmDataStore.edit {
            it[Keys.BLOCK_SHORTS] = blockShorts
            it[Keys.BLOCK_NON_WHITELISTED] = blockNonWhitelistedChannels
            it[Keys.BLOCK_SETTINGS_STRICT] = blockSettingsInStrictMode
        }
    }

    suspend fun updateWellnessAndSecurity(
        breathingRhythm: BreathingRhythm,
        hapticFeedbackEnabled: Boolean,
        customPin: String,
        unlockTaskType: UnlockTaskType,
        pauseBreatheSeconds: Int,
    ) {
        val cleanPin = customPin.filter { it.isDigit() }.take(4)
        context.kalmDataStore.edit {
            it[Keys.BREATHING_RHYTHM] = breathingRhythm.name
            it[Keys.HAPTIC_FEEDBACK] = hapticFeedbackEnabled
            if (cleanPin.length == 4) {
                it[Keys.CUSTOM_PIN] = cleanPin
            }
            it[Keys.UNLOCK_TASK_TYPE] = unlockTaskType.name
            it[Keys.PAUSE_BREATHE_SECONDS] = pauseBreatheSeconds
        }
    }

    suspend fun setYoutubeApiKey(apiKey: String) {
        context.kalmDataStore.edit { it[Keys.YOUTUBE_API_KEY] = apiKey.trim() }
    }

    suspend fun setSelectedSubject(tag: String, colorHex: String) {
        context.kalmDataStore.edit {
            it[Keys.SELECTED_SUBJECT_TAG] = tag
            it[Keys.SELECTED_SUBJECT_COLOR_HEX] = colorHex
        }
    }

    suspend fun setDailyLeisureLimit(minutes: Int, enabled: Boolean) {
        context.kalmDataStore.edit {
            it[Keys.DAILY_LEISURE_LIMIT_MIN] = minutes.coerceIn(5, 240)
            it[Keys.LEISURE_LIMIT_ENABLED] = enabled
        }
    }

    suspend fun recordLeisureYouTubeSeconds(addSeconds: Long, todayDate: String) {
        context.kalmDataStore.edit { prefs ->
            val lastDate = prefs[Keys.LEISURE_LAST_DATE] ?: ""
            val currentUsed = prefs[Keys.LEISURE_USED_SEC_TODAY] ?: 0L
            val limitSec = (prefs[Keys.DAILY_LEISURE_LIMIT_MIN] ?: 30) * 60L
            val currentStreak = prefs[Keys.LEISURE_STREAK_DAYS] ?: 0

            if (lastDate != todayDate) {
                val newStreak = if (lastDate.isNotEmpty() && currentUsed <= limitSec) {
                    currentStreak + 1
                } else if (lastDate.isEmpty()) {
                    1
                } else {
                    0
                }
                prefs[Keys.LEISURE_LAST_DATE] = todayDate
                prefs[Keys.LEISURE_USED_SEC_TODAY] = addSeconds
                prefs[Keys.LEISURE_STREAK_DAYS] = newStreak
                // Reset daily extension allowance to 1 on every new day (after 3 AM)
                prefs[Keys.LEISURE_EXTENSION_DATE] = todayDate
                prefs[Keys.LEISURE_MAX_EXTENSIONS] = 1
                prefs[Keys.LEISURE_EXTENSIONS_USED] = 0
                prefs[Keys.LEISURE_BONUS_MINUTES] = 0
            } else {
                prefs[Keys.LEISURE_USED_SEC_TODAY] = currentUsed + addSeconds
            }
        }
    }

    suspend fun setLeisureMaxExtensions(maxPerDay: Int) {
        context.kalmDataStore.edit { it[Keys.LEISURE_MAX_EXTENSIONS] = maxPerDay.coerceIn(1, 6) }
    }

    suspend fun grantLeisureFiveMinExtension(todayDate: String): Boolean {
        var granted = false
        context.kalmDataStore.edit { prefs ->
            val extDate = prefs[Keys.LEISURE_EXTENSION_DATE] ?: ""
            val isNewDay = extDate != todayDate
            val maxExt = if (isNewDay) 1 else (prefs[Keys.LEISURE_MAX_EXTENSIONS] ?: 1).coerceIn(1, 6)
            val usedExt = if (isNewDay) 0 else (prefs[Keys.LEISURE_EXTENSIONS_USED] ?: 0)
            val bonus = if (isNewDay) 0 else (prefs[Keys.LEISURE_BONUS_MINUTES] ?: 0)
            if (isNewDay) {
                prefs[Keys.LEISURE_MAX_EXTENSIONS] = 1
            }
            if (usedExt < maxExt) {
                prefs[Keys.LEISURE_EXTENSION_DATE] = todayDate
                prefs[Keys.LEISURE_EXTENSIONS_USED] = usedExt + 1
                prefs[Keys.LEISURE_BONUS_MINUTES] = bonus + 5
                granted = true
            }
        }
        return granted
    }

    suspend fun setSignedInEmail(email: String) {
        context.kalmDataStore.edit { it[Keys.SIGNED_IN_EMAIL] = email.trim().lowercase() }
    }

    suspend fun setActiveRecallPromptEnabled(enabled: Boolean) {
        context.kalmDataStore.edit { it[Keys.ACTIVE_RECALL_PROMPT] = enabled }
    }

    suspend fun setFloatingTimerEnabled(enabled: Boolean) {
        context.kalmDataStore.edit { it[Keys.FLOATING_TIMER_ENABLED] = enabled }
    }

    suspend fun restoreFromAccountSnapshot(
        dailyLeisureLimitMinutes: Int,
        leisureStreakDays: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int,
        studyGuardEnabled: Boolean,
    ) {
        context.kalmDataStore.edit {
            it[Keys.DAILY_LEISURE_LIMIT_MIN] = dailyLeisureLimitMinutes.coerceIn(5, 240)
            it[Keys.LEISURE_STREAK_DAYS] = leisureStreakDays.coerceAtLeast(0)
            it[Keys.SHORT_BREAK_MINUTES] = shortBreakMinutes.coerceIn(1, 30)
            it[Keys.LONG_BREAK_MINUTES] = longBreakMinutes.coerceIn(5, 60)
            it[Keys.STUDY_GUARD_ENABLED] = studyGuardEnabled
        }
    }

    suspend fun markDefaultChannelsSeeded() {
        context.kalmDataStore.edit { it[Keys.SEEDED_DEFAULT_CHANNELS] = true }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.kalmDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }
}
