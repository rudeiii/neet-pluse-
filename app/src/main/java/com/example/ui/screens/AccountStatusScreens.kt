package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.UserProfileDto
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLevel
import com.example.ui.components.GlassSecondaryButton
import com.example.ui.components.GlassSurface
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Locale

private const val STATUS_CHECK_COOLDOWN_SEC = 15

@Composable
fun PendingApprovalScreen(
    profile: UserProfileDto,
    justRegistered: Boolean,
    duplicateSignupDetected: Boolean,
    bannerMessage: String?,
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    StatusGateLayout(
        badgeText = if (justRegistered) stringResource(R.string.registration_success_badge) else "STATUS • PENDING",
        badgeAccent = if (justRegistered) EmeraldGlow else AmberGlow,
        icon = if (justRegistered) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
        iconAccent = AmberGlow,
        title = stringResource(R.string.pending_approval_title),
        body = if (duplicateSignupDetected) {
            stringResource(R.string.duplicate_signup_notice)
        } else {
            stringResource(R.string.pending_approval_body)
        },
        profile = profile,
        statusLabel = "Pending Administrator Approval",
        statusColor = AmberGlow,
        bannerMessage = bannerMessage,
        onRefreshStatus = onRefreshStatus,
        onSignOut = onSignOut
    )
}

@Composable
fun AccountRejectedScreen(
    profile: UserProfileDto,
    bannerMessage: String?,
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    StatusGateLayout(
        badgeText = "STATUS • REJECTED",
        badgeAccent = CoralAccent,
        icon = Icons.Rounded.Block,
        iconAccent = CoralAccent,
        title = stringResource(R.string.rejected_title),
        body = stringResource(R.string.rejected_body),
        profile = profile,
        statusLabel = "Access Denied",
        statusColor = CoralAccent,
        bannerMessage = bannerMessage,
        onRefreshStatus = onRefreshStatus,
        onSignOut = onSignOut
    )
}

@Composable
fun AccountSuspendedScreen(
    profile: UserProfileDto,
    bannerMessage: String?,
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    StatusGateLayout(
        badgeText = "STATUS • SUSPENDED",
        badgeAccent = CoralAccent,
        icon = Icons.Rounded.PauseCircle,
        iconAccent = CoralAccent,
        title = stringResource(R.string.suspended_title),
        body = stringResource(R.string.suspended_body),
        profile = profile,
        statusLabel = "Access Temporarily Blocked",
        statusColor = CoralAccent,
        bannerMessage = bannerMessage,
        onRefreshStatus = onRefreshStatus,
        onSignOut = onSignOut
    )
}

@Composable
fun AuthSessionErrorScreen(
    title: String = stringResource(R.string.auth_error_title),
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            level = GlassLevel.ERROR,
            accentColor = CoralAccent,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(CoralAccent.copy(alpha = 0.20f))
                        .border(1.dp, CoralAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CoralAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                GlassBadge(text = "AUTHENTICATION ERROR", accentColor = CoralAccent)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                GlassButton(
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_primary_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(primaryActionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassSecondaryButton(
                        onClick = onSecondaryAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_secondary_button")
                    ) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusGateLayout(
    badgeText: String,
    badgeAccent: Color,
    icon: ImageVector,
    iconAccent: Color,
    title: String,
    body: String,
    profile: UserProfileDto,
    statusLabel: String,
    statusColor: Color,
    bannerMessage: String?,
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit
) {
    var cooldownRemaining by remember { mutableIntStateOf(0) }
    LaunchedEffect(cooldownRemaining) {
        if (cooldownRemaining > 0) {
            delay(1000L)
            cooldownRemaining--
        }
    }

    val registeredDate = remember(profile.createdAt) {
        profile.createdAt?.toDate()?.let {
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(it)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = iconAccent,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassBadge(text = badgeText, accentColor = badgeAccent)
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(iconAccent.copy(alpha = 0.20f))
                        .border(1.dp, iconAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoolGrey,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))
                GlassSurface(
                    level = GlassLevel.SECONDARY,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AccountMetaRow("Name", profile.displayName, PureWhite)
                        AccountMetaRow("Email", profile.email, SoftWhite)
                        AccountMetaRow("Role", profile.role.replaceFirstChar { it.uppercase() }, ElectricCyan)
                        AccountMetaRow("Status", statusLabel, statusColor)
                        AccountMetaRow("Target Exam", "NEET ${profile.targetYear}", SoftWhite)
                        if (!registeredDate.isNullOrBlank()) {
                            AccountMetaRow("Registered", registeredDate, CoolGrey)
                        }
                    }
                }

                if (!bannerMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassSurface(
                        level = GlassLevel.SUBTLE,
                        accentColor = ElectricCyan,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                GlassButton(
                    onClick = {
                        cooldownRemaining = STATUS_CHECK_COOLDOWN_SEC
                        onRefreshStatus()
                    },
                    enabled = cooldownRemaining == 0,
                    accentColor = if (iconAccent == CoralAccent) ElectricCyan else iconAccent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("check_approval_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (cooldownRemaining > 0) {
                            "Check Status (${cooldownRemaining}s)"
                        } else {
                            stringResource(R.string.check_approval_status)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassSecondaryButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gate_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.sign_out))
                }
            }
        }
    }
}

@Composable
private fun AccountMetaRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = CoolGrey
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}
