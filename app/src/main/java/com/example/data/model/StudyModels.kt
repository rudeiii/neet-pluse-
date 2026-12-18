package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

object AiQuotaConfig {
    const val MAX_DAILY_AI_DOUBTS = 25
    const val MAX_DAILY_AI_TESTS = 8
    const val MAX_REQUEST_CHARS_DEFAULT = 1200
    const val MIN_REQUEST_CHARS = 100
    const val MAX_REQUEST_CHARS_LIMIT = 4000
    const val MAX_RESPONSE_TOKENS_DEFAULT = 2048
    const val MIN_RESPONSE_TOKENS = 256
    const val MAX_RESPONSE_TOKENS_LIMIT = 4096
    const val MAX_CONVERSATION_CONTEXT_TURNS = 6
    const val MIN_REQUEST_COOLDOWN_MS = 2500L
}

enum class ExplanationDepth(val label: String, val promptDirective: String) {
    CONCISE("Concise", "Keep the answer concise (4-6 bullet lines max) while keeping formulas and the final answer exact."),
    STANDARD("Standard", "Give a clear, balanced NCERT-level explanation."),
    DETAILED("Detailed", "Give a thorough step-by-step derivation with worked checks, conceptual intuition, and common NEET exam traps.")
}

data class AiRequestMetadata(
    val id: String,
    val requestType: String, // DOUBT | TEST | EXPLANATION | TIPS | ADMIN_DRAFT
    val subject: String,
    val modelName: String,
    val status: String, // SUCCESS | ERROR
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val errorCategory: String = "",
    val conversationId: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)

data class DailyAiUsageStat(
    val dateKey: String,
    val totalRequests: Int = 0,
    val doubtRequests: Int = 0,
    val testRequests: Int = 0,
    val explanationRequests: Int = 0,
    val failedRequests: Int = 0,
    val totalTokens: Int = 0,
    val estimatedCostUsd: Double = 0.0
)

enum class SubjectType(val id: String, val label: String) {
    PHYSICS("physics", "Physics"),
    CHEMISTRY("chemistry", "Chemistry"),
    BIOLOGY("biology", "Biology"),
    REVISION("revision", "Revision");

    companion object {
        fun fromValue(raw: String): SubjectType =
            entries.firstOrNull {
                it.id.equals(raw, ignoreCase = true) || it.label.equals(raw, ignoreCase = true)
            } ?: BIOLOGY
    }
}

enum class ApprovalStatus(val raw: String) {
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected"),
    SUSPENDED("suspended");

