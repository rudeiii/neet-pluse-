package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SyllabusTopicEntity
import com.example.data.model.AdminAuditLogDto
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AdminNotificationDto
import com.example.data.model.AppConfigDto
import com.example.data.model.ApprovalStatus
import com.example.data.model.CuratedTestItem
import com.example.data.model.StudentMonitoringSnapshot
import com.example.data.model.UserProfileDto
import com.example.data.repository.StudyRepository
import com.example.firebase.UsageSnapshot
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardOverviewCard(
    users: List<UserProfileDto>,
    syllabusTopics: List<SyllabusTopicEntity>,
    curatedTests: List<CuratedTestItem>,
    adminLogs: List<AdminAuditLogDto>,
    appConfig: AppConfigDto,
    usageSnapshot: UsageSnapshot,
    onJumpToTab: (Int) -> Unit
) {
    val activeTopics = remember(syllabusTopics) { syllabusTopics.filter { it.isActive } }
    val subjectsCount = remember(activeTopics) { activeTopics.map { it.subjectId }.toSet().size }
    val chaptersCount = remember(activeTopics) { activeTopics.map { it.chapterId }.toSet().size }
    val pendingCount = users.count { it.approvalStatus == ApprovalStatus.PENDING.raw }
    val approvedCount = users.count { it.approvalStatus == ApprovalStatus.APPROVED.raw }
    val blockedCount = users.count {
        it.approvalStatus == ApprovalStatus.REJECTED.raw || it.approvalStatus == ApprovalStatus.SUSPENDED.raw
    }
    val publishedTests = curatedTests.count { it.published }
    val aiDoubtOn = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED)
    val aiTestOn = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Student Funnel Breakdown
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Accounts Overview",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    GlassBadge(text = "${users.size} TOTAL", accentColor = ElectricCyan)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniKpiTile("Pending", pendingCount.toString(), AmberGlow, Modifier.weight(1f))
                    MiniKpiTile("Approved", approvedCount.toString(), EmeraldGlow, Modifier.weight(1f))
                    MiniKpiTile("Blocked", blockedCount.toString(), CoralAccent, Modifier.weight(1f))
                }
                val approvalRatio = if (users.isEmpty()) 0f else approvedCount.toFloat() / users.size.toFloat()
                LinearProgressIndicator(
                    progress = { approvalRatio.coerceIn(0f, 1f) },
                    color = EmeraldGlow,
                    trackColor = GlassSubtleFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassSecondaryButton(
                        onClick = { onJumpToTab(1) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Review Students")
                    }
                    GlassSecondaryButton(
                        onClick = { onJumpToTab(4) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Announce")
                    }
                }
            }
        }

        // Catalog & Assessment Summary
        GlassCard(
            level = GlassLevel.PRIMARY,
            accentColor = AquaGlow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Curriculum & Assessment Catalog",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniKpiTile("Subjects", subjectsCount.toString(), ElectricCyan, Modifier.weight(1f))
                    MiniKpiTile("Chapters", chaptersCount.toString(), AquaGlow, Modifier.weight(1f))
                    MiniKpiTile("Topics", activeTopics.size.toString(), EmeraldGlow, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniKpiTile("Curated Tests", curatedTests.size.toString(), ElectricCyan, Modifier.weight(1f))
                    MiniKpiTile("Live Tests", publishedTests.toString(), EmeraldGlow, Modifier.weight(1f))
                }
            }
        }

        // AI Feature & Telemetry Health
        GlassCard(
            level = GlassLevel.PRIMARY,
            accentColor = if (appConfig.maintenanceMode) AmberGlow else EmeraldGlow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI & Backend Telemetry",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    GlassBadge(
                        text = if (appConfig.maintenanceMode) "MAINTENANCE" else "OPERATIONAL",
                        accentColor = if (appConfig.maintenanceMode) AmberGlow else EmeraldGlow
                    )
                }
                Text(
                    text = "Doubt Solver: ${if (aiDoubtOn) "ON" else "OFF"} • AI Tests: ${if (aiTestOn) "ON" else "OFF"} • Limits: ${appConfig.maxDailyAiDoubts}/d doubts, ${appConfig.maxDailyAiTests}/d tests",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite
                )
                val totalAiCalls = usageSnapshot.aiDoubtCalls + usageSnapshot.aiTestCalls + usageSnapshot.aiTipCalls
                Text(
                    text = "Session ops: ${usageSnapshot.firestoreReads} reads • ${usageSnapshot.firestoreWrites} writes • $totalAiCalls AI calls • ${usageSnapshot.errorCount} errors",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
                if (usageSnapshot.lastSanitizedError.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CoralAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Last error: ${usageSnapshot.lastSanitizedError}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralAccent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Recent Admin Activities Preview
        GlassCard(
            level = GlassLevel.SECONDARY,
            accentColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Admin Activity",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    GlassChip(
                        selected = false,
                        onClick = { onJumpToTab(5) },
                        label = "View All"
                    )
                }
                if (adminLogs.isEmpty()) {
                    Text(
                        text = "No activity recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                } else {
                    adminLogs.take(4).forEach { log ->
                        Text(
                            text = "• ${log.action}: ${log.summary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        level = GlassLevel.SUBTLE,
        accentColor = accent,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = CoolGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudentMonitoringDialog(
    student: UserProfileDto,
    snapshot: StudentMonitoringSnapshot?,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Progress: ${student.displayName}",
        confirmButton = {
            GlassButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan, strokeWidth = 3.dp)
            }
        } else if (snapshot == null) {
            Text(
                text = "Unable to load student study metrics right now.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniKpiTile("Topics", snapshot.totalTopicsCompleted.toString(), ElectricCyan, Modifier.weight(1f))
                MiniKpiTile("Study Min", snapshot.totalMinutesStudied.toString(), AquaGlow, Modifier.weight(1f))
                MiniKpiTile("Avg Test", "${snapshot.averageTestPercentage}%", EmeraldGlow, Modifier.weight(1f))
            }

            GlassSurface(
                level = GlassLevel.SUBTLE,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Subject Completion (Topics Marked Done)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Physics: ${snapshot.physicsCompleted} • Chemistry: ${snapshot.chemistryCompleted} • Biology: ${snapshot.biologyCompleted}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite
                    )
                    Text(
                        text = "Planned Tasks: ${snapshot.completedTasks}/${snapshot.totalPlannedTasks} (${snapshot.taskCompletionPercent}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Admin Assigned: ${snapshot.adminAssignedCompleted}/${snapshot.adminAssignedTasks} completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                    Text(
                        text = "Questions Solved: ${snapshot.totalQuestionsSolved} • AI Usage: ${snapshot.aiDoubtsUsed} doubts, ${snapshot.aiTestsUsed} tests",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                }
            }

            if (snapshot.recentAttempts.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Insights, contentDescription = null, tint = EmeraldGlow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Recent Test Performance (${snapshot.totalTestAttempts})",
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                snapshot.recentAttempts.take(5).forEach { att ->
                    val pct = if (att.percentage > 0L) att.percentage else if (att.maxScore <= 0L) 0L else (att.score * 100L / att.maxScore).coerceIn(0L, 100L)
                    Text(
                        text = "• ${att.subject}: ${att.score}/${att.maxScore} (${pct}%) — ${att.topicFocus}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (snapshot.recentTasks.isNotEmpty()) {
                Text(
                    text = "Recent Schedule Tasks",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                snapshot.recentTasks.take(5).forEach { t ->
                    Text(
                        text = "${if (t.completed) "✓" else "○"} ${t.title} (${t.dateKey}${if (t.assignedByAdmin) " • Admin" else ""})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (t.completed) EmeraldGlow else CoolGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun BulkAssignTaskDialog(
    selectedStudents: List<UserProfileDto>,
    onDismiss: () -> Unit,
    onAssign: (List<String>, String, String, String, String, String, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Biology") }
    var chapter by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(StudyRepository.todayDateKey()) }
    var timeSlot by remember { mutableStateOf("06:00 PM") }
    var duration by remember { mutableStateOf("60") }
    var priority by remember { mutableStateOf("High") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Bulk Assign to ${selectedStudents.size} Student(s)",
        confirmButton = {
            GlassButton(
                onClick = {
                    val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
                        dateKey.trim()
                    } else {
                        StudyRepository.todayDateKey()
                    }
                    onAssign(
                        selectedStudents.map { it.userId },
                        title,
                        subject,
                        chapter,
                        safeDate,
                        timeSlot,
                        duration.toIntOrNull()?.coerceIn(5, 600) ?: 60,
                        priority
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank() && selectedStudents.isNotEmpty()
            ) {
                Text("Assign All")
            }
        },
        dismissButton = {
            GlassSecondaryButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        Text(
            text = "Manual schedule assignment (zero AI). Editing tasks never auto-marks them completed.",
            style = MaterialTheme.typography.labelSmall,
            color = CoolGrey
        )
        GlassTextField(
            value = title,
            onValueChange = { title = it.take(140) },
            label = "Task Title",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Physics", "Chemistry", "Biology", "Revision").forEach { subj ->
                val colors = subjectColors(subj)
                GlassChip(
                    selected = subject == subj,
                    onClick = { subject = subj },
                    label = subj,
                    accentColor = colors.accent
                )
            }
        }
        GlassTextField(
            value = chapter,
            onValueChange = { chapter = it.take(120) },
            label = "Chapter (optional)",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassTextField(
                value = dateKey,
                onValueChange = { dateKey = it.take(10) },
                label = "Date (yyyy-MM-dd)",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = duration,
                onValueChange = { duration = it.filter(Char::isDigit).take(3) },
                label = "Mins",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.width(88.dp)
            )
        }
        GlassTextField(
            value = timeSlot,
            onValueChange = { timeSlot = it.take(40) },
            label = "Time Slot",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("High", "Medium", "Low").forEach { prio ->
                GlassChip(
                    selected = priority == prio,
                    onClick = { priority = prio },
                    label = prio
                )
            }
        }
    }
}

@Composable
fun AdminNotificationsComposerCard(
    users: List<UserProfileDto>,
    isBusy: Boolean,
    onSend: (String, String, String, String, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("announcement") }
    var targetScope by remember { mutableStateOf("all") }
    val selectedUids = remember { mutableStateListOf<String>() }

    val approvedStudents = remember(users) {
        users.filter { it.role != "admin" && it.approvalStatus == ApprovalStatus.APPROVED.raw }
    }

    GlassCard(
        level = GlassLevel.PRIMARY,
        accentColor = ElectricCyan,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ElectricCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Send Announcement / Notification",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
            }
            GlassTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = "Notification Title",
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_notif_title_input")
            )
            GlassTextField(
                value = message,
                onValueChange = { message = it.take(600) },
                label = "Message Body",
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_notif_message_input")
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("announcement", "study", "test", "account").forEach { cat ->
                    GlassChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = cat.replaceFirstChar { it.uppercase() }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip(
                    selected = targetScope == "all",
                    onClick = { targetScope = "all" },
                    label = "All Approved Students"
                )
                GlassChip(
                    selected = targetScope == "selected",
                    onClick = { targetScope = "selected" },
                    label = "Selected (${selectedUids.size})"
                )
            }
            if (targetScope == "selected") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (approvedStudents.isEmpty()) {
                        Text("No approved students loaded.", style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                    } else {
                        approvedStudents.take(12).forEach { st ->
                            val picked = st.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (picked) ElectricCyan.copy(alpha = 0.14f) else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (picked) ElectricCyan.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (picked) selectedUids.remove(st.userId) else selectedUids.add(st.userId)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (picked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = if (picked) "Selected" else "Not selected",
                                    tint = if (picked) ElectricCyan else CoolGrey,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${st.displayName} (${st.email})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            GlassButton(
                onClick = {
                    onSend(
                        title,
                        message,
                        category,
                        targetScope,
                        if (targetScope == "selected") selectedUids.toList() else emptyList()
                    )
                    title = ""
                    message = ""
                },
                enabled = !isBusy && title.trim().length >= 2 && message.trim().length >= 2 &&
                    (targetScope == "all" || selectedUids.isNotEmpty()),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_send_notif_button")
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send Notification")
            }
        }
    }
}

@Composable
fun AdminNotificationHistoryItem(item: AdminNotificationDto) {
    val formatted = remember(item.createdAt) {
        val ms = item.createdAt?.toDate()?.time ?: 0L
        if (ms <= 0L) "Just now"
        else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(ms))
    }
    GlassCard(
        level = GlassLevel.SECONDARY,
        accentColor = AquaGlow,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = AquaGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                GlassBadge(text = item.category.uppercase(), accentColor = AquaGlow)
            }
            Text(text = formatted, style = MaterialTheme.typography.labelSmall, color = CoolGrey)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = item.title, style = MaterialTheme.typography.titleSmall, color = PureWhite, fontWeight = FontWeight.SemiBold)
        Text(text = item.message, style = MaterialTheme.typography.bodySmall, color = SoftWhite)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (item.targetScope == "all") "Delivered to: All approved students" else "Delivered to: ${item.targetUids.size} student(s)",
            style = MaterialTheme.typography.labelSmall,
            color = CoolGrey
        )
    }
}
