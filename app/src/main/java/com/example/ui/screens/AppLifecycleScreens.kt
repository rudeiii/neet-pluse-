package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassButton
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
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite

private data class OnboardingSlide(
    val badge: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun BrandedSplashLoadingScreen(message: String = "Verifying secure session...") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            contentPadding = PaddingValues(28.dp),
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = 1.5.dp,
                            brush = Brush.linearGradient(listOf(PureWhite.copy(alpha = 0.7f), ElectricCyan)),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art_1797581952717),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGrey,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                CircularProgressIndicator(
                    color = ElectricCyan,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun OnboardingCarouselScreen(
    onFinished: () -> Unit
) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                badge = "STRUCTURED PREP",
                title = "Master the Complete NEET Syllabus",
                body = "Follow administrator-curated NCERT chapters across Physics, Chemistry, and Biology with instant offline access and chapter-wise progress.",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                accent = ElectricCyan
            ),
            OnboardingSlide(
                badge = "STAY CONSISTENT",
                title = "Plan, Track & Score Deterministically",
                body = "Edit your daily study schedule, time focused sessions, and practice tests graded with reliable NEET +4 / −1 backend logic — never guesswork.",
                icon = Icons.Rounded.CalendarMonth,
                accent = EmeraldGlow
            ),
            OnboardingSlide(
                badge = "TARGETED AI LAB",
                title = "On-Demand Doubts & Practice Tests",
                body = "Use the AI Doubt Solver and AI MCQ lab only when you need conceptual help. Private student accounts stay isolated and admin-approved.",
                icon = Icons.Rounded.AutoAwesome,
                accent = AquaGlow
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val slide = slides[currentIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassBadge(text = "WELCOME TO NEETPULSE", accentColor = ElectricCyan)
                TextButton(
                    onClick = onFinished,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip", color = CoolGrey)
                }
            }

            AnimatedContent(
                targetState = slide,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "onboarding_slide"
            ) { active ->
                GlassCard(
                    level = GlassLevel.HERO,
                    accentColor = active.accent,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassSurface(
                            level = GlassLevel.HIGHLIGHTED,
                            accentColor = active.accent,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_neet_banner_1797581954047),
                                    contentDescription = active.title,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.42f,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    MidnightNavy.copy(alpha = 0.25f),
                                                    MidnightNavy.copy(alpha = 0.85f)
                                                )
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(active.accent.copy(alpha = 0.22f))
                                        .border(1.5.dp, active.accent.copy(alpha = 0.75f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = active.icon,
                                        contentDescription = null,
                                        tint = active.accent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        GlassBadge(text = active.badge, accentColor = active.accent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = active.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = active.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftWhite.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Step indicator pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.indices.forEach { idx ->
                    val isActive = idx == currentIndex
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (isActive) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) ElectricCyan else PureWhite.copy(alpha = 0.25f)
                            )
                    )
                }
            }

            GlassButton(
                onClick = {
                    if (currentIndex < slides.lastIndex) currentIndex++ else onFinished()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_next_button")
            ) {
                Text(if (currentIndex < slides.lastIndex) "Continue" else "Get Started")
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
fun MaintenanceModeScreen(
    bannerMessage: String,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = AmberGlow,
            contentPadding = PaddingValues(26.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AmberGlow.copy(alpha = 0.2f))
                        .border(1.5.dp, AmberGlow.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = "Scheduled maintenance",
                        tint = AmberGlow,
                        modifier = Modifier.size(30.dp)
                    )
                }
                GlassBadge(text = "SCHEDULED MAINTENANCE", accentColor = AmberGlow)
                Text(
                    text = "We’ll Be Right Back",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = bannerMessage.ifBlank {
                        "Your administrator has temporarily paused student workspace access for maintenance. Your saved progress remains safe."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                GlassButton(
                    onClick = onRefresh,
                    accentColor = AmberGlow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("maintenance_retry_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check Status Again")
                }
                GlassSecondaryButton(
                    onClick = onSignOut,
                    accentColor = CoralAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.sign_out), color = CoralAccent)
                }
            }
        }
    }
}

@Composable
fun ForceUpdateScreen(
    currentVersion: String,
    minimumSupportedVersion: String,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            level = GlassLevel.HERO,
            accentColor = ElectricCyan,
            contentPadding = PaddingValues(26.dp),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan.copy(alpha = 0.2f))
                        .border(1.5.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = "Update required",
                        tint = ElectricCyan,
                        modifier = Modifier.size(30.dp)
                    )
                }
                GlassBadge(text = "UPDATE REQUIRED", accentColor = ElectricCyan)
                Text(
                    text = "New Version Available",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Your installed version ($currentVersion) is older than the minimum supported version ($minimumSupportedVersion). Please install the latest NeetPulse release to keep your data and security rules in sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftWhite.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                GlassButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("force_update_recheck_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Recheck Version Policy")
                }
                GlassSecondaryButton(
                    onClick = onSignOut,
                    accentColor = CoralAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CoralAccent)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.sign_out), color = CoralAccent)
                }
            }
        }
    }
}