    companion object {
        fun fromRaw(raw: String): ApprovalStatus =
            entries.firstOrNull { it.raw.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromLabel(raw: String): TaskPriority =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class TestDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    NEET_HARD("NEET Hard");

    companion object {
        fun fromLabel(raw: String): TestDifficulty =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

data class SyllabusTopicSeed(
    val topicId: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val unitName: String,
    val chapterOrder: Int,
    val topicOrder: Int,
    val title: String,
    val weightage: String
)

data class SubjectProgressSummary(
    val subject: SubjectType,
    val totalTopics: Int,
    val completedTopics: Int
) {
    val progressFraction: Float
        get() = if (totalTopics == 0) 0f else completedTopics.toFloat() / totalTopics.toFloat()
    val progressPercent: Int
        get() = (progressFraction * 100).toInt()
}

data class ChapterTopicInput(
    val chapterId: String,
    val chapterName: String,
    val completed: Boolean,
    val isActive: Boolean = true
)

data class ChapterProgressSummary(
    val chapterId: String,
    val chapterName: String,
    val totalTopics: Int,
    val completedTopics: Int
) {
    val progressPercent: Int
        get() = if (totalTopics == 0) 0 else (completedTopics * 100) / totalTopics
}

data class StudyTemplateItem(
    val templateId: String,
    val title: String,
    val description: String,
    val subject: String,
    val tasks: List<TemplateTaskItem>
)

data class TemplateTaskItem(
    val title: String,
    val subject: String,
    val chapterName: String,
    val durationMinutes: Int,
    val priority: String,
    val timeSlot: String
)

data class GeneratedMcq(
    val questionNumber: Int,
    val questionText: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val explanation: String,
    val topicTag: String,
    val needsReview: Boolean = false,
    val reviewFlagReason: String = ""
)

data class CuratedTestItem(
    val testId: String,
    val title: String,
    val subject: String,
    val topicFocus: String,
    val difficulty: TestDifficulty,
    val published: Boolean,
    val questions: List<GeneratedMcq>,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val answerKeyProtected: Boolean = false,
    val durationMinutes: Int = 30,
    val negativeMarking: Boolean = true,
    val assignedStudentUids: List<String> = emptyList()
)

data class StudentMonitoringSnapshot(
    val studentUid: String,
    val physicsCompleted: Int = 0,
    val chemistryCompleted: Int = 0,
    val biologyCompleted: Int = 0,
    val totalPlannedTasks: Int = 0,
    val completedTasks: Int = 0,
    val adminAssignedTasks: Int = 0,
    val adminAssignedCompleted: Int = 0,
    val totalMinutesStudied: Int = 0,
    val totalQuestionsSolved: Int = 0,
    val aiDoubtsUsed: Int = 0,
    val aiTestsUsed: Int = 0,
    val totalTestAttempts: Int = 0,
    val averageTestPercentage: Int = 0,
    val recentTasks: List<ScheduleTaskDto> = emptyList(),
    val recentLogs: List<DailyStudyLogDto> = emptyList(),
    val recentAttempts: List<TestAttemptDto> = emptyList()
) {
    val taskCompletionPercent: Int
        get() = StudyLogicHelpers.computeScheduleCompletionPercent(completedTasks, totalPlannedTasks)
    val totalTopicsCompleted: Int
        get() = physicsCompleted + chemistryCompleted + biologyCompleted
}

object AdminFeatureFlags {
    const val AI_DOUBT_SOLVER_ENABLED = "aiDoubtSolverEnabled"
    const val AI_TEST_GENERATOR_ENABLED = "aiTestGeneratorEnabled"
    const val ALLOW_NEW_REGISTRATIONS = "allowNewRegistrations"
    const val REQUIRE_MANUAL_APPROVAL = "requireManualApproval"
    const val NOTIFICATIONS_ENABLED = "notificationsEnabled"

    fun isEnabled(config: AppConfigDto, key: String, default: Boolean = true): Boolean =
        config.featureFlags[key] ?: default
}

data class StudentNotificationPrefs(
    val adminAnnouncements: Boolean = true,
    val testAnnouncements: Boolean = true,
    val studyReminders: Boolean = true
)

data class ActiveTestSession(
    val sessionId: String = java.util.UUID.randomUUID().toString().replace("-", "").take(16),
    val subject: String,
    val topicFocus: String,
    val difficulty: TestDifficulty,
    val questions: List<GeneratedMcq>,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val markedForReview: Set<Int> = emptySet(),
    val startedAtMillis: Long = System.currentTimeMillis(),
    val durationMinutes: Int = (questions.size * 2).coerceIn(5, 180),
    val negativeMarking: Boolean = true,
    val curatedTestTitle: String? = null,
    val source: String = if (curatedTestTitle != null) "CURATED_OFFICIAL" else "AI_GENERATED",
    val curatedTestId: String? = null,
    val answerKeyProtected: Boolean = false
)

data class EvaluatedTestResult(
    val attemptId: String = "",
    val subject: String,
    val topicFocus: String,
    val difficulty: TestDifficulty,
    val totalQuestions: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val unattemptedCount: Int,
    val score: Int,
    val maxScore: Int,
    val weakTopics: List<String>,
    val durationSeconds: Int,
    val questions: List<GeneratedMcq>,
    val selectedAnswers: Map<Int, Int>,
    val source: String = "AI_GENERATED",
    val attemptedCount: Int = correctCount + wrongCount,
    val percentage: Int = if (maxScore <= 0 || score <= 0) 0 else ((score * 100) / maxScore).coerceIn(0, 100)
)

sealed interface AiUiState<out T> {
    data object Idle : AiUiState<Nothing>
    data object Loading : AiUiState<Nothing>
    data class Streaming(val text: String) : AiUiState<Nothing>
    data class Success<T>(val data: T) : AiUiState<T>
    data class Error(val message: String) : AiUiState<Nothing>
}

enum class AuthIntent {
    STUDENT_LOGIN,
    STUDENT_SIGNUP,
    ADMIN_LOGIN
}

data class StudentRegistrationDraft(
    val fullName: String,
    val targetYear: Long = 2027L,
    val dailyGoalMinutes: Long = 360L
)

object AuthValidation {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun normalizeName(raw: String): String =
        raw.trim().replace(WHITESPACE_REGEX, " ").take(80)

    fun validateFullName(raw: String): String? {
        val clean = normalizeName(raw)
        return when {
            clean.isBlank() -> "Please enter your full name."
            clean.length < 2 -> "Full name must be at least 2 characters."
            clean.length > 80 -> "Full name must be 80 characters or fewer."
            else -> null
        }
    }

    fun validateEmail(raw: String): String? {
        val clean = raw.trim()
        return when {
            clean.isBlank() -> "Please enter your email address."
            clean.length > 200 || !EMAIL_REGEX.matches(clean) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validateTargetYear(raw: String): Pair<Long?, String?> {
        val parsed = raw.trim().toLongOrNull()
            ?: return null to "Enter a valid target NEET year (2024–2035)."
        return if (parsed in 2024L..2035L) parsed to null
        else null to "Target year must be between 2024 and 2035."
    }

    fun validateDailyGoal(raw: String): Pair<Long?, String?> {
        val parsed = raw.trim().toLongOrNull()
            ?: return null to "Enter daily study goal in minutes (30–960)."
        return if (parsed in 30L..960L) parsed to null
        else null to "Daily goal must be between 30 and 960 minutes."
    }

    fun isVerifiedAdminIdentity(
        email: String?,
        emailVerified: Boolean,
        adminEmail: String
    ): Boolean {
        if (!emailVerified || email.isNullOrBlank()) return false
        return email.trim().equals(adminEmail.trim(), ignoreCase = true)
    }

    fun shouldRefreshLastLogin(lastLoginMillis: Long?, nowMillis: Long, minIntervalMs: Long = 5 * 60_000L): Boolean {
        if (lastLoginMillis == null || lastLoginMillis <= 0L) return true
        return (nowMillis - lastLoginMillis) >= minIntervalMs
    }
}

object AiPolicyHelpers {
    private val CONTROL_CHARS_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
    private val EXCESS_NEWLINES_REGEX = Regex("\\n{3,}")
    private val PUNCT_NORMALIZE_REGEX = Regex("[^a-z0-9]+")
    private val AMBIGUOUS_PATTERNS = listOf(
        "all of the above",
        "none of the above",
        "both a and b",
        "both (a) and (b)",
        "cannot be determined",
        "data insufficient",
        "more than one"
    )

    // Estimated per-1M-token USD pricing for transparent cost monitoring (estimate only).
    fun estimateCostUsd(modelName: String, promptTokens: Int, outputTokens: Int): Double {
        val safeIn = promptTokens.coerceAtLeast(0).toDouble()
        val safeOut = outputTokens.coerceAtLeast(0).toDouble()
        val (inRatePerM, outRatePerM) = if (modelName.contains("flash-lite", ignoreCase = true)) {
            0.10 to 0.40
        } else {
            0.30 to 2.50
        }
        return (safeIn / 1_000_000.0) * inRatePerM + (safeOut / 1_000_000.0) * outRatePerM
    }

    fun sanitizeUserInput(raw: String, maxChars: Int = AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT): String {
        val safeLimit = maxChars.coerceIn(AiQuotaConfig.MIN_REQUEST_CHARS, AiQuotaConfig.MAX_REQUEST_CHARS_LIMIT)
        return raw
            .replace(CONTROL_CHARS_REGEX, "")
            .replace("\r\n", "\n")
            .replace(EXCESS_NEWLINES_REGEX, "\n\n")
            .trim()
            .take(safeLimit)
    }

    fun validateDoubtInput(
        question: String,
        hasImage: Boolean,
        maxChars: Int = AiQuotaConfig.MAX_REQUEST_CHARS_DEFAULT
    ): String? {
        val cleaned = question.trim()
        if (cleaned.isEmpty() && !hasImage) {
            return "Please enter your question or attach a clear photo of the problem."
        }
        val safeLimit = maxChars.coerceIn(AiQuotaConfig.MIN_REQUEST_CHARS, AiQuotaConfig.MAX_REQUEST_CHARS_LIMIT)
        if (cleaned.length > safeLimit) {
            return "Your question exceeds the maximum length of $safeLimit characters. Please shorten it and try again."
        }
        return null
    }

    fun normalizeStemKey(stem: String): String =
        stem.lowercase().replace(PUNCT_NORMALIZE_REGEX, " ").trim()

    fun detectMcqReviewFlag(stem: String, options: List<String>, explanation: String): String? {
        val lowerStem = stem.lowercase()
        val lowerOpts = options.map { it.lowercase() }
        if (explanation.trim().length < 20) {
            return "Short explanation — verify reasoning"
        }
        if (lowerStem.length < 18 || !stem.contains(" ") ) {
            return "Very short question stem"
        }
        if (lowerOpts.any { opt -> AMBIGUOUS_PATTERNS.any { pat -> pat in opt } }) {
            return "Contains compound/ambiguous option phrasing"
        }
        if ("?" !in stem && !lowerStem.contains("is") && !lowerStem.contains("are") && !lowerStem.contains("which") && !lowerStem.contains("select") && !lowerStem.contains("find") && !lowerStem.contains("calculate")) {
            return "Verify question clarity"
        }
        return null
    }
}

object AiErrorSanitizer {
    fun categorizeError(error: Throwable?): String {
        if (error == null) return "UNKNOWN"
        val name = error.javaClass.simpleName.lowercase()
        val msg = error.message.orEmpty().lowercase()
        return when {
            "timeout" in name || "timeout" in msg || "deadline" in msg -> "TIMEOUT"
            "unknownhost" in name || "connect" in name || "network" in msg || "unable to resolve host" in msg -> "NETWORK"
            "quota" in name || "429" in msg || "rate limit" in msg || "resource exhausted" in msg || "too many requests" in msg -> "RATE_LIMIT"
            "503" in msg || "504" in msg || "unavailable" in msg || "overloaded" in msg || "high demand" in msg -> "UNAVAILABLE"
            "app check" in msg || "403" in msg || "401" in msg || "unauthenticated" in msg || "permission" in msg -> "AUTH_APP_CHECK"
            "json" in name || "json" in msg || "parse" in msg -> "MALFORMED_OUTPUT"
            "empty" in msg -> "EMPTY_RESPONSE"
            "400" in msg || "invalid" in msg || "illegalargument" in name -> "INVALID_INPUT"
            else -> "UNKNOWN"
        }
    }

    fun toStudentMessage(error: Throwable?, fallback: String = "Unable to get an AI response right now. Please try again."): String {
        return when (categorizeError(error)) {
            "TIMEOUT" -> "The AI service took too long to respond. Please check your connection and tap Retry."
            "NETWORK" -> "No internet connection detected. Saved study tools remain available offline."
            "RATE_LIMIT" -> "Too many AI requests right now. Please wait a moment before trying again."
            "UNAVAILABLE" -> "The AI tutor is temporarily busy. Please try again shortly."
            "AUTH_APP_CHECK" -> "Your session could not be verified for AI requests. Please refresh or sign in again."
            "MALFORMED_OUTPUT" -> "The AI returned an incomplete test format. Please retry with fewer questions or a clearer topic."
            "EMPTY_RESPONSE" -> "No answer was returned. Please rephrase your question slightly and try again."
            "INVALID_INPUT" -> {
                val safe = error?.message.orEmpty()
                if (safe.startsWith("Please enter") || safe.startsWith("Your question exceeds")) safe
                else "Please check your question and try again."
            }
            else -> fallback
        }
    }
}

object StudyLogicHelpers {
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun validateAndDeduplicateMcqs(
        rawQuestions: List<GeneratedMcq>,
        defaultTopicTag: String
    ): List<GeneratedMcq> {
        val seenStems = mutableSetOf<String>()
        val cleaned = mutableListOf<GeneratedMcq>()
        val fallbackTag = defaultTopicTag.trim().ifBlank { "NEET Core" }.take(60)

        for (item in rawQuestions) {
            val stem = item.questionText.trim().replace(WHITESPACE_REGEX, " ")
            if (stem.length < 8) continue

            val normalizedKey = AiPolicyHelpers.normalizeStemKey(stem)
            if (normalizedKey.isBlank() || !seenStems.add(normalizedKey)) continue

            val cleanOptions = item.options.map { it.trim().replace(WHITESPACE_REGEX, " ") }
            if (cleanOptions.size < 4) continue
            val fourOpts = cleanOptions.take(4)
            if (fourOpts.any { it.isBlank() } || fourOpts.map { it.lowercase() }.toSet().size < 4) {
                continue
            }

            val rawIdx = item.correctOptionIndex
            val idxOutOfBounds = rawIdx !in 0..3
            val safeIdx = rawIdx.coerceIn(0, 3)
            val safeExplanation = item.explanation.trim().ifBlank { "Refer to NCERT." }
            val reviewReason = when {
                idxOutOfBounds -> "Correct option index adjusted — verify answer"
                item.needsReview && item.reviewFlagReason.isNotBlank() -> item.reviewFlagReason
                else -> AiPolicyHelpers.detectMcqReviewFlag(stem, fourOpts, safeExplanation)
            }

            cleaned.add(
                GeneratedMcq(
                    questionNumber = cleaned.size + 1,
                    questionText = stem,
                    options = fourOpts,
                    correctOptionIndex = safeIdx,
                    explanation = safeExplanation,
                    topicTag = item.topicTag.trim().ifBlank { fallbackTag }.take(60),
                    needsReview = reviewReason != null,
                    reviewFlagReason = reviewReason.orEmpty()
                )
            )
        }
        return cleaned
    }

    fun computeChapterProgress(topics: List<ChapterTopicInput>): List<ChapterProgressSummary> {
        val activeTopics = topics.filter { it.isActive }
        if (activeTopics.isEmpty()) return emptyList()
        return activeTopics
            .groupBy { it.chapterId }
            .map { (chapterId, items) ->
                ChapterProgressSummary(
                    chapterId = chapterId,
                    chapterName = items.first().chapterName,
                    totalTopics = items.size,
                    completedTopics = items.count { it.completed }
                )
            }
    }

    fun computeScheduleCompletionPercent(completedTasks: Int, totalTasks: Int): Int {
        if (totalTasks <= 0 || completedTasks <= 0) return 0
        return ((completedTasks * 100) / totalTasks).coerceIn(0, 100)
    }

    fun evaluateTestSession(
        session: ActiveTestSession,
        nowMillis: Long = System.currentTimeMillis()
    ): EvaluatedTestResult {
        var correct = 0
        var wrong = 0
        var unattempted = 0
        val weakTopicCounts = mutableMapOf<String, Int>()

        session.questions.forEachIndexed { idx, q ->
            val selected = session.selectedAnswers[idx]
            when {
                selected == null -> {
                    unattempted++
                    weakTopicCounts[q.topicTag] = (weakTopicCounts[q.topicTag] ?: 0) + 1
                }
                selected == q.correctOptionIndex -> {
                    correct++
                }
                else -> {
                    wrong++
                    weakTopicCounts[q.topicTag] = (weakTopicCounts[q.topicTag] ?: 0) + 1
                }
            }
        }

        val score = if (session.negativeMarking) (correct * 4) - wrong else (correct * 4)
        val maxScore = session.questions.size * 4
        val durationSeconds = ((nowMillis - session.startedAtMillis) / 1000L)
            .toInt()
            .coerceIn(1, 18000)

        val weakTopics = weakTopicCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(10)

        val cleanAttemptId = "test_${session.sessionId.replace("-", "").take(16)}"
        val attempted = correct + wrong
        val percentage = if (maxScore <= 0 || score <= 0) 0 else ((score * 100) / maxScore).coerceIn(0, 100)

        return EvaluatedTestResult(
            attemptId = cleanAttemptId,
            subject = session.subject,
            topicFocus = session.topicFocus,
            difficulty = session.difficulty,
            totalQuestions = session.questions.size,
            correctCount = correct,
            wrongCount = wrong,
            unattemptedCount = unattempted,
            score = score,
            maxScore = maxScore,
            weakTopics = weakTopics,
            durationSeconds = durationSeconds,
            questions = session.questions,
            selectedAnswers = session.selectedAnswers,
            source = session.source,
            attemptedCount = attempted,
            percentage = percentage
        )
    }

    fun encodeMcqsToJson(questions: List<GeneratedMcq>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            val obj = JSONObject()
            obj.put("n", q.questionNumber)
            obj.put("q", q.questionText)
            obj.put("opts", JSONArray(q.options))
            obj.put("ans", q.correctOptionIndex)
            obj.put("exp", q.explanation)
            obj.put("tag", q.topicTag)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeMcqsFromJson(raw: String): List<GeneratedMcq> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val optsArr = obj.optJSONArray("opts") ?: return@mapNotNull null
                val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
                if (opts.size < 4) return@mapNotNull null
                GeneratedMcq(
                    questionNumber = obj.optInt("n", i + 1),
                    questionText = obj.optString("q"),
                    options = opts.take(4),
                    correctOptionIndex = obj.optInt("ans", 0).coerceIn(0, 3),
                    explanation = obj.optString("exp"),
                    topicTag = obj.optString("tag")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeSelectedAnswersToJson(answers: Map<Int, Int>): String {
        val obj = JSONObject()
        answers.forEach { (k, v) -> obj.put(k.toString(), v) }
        return obj.toString()
    }

    fun decodeSelectedAnswersFromJson(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val idx = key.toIntOrNull() ?: continue
                result[idx] = obj.optInt(key, -1)
            }
            result.filterValues { it in 0..3 }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
