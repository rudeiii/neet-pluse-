package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "student",
    val approvalStatus: String = "pending",
    val targetYear: Long = 2027L,
    val dailyGoalMinutes: Long = 360L,
    val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SyllabusMetaDto(
    @DocumentId val id: String = "",
    val version: Long = 1L,
    val physicsVersion: Long = 1L,
    val chemistryVersion: Long = 1L,
    val biologyVersion: Long = 1L,
    val syllabusNotes: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScheduleTaskDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "Biology",
    val chapterName: String = "",
    val dateKey: String = "",
    val timeSlot: String = "",
    val durationMinutes: Long = 60L,
    val priority: String = "Medium",
    val completed: Boolean = false,
    val assignedByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyStudyLogDto(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val minutesStudied: Long = 0L,
    val physicsMinutes: Long = 0L,
    val chemistryMinutes: Long = 0L,
    val biologyMinutes: Long = 0L,
    val topicsCompletedCount: Long = 0L,
    val questionsSolvedCount: Long = 0L,
    val aiDoubtCount: Long = 0L,
    val aiTestCount: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestAttemptDto(
    @DocumentId val id: String = "",
    val subject: String = "Biology",
    val topicFocus: String = "",
    val difficulty: String = "Medium",
    val totalQuestions: Long = 0L,
    val attemptedCount: Long = 0L,
    val correctCount: Long = 0L,
    val wrongCount: Long = 0L,
    val unansweredCount: Long = 0L,
    val score: Long = 0L,
    val maxScore: Long = 0L,
    val percentage: Long = 0L,
    val weakTopics: List<String> = emptyList(),
    val durationSeconds: Long = 0L,
    val source: String = "AI_GENERATED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfigDto(
    @DocumentId val id: String = "",
    val maxDailyAiDoubts: Long = AiQuotaConfig.MAX_DAILY_AI_DOUBTS.toLong(),
    val maxDailyAiTests: Long = AiQuotaConfig.MAX_DAILY_AI_TESTS.toLong(),
    val maxAiRequestChars: Long = AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT.toLong(),
    val maxAiResponseTokens: Long = AiQuotaConfig.MAX_RESPONSE_TOKENS_DEFAULT.toLong(),
    val announcementBanner: String = "",
    val maintenanceMode: Boolean = false,
    val applicationVersion: String = "1.0.0",
    val minimumSupportedVersion: String = "1.0.0",
    val featureFlags: Map<String, Boolean> = emptyMap(),
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLogDto(
    @DocumentId val id: String = "",
    val action: String = "",
    val affectedRecordType: String = "",
    val targetId: String = "",
    val summary: String = "",
    val actorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminNotificationDto(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "announcement",
    val targetScope: String = "all",
    val targetUids: List<String> = emptyList(),
    val dedupeKey: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
