package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "syllabus_topics")
data class SyllabusTopicEntity(
    @PrimaryKey val topicId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val unitName: String,
    val chapterOrder: Int,
    val topicOrder: Int,
    val title: String,
    val weightage: String,
    val completed: Boolean = false,
    val revisionCount: Int = 0,
    val lastStudiedAtMillis: Long = 0L,
    val isActive: Boolean = true
)

@Entity(tableName = "schedule_tasks")
data class ScheduleTaskEntity(
    @PrimaryKey val taskId: String,
    val userId: String,
    val title: String,
    val subject: String,
    val chapterName: String,
    val dateKey: String,
    val timeSlot: String,
    val durationMinutes: Int,
    val priority: String,
    val completed: Boolean = false,
    val assignedByAdmin: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_study_logs")
data class DailyStudyLogEntity(
    @PrimaryKey val dateKey: String,
    val userId: String,
    val minutesStudied: Int = 0,
    val physicsMinutes: Int = 0,
    val chemistryMinutes: Int = 0,
    val biologyMinutes: Int = 0,
    val topicsCompletedCount: Int = 0,
    val questionsSolvedCount: Int = 0,
    val aiDoubtCount: Int = 0,
    val aiTestCount: Int = 0,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "test_attempts")
data class TestAttemptEntity(
    @PrimaryKey val attemptId: String,
    val userId: String,
    val subject: String,
    val topicFocus: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val score: Int,
    val maxScore: Int,
    val weakTopicsCsv: String,
    val durationSeconds: Int,
    val questionsJson: String = "",
    val selectedAnswersJson: String = "",
    val source: String = "AI_GENERATED",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "doubt_messages")
data class DoubtMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userId: String,
    val conversationId: String = "default",
    val subject: String,
    val role: String, // "user" or "model"
    val messageText: String,
    val hasAttachment: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
