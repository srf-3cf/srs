package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = TurquoisePrimaryDark,
    onPrimary = Color(0xFF003736),
    primaryContainer = TurquoiseContainerDark,
    onPrimaryContainer = OnTurquoiseContainerDark,
    secondary = SaffronSecondaryDark,
    onSecondary = Color(0xFF452800),
    secondaryContainer = SaffronContainerDark,
    onSecondaryContainer = OnSaffronContainerDark,
    tertiary = PomegranateTertiaryDark,
    onTertiary = Color(0xFF4A0018),
    tertiaryContainer = PomegranateContainerDark,
    onTertiaryContainer = OnPomegranateContainerDark,
    background = CaspianNight,
    onBackground = LightInkDark,
    surface = CaspianSurface,
    onSurface = LightInkDark,
    surfaceVariant = CaspianSurfaceVariant,
    onSurfaceVariant = MutedInkDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF20393C),
)

private val LightColorScheme = lightColorScheme(
    primary = TurquoisePrimary,
    onPrimary = Color.White,
    primaryContainer = TurquoiseContainerLight,
    onPrimaryContainer = OnTurquoiseContainerLight,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainerLight,
    onSecondaryContainer = OnSaffronContainerLight,
    tertiary = PomegranateTertiary,
    onTertiary = Color.White,
    tertiaryContainer = PomegranateContainerLight,
    onTertiaryContainer = OnPomegranateContainerLight,
    background = WarmPorcelain,
    onBackground = InkOnLight,
    surface = Color.White,
    onSurface = InkOnLight,
    surfaceVariant = WarmSurfaceVariantLight,
    onSurfaceVariant = MutedInkLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE3DFD6),
)

@Composable
fun ScanMartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ScanMartTypography,
        shapes = ScanMartShapes,
        content = content,
    )
}
