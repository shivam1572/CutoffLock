package com.cutofflock.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cutofflock.app.model.ExamType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

val Context.cutoffDataStore: DataStore<Preferences> by preferencesDataStore(name = "cutofflock_prefs")

data class CutoffUserState(
    val examType: ExamType = ExamType.NEET_UG,
    val examDateIso: String = ExamType.NEET_UG.defaultExamDate.toString(),
    val dailyTargetMinutes: Int = 240,
    val selectedSubject: String = ExamType.NEET_UG.subjects.first(),
    val amoledDarkMode: Boolean = true,
    val strictModeEnabled: Boolean = false,
    val hasAcceptedAccessibilityDisclosure: Boolean = false,
    val blockYtShorts: Boolean = true,
    val blockIgReels: Boolean = true,
    val blockSnapSpotlight: Boolean = true,
    val blockFbReels: Boolean = true,
    val blockedFullApps: Set<String> = emptySet(),
    val streakDays: Int = 0,
    val lastStudyDateIso: String = "",
    val dailyFocusMinutes: Map<String, Int> = emptyMap(),
    val totalSessionsCompleted: Int = 0
) {
    val todayFocusMinutes: Int
        get() = dailyFocusMinutes[LocalDate.now().toString()] ?: 0

    fun last7DaysMinutes(): List<Pair<String, Int>> {
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val label = day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            label to (dailyFocusMinutes[day.toString()] ?: 0)
        }
    }
}

object CutoffPrefsKeys {
    val EXAM_TYPE = stringPreferencesKey("exam_type")
    val EXAM_DATE = stringPreferencesKey("exam_date_iso")
    val DAILY_TARGET = intPreferencesKey("daily_target_minutes")
    val SELECTED_SUBJECT = stringPreferencesKey("selected_subject")
    val AMOLED_DARK = booleanPreferencesKey("amoled_dark_mode")
    val STRICT_MODE = booleanPreferencesKey("strict_mode_enabled")
    val ACCESSIBILITY_DISCLOSURE_OK = booleanPreferencesKey("accessibility_disclosure_ok")

    val BLOCK_YT_SHORTS = booleanPreferencesKey("block_yt_shorts")
    val BLOCK_IG_REELS = booleanPreferencesKey("block_ig_reels")
    val BLOCK_SNAP_SPOTLIGHT = booleanPreferencesKey("block_snap_spotlight")
    val BLOCK_FB_REELS = booleanPreferencesKey("block_fb_reels")
    val BLOCKED_FULL_APPS = stringPreferencesKey("blocked_full_apps_csv")

    val STREAK_DAYS = intPreferencesKey("streak_days")
    val LAST_STUDY_DATE = stringPreferencesKey("last_study_date_iso")
    val TOTAL_SESSIONS = intPreferencesKey("total_sessions")
    val DAILY_HISTORY_CSV = stringPreferencesKey("daily_history_csv") // format: yyyy-MM-dd:mins,yyyy-MM-dd:mins
}

class CutoffRepository(private val context: Context) {

    val userStateFlow: Flow<CutoffUserState> = context.cutoffDataStore.data.map { prefs ->
        val exam = ExamType.fromName(prefs[CutoffPrefsKeys.EXAM_TYPE] ?: ExamType.NEET_UG.name)
        val blockedCsv = prefs[CutoffPrefsKeys.BLOCKED_FULL_APPS].orEmpty()
        val blockedSet = if (blockedCsv.isBlank()) emptySet() else blockedCsv.split(",").filter { it.isNotBlank() }.toSet()
        CutoffUserState(
            examType = exam,
            examDateIso = prefs[CutoffPrefsKeys.EXAM_DATE] ?: exam.defaultExamDate.toString(),
            dailyTargetMinutes = prefs[CutoffPrefsKeys.DAILY_TARGET] ?: exam.defaultTargetMinutes,
            selectedSubject = prefs[CutoffPrefsKeys.SELECTED_SUBJECT] ?: exam.subjects.first(),
            amoledDarkMode = prefs[CutoffPrefsKeys.AMOLED_DARK] ?: true,
            strictModeEnabled = prefs[CutoffPrefsKeys.STRICT_MODE] ?: false,
            hasAcceptedAccessibilityDisclosure = prefs[CutoffPrefsKeys.ACCESSIBILITY_DISCLOSURE_OK] ?: false,
            blockYtShorts = prefs[CutoffPrefsKeys.BLOCK_YT_SHORTS] ?: true,
            blockIgReels = prefs[CutoffPrefsKeys.BLOCK_IG_REELS] ?: true,
            blockSnapSpotlight = prefs[CutoffPrefsKeys.BLOCK_SNAP_SPOTLIGHT] ?: true,
            blockFbReels = prefs[CutoffPrefsKeys.BLOCK_FB_REELS] ?: true,
            blockedFullApps = blockedSet,
            streakDays = prefs[CutoffPrefsKeys.STREAK_DAYS] ?: 0,
            lastStudyDateIso = prefs[CutoffPrefsKeys.LAST_STUDY_DATE].orEmpty(),
            dailyFocusMinutes = parseHistory(prefs[CutoffPrefsKeys.DAILY_HISTORY_CSV].orEmpty()),
            totalSessionsCompleted = prefs[CutoffPrefsKeys.TOTAL_SESSIONS] ?: 0
        )
    }

