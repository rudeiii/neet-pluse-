package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AiUiState
import com.example.data.model.GeneratedMcq
import com.example.data.model.TemplateTaskItem
import com.example.data.model.TestDifficulty
import com.example.data.model.UserProfileDto
import com.example.data.repository.StudyRepository
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassInputFill
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

@Composable
fun AssignStudentTaskDialog(
    student: UserProfileDto,
    onDismiss: () -> Unit,
    onAssign: (String, String, String, String, String, Int, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Biology") }
    var chapter by remember { mutableStateOf("") }
    var dateKey by remember { mutableStateOf(StudyRepository.todayDateKey()) }
    var timeSlot by remember { mutableStateOf("05:00 PM") }
    var duration by remember { mutableStateOf("60") }
    var priority by remember { mutableStateOf("High") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Assign Task to ${student.displayName}",
        confirmButton = {
            GlassButton(
                onClick = {
                    val safeDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateKey.trim())) {
                        dateKey.trim()
                    } else {
                        StudyRepository.todayDateKey()
                    }
                    onAssign(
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
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_admin_assign_task")
            ) {
                Text("Assign")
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
                .testTag("admin_assign_task_title")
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
                onValueChange = { duration = it.filter { c -> c.isDigit() }.take(3) },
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
fun CreateStudyTemplateDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<TemplateTaskItem>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Mixed") }
    var taskTitle by remember { mutableStateOf("") }
    var taskSubject by remember { mutableStateOf("Biology") }
    var taskMins by remember { mutableStateOf("60") }
    val addedTasks = remember { mutableStateListOf<TemplateTaskItem>() }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Create Study Plan Template",
        confirmButton = {
            GlassButton(
                onClick = {
                    onSave(title, description, subject, addedTasks.toList())
                    onDismiss()
                },
                enabled = title.trim().length >= 2 && addedTasks.isNotEmpty()
            ) {
                Text("Publish Template")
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
            onValueChange = { title = it.take(100) },
            label = "Template Title",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        GlassTextField(
            value = description,
            onValueChange = { description = it.take(250) },
            label = "Description",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Physics", "Chemistry", "Biology", "Mixed").forEach { s ->
                GlassChip(
                    selected = subject == s,
                    onClick = { subject = s },
                    label = s
                )
            }
        }
        Text(
            text = "Tasks in Template (${addedTasks.size})",
            style = MaterialTheme.typography.titleSmall,
            color = PureWhite
        )
        addedTasks.forEachIndexed { idx, t ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${idx + 1}. ${t.title} (${t.subject}, ${t.durationMinutes}m)",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftWhite,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { addedTasks.removeAt(idx) }) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Remove task",
                        tint = CoralAccent
                    )
                }
            }
        }
        GlassTextField(
            value = taskTitle,
            onValueChange = { taskTitle = it.take(140) },
            label = "Add Task Title",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Physics", "Chemistry", "Biology", "Revision").forEach { s ->
                    GlassChip(
                        selected = taskSubject == s,
                        onClick = { taskSubject = s },
                        label = s.take(4)
                    )
                }
            }
            GlassTextField(
                value = taskMins,
                onValueChange = { taskMins = it.filter { c -> c.isDigit() }.take(3) },
                label = "Min",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.width(74.dp)
            )
        }
        GlassSecondaryButton(
            onClick = {
                if (taskTitle.isNotBlank()) {
                    addedTasks.add(
                        TemplateTaskItem(
                            title = taskTitle.trim(),
                            subject = taskSubject,
                            chapterName = "",
                            durationMinutes = taskMins.toIntOrNull()?.coerceIn(5, 600) ?: 60,
                            priority = "High",
                            timeSlot = "06:00 PM"
                        )
                    )
                    taskTitle = ""
                }
            },
            enabled = taskTitle.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Task to Template")
        }
    }
}

