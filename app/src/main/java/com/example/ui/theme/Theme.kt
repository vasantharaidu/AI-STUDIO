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

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = CyanSpark,
    onPrimary = Color(0xFF042235),
    primaryContainer = Color(0xFF0B3553),
    onPrimaryContainer = CyanSparkBright,
    secondary = IndigoPrism,
    onSecondary = Color(0xFF141842),
    secondaryContainer = Color(0xFF232B5C),
    onSecondaryContainer = Color(0xFFD7DBFF),
    tertiary = EmeraldSync,
    onTertiary = Color(0xFF03291E),
    tertiaryContainer = Color(0xFF0A3D2F),
    onTertiaryContainer = Color(0xFFA7F3D0),
    error = RoseError,
    onError = Color(0xFF3E0513),
    errorContainer = Color(0xFF5A1123),
    onErrorContainer = Color(0xFFFFD9E0),
    background = ObsidianBg,
    onBackground = DarkOnSurface,
    surface = SlateSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = SlateSurfaceMid,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = Color(0xFF0C1324),
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceMid,
    surfaceContainerHighest = SlateSurfaceHigh,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
)

private val StudioLightColorScheme = lightColorScheme(
    primary = CyanSparkDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F1FF),
    onPrimaryContainer = Color(0xFF03304A),
    secondary = IndigoPrismDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E7FF),
    onSecondaryContainer = Color(0xFF1E1B5E),
    tertiary = EmeraldSyncDeep,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = RoseErrorDeep,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceMid,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurfaceMid,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD5E0EE),
    outline = LightOutline,
    outlineVariant = LightOutlineSubtle,
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun StudioMobileTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content,
    )
}
