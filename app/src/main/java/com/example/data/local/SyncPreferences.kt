package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AiQuotaConfig
import com.example.data.model.AppConfigDto
import com.example.data.model.StudentNotificationPrefs
import kotlinx.coroutines.flow.first

private val Context.syncDataStore by preferencesDataStore(name = "neetpulse_sync_prefs")

class SyncPreferences(private val context: Context) {
    private object Keys {
        val LOCAL_SYLLABUS_VERSION = longPreferencesKey("local_syllabus_version")
        val PHYSICS_SYLLABUS_VERSION = longPreferencesKey("physics_syllabus_version")
        val CHEMISTRY_SYLLABUS_VERSION = longPreferencesKey("chemistry_syllabus_version")
        val BIOLOGY_SYLLABUS_VERSION = longPreferencesKey("biology_syllabus_version")
        val LAST_HYDRATED_UID = stringPreferencesKey("last_hydrated_uid")
        val LAST_SYLLABUS_CHECK_MS = longPreferencesKey("last_syllabus_check_ms")

        val PENDING_PROGRESS_SUBJECTS = stringSetPreferencesKey("pending_progress_subjects")
        val PENDING_TASK_IDS = stringSetPreferencesKey("pending_task_ids")
        val PENDING_DELETED_TASK_IDS = stringSetPreferencesKey("pending_deleted_task_ids")
        val PENDING_LOG_DATE_KEYS = stringSetPreferencesKey("pending_log_date_keys")
        val PENDING_ATTEMPT_IDS = stringSetPreferencesKey("pending_attempt_ids")

        val CONFIG_MAX_AI_DOUBTS = longPreferencesKey("config_max_ai_doubts")
        val CONFIG_MAX_AI_TESTS = longPreferencesKey("config_max_ai_tests")
        val CONFIG_MAX_AI_REQUEST_CHARS = longPreferencesKey("config_max_ai_request_chars")
        val CONFIG_MAX_AI_RESPONSE_TOKENS = longPreferencesKey("config_max_ai_response_tokens")
        val CONFIG_ANNOUNCEMENT = stringPreferencesKey("config_announcement")
        val CONFIG_MAINTENANCE = booleanPreferencesKey("config_maintenance")
        val FLAG_AI_DOUBT = booleanPreferencesKey("flag_ai_doubt")
        val FLAG_AI_TEST = booleanPreferencesKey("flag_ai_test")
        val FLAG_NOTIFICATIONS = booleanPreferencesKey("flag_notifications")
        val AI_TELEMETRY_JSON = stringPreferencesKey("ai_telemetry_json")

        val NOTIF_ADMIN = booleanPreferencesKey("notif_pref_admin")
        val NOTIF_TEST = booleanPreferencesKey("notif_pref_test")
        val NOTIF_STUDY = booleanPreferencesKey("notif_pref_study")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CONFIG_MIN_SUPPORTED_VERSION = stringPreferencesKey("config_min_supported_version")
    }

    suspend fun getLocalSyllabusVersion(): Long =
        context.syncDataStore.data.first()[Keys.LOCAL_SYLLABUS_VERSION] ?: 0L

