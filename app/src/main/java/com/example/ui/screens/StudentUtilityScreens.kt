package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleTaskEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.TestAttemptEntity
import com.example.data.model.AdminNotificationDto
import com.example.data.model.CuratedTestItem
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StudentNotificationsScreen(
    notifications: List<AdminNotificationDto>,
    isBusy: Boolean,
    isOnline: Boolean,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        if (isOnline && notifications.isEmpty()) {
            onRefresh()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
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
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        GlassIconAction(onClick = onBack, accentColor = ElectricCyan) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Announcements, tests & account updates",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                    GlassSecondaryButton(
                        onClick = onRefresh,
                        enabled = isOnline && !isBusy,
                        modifier = Modifier.testTag("refresh_notifications_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Refresh")
                    }
                }
            }

            if (isBusy) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.5.dp)
                    }
                }
            } else if (notifications.isEmpty()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isOnline) "You're all caught up" else "Offline — reconnect to check updates",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Admin announcements, study assignments, and test alerts will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CoolGrey
                            )
                        }
                    }
                }
            } else {
                items(notifications, key = { it.id.ifBlank { it.dedupeKey } }) { item ->
                    val accent = when (item.category) {
                        "account" -> EmeraldGlow
                        "test" -> AmberGlow
                        else -> ElectricCyan
                    }
                    val dateLabel = item.createdAt?.toDate()?.let {
                        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(it)
                    } ?: "Recent"
                    GlassCard(
                        level = GlassLevel.PRIMARY,
                        accentColor = accent,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                GlassBadge(text = item.category.uppercase(Locale.US), accentColor = accent)
                            }
                            Text(dateLabel, style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StudentSearchScreen(
    topics: List<SyllabusTopicEntity>,
    tasks: List<ScheduleTaskEntity>,
    curatedTests: List<CuratedTestItem>,
    testAttempts: List<TestAttemptEntity>,
    onOpenSyllabus: () -> Unit,
    onOpenPlanner: () -> Unit,
    onStartCuratedTest: (CuratedTestItem) -> Unit,
    onOpenPastAttempt: (TestAttemptEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf("all") } // all | syllabus | tests | tasks | results
    val q = query.trim()

    val matchingTopics = remember(topics, q) {
        if (q.isBlank()) emptyList()
        else topics.filter {
            it.isActive && (
                it.title.contains(q, ignoreCase = true) ||
                    it.chapterName.contains(q, ignoreCase = true) ||
                    it.subjectName.contains(q, ignoreCase = true) ||
                    it.unitName.contains(q, ignoreCase = true)
                )
        }.take(20)
    }

    val matchingTests = remember(curatedTests, q) {
        if (q.isBlank()) curatedTests.take(5)
        else curatedTests.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subject.contains(q, ignoreCase = true) ||
                it.topicFocus.contains(q, ignoreCase = true)
        }.take(10)
    }

    val matchingTasks = remember(tasks, q) {
        if (q.isBlank()) emptyList()
        else tasks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subject.contains(q, ignoreCase = true) ||
                it.chapterName.contains(q, ignoreCase = true)
        }.take(10)
    }

    val matchingAttempts = remember(testAttempts, q) {
        if (q.isBlank()) emptyList()
        else testAttempts.filter {
            it.subject.contains(q, ignoreCase = true) ||
                it.topicFocus.contains(q, ignoreCase = true) ||
                it.difficulty.contains(q, ignoreCase = true)
        }.take(10)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconAction(onClick = onBack, accentColor = ElectricCyan) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Search NeetPulse",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                GlassTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    placeholder = "Search subjects, chapters, topics, tests, results...",
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "all" to "All",
                        "syllabus" to "Syllabus",
                        "tests" to "Tests",
                        "tasks" to "Tasks",
                        "results" to "Results"
                    ).forEach { (key, label) ->
                        GlassChip(
                            selected = scopeFilter == key,
                            onClick = { scopeFilter = key },
                            label = label,
                            accentColor = ElectricCyan
                        )
                    }
                }
            }

            if (q.isBlank()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE) {
                        Text(
                            text = "Start typing to instantly search across your local cached syllabus, study tasks, official tests, and past test results.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
            }

            if ((scopeFilter == "all" || scopeFilter == "syllabus") && matchingTopics.isNotEmpty()) {
                item {
                    Text(
                        text = "Syllabus Topics (${matchingTopics.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(matchingTopics, key = { "sr_top_${it.topicId}" }) { topic ->
                    val colors = subjectColors(topic.subjectName)
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = colors.accent,
                        contentPadding = PaddingValues(12.dp),
                        onClick = onOpenSyllabus
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic.title, style = MaterialTheme.typography.bodyMedium, color = PureWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${topic.subjectName} • ${topic.chapterName}", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                            }
                            GlassBadge(
                                text = if (topic.completed) "Done" else "Pending",
                                accentColor = if (topic.completed) EmeraldGlow else AmberGlow
                            )
                        }
                    }
                }
            }

            if ((scopeFilter == "all" || scopeFilter == "tests") && matchingTests.isNotEmpty()) {
                item {
                    Text(
                        text = "Available Tests (${matchingTests.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(matchingTests, key = { "sr_test_${it.testId}" }) { test ->
                    val colors = subjectColors(test.subject)
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        accentColor = colors.accent,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onStartCuratedTest(test) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(test.title, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Text("${test.subject} • ${test.topicFocus} • ${test.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                            }
                            GlassBadge(text = "Start", accentColor = ElectricCyan)
                        }
                    }
                }
            }

            if ((scopeFilter == "all" || scopeFilter == "tasks") && matchingTasks.isNotEmpty()) {
                item {
                    Text(
                        text = "Study Plan Tasks (${matchingTasks.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(matchingTasks, key = { "sr_task_${it.taskId}" }) { task ->
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        contentPadding = PaddingValues(12.dp),
                        onClick = onOpenPlanner
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Text("${task.dateKey} • ${task.subject}", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                            }
                            GlassBadge(text = if (task.completed) "Done" else "Pending", accentColor = if (task.completed) EmeraldGlow else AmberGlow)
                        }
                    }
                }
            }

            if ((scopeFilter == "all" || scopeFilter == "results") && matchingAttempts.isNotEmpty()) {
                item {
                    Text(
                        text = "Past Test Results (${matchingAttempts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(matchingAttempts, key = { "sr_att_${it.attemptId}" }) { att ->
                    GlassCard(
                        level = GlassLevel.SECONDARY,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onOpenPastAttempt(att) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(att.topicFocus, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                                Text("${att.subject} • ${att.difficulty}", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                            }
                            GlassBadge(text = "${att.score}/${att.maxScore}", accentColor = ElectricCyan)
                        }
                    }
                }
            }

            if (q.isNotBlank() && matchingTopics.isEmpty() && matchingTests.isEmpty() && matchingTasks.isEmpty() && matchingAttempts.isEmpty()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE) {
                        Text(
                            text = "No results found for \"$q\". Try searching for a subject (Physics, Chemistry, Biology) or chapter name.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                    }
                }
            }
        }
    }
}