    suspend fun updateExam(examType: ExamType, examDateIso: String, targetMinutes: Int) {
        context.cutoffDataStore.edit { prefs ->
            prefs[CutoffPrefsKeys.EXAM_TYPE] = examType.name
            prefs[CutoffPrefsKeys.EXAM_DATE] = examDateIso
            prefs[CutoffPrefsKeys.DAILY_TARGET] = targetMinutes.coerceIn(30, 960)
            prefs[CutoffPrefsKeys.SELECTED_SUBJECT] = examType.subjects.first()
        }
    }

    suspend fun setSubject(subject: String) {
        context.cutoffDataStore.edit { it[CutoffPrefsKeys.SELECTED_SUBJECT] = subject }
    }

    suspend fun setAmoledDarkMode(enabled: Boolean) {
        context.cutoffDataStore.edit { it[CutoffPrefsKeys.AMOLED_DARK] = enabled }
    }

    suspend fun setStrictMode(enabled: Boolean) {
        context.cutoffDataStore.edit { it[CutoffPrefsKeys.STRICT_MODE] = enabled }
    }

    suspend fun setAccessibilityDisclosureAccepted(accepted: Boolean) {
        context.cutoffDataStore.edit { it[CutoffPrefsKeys.ACCESSIBILITY_DISCLOSURE_OK] = accepted }
    }

    suspend fun setShortFeedToggle(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, enabled: Boolean) {
        context.cutoffDataStore.edit { it[key] = enabled }
    }

    suspend fun toggleFullAppBlock(packageName: String, enabled: Boolean) {
        context.cutoffDataStore.edit { prefs ->
            val current = prefs[CutoffPrefsKeys.BLOCKED_FULL_APPS].orEmpty()
                .split(",").filter { it.isNotBlank() }.toMutableSet()
            if (enabled) current.add(packageName) else current.remove(packageName)
            prefs[CutoffPrefsKeys.BLOCKED_FULL_APPS] = current.joinToString(",")
        }
    }

    suspend fun recordCompletedMinutes(minutesToAdd: Int) {
        if (minutesToAdd <= 0) return
        val today = LocalDate.now()
        val todayIso = today.toString()
        val yesterdayIso = today.minusDays(1).toString()

        context.cutoffDataStore.edit { prefs ->
            val history = parseHistory(prefs[CutoffPrefsKeys.DAILY_HISTORY_CSV].orEmpty()).toMutableMap()
            history[todayIso] = (history[todayIso] ?: 0) + minutesToAdd
            // Keep latest 35 days only so DataStore stays tiny
            val trimmed = history.entries.sortedByDescending { it.key }.take(35)
                .associate { it.key to it.value }
            prefs[CutoffPrefsKeys.DAILY_HISTORY_CSV] = serializeHistory(trimmed)

            val lastDate = prefs[CutoffPrefsKeys.LAST_STUDY_DATE].orEmpty()
            val prevStreak = prefs[CutoffPrefsKeys.STREAK_DAYS] ?: 0
            val newStreak = when (lastDate) {
                todayIso -> prevStreak.coerceAtLeast(1)
                yesterdayIso -> prevStreak + 1
                else -> 1
            }
            prefs[CutoffPrefsKeys.STREAK_DAYS] = newStreak
            prefs[CutoffPrefsKeys.LAST_STUDY_DATE] = todayIso
            prefs[CutoffPrefsKeys.TOTAL_SESSIONS] = (prefs[CutoffPrefsKeys.TOTAL_SESSIONS] ?: 0) + 1
        }
    }

    companion object {
        private fun parseHistory(csv: String): Map<String, Int> {
            if (csv.isBlank()) return emptyMap()
            return csv.split(",").mapNotNull { item ->
                val parts = item.split(":")
                if (parts.size == 2) {
                    val mins = parts[1].toIntOrNull()
                    if (mins != null) parts[0] to mins else null
                } else null
            }.toMap()
        }

        private fun serializeHistory(map: Map<String, Int>): String =
            map.entries.joinToString(",") { "${it.key}:${it.value}" }
    }
}