    suspend fun setLocalSyllabusVersion(version: Long) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LOCAL_SYLLABUS_VERSION] = version
            prefs[Keys.LAST_SYLLABUS_CHECK_MS] = System.currentTimeMillis()
        }
    }

    suspend fun getSubjectSyllabusVersion(subjectId: String): Long {
        val prefs = context.syncDataStore.data.first()
        val key = subjectVersionKey(subjectId) ?: return prefs[Keys.LOCAL_SYLLABUS_VERSION] ?: 0L
        return prefs[key] ?: (prefs[Keys.LOCAL_SYLLABUS_VERSION] ?: 0L)
    }

    suspend fun setSubjectSyllabusVersion(subjectId: String, version: Long) {
        val key = subjectVersionKey(subjectId) ?: return
        context.syncDataStore.edit { prefs ->
            prefs[key] = version
            prefs[Keys.LAST_SYLLABUS_CHECK_MS] = System.currentTimeMillis()
        }
    }

    private fun subjectVersionKey(subjectId: String) = when (subjectId.lowercase()) {
        "physics" -> Keys.PHYSICS_SYLLABUS_VERSION
        "chemistry" -> Keys.CHEMISTRY_SYLLABUS_VERSION
        "biology" -> Keys.BIOLOGY_SYLLABUS_VERSION
        else -> null
    }

    suspend fun getLastHydratedUid(): String =
        context.syncDataStore.data.first()[Keys.LAST_HYDRATED_UID] ?: ""

    suspend fun setLastHydratedUid(uid: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.LAST_HYDRATED_UID] = uid
        }
    }

    suspend fun getLastSyllabusCheckMs(): Long =
        context.syncDataStore.data.first()[Keys.LAST_SYLLABUS_CHECK_MS] ?: 0L

    suspend fun markPendingProgressSubject(subjectId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_PROGRESS_SUBJECTS].orEmpty().toMutableSet()
            current.add(subjectId.lowercase())
            prefs[Keys.PENDING_PROGRESS_SUBJECTS] = current
        }
    }

    suspend fun clearPendingProgressSubject(subjectId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_PROGRESS_SUBJECTS].orEmpty().toMutableSet()
            current.remove(subjectId.lowercase())
            prefs[Keys.PENDING_PROGRESS_SUBJECTS] = current
        }
    }

    suspend fun getPendingProgressSubjects(): Set<String> =
        context.syncDataStore.data.first()[Keys.PENDING_PROGRESS_SUBJECTS].orEmpty()

    suspend fun markPendingTask(taskId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_TASK_IDS].orEmpty().toMutableSet()
            current.add(taskId)
            prefs[Keys.PENDING_TASK_IDS] = current
            val deleted = prefs[Keys.PENDING_DELETED_TASK_IDS].orEmpty().toMutableSet()
            if (deleted.remove(taskId)) {
                prefs[Keys.PENDING_DELETED_TASK_IDS] = deleted
            }
        }
    }

    suspend fun clearPendingTask(taskId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_TASK_IDS].orEmpty().toMutableSet()
            if (current.remove(taskId)) {
                prefs[Keys.PENDING_TASK_IDS] = current
            }
        }
    }

    suspend fun getPendingTaskIds(): Set<String> =
        context.syncDataStore.data.first()[Keys.PENDING_TASK_IDS].orEmpty()

    suspend fun markPendingDeletedTask(taskId: String) {
        context.syncDataStore.edit { prefs ->
            val pending = prefs[Keys.PENDING_TASK_IDS].orEmpty().toMutableSet()
            if (pending.remove(taskId)) {
                prefs[Keys.PENDING_TASK_IDS] = pending
            }
            val deleted = prefs[Keys.PENDING_DELETED_TASK_IDS].orEmpty().toMutableSet()
            deleted.add(taskId)
            prefs[Keys.PENDING_DELETED_TASK_IDS] = deleted
        }
    }

    suspend fun clearPendingDeletedTask(taskId: String) {
        context.syncDataStore.edit { prefs ->
            val deleted = prefs[Keys.PENDING_DELETED_TASK_IDS].orEmpty().toMutableSet()
            if (deleted.remove(taskId)) {
                prefs[Keys.PENDING_DELETED_TASK_IDS] = deleted
            }
        }
    }

    suspend fun getPendingDeletedTaskIds(): Set<String> =
        context.syncDataStore.data.first()[Keys.PENDING_DELETED_TASK_IDS].orEmpty()

    suspend fun markPendingLogDateKey(dateKey: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_LOG_DATE_KEYS].orEmpty().toMutableSet()
            current.add(dateKey)
            prefs[Keys.PENDING_LOG_DATE_KEYS] = current
        }
    }

    suspend fun clearPendingLogDateKey(dateKey: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_LOG_DATE_KEYS].orEmpty().toMutableSet()
            if (current.remove(dateKey)) {
                prefs[Keys.PENDING_LOG_DATE_KEYS] = current
            }
        }
    }

    suspend fun getPendingLogDateKeys(): Set<String> =
        context.syncDataStore.data.first()[Keys.PENDING_LOG_DATE_KEYS].orEmpty()

    suspend fun markPendingAttemptId(attemptId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_ATTEMPT_IDS].orEmpty().toMutableSet()
            current.add(attemptId)
            prefs[Keys.PENDING_ATTEMPT_IDS] = current
        }
    }

    suspend fun clearPendingAttemptId(attemptId: String) {
        context.syncDataStore.edit { prefs ->
            val current = prefs[Keys.PENDING_ATTEMPT_IDS].orEmpty().toMutableSet()
            if (current.remove(attemptId)) {
                prefs[Keys.PENDING_ATTEMPT_IDS] = current
            }
        }
    }

    suspend fun getPendingAttemptIds(): Set<String> =
        context.syncDataStore.data.first()[Keys.PENDING_ATTEMPT_IDS].orEmpty()

    suspend fun getPendingSyncCount(): Int {
        val prefs = context.syncDataStore.data.first()
        return prefs[Keys.PENDING_PROGRESS_SUBJECTS].orEmpty().size +
            prefs[Keys.PENDING_TASK_IDS].orEmpty().size +
            prefs[Keys.PENDING_DELETED_TASK_IDS].orEmpty().size +
            prefs[Keys.PENDING_LOG_DATE_KEYS].orEmpty().size +
            prefs[Keys.PENDING_ATTEMPT_IDS].orEmpty().size
    }

    suspend fun getCachedAppConfig(): AppConfigDto {
        val prefs = context.syncDataStore.data.first()
        val flags = mapOf(
            AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED to (prefs[Keys.FLAG_AI_DOUBT] ?: true),
            AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED to (prefs[Keys.FLAG_AI_TEST] ?: true),
            AdminFeatureFlags.NOTIFICATIONS_ENABLED to (prefs[Keys.FLAG_NOTIFICATIONS] ?: true)
        )
        return AppConfigDto(
            id = "settings",
            maxDailyAiDoubts = prefs[Keys.CONFIG_MAX_AI_DOUBTS] ?: AiQuotaConfig.MAX_DAILY_AI_DOUBTS.toLong(),
            maxDailyAiTests = prefs[Keys.CONFIG_MAX_AI_TESTS] ?: AiQuotaConfig.MAX_DAILY_AI_TESTS.toLong(),
            maxAiRequestChars = prefs[Keys.CONFIG_MAX_AI_REQUEST_CHARS] ?: AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT.toLong(),
            maxAiResponseTokens = prefs[Keys.CONFIG_MAX_AI_RESPONSE_TOKENS] ?: AiQuotaConfig.MAX_RESPONSE_TOKENS_DEFAULT.toLong(),
            announcementBanner = prefs[Keys.CONFIG_ANNOUNCEMENT].orEmpty(),
            maintenanceMode = prefs[Keys.CONFIG_MAINTENANCE] ?: false,
            minimumSupportedVersion = prefs[Keys.CONFIG_MIN_SUPPORTED_VERSION] ?: "1.0.0",
            featureFlags = flags
        )
    }

    suspend fun setCachedAppConfig(config: AppConfigDto) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.CONFIG_MAX_AI_DOUBTS] = config.maxDailyAiDoubts.coerceIn(1L, 200L)
            prefs[Keys.CONFIG_MAX_AI_TESTS] = config.maxDailyAiTests.coerceIn(1L, 50L)
            prefs[Keys.CONFIG_MAX_AI_REQUEST_CHARS] = config.maxAiRequestChars.coerceIn(
                AiQuotaConfig.MIN_REQUEST_CHARS.toLong(),
                AiQuotaConfig.MAX_REQUEST_CHARS_LIMIT.toLong()
            )
            prefs[Keys.CONFIG_MAX_AI_RESPONSE_TOKENS] = config.maxAiResponseTokens.coerceIn(
                AiQuotaConfig.MIN_RESPONSE_TOKENS.toLong(),
                AiQuotaConfig.MAX_RESPONSE_TOKENS_LIMIT.toLong()
            )
            prefs[Keys.CONFIG_ANNOUNCEMENT] = config.announcementBanner.take(300)
            prefs[Keys.CONFIG_MAINTENANCE] = config.maintenanceMode
            prefs[Keys.CONFIG_MIN_SUPPORTED_VERSION] = config.minimumSupportedVersion.trim().take(30).ifBlank { "1.0.0" }
            prefs[Keys.FLAG_AI_DOUBT] = AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED)
            prefs[Keys.FLAG_AI_TEST] = AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)
            prefs[Keys.FLAG_NOTIFICATIONS] = AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.NOTIFICATIONS_ENABLED)
        }
    }

    suspend fun hasCompletedOnboarding(): Boolean =
        context.syncDataStore.data.first()[Keys.ONBOARDING_COMPLETED] ?: false

    suspend fun setOnboardingCompleted(completed: Boolean = true) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun getAiTelemetryJson(): String =
        context.syncDataStore.data.first()[Keys.AI_TELEMETRY_JSON].orEmpty()

    suspend fun setAiTelemetryJson(raw: String) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.AI_TELEMETRY_JSON] = raw
        }
    }

    suspend fun getNotificationPrefs(): StudentNotificationPrefs {
        val prefs = context.syncDataStore.data.first()
        return StudentNotificationPrefs(
            adminAnnouncements = prefs[Keys.NOTIF_ADMIN] ?: true,
            testAnnouncements = prefs[Keys.NOTIF_TEST] ?: true,
            studyReminders = prefs[Keys.NOTIF_STUDY] ?: true
        )
    }

    suspend fun setNotificationPrefs(notifPrefs: StudentNotificationPrefs) {
        context.syncDataStore.edit { prefs ->
            prefs[Keys.NOTIF_ADMIN] = notifPrefs.adminAnnouncements
            prefs[Keys.NOTIF_TEST] = notifPrefs.testAnnouncements
            prefs[Keys.NOTIF_STUDY] = notifPrefs.studyReminders
        }
    }
}
