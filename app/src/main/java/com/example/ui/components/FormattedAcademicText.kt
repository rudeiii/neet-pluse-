package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

private val BOLD_SEGMENT_REGEX = Regex("\\*\\*(.+?)\\*\\*")
private val NUMBERED_HEADING_REGEX = Regex("^\\s*([1-5])\\.\\s+(Given|Relevant|Formula|Calculation|Final|Short|Direct|Concept|Important|Why|Key|Additional|Step).*", RegexOption.IGNORE_CASE)

/**
 * Pure Jetpack Compose academic text renderer for NEET AI explanations.
 * Formats numbered headings, **bold** emphasis, bullet points, and equation/scientific lines
 * without HTML or WebView rendering.
 */
@Composable
fun FormattedAcademicText(
    rawText: String,
    modifier: Modifier = Modifier,
    textColor: Color = SoftWhite
) {
    val lines = remember(rawText) { rawText.lines() }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        lines.forEach { rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEach

            val isHeading = NUMBERED_HEADING_REGEX.matches(trimmed) ||
                (trimmed.startsWith("###") || trimmed.startsWith("##"))
            val isFormulaLine = !isHeading &&
                trimmed.length <= 120 &&
                trimmed.contains("=") &&
                (trimmed.contains("Δ") || trimmed.contains("√") || trimmed.contains("^") ||
                    trimmed.contains("×") || trimmed.contains("÷") || trimmed.contains("→") ||
                    trimmed.contains("≈") || trimmed.contains("±") || trimmed.contains("²") ||
                    trimmed.contains("³") || trimmed.contains("·") || trimmed.contains("/"))

            when {
                isHeading -> {
                    val clean = trimmed.trimStart('#').trim()
                    Text(
                        text = buildInlineAnnotated(clean, ElectricCyan),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ElectricCyan
                    )
                }
                isFormulaLine -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElectricCyan.copy(alpha = 0.09f))
                            .border(1.dp, AquaGlow.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = trimmed.replace("**", ""),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = PureWhite,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                else -> {
                    val normalized = if (trimmed.startsWith("* ")) "• ${trimmed.drop(2)}" else trimmed
                    Text(
                        text = buildInlineAnnotated(normalized, PureWhite),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
        }
    }
}

private fun buildInlineAnnotated(text: String, boldColor: Color): AnnotatedString =
    buildAnnotatedString {
        var cursor = 0
        BOLD_SEGMENT_REGEX.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = boldColor))
            append(match.groupValues[1])
            pop()
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
