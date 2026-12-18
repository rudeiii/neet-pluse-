package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SyllabusTopicEntity
import com.example.data.model.AdminAuditLogDto
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AdminNotificationDto
import com.example.data.model.AiUiState
import com.example.data.model.AppConfigDto
import com.example.data.model.ApprovalStatus
import com.example.data.model.CuratedTestItem
import com.example.data.model.GeneratedMcq
import com.example.data.model.StudentMonitoringSnapshot
import com.example.data.model.SubjectType
import com.example.data.model.TemplateTaskItem
import com.example.data.model.TestDifficulty
import com.example.data.model.UserProfileDto
import com.example.firebase.UsageSnapshot
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassIconAction
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassInputFill
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminScreen(
    users: List<UserProfileDto>,
    curatedTests: List<CuratedTestItem>,
    adminDraftState: AiUiState<List<GeneratedMcq>>,
    isBusy: Boolean,
    isOnline: Boolean,
    syllabusVersion: Long,
    onLoadUsers: () -> Unit,
    onLoadCuratedTests: () -> Unit,
    onUpdateApproval: (String, ApprovalStatus) -> Unit,
    onAssignTaskToStudent: (String, String, String, String, String, String, Int, String) -> Unit,
    onPublishSyllabus: (String) -> Unit,
    onAddTopicAndPublish: (SubjectType, String, String, String) -> Unit,
    onPublishTemplates: () -> Unit,
    onSaveCustomTemplate: (String, String, String, List<TemplateTaskItem>) -> Unit,
    onGenerateAiDraft: (String, String, TestDifficulty, Int) -> Unit,
    onClearAiDraft: () -> Unit,
    onSaveCuratedTest: (String?, String, String, String, TestDifficulty, Boolean, List<GeneratedMcq>, Int, Boolean) -> Unit,
    onToggleCuratedTestPublished: (String, Boolean) -> Unit,
    onDeleteCuratedTest: (String) -> Unit,
    appConfig: AppConfigDto = AppConfigDto(),
    adminLogs: List<AdminAuditLogDto> = emptyList(),
    syllabusTopics: List<SyllabusTopicEntity> = emptyList(),
    onLoadAdminLogs: () -> Unit = {},
    onSaveAppConfig: (Int, Int, String, Boolean, Map<String, Boolean>, Int, Int, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onUpdateOrArchiveTopic: (String, String?, String?, Boolean) -> Unit = { _, _, _, _ -> },
    onReorderTopic: (String, Boolean) -> Unit = { _, _ -> },
    usersHasMore: Boolean = false,
    onLoadMoreUsers: () -> Unit = {},
    onAssignTaskToMultipleStudents: (List<String>, String, String, String, String, String, Int, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    studentMonitoring: StudentMonitoringSnapshot? = null,
    monitoringBusy: Boolean = false,
    onLoadStudentMonitoring: (String) -> Unit = {},
    onClearStudentMonitoring: () -> Unit = {},
    notifications: List<AdminNotificationDto> = emptyList(),
    onLoadNotifications: () -> Unit = {},
    onSendNotification: (String, String, String, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    usageSnapshot: UsageSnapshot = UsageSnapshot()
) {
    val context = LocalContext.current
    var selectedSection by remember { mutableIntStateOf(0) }

    // Student search/filter/selection
    var studentSearchQuery by remember { mutableStateOf("") }
    var studentStatusFilter by remember { mutableStateOf("all") }
    val bulkSelectedStudentUids = remember { mutableStateListOf<String>() }
    var showBulkAssignDialog by remember { mutableStateOf(false) }
    var monitoredStudent by remember { mutableStateOf<UserProfileDto?>(null) }

    // Syllabus
    var releaseNotes by remember { mutableStateOf("NTA NEET UG Curriculum Update") }
    var newSubject by remember { mutableStateOf(SubjectType.BIOLOGY) }
    var newChapter by remember { mutableStateOf("") }
    var newTopic by remember { mutableStateOf("") }
    var newWeightage by remember { mutableStateOf("High") }
    var topicSearchQuery by remember { mutableStateOf("") }
    var selectedTopicToEdit by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var editTopicTitle by remember { mutableStateOf("") }
    var editTopicWeightage by remember { mutableStateOf("High") }

    // Settings & AI feature flags
    var configMaxDoubts by remember(appConfig) { mutableStateOf(appConfig.maxDailyAiDoubts.toString()) }
    var configMaxTests by remember(appConfig) { mutableStateOf(appConfig.maxDailyAiTests.toString()) }
    var configMaxReqChars by remember(appConfig) { mutableStateOf(appConfig.maxAiRequestChars.toString()) }
    var configMaxRespTokens by remember(appConfig) { mutableStateOf(appConfig.maxAiResponseTokens.toString()) }
    var configBanner by remember(appConfig) { mutableStateOf(appConfig.announcementBanner) }
    var configMinVersion by remember(appConfig) { mutableStateOf(appConfig.minimumSupportedVersion) }
    var configMaintenance by remember(appConfig) { mutableStateOf(appConfig.maintenanceMode) }
    var flagAiDoubts by remember(appConfig) {
        mutableStateOf(AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED))
    }
    var flagAiTests by remember(appConfig) {
        mutableStateOf(AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED))
    }
    var flagAllowReg by remember(appConfig) {
        mutableStateOf(AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.ALLOW_NEW_REGISTRATIONS))
    }
    var flagManualApproval by remember(appConfig) {
        mutableStateOf(AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.REQUIRE_MANUAL_APPROVAL))
    }
    var flagNotifications by remember(appConfig) {
        mutableStateOf(AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.NOTIFICATIONS_ENABLED))
    }

    // Dialogs
    var assignTargetStudent by remember { mutableStateOf<UserProfileDto?>(null) }
    var showCreateTemplateDialog by remember { mutableStateOf(false) }
    var showCreateTestDialog by remember { mutableStateOf(false) }
    var editingCuratedTest by remember { mutableStateOf<CuratedTestItem?>(null) }

    LaunchedEffect(Unit) {
        onLoadUsers()
        onLoadCuratedTests()
        onLoadAdminLogs()
        onLoadNotifications()
    }

    val filteredStudents = remember(users, studentSearchQuery, studentStatusFilter) {
        val q = studentSearchQuery.trim()
        users.filter { u ->
            val statusMatches = studentStatusFilter == "all" || u.approvalStatus.equals(studentStatusFilter, ignoreCase = true)
            val queryMatches = q.isBlank() ||
                u.displayName.contains(q, ignoreCase = true) ||
                u.email.contains(q, ignoreCase = true)
            statusMatches && queryMatches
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricCyan.copy(alpha = 0.2f))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ElectricCyan)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Administrator Console",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Catalog v$syllabusVersion • Single Authorized Admin",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                    }
                    GlassIconAction(
                        onClick = {
                            onLoadUsers()
                            onLoadCuratedTests()
                            onLoadAdminLogs()
                            onLoadNotifications()
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh admin console",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isBusy) {
                item {
                    LinearProgressIndicator(
                        color = ElectricCyan,
                        trackColor = GlassSubtleFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassChip(selected = selectedSection == 0, onClick = { selectedSection = 0 }, label = "Dashboard")
                    GlassChip(selected = selectedSection == 1, onClick = { selectedSection = 1 }, label = "Students (${users.size})")
                    GlassChip(selected = selectedSection == 2, onClick = { selectedSection = 2 }, label = "Syllabus & Plans")
                    GlassChip(selected = selectedSection == 3, onClick = { selectedSection = 3 }, label = "Tests (${curatedTests.size})")
                    GlassChip(
                        selected = selectedSection == 4,
                        onClick = {
                            selectedSection = 4
                            onLoadNotifications()
                        },
                        label = "Notifications"
                    )
                    GlassChip(
                        selected = selectedSection == 6,
                        onClick = { selectedSection = 6 },
                        label = "AI Usage",
                        accentColor = ElectricCyan
                    )
                    GlassChip(
                        selected = selectedSection == 5,
                        onClick = {
                            selectedSection = 5
                            onLoadAdminLogs()
                        },
                        label = "Settings & Logs"
                    )
                }
            }

            when (selectedSection) {
                0 -> {
                    item {
                        AdminDashboardOverviewCard(
                            users = users,
                            syllabusTopics = syllabusTopics,
                            curatedTests = curatedTests,
                            adminLogs = adminLogs,
                            appConfig = appConfig,
                            usageSnapshot = usageSnapshot,
                            onJumpToTab = { selectedSection = it }
                        )
                    }
                }

                1 -> {
                    item {
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = ElectricCyan,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassTextField(
                                    value = studentSearchQuery,
                                    onValueChange = { studentSearchQuery = it.take(80) },
                                    label = "Search students by name or email",
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_student_search")
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("all", "pending", "approved", "suspended", "rejected").forEach { st ->
                                        GlassChip(
                                            selected = studentStatusFilter == st,
                                            onClick = { studentStatusFilter = st },
                                            label = st.replaceFirstChar { it.uppercase() }
                                        )
                                    }
                                }
                                if (bulkSelectedStudentUids.isNotEmpty()) {
                                    GlassButton(
                                        onClick = { showBulkAssignDialog = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.AssignmentInd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Assign Task to ${bulkSelectedStudentUids.size} Selected")
                                    }
                                }
                            }
                        }
                    }

                    if (filteredStudents.isEmpty()) {
                        item {
                            GlassCard(level = GlassLevel.SUBTLE) {
                                Text(
                                    text = "No students match the current filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                            }
                        }
                    } else {
                        items(filteredStudents, key = { it.userId }) { user ->
                            val status = ApprovalStatus.fromRaw(user.approvalStatus)
                            val badgeAccent = when (status) {
                                ApprovalStatus.APPROVED -> EmeraldGlow
                                ApprovalStatus.REJECTED, ApprovalStatus.SUSPENDED -> CoralAccent
                                ApprovalStatus.PENDING -> AmberGlow
                            }
                            val isSelectedForBulk = user.userId in bulkSelectedStudentUids
                            GlassCard(
                                level = GlassLevel.PRIMARY,
                                accentColor = badgeAccent,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (user.role != "admin" && status == ApprovalStatus.APPROVED) {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        if (isSelectedForBulk) bulkSelectedStudentUids.remove(user.userId)
                                                        else bulkSelectedStudentUids.add(user.userId)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelectedForBulk) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                                    contentDescription = "Select for bulk task",
                                                    tint = if (isSelectedForBulk) ElectricCyan else CoolGrey
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = PureWhite,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${user.email} • Target ${user.targetYear}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CoolGrey
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    GlassBadge(
                                        text = "${user.role.uppercase()} • ${status.raw.uppercase()}",
                                        accentColor = badgeAccent
                                    )
                                }
                                if (user.role != "admin") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (status != ApprovalStatus.APPROVED) {
                                            GlassButton(
                                                onClick = { onUpdateApproval(user.userId, ApprovalStatus.APPROVED) },
                                                accentColor = EmeraldGlow,
                                                modifier = Modifier.testTag("approve_user_${user.userId}")
                                            ) {
                                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    if (status == ApprovalStatus.SUSPENDED || status == ApprovalStatus.REJECTED) "Reactivate" else "Approve"
                                                )
                                            }
                                        }
                                        GlassSecondaryButton(
                                            onClick = {
                                                monitoredStudent = user
                                                onLoadStudentMonitoring(user.userId)
                                            },
                                            modifier = Modifier.testTag("monitor_user_${user.userId}")
                                        ) {
                                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Monitor")
                                        }
                                        if (status == ApprovalStatus.APPROVED) {
                                            GlassSecondaryButton(
                                                onClick = { assignTargetStudent = user },
                                                modifier = Modifier.testTag("assign_task_${user.userId}")
                                            ) {
                                                Icon(Icons.Rounded.AssignmentInd, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Assign Task")
                                            }
                                        }
                                        if (status != ApprovalStatus.SUSPENDED) {
                                            GlassSecondaryButton(
                                                onClick = { onUpdateApproval(user.userId, ApprovalStatus.SUSPENDED) },
                                                accentColor = AmberGlow,
                                                modifier = Modifier.testTag("suspend_user_${user.userId}")
                                            ) {
                                                Icon(Icons.Rounded.PauseCircle, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Suspend", color = AmberGlow)
                                            }
                                        }
                                        if (status != ApprovalStatus.REJECTED) {
                                            GlassSecondaryButton(
                                                onClick = { onUpdateApproval(user.userId, ApprovalStatus.REJECTED) },
                                                accentColor = CoralAccent
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Reject", color = CoralAccent)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (usersHasMore) {
                            item {
                                GlassSecondaryButton(
                                    onClick = onLoadMoreUsers,
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Load More Students")
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = ElectricCyan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Add & Publish Syllabus Topic",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).forEach { s ->
                                        val c = subjectColors(s.label)
                                        GlassChip(
                                            selected = newSubject == s,
                                            onClick = { newSubject = s },
                                            label = s.label,
                                            accentColor = c.accent
                                        )
                                    }
                                }
                                GlassTextField(
                                    value = newChapter,
                                    onValueChange = { newChapter = it.take(100) },
                                    label = "Chapter Name",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GlassTextField(
                                    value = newTopic,
                                    onValueChange = { newTopic = it.take(140) },
                                    label = "New Topic Title",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("High", "Medium", "Core").forEach { w ->
                                        GlassChip(selected = newWeightage == w, onClick = { newWeightage = w }, label = w)
                                    }
                                }
                                GlassButton(
                                    onClick = {
                                        onAddTopicAndPublish(newSubject, newChapter, newTopic, newWeightage)
                                        newTopic = ""
                                    },
                                    enabled = newChapter.isNotBlank() && newTopic.isNotBlank() && !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Add Topic & Bump Cloud Catalog")
                                }
                            }
                        }
                    }

                    item {
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = ElectricCyan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Master Catalog & Manual Study Templates",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                GlassTextField(
                                    value = releaseNotes,
                                    onValueChange = { releaseNotes = it.take(200) },
                                    label = "Syllabus Release Notes",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GlassButton(
                                    onClick = { onPublishSyllabus(releaseNotes) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("publish_syllabus_button")
                                ) {
                                    Text("Publish Full Syllabus Bundle to Cloud")
                                }
                                GlassSecondaryButton(
                                    onClick = onPublishTemplates,
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Publish Default Study Plan Templates")
                                }
                                GlassSecondaryButton(
                                    onClick = { showCreateTemplateDialog = true },
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create Custom Study Plan Template")
                                }
                            }
                        }
                    }

                    item {
                        val matchingTopics = remember(syllabusTopics, topicSearchQuery) {
                            val activeTopics = syllabusTopics.filter { it.isActive }
                            val q = topicSearchQuery.trim()
                            val filtered = if (q.isBlank()) activeTopics else activeTopics.filter {
                                it.title.contains(q, ignoreCase = true) ||
                                    it.chapterName.contains(q, ignoreCase = true) ||
                                    it.subjectName.contains(q, ignoreCase = true)
                            }
                            filtered.take(10)
                        }
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = AmberGlow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Edit, Reorder or Soft-Archive Topic",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                GlassTextField(
                                    value = topicSearchQuery,
                                    onValueChange = { topicSearchQuery = it.take(80) },
                                    label = "Filter active topics",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (matchingTopics.isEmpty()) {
                                    Text("No matching active topics found.", style = MaterialTheme.typography.bodySmall, color = CoolGrey)
                                } else {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        matchingTopics.forEach { topic ->
                                            GlassChip(
                                                selected = selectedTopicToEdit?.topicId == topic.topicId,
                                                onClick = {
                                                    selectedTopicToEdit = topic
                                                    editTopicTitle = topic.title
                                                    editTopicWeightage = topic.weightage
                                                },
                                                label = "${topic.subjectName.take(3)}: ${topic.title.take(24)}"
                                            )
                                        }
                                    }
                                }
                                selectedTopicToEdit?.let { picked ->
                                    Text(
                                        text = "${picked.subjectName} • ${picked.chapterName} (Order #${picked.topicOrder})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                    GlassTextField(
                                        value = editTopicTitle,
                                        onValueChange = { editTopicTitle = it.take(140) },
                                        label = "Topic Title",
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("High", "Medium", "Core").forEach { w ->
                                            GlassChip(selected = editTopicWeightage == w, onClick = { editTopicWeightage = w }, label = w)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassSecondaryButton(
                                            onClick = { onReorderTopic(picked.topicId, true) },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Move Up")
                                        }
                                        GlassSecondaryButton(
                                            onClick = { onReorderTopic(picked.topicId, false) },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Move Down")
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        GlassButton(
                                            onClick = {
                                                onUpdateOrArchiveTopic(picked.topicId, editTopicTitle.trim(), editTopicWeightage, false)
                                                selectedTopicToEdit = null
                                            },
                                            enabled = editTopicTitle.isNotBlank() && !isBusy,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Update")
                                        }
                                        GlassSecondaryButton(
                                            onClick = {
                                                onUpdateOrArchiveTopic(picked.topicId, null, null, true)
                                                selectedTopicToEdit = null
                                            },
                                            enabled = !isBusy,
                                            accentColor = CoralAccent,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Archive, contentDescription = null, tint = CoralAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Archive", color = CoralAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        GlassButton(
                            onClick = {
                                editingCuratedTest = null
                                showCreateTestDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_create_curated_test_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Create or AI-Draft Curated Mock Test")
                        }
                    }

                    if (curatedTests.isEmpty()) {
                        item {
                            GlassCard(level = GlassLevel.SUBTLE) {
                                Text(
                                    text = "No curated tests created yet. Publish official tests so approved students can attempt them with locked answer keys.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CoolGrey
                                )
                            }
                        }
                    } else {
                        items(curatedTests, key = { it.testId }) { test ->
                            GlassCard(
                                level = GlassLevel.PRIMARY,
                                accentColor = if (test.published) EmeraldGlow else CoolGrey,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = test.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${test.subject} • ${test.difficulty.label} • ${test.questions.size} MCQs • ${test.durationMinutes}m • ${if (test.negativeMarking) "+4/-1" else "+4/0"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoolGrey
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    GlassBadge(
                                        text = if (test.published) "PUBLISHED" else "DRAFT",
                                        accentColor = if (test.published) EmeraldGlow else AmberGlow
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassSecondaryButton(
                                        onClick = { onToggleCuratedTestPublished(test.testId, !test.published) },
                                        enabled = !isBusy
                                    ) {
                                        Text(if (test.published) "Unpublish" else "Publish")
                                    }
                                    GlassSecondaryButton(
                                        onClick = {
                                            editingCuratedTest = test
                                            showCreateTestDialog = true
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    IconButton(onClick = { onDeleteCuratedTest(test.testId) }, enabled = !isBusy) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete curated test", tint = CoralAccent)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        AdminNotificationsComposerCard(
                            users = users,
                            isBusy = isBusy,
                            onSend = onSendNotification
                        )
                    }
                    if (notifications.isEmpty()) {
                        item {
                            GlassCard(level = GlassLevel.SUBTLE) {
                                Text("No notifications sent yet.", style = MaterialTheme.typography.bodyMedium, color = CoolGrey)
                            }
                        }
                    } else {
                        items(notifications, key = { it.id.ifBlank { "${it.title}_${it.category}" } }) { notif ->
                            AdminNotificationHistoryItem(notif)
                        }
                    }
                }

                5 -> {
                    item {
                        GlassCard(
                            level = GlassLevel.PRIMARY,
                            accentColor = ElectricCyan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "AI Feature & System Settings",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassTextField(
                                        value = configMaxDoubts,
                                        onValueChange = { configMaxDoubts = it.filter(Char::isDigit).take(3) },
                                        label = "Daily AI Doubts",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassTextField(
                                        value = configMaxTests,
                                        onValueChange = { configMaxTests = it.filter(Char::isDigit).take(3) },
                                        label = "Daily AI Tests",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassTextField(
                                        value = configMaxReqChars,
                                        onValueChange = { configMaxReqChars = it.filter(Char::isDigit).take(4) },
                                        label = "Max Prompt Chars",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    GlassTextField(
                                        value = configMaxRespTokens,
                                        onValueChange = { configMaxRespTokens = it.filter(Char::isDigit).take(4) },
                                        label = "Max Reply Tokens",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                GlassTextField(
                                    value = configBanner,
                                    onValueChange = { configBanner = it.take(160) },
                                    label = "Global Announcement Banner",
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GlassTextField(
                                    value = configMinVersion,
                                    onValueChange = { configMinVersion = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                                    label = "Min Supported App Version (e.g. 1.0.0)",
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_min_version_input")
                                )
                                AdminSettingToggle("AI Doubt Solver Enabled", "Controls student AI doubt queries only", flagAiDoubts) { flagAiDoubts = it }
                                AdminSettingToggle("AI Test Lab Enabled", "Controls student AI MCQ generation only", flagAiTests) { flagAiTests = it }
                                AdminSettingToggle("Allow New Registrations", "Controls new student signups", flagAllowReg) { flagAllowReg = it }
                                AdminSettingToggle("Require Admin Approval", "Recommended ON for controlled access", flagManualApproval) { flagManualApproval = it }
                                AdminSettingToggle("Notifications Enabled", "Enables announcements & status alerts", flagNotifications) { flagNotifications = it }
                                AdminSettingToggle("Maintenance Mode", "Pauses student access while Admin console stays active", configMaintenance, AmberGlow) { configMaintenance = it }

                                GlassButton(
                                    onClick = {
                                        val doubts = configMaxDoubts.toIntOrNull()?.coerceIn(1, 200)
                                            ?: appConfig.maxDailyAiDoubts.toInt()
                                        val tests = configMaxTests.toIntOrNull()?.coerceIn(1, 50)
                                            ?: appConfig.maxDailyAiTests.toInt()
                                        val reqChars = configMaxReqChars.toIntOrNull()?.coerceIn(100, 4000)
                                            ?: appConfig.maxAiRequestChars.toInt()
                                        val respTokens = configMaxRespTokens.toIntOrNull()?.coerceIn(256, 4096)
                                            ?: appConfig.maxAiResponseTokens.toInt()
                                        val safeMinVer = com.example.data.model.AppVersionUtils.normalizeVersion(configMinVersion)
                                        val flags = mapOf(
                                            AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED to flagAiDoubts,
                                            AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED to flagAiTests,
                                            AdminFeatureFlags.ALLOW_NEW_REGISTRATIONS to flagAllowReg,
                                            AdminFeatureFlags.REQUIRE_MANUAL_APPROVAL to flagManualApproval,
                                            AdminFeatureFlags.NOTIFICATIONS_ENABLED to flagNotifications
                                        )
                                        onSaveAppConfig(doubts, tests, configBanner.trim(), configMaintenance, flags, reqChars, respTokens, safeMinVer)
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("save_system_config_button")
                                ) {
                                    Text("Save System Config")
                                }
                                GlassSecondaryButton(
                                    onClick = {
                                        val backupText = buildString {
                                            appendLine("NeetPulse System Snapshot (v$syllabusVersion)")
                                            appendLine("Users loaded: ${users.size} (Pending: ${users.count { it.approvalStatus == "pending" }}, Approved: ${users.count { it.approvalStatus == "approved" }})")
                                            appendLine("Active syllabus topics: ${syllabusTopics.count { it.isActive }}")
                                            appendLine("Curated tests: ${curatedTests.size} (Published: ${curatedTests.count { it.published }})")
                                            appendLine("AI limits: ${appConfig.maxDailyAiDoubts} doubts/day, ${appConfig.maxDailyAiTests} tests/day")
                                            appendLine("Maintenance mode: ${appConfig.maintenanceMode}")
                                            val totalAiCalls = usageSnapshot.aiDoubtCalls + usageSnapshot.aiTestCalls + usageSnapshot.aiTipCalls
                                            appendLine("Session telemetry: reads=${usageSnapshot.firestoreReads}, writes=${usageSnapshot.firestoreWrites}, ai=$totalAiCalls, errors=${usageSnapshot.errorCount}")
                                        }
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "NeetPulse Admin System Snapshot")
                                            putExtra(Intent.EXTRA_TEXT, backupText)
                                        }
                                        context.startActivity(Intent.createChooser(send, "Export System Snapshot"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export Backup Summary")
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Immutable Activity Logs (${adminLogs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                            GlassIconAction(onClick = onLoadAdminLogs, accentColor = ElectricCyan) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh audit logs", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (adminLogs.isEmpty()) {
                        item {
                            GlassCard(level = GlassLevel.SUBTLE) {
                                Text("No admin audit logs recorded yet.", style = MaterialTheme.typography.bodyMedium, color = CoolGrey)
                            }
                        }
                    } else {
                        items(adminLogs, key = { it.id.ifBlank { "${it.action}_${it.targetId}_${it.summary}" } }) { log ->
                            val formattedTime = remember(log.createdAt) {
                                val ms = log.createdAt?.toDate()?.time ?: 0L
                                if (ms <= 0L) "Just now"
                                else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(ms))
                            }
                            GlassCard(
                                level = GlassLevel.SECONDARY,
                                accentColor = ElectricCyan,
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassBadge(text = log.action.ifBlank { "ADMIN_ACTION" }, accentColor = ElectricCyan)
                                    Text(text = formattedTime, style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = log.summary, style = MaterialTheme.typography.bodyMedium, color = SoftWhite)
                                Spacer(modifier = Modifier.height(2.dp))
                                val typeSuffix = if (log.affectedRecordType.isNotBlank()) " • Type: ${log.affectedRecordType}" else ""
                                Text(
                                    text = "Target: ${log.targetId}$typeSuffix",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolGrey,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                6 -> {
                    item {
                        AdminAiUsageDashboardCard(
                            appConfig = appConfig,
                            usageSnapshot = usageSnapshot,
                            onOpenSettings = { selectedSection = 5 }
                        )
                    }
                }
            }
        }
    }

    monitoredStudent?.let { st ->
        StudentMonitoringDialog(
            student = st,
            snapshot = studentMonitoring,
            isLoading = monitoringBusy,
            onDismiss = {
                monitoredStudent = null
                onClearStudentMonitoring()
            }
        )
    }

    assignTargetStudent?.let { student ->
        AssignStudentTaskDialog(
            student = student,
            onDismiss = { assignTargetStudent = null },
            onAssign = { title, subj, ch, dateKey, slot, mins, prio ->
                onAssignTaskToStudent(student.userId, title, subj, ch, dateKey, slot, mins, prio)
            }
        )
    }

    if (showBulkAssignDialog) {
        val pickedStudents = users.filter { it.userId in bulkSelectedStudentUids }
        BulkAssignTaskDialog(
            selectedStudents = pickedStudents,
            onDismiss = { showBulkAssignDialog = false },
            onAssign = { uids, title, subj, ch, dateKey, slot, mins, prio ->
                onAssignTaskToMultipleStudents(uids, title, subj, ch, dateKey, slot, mins, prio)
                bulkSelectedStudentUids.clear()
            }
        )
    }

    if (showCreateTemplateDialog) {
        CreateStudyTemplateDialog(
            onDismiss = { showCreateTemplateDialog = false },
            onSave = onSaveCustomTemplate
        )
    }

    if (showCreateTestDialog) {
        CuratedTestBuilderDialog(
            adminDraftState = adminDraftState,
            isOnline = isOnline,
            onGenerateAiDraft = onGenerateAiDraft,
            onClearDraft = onClearAiDraft,
            onDismiss = {
                showCreateTestDialog = false
                editingCuratedTest = null
            },
            onSaveTest = onSaveCuratedTest,
            existingTest = editingCuratedTest
        )
    }
}

@Composable
private fun AdminSettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    trackColor: Color = ElectricCyan,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = CoolGrey)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = trackColor.copy(alpha = 0.75f),
                uncheckedThumbColor = CoolGrey,
                uncheckedTrackColor = GlassInputFill,
                uncheckedBorderColor = GlassBorderWhite
            )
        )
    }
}
