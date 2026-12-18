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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.ScheduleTaskEntity
import com.example.data.model.StudyTemplateItem
import com.example.data.repository.StudyRepository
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
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.TealLuminous
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun PlannerScreen(
    tasks: List<ScheduleTaskEntity>,
    templates: List<StudyTemplateItem>,
    onSaveTask: (String?, String, String, String, String, String, Int, String) -> Unit,
    onToggleTask: (ScheduleTaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onLoadTemplates: () -> Unit,
    onImportTemplate: (StudyTemplateItem, String) -> Unit
) {
    val upcomingDays = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelSdf = SimpleDateFormat("EEE d", Locale.US)
        val cal = Calendar.getInstance()
        (0..6).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val key = sdf.format(c.time)
            val label = when (offset) {
                0 -> "Today"
                1 -> "Tomorrow"
                else -> labelSdf.format(c.time)
            }
            key to label
        }
    }

    var selectedDateKey by remember { mutableStateOf(StudyRepository.todayDateKey()) }
    var showAllUpcoming by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf("all") } // all | pending | completed
    var editingTask by remember { mutableStateOf<ScheduleTaskEntity?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }

    val visibleTasks = remember(tasks, selectedDateKey, showAllUpcoming, statusFilter) {
        val byDate = if (showAllUpcoming) tasks else tasks.filter { it.dateKey == selectedDateKey }
        when (statusFilter) {
            "pending" -> byDate.filter { !it.completed }
            "completed" -> byDate.filter { it.completed }
            else -> byDate
        }
    }

    val totalPlannedMins = visibleTasks.sumOf { it.durationMinutes }
    val completedCount = visibleTasks.count { it.completed }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Study Plan",
                                style = MaterialTheme.typography.headlineMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manual schedule • Separate from Study Tracking",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoolGrey
                            )
                        }
                        GlassSecondaryButton(
                            onClick = {
                                onLoadTemplates()
                                showTemplatesDialog = true
                            },
                            modifier = Modifier.testTag("open_templates_button")
                        ) {
                            Icon(
                                Icons.Rounded.Download,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Templates")
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassChip(
                            selected = showAllUpcoming,
                            onClick = { showAllUpcoming = true },
                            label = "All (${tasks.size})"
                        )
                        upcomingDays.forEach { (key, label) ->
                            GlassChip(
                                selected = !showAllUpcoming && selectedDateKey == key,
                                onClick = {
                                    showAllUpcoming = false
                                    selectedDateKey = key
                                },
                                label = label
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "All Status", "pending" to "Pending", "completed" to "Done").forEach { (key, label) ->
                            GlassChip(
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                                label = label,
                                accentColor = if (key == "completed") EmeraldGlow else ElectricCyan
                            )
                        }
                    }
                }

                item {
                    GlassCard(
                        level = GlassLevel.HERO,
                        accentColor = ElectricCyan,
                        contentPadding = PaddingValues(14.dp)
                    ) {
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
                                        .border(1.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = ElectricCyan
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (showAllUpcoming) "All Scheduled Tasks" else "Schedule for $selectedDateKey",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$completedCount/${visibleTasks.size} completed • $totalPlannedMins min planned",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                            }
                        }
                    }
                }

                if (visibleTasks.isEmpty()) {
                    item {
                        GlassCard(
                            level = GlassLevel.SUBTLE,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No study tasks scheduled",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + to add a Physics, Chemistry, Biology, or Revision block, or import a recommended template.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoolGrey
                            )
                        }
                    }
                } else {
                    items(visibleTasks, key = { it.taskId }) { task ->
                        val colors = subjectColors(task.subject)
                        GlassCard(
                            level = if (task.completed) GlassLevel.SUBTLE else GlassLevel.PRIMARY,
                            accentColor = colors.accent,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            onClick = { onToggleTask(task) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleTask(task) },
                                    modifier = Modifier.testTag("planner_toggle_${task.taskId}")
                                ) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = "Toggle completion",
                                        tint = if (task.completed) EmeraldGlow else CoolGrey
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        GlassBadge(
                                            text = task.subject,
                                            accentColor = colors.accent,
                                            containerColor = colors.container
                                        )
                                        GlassBadge(
                                            text = task.priority,
                                            accentColor = CoolGrey
                                        )
                                        if (task.assignedByAdmin) {
                                            GlassBadge(
                                                text = "Mentor Assigned",
                                                accentColor = SubtleViolet
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (task.completed) CoolGrey else PureWhite,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    val meta = buildString {
                                        append(task.dateKey)
                                        if (task.timeSlot.isNotBlank()) append(" • ${task.timeSlot}")
                                        append(" • ${task.durationMinutes} min")
                                        if (task.chapterName.isNotBlank()) append(" • ${task.chapterName}")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CoolGrey
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingTask = task
                                        showTaskDialog = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit task",
                                        tint = ElectricCyan
                                    )
                                }
                                IconButton(onClick = { onDeleteTask(task.taskId) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete task",
                                        tint = CoralAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Luminous Glass Floating Action Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .size(58.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.65f),
                            AquaGlow.copy(alpha = 0.55f),
                            TealLuminous.copy(alpha = 0.55f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            PureWhite.copy(alpha = 0.65f),
                            ElectricCyan.copy(alpha = 0.85f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable {
                    editingTask = null
                    showTaskDialog = true
                }
                .testTag("add_task_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = "Add study task",
                tint = PureWhite,
                modifier = Modifier.size(26.dp)
            )
        }
    }

    if (showTaskDialog) {
        AddEditTaskDialog(
            existing = editingTask,
            defaultDateKey = selectedDateKey,
            onDismiss = { showTaskDialog = false },
            onSave = { title, subject, chapter, dateKey, timeSlot, duration, priority ->
                onSaveTask(
                    editingTask?.taskId,
                    title,
                    subject,
                    chapter,
                    dateKey,
                    timeSlot,
                    duration,
                    priority
                )
                showTaskDialog = false
            }
        )
    }

    if (showTemplatesDialog) {
        GlassDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = "Recommended Study Templates",
            confirmButton = {
                GlassSecondaryButton(onClick = { showTemplatesDialog = false }) {
                    Text("Close")
                }
            }
        ) {
            Text(
                text = "Import into $selectedDateKey:",
                style = MaterialTheme.typography.labelMedium,
                color = ElectricCyan
            )
            templates.forEach { tpl ->
                GlassCard(
                    level = GlassLevel.SECONDARY,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = tpl.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tpl.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassButton(
                        onClick = {
                            onImportTemplate(tpl, selectedDateKey)
                            showTemplatesDialog = false
                        }
                    ) {
                        Text("Import (${tpl.tasks.size} tasks)")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEditTaskDialog(
    existing: ScheduleTaskEntity?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Int, String) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject ?: "Biology") }
    var chapter by remember { mutableStateOf(existing?.chapterName.orEmpty()) }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: defaultDateKey) }
    var timeSlot by remember { mutableStateOf(existing?.timeSlot ?: "06:00 PM") }
    var duration by remember { mutableStateOf((existing?.durationMinutes ?: 60).toString()) }
    var priority by remember { mutableStateOf(existing?.priority ?: "High") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (existing == null) "Add Study Task" else "Edit Study Task",
        confirmButton = {
            GlassButton(
                onClick = {
                    val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
                        dateKey.trim()
                    } else {
                        defaultDateKey
                    }
                    onSave(
                        title,
                        subject,
                        chapter,
                        safeDate,
                        timeSlot,
                        duration.toIntOrNull()?.coerceIn(5, 600) ?: 60,
                        priority
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_task_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            GlassSecondaryButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        GlassTextField(
            value = title,
            onValueChange = { title = it.take(140) },
            label = "Task Title",
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_title_input")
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
                onValueChange = { duration = it.filter { ch -> ch.isDigit() }.take(3) },
                label = "Minutes",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.width(105.dp)
            )
        }
        val quickDates = remember {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            listOf(
                0 to "Today",
                1 to "Tomorrow",
                2 to "+2 Days"
            ).map { (offset, label) ->
                val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                sdf.format(c.time) to label
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickDates.forEach { (key, label) ->
                GlassChip(
                    selected = dateKey == key,
                    onClick = { dateKey = key },
                    label = label
                )
            }
        }
        GlassTextField(
            value = timeSlot,
            onValueChange = { timeSlot = it.take(40) },
            label = "Time Slot (e.g. 07:00 AM)",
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
