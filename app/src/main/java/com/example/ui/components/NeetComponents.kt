package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SubjectType
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.BiologyAccent
import com.example.ui.theme.BiologyContainer
import com.example.ui.theme.ChemistryAccent
import com.example.ui.theme.ChemistryContainer
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PhysicsAccent
import com.example.ui.theme.PhysicsContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RevisionAccent
import com.example.ui.theme.RevisionContainer
import com.example.ui.theme.SoftTurquoise
import com.example.ui.viewmodel.FocusTimerState
import java.util.Locale

data class SubjectColors(
    val accent: Color,
    val container: Color
)

@Composable
fun subjectColors(subject: String): SubjectColors = when {
    subject.equals("Physics", ignoreCase = true) -> SubjectColors(PhysicsAccent, PhysicsContainer)
    subject.equals("Chemistry", ignoreCase = true) -> SubjectColors(ChemistryAccent, ChemistryContainer)
    subject.equals("Biology", ignoreCase = true) -> SubjectColors(BiologyAccent, BiologyContainer)
    subject.equals("Revision", ignoreCase = true) -> SubjectColors(RevisionAccent, RevisionContainer)
    else -> SubjectColors(ElectricCyan, ElectricCyan.copy(alpha = 0.16f))
}

@Composable
fun CircularMasteryRing(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    strokeWidth: Dp = 9.dp,
    activeColor: Color = ElectricCyan,
    trackColor: Color = Color.White.copy(alpha = 0.14f)
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "mastery_ring"
    )
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(activeColor, SoftTurquoise, AquaGlow, activeColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = stroke
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite
        )
    }
}

@Composable
fun WeeklyStudyBarChart(
    dayMinutes: List<Pair<String, Int>>,
    dailyGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val maxMins = maxOf(
        dailyGoalMinutes,
        dayMinutes.maxOfOrNull { it.second } ?: 60,
        60
    )
    val trackColor = Color.White.copy(alpha = 0.08f)
    val goalLineColor = AmberGlow.copy(alpha = 0.72f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(114.dp)
        ) {
            if (dayMinutes.isEmpty()) return@Canvas
            val barCount = dayMinutes.size
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.46f).coerceAtMost(28.dp.toPx())
            val goalRatio = (dailyGoalMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.05f, 1f)
            val goalY = size.height * (1f - goalRatio)

            drawLine(
                color = goalLineColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 1.5.dp.toPx()
            )

            dayMinutes.forEachIndexed { idx, (_, mins) ->
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(left, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                )
                val ratio = (mins.toFloat() / maxMins.toFloat()).coerceIn(0f, 1f)
                if (ratio > 0f) {
                    val barHeight = (size.height * ratio).coerceAtLeast(6.dp.toPx())
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ElectricCyan, AquaGlow, SoftTurquoise)
                        ),
                        topLeft = Offset(left, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            dayMinutes.forEach { (dayLabel, mins) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoolGrey
                    )
                    Text(
                        text = "${mins}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mins > 0) ElectricCyan else CoolGrey.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}

@Composable
fun FocusTimerCard(
    timerState: FocusTimerState,
    onSelectSubject: (SubjectType) -> Unit,
    onToggleRun: () -> Unit,
    onSaveSession: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mins = timerState.elapsedSeconds / 60
    val secs = timerState.elapsedSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        level = GlassLevel.PRIMARY,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = ElectricCyan
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Focus Study Timer",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }
            GlassSurface(
                level = if (timerState.isRunning) GlassLevel.HIGHLIGHTED else GlassLevel.SECONDARY,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).forEach { subj ->
                GlassChip(
                    selected = timerState.subject == subj,
                    onClick = { onSelectSubject(subj) },
                    label = subj.label,
                    accentColor = subjectColors(subj.label).accent
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassButton(
                onClick = onToggleRun,
                modifier = Modifier
                    .weight(1f)
                    .testTag("focus_timer_toggle_button")
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (timerState.isRunning) "Pause" else "Start Focus", fontWeight = FontWeight.SemiBold)
            }

            if (timerState.elapsedSeconds > 0) {
                GlassSecondaryButton(
                    onClick = onSaveSession,
                    modifier = Modifier.testTag("save_timer_session_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log")
                }
                GlassIconAction(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = CoolGrey)
                }
            }
        }
    }
}

@Composable
fun LogStudySessionDialog(
    onDismiss: () -> Unit,
    onSave: (SubjectType, Int, Int, String) -> Unit
) {
    var selectedSubject by remember { mutableStateOf(SubjectType.BIOLOGY) }
    var minutesInput by remember { mutableStateOf("45") }
    var questionsInput by remember { mutableStateOf("20") }
    var notesInput by remember { mutableStateOf("") }

    GlassDialog(
        onDismissRequest = onDismiss,
        title = "Log Study Session",
        confirmButton = {
            GlassButton(
                onClick = {
                    val mins = minutesInput.toIntOrNull()?.coerceIn(1, 720) ?: 30
                    val qs = questionsInput.toIntOrNull()?.coerceIn(0, 500) ?: 0
                    onSave(selectedSubject, mins, qs, notesInput)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_log_study_button")
            ) {
                Text("Save Log", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = CoolGrey) }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(SubjectType.PHYSICS, SubjectType.CHEMISTRY, SubjectType.BIOLOGY).forEach { subj ->
                GlassChip(
                    selected = selectedSubject == subj,
                    onClick = { selectedSubject = subj },
                    label = subj.label,
                    accentColor = subjectColors(subj.label).accent
                )
            }
        }
        GlassTextField(
            value = minutesInput,
            onValueChange = { minutesInput = it.filter { ch -> ch.isDigit() }.take(3) },
            label = "Minutes Studied",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        GlassTextField(
            value = questionsInput,
            onValueChange = { questionsInput = it.filter { ch -> ch.isDigit() }.take(3) },
            label = "Questions Solved",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        GlassTextField(
            value = notesInput,
            onValueChange = { notesInput = it.take(200) },
            label = "Chapter / Notes (optional)",
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

