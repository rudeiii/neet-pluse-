package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminFeatureFlags
import com.example.data.model.AppConfigDto
import com.example.firebase.UsageSnapshot
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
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
fun AdminAiUsageDashboardCard(
    appConfig: AppConfigDto,
    usageSnapshot: UsageSnapshot,
    onOpenSettings: () -> Unit
) {
    val totalRequests = usageSnapshot.aiDoubtCalls +
        usageSnapshot.aiTestCalls +
        usageSnapshot.aiTipCalls +
        usageSnapshot.aiExplanationCalls
    val totalTracked = usageSnapshot.aiSuccessCount + usageSnapshot.aiFailureCount
    val successRate = if (totalTracked == 0) 1f else usageSnapshot.aiSuccessCount.toFloat() / totalTracked.toFloat()
    val costFormatted = String.format(Locale.US, "$%.4f", usageSnapshot.estimatedCostUsd)
    val aiDoubtOn = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_DOUBT_SOLVER_ENABLED)
    val aiTestOn = AdminFeatureFlags.isEnabled(appConfig, AdminFeatureFlags.AI_TEST_GENERATOR_ENABLED)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Privacy & Policy Banner
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "AI Usage & Cost Control",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
                GlassBadge(
                    text = if (appConfig.maintenanceMode) "PAUSED" else "ACTIVE",
                    accentColor = if (appConfig.maintenanceMode) AmberGlow else EmeraldGlow
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Doubt Solver: ${if (aiDoubtOn) "ON" else "OFF"} • AI Tests: ${if (aiTestOn) "ON" else "OFF"} • Limits: ${appConfig.maxDailyAiDoubts}/d doubts, ${appConfig.maxDailyAiTests}/d tests",
                style = MaterialTheme.typography.bodySmall,
                color = SoftWhite
            )
            Text(
                text = "Payload guards: max ${appConfig.maxAiRequestChars} chars input • max ${appConfig.maxAiResponseTokens} tokens output",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = EmeraldGlow,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Privacy-safe: metadata only. Private student conversations are never exposed here.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
            }
        }

        // Request Counters Grid
        GlassCard(
            level = GlassLevel.PRIMARY,
            accentColor = AquaGlow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Request Volume Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AiMetricTile("Total", totalRequests.toString(), ElectricCyan, Modifier.weight(1f))
                    AiMetricTile("Doubts", usageSnapshot.aiDoubtCalls.toString(), AquaGlow, Modifier.weight(1f))
                    AiMetricTile("Tests", usageSnapshot.aiTestCalls.toString(), AmberGlow, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AiMetricTile("Explain/Tips", (usageSnapshot.aiExplanationCalls + usageSnapshot.aiTipCalls).toString(), ElectricCyan, Modifier.weight(1f))
                    AiMetricTile("Succeeded", usageSnapshot.aiSuccessCount.toString(), EmeraldGlow, Modifier.weight(1f))
                    AiMetricTile("Failed", usageSnapshot.aiFailureCount.toString(), CoralAccent, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Success Rate", style = MaterialTheme.typography.labelSmall, color = CoolGrey)
                    Text("${(successRate * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldGlow, fontWeight = FontWeight.SemiBold)
                }
                LinearProgressIndicator(
                    progress = { successRate.coerceIn(0f, 1f) },
                    color = EmeraldGlow,
                    trackColor = GlassSubtleFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // Token Consumption & Estimated Cost
        GlassCard(
            level = GlassLevel.PRIMARY,
            accentColor = AmberGlow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Paid, contentDescription = null, tint = AmberGlow, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Tokens & Estimated Cost",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AiMetricTile("Input Tok", usageSnapshot.promptTokens.toString(), ElectricCyan, Modifier.weight(1f))
                    AiMetricTile("Output Tok", usageSnapshot.outputTokens.toString(), AquaGlow, Modifier.weight(1f))
                    AiMetricTile("Est. Cost", costFormatted, AmberGlow, Modifier.weight(1f))
                }
                Text(
                    text = "Total tokens: ${usageSnapshot.totalTokens} • Routing: ${usageSnapshot.primaryModelCalls} primary (hydrogen) / ${usageSnapshot.fallbackModelCalls} fast (flash-lite). Cost is an estimate based on reported token usage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoolGrey
                )
            }
        }

        // Daily Usage Trends
        GlassCard(
            level = GlassLevel.PRIMARY,
            accentColor = ElectricCyan,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ShowChart, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Daily Usage Trend",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                val recentDays = usageSnapshot.dailyStats.takeLast(7)
                if (recentDays.isEmpty()) {
                    Text(
                        text = "Daily AI statistics will appear here as approved students use Doubt Solver and Test Lab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                } else {
                    val maxReqs = recentDays.maxOfOrNull { it.totalRequests }?.coerceAtLeast(1) ?: 1
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        recentDays.forEach { day ->
                            val frac = (day.totalRequests.toFloat() / maxReqs.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = "${day.totalRequests}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.68f)
                                        .height((60 * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                colors = if (day.failedRequests > 0) {
                                                    listOf(AmberGlow, CoralAccent)
                                                } else {
                                                    listOf(ElectricCyan, AquaGlow)
                                                }
                                            )
                                        )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = day.dateKey.takeLast(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolGrey,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                GlassSecondaryButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Configure AI Limits & Flags")
                }
            }
        }

        // Metadata-only Recent Request Log
        GlassCard(
            level = GlassLevel.SECONDARY,
            accentColor = ElectricCyan,
            contentPadding = PaddingValues(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Recent Request Metadata (No Prompt Content)",
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.SemiBold
                )
                if (usageSnapshot.recentMetadata.isEmpty()) {
                    Text(
                        text = "No AI requests recorded in this session yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoolGrey
                    )
                } else {
                    usageSnapshot.recentMetadata.take(8).forEach { meta ->
                        val ts = SimpleDateFormat("h:mm a", Locale.US).format(Date(meta.timestampMs))
                        val statusColor = if (meta.status == "SUCCESS") EmeraldGlow else CoralAccent
                        val errPart = if (meta.errorCategory.isNotBlank()) " • ${meta.errorCategory}" else ""
                        Text(
                            text = "• [$ts] ${meta.requestType} • ${meta.subject} • ${meta.modelName} • ${meta.status} (${meta.promptTokens + meta.outputTokens} tok)$errPart",
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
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
private fun AiMetricTile(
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
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
