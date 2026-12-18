package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AbyssalBlue
import com.example.ui.theme.AquaGlow
import com.example.ui.theme.CoolGrey
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.DarkSapphire
import com.example.ui.theme.DeepOceanBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassBorderWhite
import com.example.ui.theme.GlassHeroFillBottom
import com.example.ui.theme.GlassHeroFillTop
import com.example.ui.theme.GlassInputFill
import com.example.ui.theme.GlassPrimaryFillBottom
import com.example.ui.theme.GlassPrimaryFillTop
import com.example.ui.theme.GlassSecondaryFillBottom
import com.example.ui.theme.GlassSecondaryFillTop
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.GlassTopHighlight
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SkyLuminous
import com.example.ui.theme.SoftTurquoise
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.TealLuminous

enum class GlassLevel {
    HERO,
    PRIMARY,
    SECONDARY,
    SUBTLE,
    INPUT,
    HIGHLIGHTED,
    ERROR
}

/**
 * Full-screen deep midnight navy + cyan/aqua environmental lighting canvas.
 * Static ambient radial orbs are blurred once so all glass layers genuinely float over soft light.
 */
@Composable
fun GlassAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MidnightNavy,
                        DeepOceanBlue,
                        AbyssalBlue,
                        MidnightNavy
                    )
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(48.dp)
        ) {
            val w = size.width
            val h = size.height

            // Top-left Electric Cyan ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = 0.24f),
                        SkyLuminous.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.12f, h * 0.10f)
            )

            // Center-right Aqua ambient illumination
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AquaGlow.copy(alpha = 0.20f),
                        TealLuminous.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.90f, h * 0.42f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.90f, h * 0.42f)
            )

            // Bottom-left Sapphire & Subtle Violet depth glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        DarkSapphire.copy(alpha = 0.45f),
                        SubtleViolet.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.20f, h * 0.88f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.20f, h * 0.88f)
            )
        }
        content()
    }
}

