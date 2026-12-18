package com.example

import com.example.data.model.ActiveTestSession
import com.example.data.model.ApprovalStatus
import com.example.data.model.ChapterTopicInput
import com.example.data.model.DefaultNeetSyllabus
import com.example.data.model.GeneratedMcq
import com.example.data.model.StudyLogicHelpers
import com.example.data.model.SubjectProgressSummary
import com.example.data.model.SubjectType
import com.example.data.model.TestDifficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyLogicUnitTest {

    private fun sampleQuestions(): List<GeneratedMcq> = listOf(
        GeneratedMcq(
            questionNumber = 1,
            questionText = "Which organelle is the powerhouse of the cell?",
            options = listOf("Golgi body", "Mitochondria", "Ribosome", "Lysosome"),
            correctOptionIndex = 1,
            explanation = "Mitochondria synthesize ATP via oxidative phosphorylation.",
            topicTag = "Cell Organelles"
        ),
        GeneratedMcq(
            questionNumber = 2,
            questionText = "SI unit of electric flux is?",
            options = listOf("N m^2 / C", "N / C", "V / m", "J / C"),
            correctOptionIndex = 0,
            explanation = "Electric flux = E * A = (N/C) * m^2.",
            topicTag = "Electrostatics"
        ),
        GeneratedMcq(
            questionNumber = 3,
            questionText = "Hybridization of carbon in methane is?",
            options = listOf("sp", "sp2", "sp3", "dsp2"),
            correctOptionIndex = 2,
            explanation = "Methane has 4 sigma bonds, hence sp3 tetrahedral.",
            topicTag = "Chemical Bonding"
        ),
        GeneratedMcq(
            questionNumber = 4,
            questionText = "Rate-limiting enzyme of glycolysis is?",
            options = listOf("Hexokinase", "PFK-1", "Enolase", "Pyruvate kinase"),
            correctOptionIndex = 1,
            explanation = "Phosphofructokinase-1 (PFK-1) is the key regulatory enzyme.",
            topicTag = "Electrostatics"
        )
    )

    @Test
    fun `evaluateTestSession applies NEET +4 and -1 scoring and ranks weak topics`() {
        val qs = sampleQuestions()
        val session = ActiveTestSession(
            sessionId = "abc123session",
            subject = "Mixed NEET",
            topicFocus = "Core NEET",
            difficulty = TestDifficulty.MEDIUM,
            questions = qs,
            selectedAnswers = mapOf(
                0 to 1, // correct (+4)
                1 to 2, // wrong (-1), weak: Electrostatics
                2 to 0  // wrong (-1), weak: Chemical Bonding
                // idx 3 skipped (0), weak: Electrostatics
            ),
            startedAtMillis = 1_000L,
            negativeMarking = true,
            source = "AI_GENERATED"
        )

        val result = StudyLogicHelpers.evaluateTestSession(session, nowMillis = 61_000L)

        assertEquals(4, result.totalQuestions)
        assertEquals(3, result.attemptedCount)
        assertEquals(1, result.correctCount)
        assertEquals(2, result.wrongCount)
        assertEquals(1, result.unattemptedCount)
        assertEquals(2, result.score) // 4 - 2 = 2
        assertEquals(16, result.maxScore)
        assertEquals(12, result.percentage) // 2 / 16 = 12%
        assertEquals(60, result.durationSeconds)
        assertEquals("Electrostatics", result.weakTopics.first())
        assertTrue(result.weakTopics.contains("Chemical Bonding"))
        assertEquals("test_abc123session", result.attemptId)
        assertEquals("AI_GENERATED", result.source)
    }

    @Test
    fun `evaluateTestSession preserves curated official source and disables negative marking when flag is false`() {
        val qs = sampleQuestions()
        val session = ActiveTestSession(
            sessionId = "curated001",
            subject = "Biology",
            topicFocus = "Cell",
            difficulty = TestDifficulty.EASY,
            questions = qs,
            selectedAnswers = mapOf(0 to 1, 1 to 3),
            startedAtMillis = 1_000L,
            negativeMarking = false,
            curatedTestTitle = "Official Bio Mock",
            source = "CURATED_OFFICIAL"
        )

        val result = StudyLogicHelpers.evaluateTestSession(session, nowMillis = 11_000L)
        assertEquals(4, result.score)
        assertEquals(2, result.attemptedCount)
        assertEquals(25, result.percentage)
        assertEquals("test_curated001", result.attemptId)
        assertEquals("CURATED_OFFICIAL", result.source)
    }

    @Test
    fun `validateAndDeduplicateMcqs filters malformed duplicates and normalizes metadata`() {
        val raw = listOf(
            // Valid question
            GeneratedMcq(
                questionNumber = 1,
                questionText = "  What is the   functional unit of kidney? ",
                options = listOf("Neuron", "Nephron", "Alveolus", "Sarcomere"),
                correctOptionIndex = 1,
                explanation = "",
                topicTag = ""
            ),
            // Duplicate question (different spacing/case)
            GeneratedMcq(
                questionNumber = 2,
                questionText = "what is the functional unit of kidney?",
                options = listOf("A", "B", "C", "D"),
                correctOptionIndex = 0,
                explanation = "Dup",
                topicTag = "Excretion"
            ),
            // Too short stem
            GeneratedMcq(
                questionNumber = 3,
                questionText = "Short?",
                options = listOf("A", "B", "C", "D"),
                correctOptionIndex = 0,
                explanation = "Too short",
                topicTag = "Test"
            ),
            // Duplicate option text
            GeneratedMcq(
                questionNumber = 4,
                questionText = "Which vitamin deficiency causes scurvy in humans?",
                options = listOf("Vitamin C", "vitamin c", "Vitamin D", "Vitamin K"),
                correctOptionIndex = 0,
                explanation = "Ascorbic acid.",
                topicTag = "Biomolecules"
            ),
            // Valid second question with out-of-range index clamped
            GeneratedMcq(
                questionNumber = 5,
                questionText = "Which hormone regulates blood calcium levels via bones?",
                options = listOf("Insulin", "Parathyroid hormone", "Oxytocin", "Melatonin"),
                correctOptionIndex = 99,
                explanation = "PTH increases blood calcium.",
                topicTag = "Endocrine"
            )
        )

        val cleaned = StudyLogicHelpers.validateAndDeduplicateMcqs(raw, defaultTopicTag = "Human Physiology")

        assertEquals(2, cleaned.size)
        assertEquals(1, cleaned[0].questionNumber)
        assertEquals("What is the functional unit of kidney?", cleaned[0].questionText)
        assertEquals("Refer to NCERT.", cleaned[0].explanation)
        assertEquals("Human Physiology", cleaned[0].topicTag)

        assertEquals(2, cleaned[1].questionNumber)
        assertEquals(3, cleaned[1].correctOptionIndex)
        assertEquals("Endocrine", cleaned[1].topicTag)
    }

    @Test
    fun `computeChapterProgress excludes archived topics and scheduleCompletionPercent computes deterministically`() {
        val chapters = StudyLogicHelpers.computeChapterProgress(
            listOf(
                ChapterTopicInput("ch1", "Cell Biology", true, isActive = true),
                ChapterTopicInput("ch1", "Cell Biology", false, isActive = true),
                ChapterTopicInput("ch1", "Cell Biology", false, isActive = false), // archived excluded
                ChapterTopicInput("ch2", "Genetics", true, isActive = true),
                ChapterTopicInput("ch2", "Genetics", true, isActive = true),
                ChapterTopicInput("ch2", "Genetics", false, isActive = true),
                ChapterTopicInput("ch3", "Old Syllabus", true, isActive = false) // entire chapter archived
            )
        )

        assertEquals(2, chapters.size)
        assertEquals(50, chapters.first { it.chapterId == "ch1" }.progressPercent)
        assertEquals(66, chapters.first { it.chapterId == "ch2" }.progressPercent)

        assertEquals(0, StudyLogicHelpers.computeScheduleCompletionPercent(0, 0))
        assertEquals(0, StudyLogicHelpers.computeScheduleCompletionPercent(0, 5))
        assertEquals(75, StudyLogicHelpers.computeScheduleCompletionPercent(3, 4))
        assertEquals(100, StudyLogicHelpers.computeScheduleCompletionPercent(6, 5))
        assertEquals(ApprovalStatus.SUSPENDED, ApprovalStatus.fromRaw("suspended"))
    }

    @Test
    fun `default NEET syllabus seed has valid unique topics across Physics Chemistry Biology`() {
        val topics = DefaultNeetSyllabus.createSeedTopics()
        assertTrue(topics.isNotEmpty())
        assertEquals(topics.size, topics.map { it.topicId }.toSet().size)
        assertTrue(topics.any { it.subjectId == "physics" })
        assertTrue(topics.any { it.subjectId == "chemistry" })
        assertTrue(topics.any { it.subjectId == "biology" })

        val templates = DefaultNeetSyllabus.defaultStudyTemplates()
        assertTrue(templates.isNotEmpty())
        assertTrue(templates.all { it.tasks.isNotEmpty() })

        val summary = SubjectProgressSummary(SubjectType.BIOLOGY, totalTopics = 10, completedTopics = 4)
        assertEquals(40, summary.progressPercent)
    }

    @Test
    fun `AuthValidation validates signup fields, recovery email, verified admin check, and lastLoginAt throttle`() {
        assertEquals(null, com.example.data.model.AuthValidation.validateFullName("  Aarav   Sharma "))
        assertTrue(com.example.data.model.AuthValidation.validateFullName("A") != null)
        assertTrue(com.example.data.model.AuthValidation.validateFullName("   ") != null)
        assertEquals("Aarav Sharma", com.example.data.model.AuthValidation.normalizeName("  Aarav   Sharma  "))

        assertEquals(null, com.example.data.model.AuthValidation.validateEmail("student@example.com"))
        assertTrue(com.example.data.model.AuthValidation.validateEmail("bad-email") != null)
        assertTrue(com.example.data.model.AuthValidation.validateEmail("") != null)

        val (yearOk, yearErr) = com.example.data.model.AuthValidation.validateTargetYear("2027")
        assertEquals(2027L, yearOk)
        assertEquals(null, yearErr)
        assertTrue(com.example.data.model.AuthValidation.validateTargetYear("2019").second != null)

        val (goalOk, goalErr) = com.example.data.model.AuthValidation.validateDailyGoal("360")
        assertEquals(360L, goalOk)
        assertEquals(null, goalErr)
        assertTrue(com.example.data.model.AuthValidation.validateDailyGoal("10").second != null)
        assertTrue(com.example.data.model.AuthValidation.validateDailyGoal("1200").second != null)

        assertTrue(
            com.example.data.model.AuthValidation.isVerifiedAdminIdentity(
                email = "SIDDHARTH15RAJ@GMAIL.COM",
                emailVerified = true,
                adminEmail = "siddharth15raj@gmail.com"
            )
        )
        assertTrue(
            !com.example.data.model.AuthValidation.isVerifiedAdminIdentity(
                email = "siddharth15raj@gmail.com",
                emailVerified = false,
                adminEmail = "siddharth15raj@gmail.com"
            )
        )
        assertTrue(
            !com.example.data.model.AuthValidation.isVerifiedAdminIdentity(
                email = "student@example.com",
                emailVerified = true,
                adminEmail = "siddharth15raj@gmail.com"
            )
        )

        assertTrue(com.example.data.model.AuthValidation.shouldRefreshLastLogin(null, 1_000_000L))
        assertTrue(!com.example.data.model.AuthValidation.shouldRefreshLastLogin(900_000L, 1_000_000L))
        assertTrue(com.example.data.model.AuthValidation.shouldRefreshLastLogin(600_000L, 1_000_000L))
    }

    @Test
    fun `AdminFeatureFlags respects defaults and overrides and StudentMonitoringSnapshot computes totals`() {
        val defaultConfig = com.example.data.model.AppConfigDto()
        assertTrue(
            com.example.data.model.AdminFeatureFlags.isEnabled(
                defaultConfig,
                com.example.data.model.AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED
            )
        )
        assertTrue(
            !com.example.data.model.AdminFeatureFlags.isEnabled(
                defaultConfig,
                com.example.data.model.AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED,
                default = false
            )
        )

        val customConfig = com.example.data.model.AppConfigDto(
            featureFlags = mapOf(
                com.example.data.model.AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED to false,
                com.example.data.model.AdminFeatureFlags.ALLOW_NEW_REGISTRATIONS to true
            )
        )
        assertTrue(
            !com.example.data.model.AdminFeatureFlags.isEnabled(
                customConfig,
                com.example.data.model.AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED
            )
        )
        assertTrue(
            com.example.data.model.AdminFeatureFlags.isEnabled(
                customConfig,
                com.example.data.model.AdminFeatureFlags.ALLOW_NEW_REGISTRATIONS,
                default = false
            )
        )

        val snapshot = com.example.data.model.StudentMonitoringSnapshot(
            studentUid = "student_1",
            physicsCompleted = 5,
            chemistryCompleted = 7,
            biologyCompleted = 12,
            totalPlannedTasks = 8,
            completedTasks = 6
        )
        assertEquals(24, snapshot.totalTopicsCompleted)
        assertEquals(75, snapshot.taskCompletionPercent)

        val emptySnapshot = com.example.data.model.StudentMonitoringSnapshot(studentUid = "student_2")
        assertEquals(0, emptySnapshot.totalTopicsCompleted)
        assertEquals(0, emptySnapshot.taskCompletionPercent)
    }

    @Test
    fun `StudentNotificationPrefs defaults enabled and ActiveTestSession clamps durationMinutes and tracks markedForReview`() {
        val prefs = com.example.data.model.StudentNotificationPrefs()
        assertTrue(prefs.adminAnnouncements)
        assertTrue(prefs.testAnnouncements)
        assertTrue(prefs.studyReminders)

        val shortSession = ActiveTestSession(
            subject = "Physics",
            topicFocus = "Optics",
            difficulty = TestDifficulty.EASY,
            questions = sampleQuestions().take(1)
        )
        assertEquals(5, shortSession.durationMinutes)
        assertTrue(shortSession.markedForReview.isEmpty())

        val standardSession = ActiveTestSession(
            subject = "Mixed NEET",
            topicFocus = "Core",
            difficulty = TestDifficulty.MEDIUM,
            questions = sampleQuestions(),
            markedForReview = setOf(1, 3)
        )
        assertEquals(8, standardSession.durationMinutes)
        assertEquals(setOf(1, 3), standardSession.markedForReview)
    }

    @Test
    fun `AiPolicyHelpers sanitizes input validates length estimates cost and flags ambiguous MCQs`() {
        val dirty = "  Force = ma\u0000\n\n\n\nFind F  "
        val clean = com.example.data.model.AiPolicyHelpers.sanitizeUserInput(dirty, maxChars = 200)
        assertEquals("Force = ma\n\nFind F", clean)

        assertTrue(com.example.data.model.AiPolicyHelpers.validateDoubtInput("", hasImage = false, maxChars = 200) != null)
        assertEquals(null, com.example.data.model.AiPolicyHelpers.validateDoubtInput("", hasImage = true, maxChars = 200))
        assertTrue(com.example.data.model.AiPolicyHelpers.validateDoubtInput("a".repeat(250), hasImage = false, maxChars = 200) != null)

        val primaryCost = com.example.data.model.AiPolicyHelpers.estimateCostUsd("gemini-4-hydrogen", 1_000_000, 1_000_000)
        val fastCost = com.example.data.model.AiPolicyHelpers.estimateCostUsd("gemini-3.5-flash-lite", 1_000_000, 1_000_000)
        assertTrue(fastCost < primaryCost)
        assertTrue(fastCost > 0.0)

        val cleaned = StudyLogicHelpers.validateAndDeduplicateMcqs(
            listOf(
                GeneratedMcq(
                    questionNumber = 1,
                    questionText = "Which organelle contains hydrolytic enzymes?",
                    options = listOf("Lysosome", "Ribosome", "Centriole", "All of the above"),
                    correctOptionIndex = 0,
                    explanation = "Lysosomes carry acidic hydrolytic enzymes as per NCERT Class 11.",
                    topicTag = "Cell"
                ),
                GeneratedMcq(
                    questionNumber = 2,
                    questionText = "which organelle contains hydrolytic enzymes",
                    options = listOf("A", "B", "C", "D"),
                    correctOptionIndex = 0,
                    explanation = "Duplicate stem differing only in punctuation.",
                    topicTag = "Cell"
                )
            ),
            defaultTopicTag = "Biology"
        )
        assertEquals(1, cleaned.size)
        assertTrue(cleaned[0].needsReview)
        assertTrue(cleaned[0].reviewFlagReason.contains("ambiguous", ignoreCase = true))
    }

    @Test
    fun `AiErrorSanitizer maps technical errors to calm student-friendly messages`() {
        val timeoutErr = java.util.concurrent.TimeoutException("INTERNAL_URL https://secret.example.com timeout")
        assertEquals("TIMEOUT", com.example.data.model.AiErrorSanitizer.categorizeError(timeoutErr))
        val timeoutMsg = com.example.data.model.AiErrorSanitizer.toStudentMessage(timeoutErr)
        assertTrue(!timeoutMsg.contains("secret.example.com"))

        val quotaErr = IllegalStateException("HTTP 429 resource_exhausted api_key=XYZ")
        assertEquals("RATE_LIMIT", com.example.data.model.AiErrorSanitizer.categorizeError(quotaErr))
        assertTrue(!com.example.data.model.AiErrorSanitizer.toStudentMessage(quotaErr).contains("api_key"))

        val appCheckErr = IllegalStateException("HTTP 403 App Check token invalid")
        assertEquals("AUTH_APP_CHECK", com.example.data.model.AiErrorSanitizer.categorizeError(appCheckErr))
    }

    @Test
    fun `AppVersionUtils compares semantic versions and gates force update safely`() {
        assertEquals(0, com.example.data.model.AppVersionUtils.compareVersions("1.0", "1.0.0"))
        assertTrue(com.example.data.model.AppVersionUtils.compareVersions("1.0.9", "1.1.0") < 0)
        assertTrue(com.example.data.model.AppVersionUtils.compareVersions("2.0.0", "1.9.9") > 0)

        assertTrue(com.example.data.model.AppVersionUtils.isUpdateRequired("1.0.0", "1.1.0"))
        assertTrue(!com.example.data.model.AppVersionUtils.isUpdateRequired("1.2.0", "1.1.0"))
        assertTrue(!com.example.data.model.AppVersionUtils.isUpdateRequired("1.0.0", "invalid"))
        assertEquals("1.0.0", com.example.data.model.AppVersionUtils.normalizeVersion("bad!"))
        assertEquals("1.2.3", com.example.data.model.AppVersionUtils.normalizeVersion(" 1.2.3 "))
    }

    @Test
    fun `StudentDataExporter builds portable JSON backup without sensitive credentials`() {
        val json = com.example.data.model.StudentDataExporter.buildJsonBackup(
            displayName = "Ananya Verma",
            targetYear = 2027L,
            dailyGoalMinutes = 360L,
            appVersion = "1.0",
            exportedAtIso = "2026-12-18T11:00:00Z",
            completedTopics = listOf(
                com.example.data.model.StudentBackupTopic("t1", "Biology", "Cell", "Mitochondria", 2)
            ),
            scheduleTasks = listOf(
                com.example.data.model.StudentBackupTask("Revise Electrostatics", "Physics", "2026-12-18", "08:00 AM", 60, true)
            ),
            studyLogs = listOf(
                com.example.data.model.StudentBackupLog("2026-12-18", 180, 45, 2)
            ),
            testAttempts = listOf(
                com.example.data.model.StudentBackupAttempt("Biology", "Cell", 16, 16, 100, "CURATED_OFFICIAL")
            )
        )
        assertTrue(json.contains("neetpulse_student_backup_v1"))
        assertTrue(json.contains("Ananya Verma"))
        assertTrue(json.contains("Mitochondria"))
        assertTrue(json.contains("CURATED_OFFICIAL"))
        assertTrue(!json.contains("idToken"))
        assertTrue(!json.contains("password"))
    }

    @Test
    fun `Single admin verification strictly rejects student emails unverified tokens and blank identities`() {
        val adminEmail = "siddharth15raj@gmail.com"
        assertTrue(com.example.data.model.AuthValidation.isVerifiedAdminIdentity(adminEmail, true, adminEmail))
        assertTrue(!com.example.data.model.AuthValidation.isVerifiedAdminIdentity(adminEmail, false, adminEmail))
        assertTrue(!com.example.data.model.AuthValidation.isVerifiedAdminIdentity("student@gmail.com", true, adminEmail))
        assertTrue(!com.example.data.model.AuthValidation.isVerifiedAdminIdentity("", true, adminEmail))
        assertTrue(!com.example.data.model.AuthValidation.isVerifiedAdminIdentity(null, true, adminEmail))
        assertTrue(!com.example.data.model.AuthValidation.isVerifiedAdminIdentity("siddharth15raj@gmail.com.evil.com", true, adminEmail))
    }
}