@Composable
fun CuratedTestBuilderDialog(
    adminDraftState: AiUiState<List<GeneratedMcq>>,
    isOnline: Boolean,
    onGenerateAiDraft: (String, String, TestDifficulty, Int) -> Unit,
    onClearDraft: () -> Unit,
    onDismiss: () -> Unit,
    onSaveTest: (String?, String, String, String, TestDifficulty, Boolean, List<GeneratedMcq>, Int, Boolean) -> Unit,
    existingTest: com.example.data.model.CuratedTestItem? = null
) {
    var title by remember(existingTest) { mutableStateOf(existingTest?.title.orEmpty()) }
    var subject by remember(existingTest) { mutableStateOf(existingTest?.subject ?: "Biology") }
    var topicFocus by remember(existingTest) { mutableStateOf(existingTest?.topicFocus.orEmpty()) }
    var difficulty by remember(existingTest) { mutableStateOf(existingTest?.difficulty ?: TestDifficulty.MEDIUM) }
    var publishNow by remember(existingTest) { mutableStateOf(existingTest?.published ?: true) }
    var durationText by remember(existingTest) { mutableStateOf((existingTest?.durationMinutes ?: 30).toString()) }
    var negativeMarking by remember(existingTest) { mutableStateOf(existingTest?.negativeMarking ?: true) }

    val questions = remember(existingTest) {
        mutableStateListOf<GeneratedMcq>().apply {
            if (existingTest != null) addAll(existingTest.questions)
        }
    }
    var manualQText by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }

    LaunchedEffect(adminDraftState) {
        if (adminDraftState is AiUiState.Success) {
            questions.clear()
            questions.addAll(adminDraftState.data)
            if (title.isBlank()) {
                title = "${topicFocus.ifBlank { subject }} Official Mock"
            }
            onClearDraft()
        }
    }

    val isDrafting = adminDraftState is AiUiState.Loading

    GlassDialog(
        onDismissRequest = onDismiss,
        title = if (existingTest == null) "Create Curated Mock Test" else "Edit Curated Mock Test",
        confirmButton = {
            GlassButton(
                onClick = {
                    val safeDuration = durationText.toIntOrNull()?.coerceIn(5, 240) ?: 30
                    onSaveTest(
                        existingTest?.testId,
                        title,
                        subject,
                        topicFocus.ifBlank { subject },
                        difficulty,
                        publishNow,
                        questions.toList(),
                        safeDuration,
                        negativeMarking
                    )
                    onDismiss()
                },
                enabled = title.trim().length >= 2 && questions.isNotEmpty(),
                modifier = Modifier.testTag("save_curated_test_button")
            ) {
                Text(if (publishNow) "Publish Test" else "Save Draft")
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
            onValueChange = { title = it.take(120) },
            label = "Test Title",
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("curated_test_title_input")
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Physics", "Chemistry", "Biology", "Mixed NEET").forEach { s ->
                GlassChip(
                    selected = subject == s,
                    onClick = { subject = s },
                    label = s
                )
            }
        }
        GlassTextField(
            value = topicFocus,
            onValueChange = { topicFocus = it.take(120) },
            label = "Topic / Chapter Focus",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassTextField(
                value = durationText,
                onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                label = "Duration (min)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.End) {
                Text("Neg. Marking (-1)", style = MaterialTheme.typography.labelSmall, color = SoftWhite)
                Switch(
                    checked = negativeMarking,
                    onCheckedChange = { negativeMarking = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = PureWhite,
                        checkedTrackColor = ElectricCyan.copy(alpha = 0.75f),
                        uncheckedThumbColor = CoolGrey,
                        uncheckedTrackColor = GlassInputFill,
                        uncheckedBorderColor = GlassBorderWhite
                    )
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TestDifficulty.entries.forEach { d ->
                GlassChip(
                    selected = difficulty == d,
                    onClick = { difficulty = d },
                    label = d.label
                )
            }
        }

        GlassButton(
            onClick = {
                onGenerateAiDraft(subject, topicFocus, difficulty, 5)
            },
            enabled = isOnline && !isDrafting,
            isLoading = isDrafting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isDrafting) {
                Text("Drafting 5 MCQs with AI...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Draft 5 Questions to Review")
            }
        }

        if (adminDraftState is AiUiState.Error) {
            Text(
                text = adminDraftState.message,
                style = MaterialTheme.typography.bodySmall,
                color = CoralAccent
            )
        }

        val flaggedCount = questions.count { it.needsReview }
        Text(
            text = "Questions in Test (${questions.size})" + if (flaggedCount > 0) " • $flaggedCount flagged for review" else "",
            style = MaterialTheme.typography.titleSmall,
            color = if (flaggedCount > 0) com.example.ui.theme.AmberGlow else PureWhite,
            fontWeight = FontWeight.Bold
        )
        if (flaggedCount > 0) {
            Text(
                text = "AI-drafted items flagged below should be verified for clarity and NCERT accuracy before publishing.",
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.AmberGlow
            )
        }
        questions.forEachIndexed { idx, q ->
            GlassCard(
                level = GlassLevel.SECONDARY,
                accentColor = if (q.needsReview) com.example.ui.theme.AmberGlow else ElectricCyan,
                contentPadding = PaddingValues(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Q${idx + 1}. ${q.questionText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Answer: ${listOf("A", "B", "C", "D").getOrElse(q.correctOptionIndex) { "A" }} • ${q.topicTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        if (q.needsReview && q.reviewFlagReason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            GlassBadge(
                                text = "REVIEW: ${q.reviewFlagReason}",
                                accentColor = com.example.ui.theme.AmberGlow
                            )
                        }
                    }
                    IconButton(onClick = { questions.removeAt(idx) }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove question",
                            tint = CoralAccent
                        )
                    }
                }
            }
        }

        Text(
            text = "Or Add Question Manually",
            style = MaterialTheme.typography.labelLarge,
            color = ElectricCyan
        )
        GlassTextField(
            value = manualQText,
            onValueChange = { manualQText = it },
            label = "Question Text",
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassTextField(
                value = optA,
                onValueChange = { optA = it },
                label = "Option A",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = optB,
                onValueChange = { optB = it },
                label = "Option B",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassTextField(
                value = optC,
                onValueChange = { optC = it },
                label = "Option C",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            GlassTextField(
                value = optD,
                onValueChange = { optD = it },
                label = "Option D",
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Correct:",
                style = MaterialTheme.typography.labelMedium,
                color = CoolGrey
            )
            listOf("A", "B", "C", "D").forEachIndexed { idx, label ->
                GlassChip(
                    selected = correctIdx == idx,
                    onClick = { correctIdx = idx },
                    label = label
                )
            }
        }
        GlassTextField(
            value = explanation,
            onValueChange = { explanation = it },
            label = "NCERT Explanation",
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        GlassSecondaryButton(
            onClick = {
                questions.add(
                    GeneratedMcq(
                        questionNumber = questions.size + 1,
                        questionText = manualQText.trim(),
                        options = listOf(optA.trim(), optB.trim(), optC.trim(), optD.trim()),
                        correctOptionIndex = correctIdx,
                        explanation = explanation.trim().ifBlank { "Refer to NCERT." },
                        topicTag = topicFocus.ifBlank { subject }
                    )
                )
                manualQText = ""
                optA = ""
                optB = ""
                optC = ""
                optD = ""
                explanation = ""
            },
            enabled = manualQText.isNotBlank() && optA.isNotBlank() && optB.isNotBlank() && optC.isNotBlank() && optD.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Manual Question")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Publish to students immediately",
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite
            )
            Switch(
                checked = publishNow,
                onCheckedChange = { publishNow = it },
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
