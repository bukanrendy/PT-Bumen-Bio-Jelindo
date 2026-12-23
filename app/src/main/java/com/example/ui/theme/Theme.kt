package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BioGreen,
    onPrimary = PureWhite,
    primaryContainer = BioGreenLight,
    onPrimaryContainer = BioGreenDark,
    secondary = ForestGreen,
    onSecondary = PureWhite,
    secondaryContainer = MintMist,
    onSecondaryContainer = ForestGreen,
    tertiary = EmeraldPill,
    onTertiary = PureWhite,
    tertiaryContainer = MintSoft,
    onTertiaryContainer = ForestGreen,
    background = PureWhite,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderLight,
    outlineVariant = MintMist,
    error = StatusError,
    onError = PureWhite,
    errorContainer = StatusErrorBg,
    onErrorContainer = StatusError
)

private val DarkColorScheme = darkColorScheme(
    primary = BioGreenBright,
    onPrimary = CanvasDark,
    primaryContainer = BioGreenDark,
    onPrimaryContainer = BioGreenLight,
    secondary = BioGreenBright,
    onSecondary = CanvasDark,
    secondaryContainer = SurfaceElevatedDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = LeafLime,
    onTertiary = CanvasDark,
    tertiaryContainer = BioGreenDark,
    onTertiaryContainer = BioGreenLight,
    background = CanvasDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderDark,
    outlineVariant = SurfaceElevatedDark,
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF521316),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BumenBioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
