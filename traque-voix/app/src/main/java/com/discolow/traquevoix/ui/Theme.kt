package com.discolow.traquevoix.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Le jaune du surligneur : la voix cherchée, et le bouton principal. */
val Signal = Color(0xFFFFC93C)
val OnSignal = Color(0xFF2B2000)

private val Light = lightColorScheme(
    primary = Color(0xFF1D5266), onPrimary = Color.White, primaryContainer = Color(0xFFD3E8EF), onPrimaryContainer = Color(0xFF0B2B38),
    secondary = Color(0xFF50666F), onSecondary = Color.White, secondaryContainer = Color(0xFFDCE7EB), onSecondaryContainer = Color(0xFF1C3038),
    tertiary = Color(0xFF8A5B00), tertiaryContainer = Color(0xFFFFEFC4), onTertiaryContainer = Color(0xFF3D2900),
    background = Color(0xFFF1F5F7), onBackground = Color(0xFF13222A), surface = Color(0xFFF1F5F7), onSurface = Color(0xFF13222A),
    surfaceVariant = Color(0xFFDEE6EA), onSurfaceVariant = Color(0xFF526269), outline = Color(0xFF81939B), outlineVariant = Color(0xFFD0DADF),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFFBFCFD), surfaceContainerHighest = Color(0xFFE3EBEE),
    error = Color(0xFFB3322F), errorContainer = Color(0xFFFBE1DE), onErrorContainer = Color(0xFF6A1614))

private val Dark = darkColorScheme(
    primary = Color(0xFF9CD1E4), onPrimary = Color(0xFF06303F), primaryContainer = Color(0xFF1B4657), onPrimaryContainer = Color(0xFFD3EDF7),
    secondary = Color(0xFFB4C7CF), onSecondary = Color(0xFF1E3139), secondaryContainer = Color(0xFF263C45), onSecondaryContainer = Color(0xFFD8E6EC),
    tertiary = Signal, tertiaryContainer = Color(0xFF453609), onTertiaryContainer = Color(0xFFFFE8AD),
    background = Color(0xFF0C161B), onBackground = Color(0xFFE2EBEF), surface = Color(0xFF0C161B), onSurface = Color(0xFFE2EBEF),
    surfaceVariant = Color(0xFF26363E), onSurfaceVariant = Color(0xFFA3B4BC), outline = Color(0xFF71848D), outlineVariant = Color(0xFF293A42),
    surfaceContainerLowest = Color(0xFF101C22), surfaceContainerLow = Color(0xFF14222A), surfaceContainer = Color(0xFF14222A), surfaceContainerHigh = Color(0xFF1B2C35), surfaceContainerHighest = Color(0xFF273A44),
    error = Color(0xFFF5ABA3), onError = Color(0xFF571A17), errorContainer = Color(0xFF5E2320), onErrorContainer = Color(0xFFFCDAD6))

@Composable fun TraqueTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = Typography()
    MaterialTheme(if (dark) Dark else Light, shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(30.dp)),
        typography = t.copy(
            headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
            headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
            titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)), content = content)
}
