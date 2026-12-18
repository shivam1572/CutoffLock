package com.cutofflock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CobaltBlue = Color(0xFF3B5BDB)
val CobaltBlueLight = Color(0xFF748FFC)
val EmeraldSuccess = Color(0xFF12B886)
val AmberHighlight = Color(0xFFF59F00)
val CoralAlert = Color(0xFFE03131)

private val AmoledColorScheme = darkColorScheme(
    primary = CobaltBlueLight,
    onPrimary = Color(0xFF0A1024),
    primaryContainer = Color(0xFF1E2B5C),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = EmeraldSuccess,
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xFF121212),
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = Color(0xFF1B1D24),
    onSurfaceVariant = Color(0xFFA9B1C3),
    outline = Color(0xFF2B2F3B)
)

private val CleanLightColorScheme = lightColorScheme(
    primary = CobaltBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EDFF),
    onPrimaryContainer = Color(0xFF182A73),
    secondary = EmeraldSuccess,
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF121622),
    surface = Color.White,
    onSurface = Color(0xFF121622),
    surfaceVariant = Color(0xFFECEFF5),
    onSurfaceVariant = Color(0xFF566074),
    outline = Color(0xFFD8DEEA)
)

private val CutoffTypography = Typography(
    headlineLarge = TextStyle(fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun CutoffLockTheme(
    amoledDark: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (amoledDark) AmoledColorScheme else CleanLightColorScheme,
        typography = CutoffTypography,
        content = content
    )
}
