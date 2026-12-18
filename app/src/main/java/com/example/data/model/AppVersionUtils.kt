package com.example.data.model

/**
 * Pure-Kotlin version comparison and privacy-safe student study backup utilities.
 */
object AppVersionUtils {

    private val versionRegex = Regex("^\\d+(\\.\\d+){0,2}$")

    fun normalizeVersion(raw: String): String {
        val trimmed = raw.trim().take(24)
        return if (versionRegex.matches(trimmed)) trimmed else "1.0.0"
    }

    /**
     * Returns negative if a < b, 0 if equal, positive if a > b.
     */
    fun compareVersions(a: String, b: String): Int {
        val partsA = parseParts(a)
        val partsB = parseParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    fun isUpdateRequired(currentVersion: String, minimumSupportedVersion: String): Boolean {
        val minClean = minimumSupportedVersion.trim()
        if (minClean.isEmpty() || !versionRegex.matches(minClean)) return false
        return compareVersions(currentVersion, minClean) < 0
    }

    private fun parseParts(raw: String): List<Int> =
        raw.trim()
            .substringBefore('-')
            .substringBefore('+')
            .split('.')
            .map { it.toIntOrNull()?.coerceAtLeast(0) ?: 0 }
}

data class StudentBackupTopic(
    val topicId: String,
    val subject: String,
    val chapter: String,
    val title: String,
    val revisionCount: Int
)

data class StudentBackupTask(
    val title: String,
    val subject: String,
    val dateKey: String,
    val timeSlot: String,
    val durationMinutes: Int,
    val completed: Boolean
)

data class StudentBackupLog(
    val dateKey: String,
    val minutesStudied: Int,
    val questionsSolved: Int,
    val topicsCompleted: Int
)

data class StudentBackupAttempt(
    val subject: String,
    val topicFocus: String,
    val score: Int,
    val maxScore: Int,
    val percentage: Int,
    val source: String
)

object StudentDataExporter {
    /**
     * Builds a portable, privacy-safe JSON export of the signed-in student's own study records.
     * Deliberately excludes credentials, auth tokens, and system internals.
     */
    fun buildJsonBackup(
        displayName: String,
        targetYear: Long,
        dailyGoalMinutes: Long,
        appVersion: String,
        exportedAtIso: String,
        completedTopics: List<StudentBackupTopic>,
        scheduleTasks: List<StudentBackupTask>,
        studyLogs: List<StudentBackupLog>,
        testAttempts: List<StudentBackupAttempt>
    ): String {
        fun q(value: String): String = buildString(value.length + 2) {
            append('"')
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    '\b' -> append("\\b")
                    '\u000C' -> append("\\f")
                    else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
                }
            }
            append('"')
        }

        val topicsJson = completedTopics.joinToString(",\n    ") { t ->
            """{"topicId": ${q(t.topicId)}, "subject": ${q(t.subject)}, "chapter": ${q(t.chapter)}, "title": ${q(t.title)}, "revisionCount": ${t.revisionCount}}"""
        }
        val tasksJson = scheduleTasks.joinToString(",\n    ") { task ->
            """{"title": ${q(task.title)}, "subject": ${q(task.subject)}, "dateKey": ${q(task.dateKey)}, "timeSlot": ${q(task.timeSlot)}, "durationMinutes": ${task.durationMinutes}, "completed": ${task.completed}}"""
        }
        val logsJson = studyLogs.joinToString(",\n    ") { log ->
            """{"dateKey": ${q(log.dateKey)}, "minutesStudied": ${log.minutesStudied}, "questionsSolved": ${log.questionsSolved}, "topicsCompleted": ${log.topicsCompleted}}"""
        }
        val attemptsJson = testAttempts.joinToString(",\n    ") { a ->
            """{"subject": ${q(a.subject)}, "topicFocus": ${q(a.topicFocus)}, "score": ${a.score}, "maxScore": ${a.maxScore}, "percentage": ${a.percentage}, "source": ${q(a.source)}}"""
        }

        return buildString {
            appendLine("{")
            appendLine("""  "schema": "neetpulse_student_backup_v1",""")
            appendLine("""  "appVersion": ${q(appVersion)},""")
            appendLine("""  "exportedAt": ${q(exportedAtIso)},""")
            appendLine("""  "profile": {"displayName": ${q(displayName)}, "targetYear": $targetYear, "dailyGoalMinutes": $dailyGoalMinutes},""")
            appendLine("""  "completedTopics": [${if (topicsJson.isNotEmpty()) "\n    $topicsJson\n  " else ""}],""")
            appendLine("""  "scheduleTasks": [${if (tasksJson.isNotEmpty()) "\n    $tasksJson\n  " else ""}],""")
            appendLine("""  "studyLogs": [${if (logsJson.isNotEmpty()) "\n    $logsJson\n  " else ""}],""")
            appendLine("""  "testAttempts": [${if (attemptsJson.isNotEmpty()) "\n    $attemptsJson\n  " else ""}]""")
            append("}")
        }
    }
}
