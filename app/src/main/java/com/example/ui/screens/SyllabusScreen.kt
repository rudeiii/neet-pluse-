package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.SyllabusTopicEntity
import com.example.data.model.SubjectType
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassChip
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassProgressBar
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTextField
import com.example.ui.components.subjectColors
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftTurquoise

@Composable
fun SyllabusScreen(
    topics: List<SyllabusTopicEntity>,
    syllabusVersion: Long,
    onToggleTopic: (SyllabusTopicEntity) -> Unit,
    onMarkRevised: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onAskDoubtForTopic: (String, String) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(SubjectType.BIOLOGY) }
    var searchQuery by remember { mutableStateOf("") }
    var showPendingOnly by remember { mutableStateOf(false) }
    var showCompletedOnly by remember { mutableStateOf(false) }
    val expandedChapters = remember { mutableStateMapOf<String, Boolean>() }

    val activeTopics = remember(topics) { topics.filter { it.isActive } }

    val filteredTopics = remember(activeTopics, selectedSubject, searchQuery, showPendingOnly, showCompletedOnly) {
        activeTopics.filter { t ->
            t.subjectId == selectedSubject.id &&
                (!showPendingOnly || !t.completed) &&
                (!showCompletedOnly || t.completed) &&
                (searchQuery.isBlank() ||
                    t.title.contains(searchQuery, ignoreCase = true) ||
                    t.chapterName.contains(searchQuery, ignoreCase = true) ||
                    t.subjectName.contains(searchQuery, ignoreCase = true) ||
                    t.unitName.contains(searchQuery, ignoreCase = true))
        }
    }

    val chapters = remember(filteredTopics) {
        filteredTopics
            .groupBy { it.chapterId }
            .values
            .sortedBy { it.first().chapterOrder }
    }

    val subjectAll = remember(activeTopics, selectedSubject) {
        activeTopics.filter { it.subjectId == selectedSubject.id }
    }
    val completedCount = subjectAll.count { it.completed }
    val totalCount = subjectAll.size
    val subjectColors = subjectColors(selectedSubject.label)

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
                    Column {
                        Text(
                            text = "NEET Syllabus",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Official syllabus (Admin-managed) • v$syllabusVersion",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoolGrey
                        )
                    }
                    GlassSecondaryButton(
                        onClick = onCheckUpdates,
                        modifier = Modifier.testTag("check_syllabus_update_button")
                    ) {
                        Icon(
                            Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Check Updates")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).forEach { subj ->
                        val c = subjectColors(subj.label)
                        GlassChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = subj.label,
                            accentColor = c.accent,
                            modifier = Modifier.testTag("syllabus_tab_${subj.id}")
                        )
                    }
                    GlassChip(
                        selected = showPendingOnly,
                        onClick = {
                            showPendingOnly = !showPendingOnly
                            if (showPendingOnly) showCompletedOnly = false
                        },
                        label = "Pending",
                        accentColor = ElectricCyan
                    )
                    GlassChip(
                        selected = showCompletedOnly,
                        onClick = {
                            showCompletedOnly = !showCompletedOnly
                            if (showCompletedOnly) showPendingOnly = false
                        },
                        label = "Completed",
                        accentColor = EmeraldGlow
                    )
                }
            }

            item {
                GlassCard(
                    level = GlassLevel.HERO,
                    accentColor = subjectColors.accent,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedSubject.label} Completion",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                        GlassBadge(
                            text = "$completedCount / $totalCount topics",
                            accentColor = subjectColors.accent,
                            containerColor = subjectColors.container
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val progress = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount
                    GlassProgressBar(
                        progress = progress,
                        height = 8.dp,
                        gradientColors = listOf(subjectColors.accent, SoftTurquoise, EmeraldGlow)
                    )
                }
            }

            item {
                GlassTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search chapter or topic...",
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (chapters.isEmpty()) {
                item {
                    GlassCard(level = GlassLevel.SUBTLE) {
                        Text(
                            text = "No matching topics found. Try clearing your filter or search query.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolGrey
                        )
                    }
                }
            } else {
                items(chapters, key = { it.first().chapterId }) { chapterTopics ->
                    val first = chapterTopics.first()
                    val isExpanded = expandedChapters[first.chapterId] ?: (chapters.size <= 3)
                    val chCompleted = chapterTopics.count { it.completed }
                    val chTotal = chapterTopics.size

                    GlassCard(
                        level = GlassLevel.PRIMARY,
                        accentColor = subjectColors.accent,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedChapters[first.chapterId] = !isExpanded }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = first.unitName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subjectColors.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = first.chapterName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$chCompleted of $chTotal completed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoolGrey
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse chapter" else "Expand chapter",
                                tint = ElectricCyan
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                chapterTopics.forEach { topic ->
                                    GlassSurface(
                                        level = if (topic.completed) GlassLevel.SUBTLE else GlassLevel.SECONDARY,
                                        shape = RoundedCornerShape(14.dp),
                                        accentColor = subjectColors.accent,
                                        onClick = { onToggleTopic(topic) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { onToggleTopic(topic) },
                                                modifier = Modifier.testTag("topic_toggle_${topic.topicId}")
                                            ) {
                                                Icon(
                                                    imageVector = if (topic.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                    contentDescription = "Toggle topic completion",
                                                    tint = if (topic.completed) EmeraldGlow else CoolGrey
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = topic.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (topic.completed) CoolGrey else PureWhite,
                                                    textDecoration = if (topic.completed) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    GlassBadge(
                                                        text = topic.weightage,
                                                        accentColor = subjectColors.accent,
                                                        containerColor = subjectColors.container
                                                    )
                                                    if (topic.revisionCount > 0) {
                                                        Text(
                                                            text = "Rev ×${topic.revisionCount}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ElectricCyan
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(onClick = { onMarkRevised(topic.topicId) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Repeat,
                                                    contentDescription = "Mark revision",
                                                    tint = CoolGrey
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onAskDoubtForTopic(
                                                        selectedSubject.label,
                                                        "Explain key NEET concepts and common traps in ${topic.title} (${topic.chapterName})."
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = "Ask AI about this topic",
                                                    tint = ElectricCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
