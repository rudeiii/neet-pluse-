package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeetGlassColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightNavy,
    primaryContainer = Color(0x3322D3EE),
    onPrimaryContainer = PureWhite,
    secondary = SoftTurquoise,
    onSecondary = MidnightNavy,
    secondaryContainer = Color(0x2E14B8A6),
    onSecondaryContainer = PureWhite,
    tertiary = AmberGlow,
    onTertiary = MidnightNavy,
    tertiaryContainer = Color(0x2EE09F3E),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = MidnightNavy,
    onBackground = PureWhite,
    surface = DeepOceanBlue,
    onSurface = SoftWhite,
    surfaceVariant = DarkSapphire,
    onSurfaceVariant = CoolGrey,
    outline = GlassBorderSubtle,
    outlineVariant = GlassBorderCyan,
    error = ErrorCoral,
    onError = MidnightNavy,
    errorContainer = ErrorGlassContainer,
    onErrorContainer = OnErrorSoft
)

private val NeetPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeetPulseTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Full Glassmorphism aesthetic consistently anchors on the dark navy + cyan/aqua glass scheme
    MaterialTheme(
        colorScheme = NeetGlassColorScheme,
        typography = NeetPulseTypography,
        shapes = NeetPulseShapes,
        content = content
    )
}