/**
 * Multi-layer glass surface with translucent gradient fill, upper-edge specular reflection,
 * and glowing cyan/white reflective border.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.PRIMARY,
    shape: Shape = RoundedCornerShape(20.dp),
    accentColor: Color = ElectricCyan,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val fillBrush = when (level) {
        GlassLevel.HERO -> Brush.linearGradient(
            colors = listOf(
                GlassHeroFillTop,
                GlassHeroFillBottom,
                accentColor.copy(alpha = 0.18f)
            )
        )
        GlassLevel.PRIMARY -> Brush.linearGradient(
            colors = listOf(
                GlassPrimaryFillTop,
                GlassPrimaryFillBottom
            )
        )
        GlassLevel.SECONDARY -> Brush.linearGradient(
            colors = listOf(
                GlassSecondaryFillTop,
                GlassSecondaryFillBottom
            )
        )
        GlassLevel.SUBTLE -> Brush.linearGradient(
            colors = listOf(
                GlassSubtleFill,
                GlassSubtleFill.copy(alpha = 0.16f)
            )
        )
        GlassLevel.INPUT -> Brush.linearGradient(
            colors = listOf(
                GlassInputFill,
                MidnightNavy.copy(alpha = 0.55f)
            )
        )
        GlassLevel.HIGHLIGHTED -> Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.30f),
                AquaGlow.copy(alpha = 0.18f),
                GlassPrimaryFillBottom
            )
        )
        GlassLevel.ERROR -> Brush.linearGradient(
            colors = listOf(
                CoralAccent.copy(alpha = 0.26f),
                GlassPrimaryFillBottom
            )
        )
    }

    val borderBrush = when (level) {
        GlassLevel.HERO, GlassLevel.HIGHLIGHTED -> Brush.linearGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.42f),
                accentColor.copy(alpha = 0.55f),
                PureWhite.copy(alpha = 0.12f)
            )
        )
        GlassLevel.ERROR -> Brush.linearGradient(
            colors = listOf(
                CoralAccent.copy(alpha = 0.65f),
                PureWhite.copy(alpha = 0.18f)
            )
        )
        GlassLevel.SUBTLE -> Brush.linearGradient(
            colors = listOf(
                GlassBorderSubtle,
                accentColor.copy(alpha = 0.18f),
                Color.Transparent
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                GlassBorderWhite,
                GlassBorderCyan,
                PureWhite.copy(alpha = 0.08f)
            )
        )
    }

    val interactiveModifier = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Box(
        modifier = modifier
            .then(interactiveModifier)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .drawWithContent {
                drawContent()
                // Subtle upper-edge specular reflection
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            GlassTopHighlight,
                            accentColor.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(size.width * 0.06f, 1.dp.toPx()),
                    end = Offset(size.width * 0.94f, 1.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
    ) {
        CompositionLocalProvider(LocalContentColor provides SoftWhite) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.PRIMARY,
    shape: Shape = RoundedCornerShape(20.dp),
    accentColor: Color = ElectricCyan,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        level = level,
        shape = shape,
        accentColor = accentColor,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    accentColor: Color = ElectricCyan,
    shape: Shape = RoundedCornerShape(26.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = tween(120),
        label = "glass_btn_scale"
    )

    val fillBrush = if (enabled) {
        Brush.horizontalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.48f),
                AquaGlow.copy(alpha = 0.40f),
                TealLuminous.copy(alpha = 0.42f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                GlassSubtleFill,
                GlassSubtleFill
            )
        )
    }

    val borderBrush = if (enabled) {
        Brush.linearGradient(
            colors = listOf(
                PureWhite.copy(alpha = 0.55f),
                accentColor.copy(alpha = 0.70f),
                PureWhite.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(colors = listOf(GlassBorderSubtle, GlassBorderSubtle))
    }

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 48.dp)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.18f),
                        topLeft = Offset(0f, 3.dp.toPx()),
                        size = size,
                        cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx())
                    )
                }
            }
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = ElectricCyan),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) PureWhite else CoolGrey.copy(alpha = 0.6f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                content()
            }
        }
    }
}

@Composable
fun GlassSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = ElectricCyan,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable RowScope.() -> Unit
) {
    val fillBrush = if (enabled) {
        Brush.linearGradient(colors = listOf(GlassSecondaryFillTop, GlassSecondaryFillBottom))
    } else {
        Brush.linearGradient(colors = listOf(GlassSubtleFill.copy(alpha = 0.25f), GlassSubtleFill.copy(alpha = 0.2f)))
    }
    val borderBrush = if (enabled) {
        Brush.linearGradient(colors = listOf(GlassBorderWhite, accentColor.copy(alpha = 0.42f)))
    } else {
        Brush.linearGradient(colors = listOf(GlassBorderSubtle.copy(alpha = 0.4f), GlassBorderSubtle.copy(alpha = 0.4f)))
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) SoftWhite else CoolGrey.copy(alpha = 0.55f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

@Composable
fun GlassChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricCyan
) {
    val shape = RoundedCornerShape(14.dp)
    val fillBrush = if (selected) {
        Brush.horizontalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.34f),
                AquaGlow.copy(alpha = 0.24f)
            )
        )
    } else {
        Brush.linearGradient(colors = listOf(GlassSecondaryFillTop, GlassSecondaryFillBottom))
    }

    val borderBrush = if (selected) {
        Brush.linearGradient(colors = listOf(PureWhite.copy(alpha = 0.48f), accentColor.copy(alpha = 0.75f)))
    } else {
        Brush.linearGradient(colors = listOf(GlassBorderSubtle, GlassBorderCyan.copy(alpha = 0.28f)))
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(brush = fillBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PureWhite else CoolGrey
        )
    }
}

@Composable
fun GlassIconAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = ElectricCyan,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(48.dp)
            .padding(3.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        GlassSecondaryFillTop,
                        GlassSecondaryFillBottom
                    )
                ),
                shape = shape
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (enabled) GlassBorderWhite else GlassBorderSubtle,
                        if (enabled) accentColor.copy(alpha = 0.35f) else Color.Transparent
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String? = null,
    placeholder: String? = null,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else 4,
    leadingIcon: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it, color = CoolGrey.copy(alpha = 0.72f)) } },
        singleLine = singleLine,
        maxLines = maxLines,
        leadingIcon = leadingIcon,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = PureWhite,
            unfocusedTextColor = SoftWhite,
            focusedContainerColor = GlassInputFill,
            unfocusedContainerColor = GlassInputFill.copy(alpha = 0.35f),
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassBorderWhite.copy(alpha = 0.32f),
            focusedLabelColor = ElectricCyan,
            unfocusedLabelColor = CoolGrey,
            cursorColor = ElectricCyan
        ),
        modifier = modifier
    )
}

@Composable
fun GlassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    gradientColors: List<Color> = listOf(ElectricCyan, SoftTurquoise, EmeraldGlow)
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "glass_progress"
    )
    val shape = RoundedCornerShape(height)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f), shape = shape)
            .border(0.5.dp, GlassBorderSubtle, shape = shape)
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(0.03f))
                    .height(height)
                    .clip(shape)
                    .background(Brush.horizontalGradient(gradientColors), shape = shape)
            )
        }
    }
}

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = ElectricCyan,
    containerColor: Color = accentColor.copy(alpha = 0.18f)
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    confirmButton: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy.copy(alpha = 0.72f))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                level = GlassLevel.HERO,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(20.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
                if (confirmButton != null || dismissButton != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        if (dismissButton != null && confirmButton != null) {
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        confirmButton?.invoke()
                    }
                }
            }
        }
    }
}
