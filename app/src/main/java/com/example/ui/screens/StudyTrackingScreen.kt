package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.ScheduleTaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.model.ChapterTopicInput
import com.example.data.model.StudyLogicHelpers
import com.example.data.model.SubjectType
import com.example.data.repository.StudyRepository
import com.example.ui.components.CircularMasteryRing
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.LogStudySessionDialog
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftTurquoise
import com.example.ui.viewmodel.StudyDashboardMetrics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun StudyTrackingScreen(
    metrics: StudyDashboardMetrics,
    topics: List<SyllabusTopicEntity>,
    tasks: List<ScheduleTaskEntity>,
    studyLogs: List<DailyStudyLogEntity>,
    dailyGoalMinutes: Long,
    onLogStudySession: (SubjectType, Int, Int, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedWindow by remember { mutableStateOf("weekly") } // daily | weekly | monthly
    var selectedChapterSubject by remember { mutableStateOf("biology") }
    var showLogDialog by remember { mutableStateOf(false) }

    val todayKey = remember { StudyRepository.todayDateKey() }

    val windowLogs = remember(studyLogs, selectedWindow, todayKey) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val daysBack = when (selectedWindow) {
            "daily" -> 0
            "monthly" -> 29
            else -> 6
        }
        val minKey = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysBack) }
            .let { sdf.format(it.time) }
        studyLogs.filter { it.dateKey >= minKey && it.dateKey <= todayKey }
    }

    val totalWindowMins = remember(windowLogs) { windowLogs.sumOf { it.minutesStudied } }
    val totalWindowQs = remember(windowLogs) { windowLogs.sumOf { it.questionsSolvedCount } }
    val physMins = remember(windowLogs) { windowLogs.sumOf { it.physicsMinutes } }
    val chemMins = remember(windowLogs) { windowLogs.sumOf { it.chemistryMinutes } }
    val bioMins = remember(windowLogs) { windowLogs.sumOf { it.biologyMinutes } }
    val maxSubjMins = maxOf(physMins, chemMins, bioMins, 1)

    val plannedCount = tasks.size
    val completedTasksCount = tasks.count { it.completed }
    val pendingTasksCount = (plannedCount - completedTasksCount).coerceAtLeast(0)
    val taskCompletionPct = StudyLogicHelpers.computeScheduleCompletionPercent(completedTasksCount, plannedCount)

    val chapterProgress = remember(topics, selectedChapterSubject) {
        val inputs = topics
            .filter { it.subjectId.equals(selectedChapterSubject, ignoreCase = true) }
            .map {
                ChapterTopicInput(
                    chapterId = it.chapterId,
                    chapterName = it.chapterName,
                    completed = it.completed,
                    isActive = it.isActive
                )
            }
        StudyLogicHelpers.computeChapterProgress(inputs)
    }

    val chartPoints = remember(studyLogs, selectedWindow) {
        val byDate = studyLogs.associateBy { it.dateKey }
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDay = SimpleDateFormat("EEE", Locale.US)
        val cal = Calendar.getInstance()
        val count = when (selectedWindow) {
            "daily" -> 1
            "monthly" -> 10
            else -> 7
        }
        val step = if (selectedWindow == "monthly") 3 else 1
        (count - 1 downTo 0).map { idx ->
            val offset = idx * step
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = sdf.format(c.time)
            val label = if (selectedWindow == "monthly") key.takeLast(2) else shortDay.format(c.time)
            val mins = if (selectedWindow == "monthly") {
                (0 until step).sumOf { sub ->
                    val cc = (c.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -sub) }
                    byDate[sdf.format(cc.time)]?.minutesStudied ?: 0
                }
            } else {
                byDate[key]?.minutesStudied ?: 0
            }
            label to mins
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GlassIconAction(onClick = onBack, accentColor = ElectricCyan) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Study Tracking",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Deterministic progress • Zero AI used",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                    GlassButton(
                        onClick = { showLogDialog = true },
                        modifier = Modifier.testTag("tracking_log_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log")
                    }
                }
            }

            // Overall Completion Hero
            item {
                GlassCard(
                    level = GlassLevel.HERO,
                    accentColor = EmeraldGlow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            GlassBadge(text = "OVERALL SYLLABUS", accentColor = EmeraldGlow)
                            Text(
                                text = "${metrics.completedTopicsCount} of ${metrics.totalTopicsCount} Topics Completed",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${(metrics.totalTopicsCount - metrics.completedTopicsCount).coerceAtLeast(0)} pending • ${metrics.currentStreakDays}-day streak",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        CircularMasteryRing(
                            progress = metrics.overallProgressPercent / 100f,
                            label = "${metrics.overallProgressPercent}%",
                            activeColor = EmeraldGlow,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                    }
                }
            }

            // Window Selector (Daily / Weekly / Monthly)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "daily" to "Daily",
                        "weekly" to "Weekly",
                        "monthly" to "Monthly"
                    ).forEach { (key, label) ->
                        GlassChip(
                            selected = selectedWindow == key,
                            onClick = { selectedWindow = key },
                            label = label,
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("tracking_window_$key")
                        )
                    }
                }
            }

            // Summary KPI Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = ElectricCyan,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${totalWindowMins}m",
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Time Logged", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = AmberGlow,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$totalWindowQs",
                            style = MaterialTheme.typography.titleLarge,
                            color = AmberGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Questions", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = EmeraldGlow,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$taskCompletionPct%",
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Tasks Done", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                }
            }

            // Progress Chart
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = ElectricCyan
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (selectedWindow) {
                                    "daily" -> "Today's Study Minutes"
                                    "monthly" -> "30-Day Activity (3-day blocks)"
                                    else -> "7-Day Study Activity"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        GlassBadge(text = "Goal ${dailyGoalMinutes}m/d", accentColor = AmberGlow)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyStudyBarChart(
                        dayMinutes = chartPoints,
                        dailyGoalMinutes = if (selectedWindow == "monthly") (dailyGoalMinutes.toInt() * 3) else dailyGoalMinutes.toInt()
                    )
                }
            }

            // Planned vs Completed Tasks Comparison
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = EmeraldGlow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Planned vs Completed Tasks",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassBadge(text = "$completedTasksCount / $plannedCount", accentColor = EmeraldGlow)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassProgressBar(
                        progress = taskCompletionPct / 100f,
                        height = 10.dp,
                        gradientColors = listOf(ElectricCyan, SoftTurquoise, EmeraldGlow)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$completedTasksCount completed • $pendingTasksCount remaining across your study plan",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }
            }

            // Subject-wise Time Distribution
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = ElectricCyan
                ) {
                    Text(
                        text = "Subject-Wise Study Time",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf(
                        "Physics" to physMins,
                        "Chemistry" to chemMins,
                        "Biology" to bioMins
                    ).forEach { (label, mins) ->
                        val colors = subjectColors(label)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                            Text("${mins} min", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        GlassProgressBar(
                            progress = mins.toFloat() / maxSubjMins.toFloat(),
                            height = 7.dp,
                            gradientColors = listOf(colors.accent, SoftTurquoise)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            // Chapter-wise Completion Breakdown
            item {
                Text(
                    text = "Chapter-Wise Progress",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).forEach { subj ->
                        GlassChip(
                            selected = selectedChapterSubject == subj.id,
                            onClick = { selectedChapterSubject = subj.id },
                            label = subj.label,
                            accentColor = subjectColors(subj.label).accent
                        )
                    }
                }
            }

            items(chapterProgress, key = { it.chapterId }) { ch ->
                val colors = subjectColors(selectedChapterSubject)
                GlassCard(
                    level = GlassLevel.SECONDARY,
                    accentColor = colors.accent,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.chapterName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ch.completedTopics}/${ch.totalTopics} topics completed",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                        GlassBadge(text = "${ch.progressPercent}%", accentColor = colors.accent)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    GlassProgressBar(
                        progress = ch.progressPercent / 100f,
                        height = 6.dp,
                        gradientColors = listOf(colors.accent, EmeraldGlow)
                    )
                }
            }

            // Study History Log
            item {
                Text(
                    text = "Study History",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (windowLogs.isEmpty()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE) {
                        Text(
                            text = "No study sessions logged in this period yet. Tap Log to record your preparation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
            } else {
                items(windowLogs, key = { "hist_${it.dateKey}" }) { log ->
                    GlassCard(
                        level = GlassLevel.SUBTLE,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.dateKey, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(
                                    text = "P ${log.physicsMinutes}m • C ${log.chemistryMinutes}m • B ${log.biologyMinutes}m • ${log.questionsSolvedCount} Qs • ${log.topicsCompletedCount} topics",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                                if (log.notes.isNotBlank()) {
                                    Text(
                                        text = log.notes,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            GlassBadge(text = "${log.minutesStudied}m", accentColor = ElectricCyan)
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        LogStudySessionDialog(
            onDismiss = { showLogDialog = false },
            onSave = onLogStudySession
        )
    }
}
