package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyStudyLogEntity
import com.example.data.local.ScheduleTaskEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.model.AppConfigDto
import com.example.data.model.CuratedTestItem
import com.example.data.model.SubjectType
import com.example.data.model.UserProfileDto
import com.example.data.repository.StudyRepository
import com.example.firebase.UsageSnapshot
import com.example.ui.components.CircularMasteryRing
import com.example.ui.components.FocusTimerCard
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.components.LogStudySessionDialog
import com.example.ui.components.WeeklyStudyBarChart
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLuminous
import com.example.ui.theme.SoftTurquoise
import com.example.ui.theme.SoftWhite
import com.example.ui.viewmodel.FocusTimerState
import com.example.ui.viewmodel.StudyDashboardMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    profile: UserProfileDto,
    metrics: StudyDashboardMetrics,
    tasks: List<ScheduleTaskEntity>,
    timerState: FocusTimerState,
    isOnline: Boolean,
    todayAiUsage: Pair<Int, Int>,
    syllabusVersion: Long,
    lastSyncMs: Long,
    onSelectTimerSubject: (SubjectType) -> Unit,
    onToggleTimerRun: () -> Unit,
    onSaveTimerSession: () -> Unit,
    onResetTimer: () -> Unit,
    onLogStudySession: (SubjectType, Int, Int, String) -> Unit,
    onToggleTask: (ScheduleTaskEntity) -> Unit,
    onUpdatePreferences: (String, Long, Long) -> Unit,
    onSyncCloud: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateToTab: (Int) -> Unit,
    appConfig: AppConfigDto = AppConfigDto(),
    pendingSyncCount: Int = 0,
    usageSnapshot: UsageSnapshot = UsageSnapshot(),
    curatedTests: List<CuratedTestItem> = emptyList(),
    recentAttempts: List<TestAttemptEntity> = emptyList(),
    studyLogs: List<DailyStudyLogEntity> = emptyList(),
    notificationsCount: Int = 0,
    onOpenTracking: () -> Unit = {},
    onOpenDoubts: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onStartCuratedTest: (CuratedTestItem) -> Unit = {},
    onOpenPastAttempt: (TestAttemptEntity) -> Unit = {}
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val todayKey = remember { StudyRepository.todayDateKey() }
    val todayFormatted = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.US).format(Date())
    }
    val todayTasks = remember(tasks, todayKey) {
        tasks.filter { it.dateKey == todayKey }.take(5)
    }
    val pendingTasksCount = (metrics.todayTasksTotal - metrics.todayTasksCompleted).coerceAtLeast(0)
    val recentLogs = remember(studyLogs) { studyLogs.take(3) }
    val upcomingTests = remember(curatedTests) { curatedTests.take(2) }
    val latestAttempts = remember(recentAttempts) { recentAttempts.take(2) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome back • $todayFormatted",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        GlassIconAction(
                            onClick = onOpenSearch,
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("dashboard_search_button")
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = "Search syllabus, tests, and results",
                                tint = SoftWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            GlassIconAction(
                                onClick = onOpenNotifications,
                                accentColor = AquaGlow,
                                modifier = Modifier.testTag("dashboard_notifications_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Notifications,
                                    contentDescription = "Notifications and announcements",
                                    tint = if (notificationsCount > 0) ElectricCyan else SoftWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (notificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(AmberGlow)
                                )
                            }
                        }
                        GlassIconAction(
                            onClick = onSyncCloud,
                            accentColor = ElectricCyan,
                            modifier = Modifier.testTag("sync_cloud_button")
                        ) {
                            Icon(
                                Icons.Rounded.CloudSync,
                                contentDescription = "Sync study data",
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Hero Readiness Banner
            item {
                GlassSurface(
                    level = GlassLevel.HERO,
                    shape = RoundedCornerShape(24.dp),
                    accentColor = ElectricCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_neet_banner_1797581954047),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MidnightNavy.copy(alpha = 0.85f),
                                            AquaGlow.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                GlassBadge(
                                    text = "TARGET NEET ${profile.targetYear}",
                                    accentColor = ElectricCyan
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${metrics.completedTopicsCount} / ${metrics.totalTopicsCount} Topics Done",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AmberGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${metrics.currentStreakDays}-day streak • ${metrics.todayMinutes}/${profile.dailyGoalMinutes}m today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftWhite.copy(alpha = 0.92f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                val goalFraction = if (profile.dailyGoalMinutes <= 0L) 0f
                                else (metrics.todayMinutes.toFloat() / profile.dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)
                                GlassProgressBar(
                                    progress = goalFraction,
                                    height = 7.dp,
                                    gradientColors = listOf(ElectricCyan, SoftTurquoise, EmeraldGlow)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            CircularMasteryRing(
                                progress = metrics.overallProgressPercent / 100f,
                                label = "${metrics.overallProgressPercent}%",
                                activeColor = ElectricCyan,
                                trackColor = Color.White.copy(alpha = 0.16f)
                            )
                        }
                    }
                }
            }

            // Quick Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Insights,
                        label = "Tracking",
                        accentColor = EmeraldGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_tracking_button"),
                        onClick = onOpenTracking
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "AI Doubt",
                        accentColor = SkyLuminous,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_ai_doubt_button"),
                        onClick = onOpenDoubts
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Add,
                        label = "Log Study",
                        accentColor = ElectricCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_log_study_button"),
                        onClick = { showLogDialog = true }
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Quiz,
                        label = "Tests",
                        accentColor = AmberGlow,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToTab(3) }
                    )
                }
            }

            // Task Status Strip (Assigned / Completed / Pending)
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
                            text = "${metrics.todayTasksTotal}",
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Assigned Today", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = EmeraldGlow,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${metrics.todayTasksCompleted}",
                            style = MaterialTheme.typography.titleLarge,
                            color = EmeraldGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Completed", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = AmberGlow,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "$pendingTasksCount",
                            style = MaterialTheme.typography.titleLarge,
                            color = AmberGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Pending", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    }
                }
            }

            // Subject Mastery Breakdown (Deterministic)
            item {
                Text(
                    text = "Subject Mastery",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    metrics.subjectSummaries.forEach { summary ->
                        val colors = subjectColors(summary.subject.label)
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = colors.accent,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { onNavigateToTab(1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            GlassBadge(
                                text = summary.subject.label,
                                accentColor = colors.accent,
                                containerColor = colors.container
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${summary.progressPercent}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${summary.completedTopics}/${summary.totalTopics} topics",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            GlassProgressBar(
                                progress = summary.progressFraction,
                                height = 6.dp,
                                gradientColors = listOf(colors.accent, SoftTurquoise)
                            )
                        }
                    }
                }
            }

            // Built-in Focus Study Timer
            item {
                FocusTimerCard(
                    timerState = timerState,
                    onSelectSubject = onSelectTimerSubject,
                    onToggleRun = onToggleTimerRun,
                    onSaveSession = onSaveTimerSession,
                    onReset = onResetTimer
                )
            }

            // 7-Day Historical Study Tracking Chart
            item {
                GlassCard(
                    level = GlassLevel.PRIMARY,
                    accentColor = ElectricCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "7-Day Study Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassBadge(
                            text = "Goal: ${profile.dailyGoalMinutes}m/day",
                            accentColor = AmberGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    WeeklyStudyBarChart(
                        dayMinutes = metrics.recent7DaysLogs,
                        dailyGoalMinutes = profile.dailyGoalMinutes.toInt()
                    )
                }
            }

            // Today's Schedule Snapshot
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Tasks (${metrics.todayTasksCompleted}/${metrics.todayTasksTotal})",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    GlassSecondaryButton(onClick = { onNavigateToTab(2) }) {
                        Text("Open Planner")
                    }
                }
            }

            if (todayTasks.isEmpty()) {
                item {
                    GlassCard(
                        level = GlassLevel.SUBTLE,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No tasks scheduled for today yet. Open the Planner tab to add tasks or import a NEET study template.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolGrey
                        )
                    }
                }
            } else {
                items(todayTasks, key = { it.taskId }) { task ->
                    val colors = subjectColors(task.subject)
                    GlassCard(
                        level = if (task.completed) GlassLevel.SUBTLE else GlassLevel.PRIMARY,
                        accentColor = colors.accent,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        onClick = { onToggleTask(task) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onToggleTask(task) }) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Toggle task",
                                    tint = if (task.completed) EmeraldGlow else CoolGrey
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (task.completed) CoolGrey else PureWhite,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${task.subject} • ${task.durationMinutes} min" +
                                        if (task.timeSlot.isNotBlank()) " • ${task.timeSlot}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            GlassBadge(
                                text = task.priority,
                                accentColor = colors.accent,
                                containerColor = colors.container
                            )
                        }
                    }
                }
            }

            // Upcoming Official Tests Preview
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Tests",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    GlassSecondaryButton(onClick = { onNavigateToTab(3) }) {
                        Text("All Tests")
                    }
                }
            }
            if (upcomingTests.isEmpty()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No official mock tests published yet. Open Tests to check again or practice with topic drills.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
            } else {
                items(upcomingTests, key = { "dash_test_${it.testId}" }) { test ->
                    val colors = subjectColors(test.subject)
                    GlassCard(
                        level = GlassLevel.PRIMARY,
                        accentColor = colors.accent,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onStartCuratedTest(test) },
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
                                    text = test.topicFocus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            GlassButton(onClick = { onStartCuratedTest(test) }) {
                                Text("Start")
                            }
                        }
                    }
                }
            }

            // Recent Test Results Preview
            if (latestAttempts.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Test Results",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(latestAttempts, key = { "dash_att_${it.attemptId}" }) { attempt ->
                    val colors = subjectColors(attempt.subject)
                    val pct = if (attempt.maxScore <= 0 || attempt.score <= 0) 0 else ((attempt.score * 100) / attempt.maxScore).coerceIn(0, 100)
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = colors.accent,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onOpenPastAttempt(attempt) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attempt.topicFocus,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${attempt.subject} • ${attempt.correctCount}/${attempt.totalQuestions} correct • $pct%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            GlassBadge(
                                text = "${attempt.score}/${attempt.maxScore}",
                                accentColor = if (pct >= 60) EmeraldGlow else AmberGlow
                            )
                        }
                    }
                }
            }

            // Recent Study Activity Preview
            if (recentLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Study Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassSecondaryButton(onClick = onOpenTracking) {
                            Text("Full Report")
                        }
                    }
                }
                items(recentLogs, key = { "dash_log_${it.dateKey}" }) { log ->
                    GlassCard(
                        level = GlassLevel.SUBTLE,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = log.dateKey,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite
                                )
                                Text(
                                    text = "P ${log.physicsMinutes}m • C ${log.chemistryMinutes}m • B ${log.biologyMinutes}m • ${log.questionsSolvedCount} Qs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            GlassBadge(
                                text = "${log.minutesStudied} min",
                                accentColor = ElectricCyan
                            )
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

    if (showProfileDialog) {
        ProfileAndSettingsDialog(
            profile = profile,
            isOnline = isOnline,
            todayAiUsage = todayAiUsage,
            syllabusVersion = syllabusVersion,
            lastSyncMs = lastSyncMs,
            appConfig = appConfig,
            pendingSyncCount = pendingSyncCount,
            usageSnapshot = usageSnapshot,
            onDismiss = { showProfileDialog = false },
            onSavePreferences = onUpdatePreferences,
            onSyncCloud = onSyncCloud,
            onSignOut = {
                showProfileDialog = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun ProfileAndSettingsDialog(
    profile: UserProfileDto,
    isOnline: Boolean,
    todayAiUsage: Pair<Int, Int>,
    syllabusVersion: Long,
    lastSyncMs: Long,
    appConfig: AppConfigDto,
    pendingSyncCount: Int,
    usageSnapshot: UsageSnapshot,
    onDismiss: () -> Unit,
    onSavePreferences: (String, Long, Long) -> Unit,
    onSyncCloud: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var year by remember { mutableStateOf(profile.targetYear.toString()) }
    var goalMins by remember { mutableStateOf(profile.dailyGoalMinutes.toString()) }

    val formattedSync = remember(lastSyncMs) {
        if (lastSyncMs <= 0L) "Local seed active"
        else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(lastSyncMs))
    }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Profile & Settings",
        confirmButton = {
            GlassButton(
                onClick = {
                    val y = year.toLongOrNull()?.coerceIn(2024L, 2035L) ?: 2027L
                    val g = goalMins.toLongOrNull()?.coerceIn(30L, 960L) ?: 360L
                    onSavePreferences(name.ifBlank { profile.displayName }, y, g)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_profile_settings_button")
            ) {
                Text("Save Goals")
            }
        },
        dismissButton = {
            GlassSecondaryButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    ) {
        GlassSurface(
            level = GlassLevel.SECONDARY,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = profile.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Role: ${profile.role.uppercase()} • Status: ${profile.approvalStatus.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                val maxDoubts = appConfig.maxDailyAiDoubts.coerceAtLeast(1L)
                val maxTests = appConfig.maxDailyAiTests.coerceAtLeast(1L)
                Text(
                    text = "Today's AI Usage: ${todayAiUsage.first}/$maxDoubts doubts • " +
                        "${todayAiUsage.second}/$maxTests tests",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
                Text(
                    text = "Network: ${if (isOnline) "Online" else "Offline"} • Catalog v$syllabusVersion • Sync: $formattedSync",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
                if (pendingSyncCount > 0) {
                    Text(
                        text = "Pending offline sync: $pendingSyncCount change(s) queued",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGlow,
                        fontWeight = FontWeight.Medium
                    )
                }
                val totalAiSessionCalls = usageSnapshot.aiDoubtCalls + usageSnapshot.aiTestCalls + usageSnapshot.aiTipCalls
                Text(
                    text = "Session telemetry: ${usageSnapshot.firestoreReads} reads • ${usageSnapshot.firestoreWrites} writes • $totalAiSessionCalls AI calls",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
            }
        }

        GlassTextField(
            value = name,
            onValueChange = { name = it.take(80) },
            label = "Display Name",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassTextField(
                value = year,
                onValueChange = { year = it.filter { ch -> ch.isDigit() }.take(4) },
                label = "Target Year",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = goalMins,
                onValueChange = { goalMins = it.filter { ch -> ch.isDigit() }.take(3) },
                label = "Daily Goal (min)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassSecondaryButton(
                onClick = onSyncCloud,
                enabled = isOnline,
                modifier = Modifier.weight(1f)
            ) {
                Text("Sync Cloud")
            }
            GlassSecondaryButton(
                onClick = onSignOut,
                accentColor = CoralAccent,
                modifier = Modifier.weight(1f)
            ) {
                Text("Sign Out", color = CoralAccent)
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassSurface(
        level = GlassLevel.SECONDARY,
        shape = RoundedCornerShape(18.dp),
        accentColor = accentColor,
        onClick = onClick,
        modifier = modifier.height(82.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.22f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = SoftWhite,
                maxLines = 1
            )
        }
    }
}
