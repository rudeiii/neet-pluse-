package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.TestAttemptEntity
import com.example.data.model.ActiveTestSession
import com.example.data.model.AiQuotaConfig
import com.example.data.model.AiUiState
import com.example.data.model.CuratedTestItem
import com.example.data.model.EvaluatedTestResult
import com.example.data.model.TestDifficulty
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassInputFill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestPracticeScreen(
    testGenState: AiUiState<ActiveTestSession>,
    evaluatedResult: EvaluatedTestResult?,
    revisionTipsState: AiUiState<String>,
    recentAttempts: List<TestAttemptEntity>,
    curatedTests: List<CuratedTestItem>,
    isOnline: Boolean,
    testsUsedToday: Int,
    maxDailyAiTests: Int = AiQuotaConfig.MAX_DAILY_AI_TESTS,
    aiTestsEnabled: Boolean = true,
    questionExplanations: Map<Int, AiUiState<String>> = emptyMap(),
    onGenerateTest: (String, String, TestDifficulty, Int, Boolean) -> Unit,
    onStartCuratedTest: (CuratedTestItem) -> Unit,
    onOpenPastAttempt: (TestAttemptEntity) -> Unit,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleMarkForReview: (Int) -> Unit = {},
    onSubmitTest: () -> Unit,
    onRequestRevisionTips: () -> Unit,
    onRequestQuestionExplanation: (Int) -> Unit = {},
    onResetTest: () -> Unit
) {
    val activeSession = (testGenState as? AiUiState.Success)?.data

    if (activeSession != null || evaluatedResult != null) {
        BackHandler {
            onResetTest()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        when {
            activeSession != null -> {
                ActiveTestView(
                    session = activeSession,
                    onSelectAnswer = onSelectAnswer,
                    onToggleMarkForReview = onToggleMarkForReview,
                    onSubmitTest = onSubmitTest,
                    onCancel = onResetTest
                )
            }
            evaluatedResult != null -> {
                TestResultView(
                    result = evaluatedResult,
                    revisionTipsState = revisionTipsState,
                    questionExplanations = questionExplanations,
                    aiTestsEnabled = aiTestsEnabled,
                    isOnline = isOnline,
                    onRequestRevisionTips = onRequestRevisionTips,
                    onRequestQuestionExplanation = onRequestQuestionExplanation,
                    onDone = onResetTest
                )
            }
            else -> {
                TestSetupView(
                    testGenState = testGenState,
                    recentAttempts = recentAttempts,
                    curatedTests = curatedTests,
                    isOnline = isOnline,
                    testsUsedToday = testsUsedToday,
                    maxDailyAiTests = maxDailyAiTests,
                    aiTestsEnabled = aiTestsEnabled,
                    onGenerateTest = onGenerateTest,
                    onStartCuratedTest = onStartCuratedTest,
                    onOpenPastAttempt = onOpenPastAttempt
                )
            }
        }
    }
}

@Composable
private fun TestSetupView(
    testGenState: AiUiState<ActiveTestSession>,
    recentAttempts: List<TestAttemptEntity>,
    curatedTests: List<CuratedTestItem>,
    isOnline: Boolean,
    testsUsedToday: Int,
    maxDailyAiTests: Int,
    aiTestsEnabled: Boolean,
    onGenerateTest: (String, String, TestDifficulty, Int, Boolean) -> Unit,
    onStartCuratedTest: (CuratedTestItem) -> Unit,
    onOpenPastAttempt: (TestAttemptEntity) -> Unit
) {
    var selectedSubject by remember { mutableStateOf("Biology") }
    var topicFocus by remember { mutableStateOf("") }
    var selectedDifficulty by remember { mutableStateOf(TestDifficulty.MEDIUM) }
    var questionCount by remember { mutableIntStateOf(5) }
    var negativeMarking by remember { mutableStateOf(true) }
    var curatedSubjectFilter by remember { mutableStateOf("All") }

    val filteredCurated = remember(curatedTests, curatedSubjectFilter) {
        if (curatedSubjectFilter == "All") curatedTests
        else curatedTests.filter { it.subject.equals(curatedSubjectFilter, ignoreCase = true) }
    }

    val quickTopics = remember(selectedSubject) {
        when (selectedSubject) {
            "Physics" -> listOf("Electrostatics", "Kinematics", "Modern Physics", "Optics")
            "Chemistry" -> listOf("Chemical Bonding", "GOC & Mechanisms", "Electrochemistry", "Equilibrium")
            "Biology" -> listOf("Human Physiology", "Genetics & DNA", "Cell Cycle", "Plant Physiology")
            else -> listOf("Full NEET High-Yield", "Class 11 Core", "Class 12 Core")
        }
    }

    val isLoading = testGenState is AiUiState.Loading

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElectricCyan.copy(alpha = 0.2f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Quiz,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Practice Test Lab",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "AI quota today: $testsUsedToday/$maxDailyAiTests tests • Curated tests are unlimited",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                }
            }
        }

        item {
            GlassCard(
                level = GlassLevel.HERO,
                accentColor = ElectricCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Select Subject",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Physics", "Chemistry", "Biology", "Mixed NEET").forEach { subj ->
                            val colors = subjectColors(subj)
                            GlassChip(
                                selected = selectedSubject == subj,
                                onClick = { selectedSubject = subj },
                                label = subj,
                                accentColor = colors.accent
                            )
                        }
                    }

                    GlassTextField(
                        value = topicFocus,
                        onValueChange = { topicFocus = it.take(100) },
                        label = "Chapter or Topic Focus (optional)",
                        placeholder = "e.g., Mendelian Genetics or Current Electricity",
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("test_topic_input")
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickTopics.forEach { t ->
                            GlassChip(
                                selected = topicFocus == t,
                                onClick = { topicFocus = t },
                                label = t
                            )
                        }
                    }

                    Text(
                        text = "Difficulty",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TestDifficulty.entries.forEach { diff ->
                            GlassChip(
                                selected = selectedDifficulty == diff,
                                onClick = { selectedDifficulty = diff },
                                label = diff.label
                            )
                        }
                    }

                    Text(
                        text = "Number of Questions",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { count ->
                            GlassChip(
                                selected = questionCount == count,
                                onClick = { questionCount = count },
                                label = "$count MCQs"
                            )
                        }
                    }

                    GlassSurface(
                        level = GlassLevel.SECONDARY,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "NEET Marking (+4 / -1)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite
                                )
                                Text(
                                    "Deduct 1 mark for incorrect answers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            Switch(
                                checked = negativeMarking,
                                onCheckedChange = { negativeMarking = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = ElectricCyan.copy(alpha = 0.7f),
                                    uncheckedThumbColor = CoolGrey,
                                    uncheckedTrackColor = GlassInputFill,
                                    uncheckedBorderColor = GlassBorderWhite
                                )
                            )
                        }
                    }

                    if (testGenState is AiUiState.Error) {
                        GlassCard(
                            level = GlassLevel.ERROR,
                            accentColor = CoralAccent,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Text(
                                text = testGenState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite
                            )
                        }
                    }

                    GlassButton(
                        onClick = {
                            onGenerateTest(
                                selectedSubject,
                                topicFocus,
                                selectedDifficulty,
                                questionCount,
                                negativeMarking
                            )
                        },
                        enabled = !isLoading && isOnline && aiTestsEnabled,
                        isLoading = isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("generate_test_button")
                    ) {
                        if (isLoading) {
                            Text("Generating NEET Questions...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                when {
                                    !aiTestsEnabled -> "AI Tests Paused by Admin"
                                    !isOnline -> "Offline — Reconnect for AI Test"
                                    else -> "Generate AI Practice Test"
                                }
                            )
                        }
                    }
                }
            }
        }

        if (curatedTests.isNotEmpty()) {
            item {
                Text(
                    text = "Official Curated Mock Tests",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Physics", "Chemistry", "Biology", "Mixed NEET").forEach { subj ->
                        GlassChip(
                            selected = curatedSubjectFilter == subj,
                            onClick = { curatedSubjectFilter = subj },
                            label = subj
                        )
                    }
                }
            }
            items(filteredCurated, key = { it.testId }) { test ->
                val colors = subjectColors(test.subject)
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = colors.accent,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            GlassBadge(
                                text = "${test.subject} • ${test.durationMinutes} min • ${test.questions.size} MCQs",
                                accentColor = colors.accent,
                                containerColor = colors.container
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = test.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${test.topicFocus} • ${if (test.negativeMarking) "+4/-1" else "+4/0"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        GlassButton(
                            onClick = { onStartCuratedTest(test) },
                            modifier = Modifier.testTag("start_curated_${test.testId}")
                        ) {
                            Text("Start")
                        }
                    }
                }
            }
        }

        if (recentAttempts.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Test Attempts (Tap to Review)",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(recentAttempts, key = { it.attemptId }) { attempt ->
                val colors = subjectColors(attempt.subject)
                val weakList = attempt.weakTopicsCsv.split("|").filter { it.isNotBlank() }
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = colors.accent,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onOpenPastAttempt(attempt) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("past_attempt_${attempt.attemptId}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassBadge(
                            text = "${attempt.subject} • ${attempt.difficulty}",
                            accentColor = colors.accent,
                            containerColor = colors.container
                        )
                        Text(
                            text = "${attempt.score} / ${attempt.maxScore}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = attempt.topicFocus,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Text(
                        text = "${attempt.correctCount} correct • ${attempt.wrongCount} wrong • ${attempt.totalQuestions} total",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                    if (weakList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Weak topics: ${weakList.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGlow
                        )
                    }
                    if (attempt.questionsJson.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to view full Q&A and explanations offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveTestView(
    session: ActiveTestSession,
    onSelectAnswer: (Int, Int) -> Unit,
    onToggleMarkForReview: (Int) -> Unit,
    onSubmitTest: () -> Unit,
    onCancel: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    val totalDurationSec = remember(session.sessionId, session.durationMinutes) {
        (session.durationMinutes * 60).coerceAtLeast(60)
    }
    var remainingSeconds by remember(session.sessionId) {
        val elapsed = ((System.currentTimeMillis() - session.startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
        mutableIntStateOf((totalDurationSec - elapsed).coerceAtLeast(0))
    }

    LaunchedEffect(session.sessionId) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
        }
        onSubmitTest()
    }

    val minsLeft = remainingSeconds / 60
    val secsLeft = remainingSeconds % 60
    val timerText = String.format(java.util.Locale.US, "%02d:%02d", minsLeft, secsLeft)
    val timerColor = if (remainingSeconds <= 120) CoralAccent else ElectricCyan

    val question = session.questions[currentIndex]
    val selectedOption = session.selectedAnswers[currentIndex]
    val isMarked = session.markedForReview.contains(currentIndex)
    val unansweredCount = (session.questions.size - session.selectedAnswers.size).coerceAtLeast(0)
    val optionLabels = listOf("A", "B", "C", "D")

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.curatedTestTitle ?: "${session.subject} • ${session.difficulty.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Q${currentIndex + 1}/${session.questions.size} • ${session.selectedAnswers.size} answered • $unansweredCount left",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassSurface(
                        level = GlassLevel.HIGHLIGHTED,
                        accentColor = timerColor,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Time remaining", tint = timerColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(timerText, style = MaterialTheme.typography.labelLarge, color = timerColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    GlassSecondaryButton(onClick = onCancel) {
                        Text("Exit")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                session.questions.indices.forEach { idx ->
                    val answered = session.selectedAnswers.containsKey(idx)
                    val marked = session.markedForReview.contains(idx)
                    val chipLabel = buildString {
                        append(idx + 1)
                        if (marked) append("★")
                        else if (answered) append("✓")
                    }
                    GlassChip(
                        selected = idx == currentIndex,
                        onClick = { currentIndex = idx },
                        label = chipLabel,
                        accentColor = when {
                            marked -> AmberGlow
                            answered -> EmeraldGlow
                            else -> ElectricCyan
                        }
                    )
                }
            }
        }

        item {
            GlassCard(
                level = GlassLevel.HERO,
                accentColor = if (isMarked) AmberGlow else ElectricCyan,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassBadge(
                        text = question.topicTag,
                        accentColor = ElectricCyan
                    )
                    GlassChip(
                        selected = isMarked,
                        onClick = { onToggleMarkForReview(currentIndex) },
                        label = if (isMarked) "Marked" else "Review",
                        accentColor = AmberGlow,
                        modifier = Modifier.testTag("mark_review_button")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Q${currentIndex + 1}. ${question.questionText}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        items(question.options.indices.toList()) { optIdx ->
            val isSelected = selectedOption == optIdx
            GlassSurface(
                level = if (isSelected) GlassLevel.HIGHLIGHTED else GlassLevel.SECONDARY,
                shape = RoundedCornerShape(16.dp),
                accentColor = if (isSelected) ElectricCyan else CoolGrey,
                onClick = { onSelectAnswer(currentIndex, optIdx) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("option_${currentIndex}_$optIdx")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) ElectricCyan.copy(alpha = 0.35f)
                                else GlassInputFill
                            )
                            .border(
                                1.dp,
                                if (isSelected) ElectricCyan else GlassBorderWhite,
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = optionLabels.getOrElse(optIdx) { "?" },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) PureWhite else CoolGrey
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = question.options[optIdx],
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isSelected) PureWhite else SoftWhite
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassSecondaryButton(
                    onClick = { if (currentIndex > 0) currentIndex-- },
                    enabled = currentIndex > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Previous")
                }
                if (currentIndex < session.questions.lastIndex) {
                    GlassButton(
                        onClick = { currentIndex++ },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next")
                    }
                }
                GlassButton(
                    onClick = { showSubmitConfirm = true },
                    accentColor = EmeraldGlow,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_test_button")
                ) {
                    Text("Submit")
                }
            }
        }
    }

    if (showSubmitConfirm) {
        GlassDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = "Submit Test?",
            confirmButton = {
                GlassButton(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmitTest()
                    },
                    accentColor = EmeraldGlow,
                    modifier = Modifier.testTag("confirm_submit_test_button")
                ) {
                    Text("Confirm Submit")
                }
            },
            dismissButton = {
                GlassSecondaryButton(onClick = { showSubmitConfirm = false }) {
                    Text("Keep Reviewing")
                }
            }
        ) {
            Text(
                text = "Answered: ${session.selectedAnswers.size} • Unanswered: $unansweredCount • Marked for review: ${session.markedForReview.size}",
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite
            )
            Text(
                text = "Your score and accuracy will be evaluated deterministically once submitted.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TestResultView(
    result: EvaluatedTestResult,
    revisionTipsState: AiUiState<String>,
    questionExplanations: Map<Int, AiUiState<String>>,
    aiTestsEnabled: Boolean,
    isOnline: Boolean,
    onRequestRevisionTips: () -> Unit,
    onRequestQuestionExplanation: (Int) -> Unit,
    onDone: () -> Unit
) {
    val optionLabels = listOf("A", "B", "C", "D")
    val accuracy = if (result.totalQuestions == 0) 0 else (result.correctCount * 100) / result.totalQuestions
    val timeTakenLabel = String.format(java.util.Locale.US, "%dm %02ds", result.durationSeconds / 60, result.durationSeconds % 60)
    val topicBreakdown = remember(result.questions, result.selectedAnswers) {
        result.questions.mapIndexed { idx, q ->
            q.topicTag.ifBlank { result.subject } to (result.selectedAnswers[idx] == q.correctOptionIndex)
        }.groupBy({ it.first }, { it.second })
            .map { (tag, hits) -> Triple(tag, hits.count { it }, hits.size) }
            .sortedBy { it.second.toFloat() / it.third.coerceAtLeast(1) }
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(
                level = GlassLevel.HERO,
                accentColor = ElectricCyan,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassBadge(
                        text = "TEST EVALUATED",
                        accentColor = ElectricCyan
                    )
                    GlassBadge(
                        text = if (result.source == "CURATED_OFFICIAL") "OFFICIAL CURATED" else "AI PRACTICE",
                        accentColor = if (result.source == "CURATED_OFFICIAL") EmeraldGlow else AmberGlow
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Score: ${result.score} / ${result.maxScore}",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Accuracy: $accuracy% • Time: $timeTakenLabel • ${result.correctCount} Correct • ${result.wrongCount} Wrong • ${result.unattemptedCount} Skipped",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite.copy(alpha = 0.9f)
                )
            }
        }

        if (topicBreakdown.isNotEmpty()) {
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = ElectricCyan
                ) {
                    Text(
                        text = "Chapter / Topic Performance",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    topicBreakdown.forEach { (tag, correct, total) ->
                        val frac = correct.toFloat() / total.coerceAtLeast(1)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tag, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                            Text("$correct/$total", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassProgressBar(
                            progress = frac,
                            height = 6.dp,
                            gradientColors = listOf(ElectricCyan, EmeraldGlow)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        if (result.weakTopics.isNotEmpty()) {
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = AmberGlow
                ) {
                    Text(
                        text = "Weak Topics to Revise",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        result.weakTopics.forEach { topic ->
                            GlassBadge(
                                text = topic,
                                accentColor = AmberGlow
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    when (revisionTipsState) {
                        is AiUiState.Idle -> {
                            GlassSecondaryButton(
                                onClick = onRequestRevisionTips,
                                enabled = aiTestsEnabled,
                                modifier = Modifier.testTag("ai_revision_tips_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (aiTestsEnabled) "Get AI Weak-Topic Tips" else "AI Tips Paused by Admin")
                            }
                        }
                        is AiUiState.Loading -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = ElectricCyan
                            )
                        }
                        is AiUiState.Streaming -> {
                            com.example.ui.components.FormattedAcademicText(
                                rawText = revisionTipsState.text,
                                textColor = SoftWhite
                            )
                        }
                        is AiUiState.Success -> {
                            com.example.ui.components.FormattedAcademicText(
                                rawText = revisionTipsState.data,
                                textColor = SoftWhite
                            )
                        }
                        is AiUiState.Error -> {
                            Text(
                                revisionTipsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralAccent
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Answer Key & Explanations",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (result.questions.isEmpty()) {
            item {
                GlassCard(level = GlassLevel.SUBTLE) {
                    Text(
                        text = "Detailed question breakdown is available for tests completed on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolGrey
                    )
                }
            }
        }

        items(result.questions.indices.toList()) { idx ->
            val q = result.questions[idx]
            val selected = result.selectedAnswers[idx]
            val isCorrect = selected == q.correctOptionIndex
            GlassCard(
                level = GlassLevel.PRIMARY,
                accentColor = if (isCorrect) EmeraldGlow else CoralAccent,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (isCorrect) EmeraldGlow else CoralAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Q${idx + 1} • ${q.topicTag}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = q.questionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )
                Spacer(modifier = Modifier.height(6.dp))
                val yourAns = selected?.let { "${optionLabels.getOrElse(it) { "" }}) ${q.options[it]}" } ?: "Skipped"
                val correctAns = "${optionLabels.getOrElse(q.correctOptionIndex) { "" }}) ${q.options[q.correctOptionIndex]}"
                Text(
                    text = "Your answer: $yourAns",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCorrect) EmeraldGlow else CoralAccent
                )
                Text(
                    text = "Correct answer: $correctAns",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = ElectricCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = q.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey
                )
                Spacer(modifier = Modifier.height(8.dp))
                val expState = questionExplanations[idx]
                when (expState) {
                    null, is AiUiState.Idle -> {
                        if (aiTestsEnabled && isOnline) {
                            GlassSecondaryButton(
                                onClick = { onRequestQuestionExplanation(idx) },
                                accentColor = ElectricCyan,
                                modifier = Modifier.testTag("explain_question_ai_$idx")
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Explain Why (AI)")
                            }
                        }
                    }
                    is AiUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = ElectricCyan
                            )
                            Text(
                                text = "Generating detailed NCERT explanation...",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                    is AiUiState.Streaming -> {
                        GlassSurface(
                            level = GlassLevel.SUBTLE,
                            accentColor = ElectricCyan,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.ui.components.FormattedAcademicText(
                                rawText = expState.text,
                                textColor = SoftWhite,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AiUiState.Success -> {
                        GlassSurface(
                            level = GlassLevel.SUBTLE,
                            accentColor = ElectricCyan,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "AI Detailed Breakdown (NCERT)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                com.example.ui.components.FormattedAcademicText(
                                    rawText = expState.data,
                                    textColor = SoftWhite
                                )
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        Text(
                            text = expState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralAccent
                        )
                    }
                }
            }
        }

        item {
            GlassButton(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("finish_test_review_button")
            ) {
                Text("Back to Test Lab")
            }
        }
    }
}
