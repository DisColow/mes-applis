package com.discolow.echo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** L'abricot de la voix : ce qui parle, ce qui enregistre, et le bouton principal. */
val Glow = Color(0xFFFF9C6B)
val OnGlow = Color(0xFF351303)

private val Light = lightColorScheme(
    primary = Color(0xFF6B3A7A), onPrimary = Color.White, primaryContainer = Color(0xFFEEDDF3), onPrimaryContainer = Color(0xFF351442),
    secondary = Color(0xFF7A6480), secondaryContainer = Color(0xFFEBDCEF), onSecondaryContainer = Color(0xFF3B2645),
    tertiary = Color(0xFFA9481B), background = Color(0xFFF8F4F7), onBackground = Color(0xFF231929), surface = Color(0xFFF8F4F7), onSurface = Color(0xFF231929),
    surfaceVariant = Color(0xFFEBE3EA), onSurfaceVariant = Color(0xFF685B6C), outline = Color(0xFF9C8DA0), outlineVariant = Color(0xFFDDD2DD),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFFCFAFC), surfaceContainerHighest = Color(0xFFEDE6EC),
    error = Color(0xFFB3322F), errorContainer = Color(0xFFFBE1DE), onErrorContainer = Color(0xFF6A1614))

private val Dark = darkColorScheme(
    primary = Color(0xFFDDB4EA), onPrimary = Color(0xFF40204D), primaryContainer = Color(0xFF52305F), onPrimaryContainer = Color(0xFFF5DFFB),
    secondary = Color(0xFFCBB6D0), secondaryContainer = Color(0xFF43304C), onSecondaryContainer = Color(0xFFEEDDF3),
    tertiary = Glow, background = Color(0xFF17111F), onBackground = Color(0xFFEDE4EE), surface = Color(0xFF17111F), onSurface = Color(0xFFEDE4EE),
    surfaceVariant = Color(0xFF382D40), onSurfaceVariant = Color(0xFFB7A9BC), outline = Color(0xFF85778B), outlineVariant = Color(0xFF3D3146),
    surfaceContainerLowest = Color(0xFF1C1525), surfaceContainerLow = Color(0xFF211A2B), surfaceContainer = Color(0xFF211A2B), surfaceContainerHigh = Color(0xFF2A2135), surfaceContainerHighest = Color(0xFF382D43),
    error = Color(0xFFF5ABA3), errorContainer = Color(0xFF5E2320), onErrorContainer = Color(0xFFFCDAD6))

val LocalDark = staticCompositionLocalOf { false }

@Composable fun EchoTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = Typography()
    CompositionLocalProvider(LocalDark provides dark) {
        MaterialTheme(if (dark) Dark else Light, shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp)),
            typography = t.copy(
                headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
                headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
                titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)), content = content)
    }
}
