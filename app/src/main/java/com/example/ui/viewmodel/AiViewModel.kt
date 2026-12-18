package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DoubtMessageEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.model.ActiveTestSession
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AiErrorSanitizer
import com.example.data.model.AiPolicyHelpers
import com.example.data.model.AiQuotaConfig
import com.example.data.model.AiUiState
import com.example.data.model.CuratedTestItem
import com.example.data.model.EvaluatedTestResult
import com.example.data.model.ExplanationDepth
import com.example.data.model.GeneratedMcq
import com.example.data.model.StudyLogicHelpers
import com.example.data.model.TestDifficulty
import com.example.data.repository.AiLearningRepository
import com.example.data.repository.NeetAiService
import com.example.data.repository.StudyRepository
import com.example.firebase.UsageMonitor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "AiViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class AiViewModel(
    private val aiRepo: NeetAiService,
    private val studyRepo: StudyRepository,
    private val currentUserId: String
) : ViewModel() {

    constructor(
        aiRepo: AiLearningRepository,
        studyRepo: StudyRepository,
        currentUserId: String
    ) : this(aiRepo as NeetAiService, studyRepo, currentUserId)

    private val _activeConversationId = MutableStateFlow("conv_default")
    val activeConversationId: StateFlow<String> = _activeConversationId.asStateFlow()

    val doubtHistory: StateFlow<List<DoubtMessageEntity>> = _activeConversationId
        .flatMapLatest { convId -> aiRepo.observeDoubtMessages(currentUserId, convId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _doubtState = MutableStateFlow<AiUiState<String>>(AiUiState.Idle)
    val doubtState: StateFlow<AiUiState<String>> = _doubtState.asStateFlow()

    private val _testGenState = MutableStateFlow<AiUiState<ActiveTestSession>>(AiUiState.Idle)
    val testGenState: StateFlow<AiUiState<ActiveTestSession>> = _testGenState.asStateFlow()

    private val _evaluatedResult = MutableStateFlow<EvaluatedTestResult?>(null)
    val evaluatedResult: StateFlow<EvaluatedTestResult?> = _evaluatedResult.asStateFlow()

    private val _revisionTipsState = MutableStateFlow<AiUiState<String>>(AiUiState.Idle)
    val revisionTipsState: StateFlow<AiUiState<String>> = _revisionTipsState.asStateFlow()

    private val _questionExplanations = MutableStateFlow<Map<Int, AiUiState<String>>>(emptyMap())
    val questionExplanations: StateFlow<Map<Int, AiUiState<String>>> = _questionExplanations.asStateFlow()

    private val _adminDraftState = MutableStateFlow<AiUiState<List<GeneratedMcq>>>(AiUiState.Idle)
    val adminDraftState: StateFlow<AiUiState<List<GeneratedMcq>>> = _adminDraftState.asStateFlow()

    private var lastSubmittedSessionId: String? = null
    private var lastDoubtKey: String = ""
    private var lastDoubtTimeMs: Long = 0L

    private data class PendingDoubtRetry(
        val subject: String,
        val question: String,
        val depth: ExplanationDepth,
        val image: Bitmap?
    )

    private var lastFailedDoubt: PendingDoubtRetry? = null

    init {
        viewModelScope.launch {
            aiRepo.hydrateTelemetry()
        }
    }

    fun startNewConversation() {
        val currentState = _doubtState.value
        if (currentState is AiUiState.Loading || currentState is AiUiState.Streaming) return
        _activeConversationId.value = "conv_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        _doubtState.value = AiUiState.Idle
        lastDoubtKey = ""
        lastFailedDoubt = null
    }

    fun askDoubt(
        subject: String,
        question: String,
        attachedImage: Bitmap?,
        depth: ExplanationDepth = ExplanationDepth.STANDARD
    ) {
        val currentState = _doubtState.value
        if (currentState is AiUiState.Loading || currentState is AiUiState.Streaming) return

        val promptKey = "${_activeConversationId.value}:${subject}:${depth.name}:${question.trim().lowercase()}"
        val now = System.currentTimeMillis()
        if (attachedImage == null && promptKey == lastDoubtKey && (now - lastDoubtTimeMs) < AiQuotaConfig.MIN_REQUEST_COOLDOWN_MS) {
            return
        }

        viewModelScope.launch {
            val config = studyRepo.getCachedAppConfig()
            val maxChars = config.maxAiRequestChars.toInt()
            val maxTokens = config.maxAiResponseTokens.toInt()

            val validationError = AiPolicyHelpers.validateDoubtInput(question, attachedImage != null, maxChars)
            if (validationError != null) {
                _doubtState.value = AiUiState.Error(validationError)
                return@launch
            }

            if (config.maintenanceMode || !AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED)) {
                _doubtState.value = AiUiState.Error(
                    if (config.maintenanceMode) {
                        "AI Tutor is temporarily paused for maintenance. Syllabus, Study Plan & Curated Tests remain active."
                    } else {
                        "AI Doubt Solver is currently disabled by your administrator."
                    }
                )
                return@launch
            }
            val (doubtsUsed, _) = studyRepo.getTodayAiUsage(currentUserId)
            val maxDoubts = config.maxDailyAiDoubts.toInt().coerceIn(1, 200)
            if (doubtsUsed >= maxDoubts) {
                _doubtState.value = AiUiState.Error(
                    "Daily AI doubt limit reached ($doubtsUsed/$maxDoubts). " +
                        "Review your saved doubt history or resume tomorrow."
                )
                return@launch
            }

            lastDoubtKey = promptKey
            lastDoubtTimeMs = now
            lastFailedDoubt = PendingDoubtRetry(subject, question, depth, attachedImage)
            _doubtState.value = AiUiState.Loading
            try {
                val reply = aiRepo.askDoubtStreaming(
                    userId = currentUserId,
                    conversationId = _activeConversationId.value,
                    subject = subject,
                    question = question,
                    depth = depth,
                    maxRequestChars = maxChars,
                    maxResponseTokens = maxTokens,
                    attachedImage = attachedImage,
                    onStreamChunk = { partial ->
                        _doubtState.value = AiUiState.Streaming(partial)
                    }
                )
                if (reply.isNotBlank()) {
                    studyRepo.recordAiDoubtUsed(currentUserId)
                    lastFailedDoubt = null
                    _doubtState.value = AiUiState.Idle
                } else {
                    _doubtState.value = AiUiState.Error(
                        AiErrorSanitizer.toStudentMessage(IllegalStateException("empty response"))
                    )
                }
            } catch (e: TimeoutCancellationException) {
                UsageMonitor.recordError(e.message)
                Log.e(TAG, "Doubt solver timed out", e)
                _doubtState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UsageMonitor.recordError(e.message)
                Log.e(TAG, "Doubt solver failed", e)
                _doubtState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            }
        }
    }

    fun retryLastDoubt() {
        val pending = lastFailedDoubt ?: return
        lastDoubtKey = ""
        lastDoubtTimeMs = 0L
        askDoubt(pending.subject, pending.question, pending.image, pending.depth)
    }

    fun clearDoubtHistory() {
        viewModelScope.launch {
            aiRepo.clearDoubtConversation(currentUserId, _activeConversationId.value)
            _doubtState.value = AiUiState.Idle
            lastDoubtKey = ""
            lastFailedDoubt = null
        }
    }

    fun resetDoubtBanner() {
        if (_doubtState.value is AiUiState.Error || _doubtState.value is AiUiState.Success) {
            _doubtState.value = AiUiState.Idle
        }
    }

    fun generatePracticeTest(
        subject: String,
        topicFocus: String,
        difficulty: TestDifficulty,
        questionCount: Int,
        negativeMarking: Boolean
    ) {
        if (_testGenState.value is AiUiState.Loading) return
        viewModelScope.launch {
            val config = studyRepo.getCachedAppConfig()
            if (config.maintenanceMode || !AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)) {
                _testGenState.value = AiUiState.Error(
                    if (config.maintenanceMode) {
                        "AI Test Generator is temporarily paused for maintenance. Official Curated Tests remain available."
                    } else {
                        "AI Test Generator is currently disabled by your administrator. Official Curated Tests remain available below."
                    }
                )
                return@launch
            }
            val (_, testsUsed) = studyRepo.getTodayAiUsage(currentUserId)
            val maxTests = config.maxDailyAiTests.toInt().coerceIn(1, 50)
            if (testsUsed >= maxTests) {
                _testGenState.value = AiUiState.Error(
                    "Daily AI test limit reached ($testsUsed/$maxTests). " +
                        "You can still take Official Curated Tests below with zero AI usage."
                )
                return@launch
            }
            lastSubmittedSessionId = null
            _evaluatedResult.value = null
            _revisionTipsState.value = AiUiState.Idle
            _questionExplanations.value = emptyMap()
            _testGenState.value = AiUiState.Loading
            try {
                val questions = aiRepo.generatePracticeTest(
                    subject = subject,
                    topicFocus = topicFocus,
                    difficulty = difficulty,
                    questionCount = questionCount,
                    maxResponseTokens = config.maxAiResponseTokens.toInt(),
                    requestType = "TEST"
                )
                studyRepo.recordAiTestUsed(currentUserId)
                val session = ActiveTestSession(
                    subject = subject,
                    topicFocus = topicFocus.ifBlank { "Full $subject High-Yield" },
                    difficulty = difficulty,
                    questions = questions,
                    negativeMarking = negativeMarking,
                    source = "AI_GENERATED"
                )
                _testGenState.value = AiUiState.Success(session)
            } catch (e: TimeoutCancellationException) {
                UsageMonitor.recordError(e.message)
                Log.e(TAG, "Test generation timed out", e)
                _testGenState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UsageMonitor.recordError(e.message)
                Log.e(TAG, "Test generation failed", e)
                _testGenState.value = AiUiState.Error(
                    AiErrorSanitizer.toStudentMessage(e, "Could not generate practice test. Please try again.")
                )
            }
        }
    }

    fun startCuratedTest(test: CuratedTestItem) {
        lastSubmittedSessionId = null
        _evaluatedResult.value = null
        _revisionTipsState.value = AiUiState.Idle
        _questionExplanations.value = emptyMap()
        _testGenState.value = AiUiState.Success(
            ActiveTestSession(
                subject = test.subject,
                topicFocus = test.topicFocus,
                difficulty = test.difficulty,
                questions = test.questions,
                durationMinutes = test.durationMinutes.coerceIn(5, 240),
                negativeMarking = test.negativeMarking,
                curatedTestTitle = test.title,
                source = "CURATED_OFFICIAL",
                curatedTestId = test.testId,
                answerKeyProtected = test.answerKeyProtected
            )
        )
    }

    fun openPastAttemptReview(attempt: TestAttemptEntity) {
        val questions = StudyLogicHelpers.decodeMcqsFromJson(attempt.questionsJson)
        val answers = StudyLogicHelpers.decodeSelectedAnswersFromJson(attempt.selectedAnswersJson)
        val weakTopics = attempt.weakTopicsCsv.split("|").filter { it.isNotBlank() }
        val unattempted = (attempt.totalQuestions - attempt.correctCount - attempt.wrongCount).coerceAtLeast(0)
        _testGenState.value = AiUiState.Idle
        _revisionTipsState.value = AiUiState.Idle
        _questionExplanations.value = emptyMap()
        _evaluatedResult.value = EvaluatedTestResult(
            attemptId = attempt.attemptId,
            subject = attempt.subject,
            topicFocus = attempt.topicFocus,
            difficulty = TestDifficulty.fromLabel(attempt.difficulty),
            totalQuestions = attempt.totalQuestions,
            correctCount = attempt.correctCount,
            wrongCount = attempt.wrongCount,
            unattemptedCount = unattempted,
            score = attempt.score,
            maxScore = attempt.maxScore,
            weakTopics = weakTopics,
            durationSeconds = attempt.durationSeconds,
            questions = questions,
            selectedAnswers = answers,
            source = attempt.source
        )
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        val current = (_testGenState.value as? AiUiState.Success)?.data ?: return
        val updatedAnswers = current.selectedAnswers.toMutableMap().apply {
            this[questionIndex] = optionIndex
        }
        _testGenState.value = AiUiState.Success(current.copy(selectedAnswers = updatedAnswers))
    }

    fun toggleMarkForReview(questionIndex: Int) {
        val current = (_testGenState.value as? AiUiState.Success)?.data ?: return
        val updated = current.markedForReview.toMutableSet().apply {
            if (!add(questionIndex)) remove(questionIndex)
        }
        _testGenState.value = AiUiState.Success(current.copy(markedForReview = updated))
    }

    fun submitActiveTest() {
        val session = (_testGenState.value as? AiUiState.Success)?.data ?: return
        if (lastSubmittedSessionId == session.sessionId) return
        lastSubmittedSessionId = session.sessionId

        if (session.answerKeyProtected && !session.curatedTestId.isNullOrBlank()) {
            _testGenState.value = AiUiState.Loading
            viewModelScope.launch {
                val mergedResult = studyRepo.submitCuratedAnswersAndFetchKey(
                    userId = currentUserId,
                    testId = session.curatedTestId,
                    selectedAnswers = session.selectedAnswers,
                    questions = session.questions
                )
                val gradedSession = mergedResult.getOrNull()?.let { qs -> session.copy(questions = qs) }
                if (gradedSession == null) {
                    lastSubmittedSessionId = null
                    _testGenState.value = AiUiState.Error(
                        "Could not verify the official answer key. Please check your connection and try submitting again."
                    )
                    return@launch
                }
                val evaluated = StudyLogicHelpers.evaluateTestSession(gradedSession)
                _evaluatedResult.value = evaluated
                _questionExplanations.value = emptyMap()
                _testGenState.value = AiUiState.Idle
                studyRepo.saveTestAttempt(currentUserId, evaluated)
            }
            return
        }

        val evaluated = StudyLogicHelpers.evaluateTestSession(session)
        _evaluatedResult.value = evaluated
        _questionExplanations.value = emptyMap()
        _testGenState.value = AiUiState.Idle

        viewModelScope.launch {
            studyRepo.saveTestAttempt(currentUserId, evaluated)
        }
    }

    fun requestWeakTopicTips() {
        val evaluated = _evaluatedResult.value ?: return
        viewModelScope.launch {
            val config = studyRepo.getCachedAppConfig()
            if (config.maintenanceMode || !AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)) {
                _revisionTipsState.value = AiUiState.Error("AI revision tips are currently paused by your administrator.")
                return@launch
            }
            _revisionTipsState.value = AiUiState.Loading
            try {
                val tips = aiRepo.generateWeakTopicRevisionTips(
                    result = evaluated,
                    maxResponseTokens = config.maxAiResponseTokens.toInt()
                ) { chunk ->
                    _revisionTipsState.value = AiUiState.Streaming(chunk)
                }
                if (tips.isNotBlank()) {
                    _revisionTipsState.value = AiUiState.Success(tips)
                } else {
                    _revisionTipsState.value = AiUiState.Error(
                        AiErrorSanitizer.toStudentMessage(IllegalStateException("empty response"))
                    )
                }
            } catch (e: TimeoutCancellationException) {
                UsageMonitor.recordError(e.message)
                _revisionTipsState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UsageMonitor.recordError(e.message)
                _revisionTipsState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            }
        }
    }

    fun requestQuestionExplanation(questionIndex: Int) {
        val evaluated = _evaluatedResult.value ?: return
        val question = evaluated.questions.getOrNull(questionIndex) ?: return
        val current = _questionExplanations.value[questionIndex]
        if (current is AiUiState.Loading || current is AiUiState.Streaming || current is AiUiState.Success) return

        viewModelScope.launch {
            val config = studyRepo.getCachedAppConfig()
            if (config.maintenanceMode || !AdminFeatureFlags.isEnabled(config, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)) {
                _questionExplanations.value = _questionExplanations.value +
                    (questionIndex to AiUiState.Error("AI explanations are currently paused by your administrator."))
                return@launch
            }
            _questionExplanations.value = _questionExplanations.value + (questionIndex to AiUiState.Loading)
            try {
                val text = aiRepo.explainQuestionStreaming(
                    subject = evaluated.subject,
                    question = question,
                    selectedOptionIndex = evaluated.selectedAnswers[questionIndex],
                    maxResponseTokens = config.maxAiResponseTokens.toInt()
                ) { chunk ->
                    _questionExplanations.value = _questionExplanations.value +
                        (questionIndex to AiUiState.Streaming(chunk))
                }
                if (text.isNotBlank()) {
                    _questionExplanations.value = _questionExplanations.value +
                        (questionIndex to AiUiState.Success(text))
                } else {
                    _questionExplanations.value = _questionExplanations.value +
                        (questionIndex to AiUiState.Error(AiErrorSanitizer.toStudentMessage(IllegalStateException("empty response"))))
                }
            } catch (e: TimeoutCancellationException) {
                UsageMonitor.recordError(e.message)
                _questionExplanations.value = _questionExplanations.value +
                    (questionIndex to AiUiState.Error(AiErrorSanitizer.toStudentMessage(e)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UsageMonitor.recordError(e.message)
                _questionExplanations.value = _questionExplanations.value +
                    (questionIndex to AiUiState.Error(AiErrorSanitizer.toStudentMessage(e)))
            }
        }
    }

    fun generateAdminDraftQuestions(
        subject: String,
        topicFocus: String,
        difficulty: TestDifficulty,
        questionCount: Int
    ) {
        viewModelScope.launch {
            val config = studyRepo.getCachedAppConfig()
            _adminDraftState.value = AiUiState.Loading
            try {
                val questions = aiRepo.generatePracticeTest(
                    subject = subject,
                    topicFocus = topicFocus,
                    difficulty = difficulty,
                    questionCount = questionCount.coerceIn(3, 10),
                    maxResponseTokens = config.maxAiResponseTokens.toInt(),
                    requestType = "ADMIN_DRAFT"
                )
                _adminDraftState.value = AiUiState.Success(questions)
            } catch (e: TimeoutCancellationException) {
                UsageMonitor.recordError(e.message)
                _adminDraftState.value = AiUiState.Error(AiErrorSanitizer.toStudentMessage(e))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UsageMonitor.recordError(e.message)
                _adminDraftState.value = AiUiState.Error(
                    AiErrorSanitizer.toStudentMessage(e, "Failed to draft MCQs. Please try again.")
                )
            }
        }
    }

    fun clearAdminDraft() {
        _adminDraftState.value = AiUiState.Idle
    }

    fun resetTestScreen() {
        _testGenState.value = AiUiState.Idle
        _evaluatedResult.value = null
        _revisionTipsState.value = AiUiState.Idle
        _questionExplanations.value = emptyMap()
    }
}
