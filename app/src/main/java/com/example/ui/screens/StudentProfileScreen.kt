package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.AppConfigDto
import com.example.data.model.AuthValidation
import com.example.data.model.StudentNotificationPrefs
import com.example.data.model.UserProfileDto
import com.example.firebase.UsageSnapshot
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassInputFill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftTurquoise
import com.example.ui.theme.SoftWhite
import com.example.ui.viewmodel.StudyDashboardMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentProfileScreen(
    profile: UserProfileDto,
    metrics: StudyDashboardMetrics,
    isOnline: Boolean,
    todayAiUsage: Pair<Int, Int>,
    syllabusVersion: Long,
    lastSyncMs: Long,
    appConfig: AppConfigDto,
    pendingSyncCount: Int,
    usageSnapshot: UsageSnapshot,
    notifPrefs: StudentNotificationPrefs,
    onSavePreferences: (String, Long, Long) -> Unit,
    onUpdateNotifPrefs: (StudentNotificationPrefs) -> Unit,
    onSyncCloud: () -> Unit,
    onOpenNotifications: () -> Unit,
    onExportData: () -> Unit = {},
    onSignOut: () -> Unit
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var targetYear by remember(profile.targetYear) { mutableStateOf(profile.targetYear.toString()) }
    var dailyGoal by remember(profile.dailyGoalMinutes) { mutableStateOf(profile.dailyGoalMinutes.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val registeredDate = remember(profile.createdAt) {
        val dt = profile.createdAt?.toDate()
        if (dt == null) "Active account"
        else SimpleDateFormat("MMM d, yyyy", Locale.US).format(dt)
    }
    val formattedSync = remember(lastSyncMs) {
        if (lastSyncMs <= 0L) "Local cache active"
        else SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(lastSyncMs))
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
                Text(
                    text = "Profile & Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            }

            // Student Identity Header Card
            item {
                GlassCard(
                    level = GlassLevel.HERO,
                    accentColor = ElectricCyan,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan.copy(alpha = 0.22f))
                                .border(1.5.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = "Student avatar",
                                tint = ElectricCyan,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftWhite
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GlassBadge(
                                    text = profile.approvalStatus.uppercase(Locale.US),
                                    accentColor = if (profile.approvalStatus == "approved") EmeraldGlow else AmberGlow
                                )
                                GlassBadge(
                                    text = profile.role.uppercase(Locale.US),
                                    accentColor = ElectricCyan
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Registered: $registeredDate • Target NEET ${profile.targetYear}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                    Text(
                        text = "Role and approval status are protected and managed solely by your administrator.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                }
            }

            // Study Progress Overview
            item {
                GlassCard(level = GlassLevel.PRIMARY, accentColor = EmeraldGlow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Study Progress Overview",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassBadge(
                            text = "${metrics.overallProgressPercent}% Complete",
                            accentColor = EmeraldGlow
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassProgressBar(
                        progress = metrics.overallProgressPercent / 100f,
                        height = 8.dp,
                        gradientColors = listOf(ElectricCyan, SoftTurquoise, EmeraldGlow)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${metrics.completedTopicsCount}/${metrics.totalTopicsCount} topics • ${metrics.currentStreakDays}-day streak • ${metrics.todayMinutes}m studied today",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                }
            }

            // Editable Permitted Profile Details
            item {
                GlassCard(level = GlassLevel.PRIMARY, accentColor = ElectricCyan) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Edit Permitted Profile Details",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassTextField(
                            value = displayName,
                            onValueChange = {
                                displayName = it.take(80)
                                validationError = null
                            },
                            label = "Full Name",
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTextField(
                                value = targetYear,
                                onValueChange = {
                                    targetYear = it.filter { ch -> ch.isDigit() }.take(4)
                                    validationError = null
                                },
                                label = "Target NEET Year",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            GlassTextField(
                                value = dailyGoal,
                                onValueChange = {
                                    dailyGoal = it.filter { ch -> ch.isDigit() }.take(3)
                                    validationError = null
                                },
                                label = "Daily Goal (min)",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralAccent
                            )
                        }
                        GlassButton(
                            onClick = {
                                val nameErr = AuthValidation.validateFullName(displayName)
                                val (yearVal, yearErr) = AuthValidation.validateTargetYear(targetYear)
                                val (goalVal, goalErr) = AuthValidation.validateDailyGoal(dailyGoal)
                                when {
                                    nameErr != null -> validationError = nameErr
                                    yearErr != null || yearVal == null -> validationError = yearErr
                                    goalErr != null || goalVal == null -> validationError = goalErr
                                    else -> {
                                        validationError = null
                                        onSavePreferences(
                                            AuthValidation.normalizeName(displayName),
                                            yearVal,
                                            goalVal
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_button")
                        ) {
                            Text("Save Profile Changes")
                        }
                    }
                }
            }

            // Notification Preferences
            item {
                GlassCard(level = GlassLevel.PRIMARY, accentColor = AquaGlowColor) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Notification Preferences",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            GlassSecondaryButton(onClick = onOpenNotifications) {
                                Text("Inbox")
                            }
                        }
                        ProfileToggleRow(
                            label = "Admin Announcements",
                            checked = notifPrefs.adminAnnouncements,
                            onCheckedChange = {
                                onUpdateNotifPrefs(notifPrefs.copy(adminAnnouncements = it))
                            }
                        )
                        ProfileToggleRow(
                            label = "Test Announcements",
                            checked = notifPrefs.testAnnouncements,
                            onCheckedChange = {
                                onUpdateNotifPrefs(notifPrefs.copy(testAnnouncements = it))
                            }
                        )
                        ProfileToggleRow(
                            label = "Study Plan Reminders",
                            checked = notifPrefs.studyReminders,
                            onCheckedChange = {
                                onUpdateNotifPrefs(notifPrefs.copy(studyReminders = it))
                            }
                        )
                    }
                }
            }

            // Account & Sync Info + Password Recovery + Sign Out
            item {
                GlassCard(level = GlassLevel.SECONDARY, accentColor = ElectricCyan) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Account & Cloud Sync",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Network: ${if (isOnline) "Online" else "Offline"} • Catalog v$syllabusVersion • Last sync: $formattedSync",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                        Text(
                            text = "Today's AI Quota: ${todayAiUsage.first}/${appConfig.maxDailyAiDoubts} doubts • ${todayAiUsage.second}/${appConfig.maxDailyAiTests} tests",
                            style = MaterialTheme.typography.bodySmall,
                            color = CoolGrey
                        )
                        if (pendingSyncCount > 0) {
                            Text(
                                text = "$pendingSyncCount local update(s) queued to sync when online.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow
                            )
                        }
                        Text(
                            text = "Session ops: ${usageSnapshot.firestoreReads} reads • ${usageSnapshot.firestoreWrites} writes",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGrey
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassSecondaryButton(
                                onClick = onSyncCloud,
                                enabled = isOnline,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Cloud")
                            }
                            GlassSecondaryButton(
                                onClick = { showRecoveryDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Password Help")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassSecondaryButton(
                                onClick = onExportData,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_export_data_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export Data")
                            }
                            GlassSecondaryButton(
                                onClick = { showPrivacyDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_privacy_button")
                            ) {
                                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Privacy Info")
                            }
                        }
                        GlassSecondaryButton(
                            onClick = onSignOut,
                            accentColor = CoralAccent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_sign_out_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = CoralAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.sign_out), color = CoralAccent)
                        }
                        Text(
                            text = "NeetPulse v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Min supported v${appConfig.minimumSupportedVersion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGrey
                        )
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        GlassDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = stringResource(R.string.auth_recovery_title),
            confirmButton = {
                GlassButton(onClick = { showRecoveryDialog = false }) {
                    Text("Got It")
                }
            }
        ) {
            Text(
                text = "Your account signs in securely through Google. To change or reset your password, update it inside your Google Account security settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite
            )
            Text(
                text = stringResource(R.string.auth_recovery_privacy_notice),
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }
    }

    if (showPrivacyDialog) {
        GlassDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = "Privacy & Data Summary",
            confirmButton = {
                GlassButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close")
                }
            }
        ) {
            Text(
                text = "Your study data (syllabus progress, schedule tasks, study logs, and test attempts) is strictly isolated to your Google-authenticated account and never shared with other students.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftWhite
            )
            Text(
                text = "• No passwords are stored by NeetPulse.\n• No ads or third-party trackers.\n• Admin AI monitoring tracks counts, tokens, and status only — never your private doubt text.\n• Use Export Data to keep a portable JSON backup anytime.\n• Contact your administrator to request full account deletion.",
                style = MaterialTheme.typography.bodySmall,
                color = CoolGrey
            )
        }
    }
}

private val AquaGlowColor = com.example.ui.theme.AquaGlow

@Composable
private fun ProfileToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassSurface(
        level = GlassLevel.SUBTLE,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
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
}
