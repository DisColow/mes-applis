package com.discolow.conteur.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** La lumière de la lampe de chevet : la phrase en cours, et le bouton pour écouter. */
val Lamp = Color(0xFFF5B638)
val OnLamp = Color(0xFF2A1E00)

private val Light = lightColorScheme(
    primary = Color(0xFF1B5568), onPrimary = Color.White, primaryContainer = Color(0xFFD5E6EA), onPrimaryContainer = Color(0xFF0E3341),
    secondary = Color(0xFF4F6670), secondaryContainer = Color(0xFFCFE2E7), onSecondaryContainer = Color(0xFF22363F),
    background = Color(0xFFF3F5F4), onBackground = Color(0xFF12242E), surface = Color(0xFFF3F5F4), onSurface = Color(0xFF12242E),
    surfaceVariant = Color(0xFFE4EAEA), onSurfaceVariant = Color(0xFF546871), outline = Color(0xFF8A9BA2), outlineVariant = Color(0xFFD3DCDD),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFFAFBFB), surfaceContainerHighest = Color(0xFFE4EAEA),
    error = Color(0xFFB3372B), errorContainer = Color(0xFFFBE3DF), onErrorContainer = Color(0xFF6B1A12))

private val Dark = darkColorScheme(
    primary = Color(0xFF93C9D8), onPrimary = Color(0xFF07303D), primaryContainer = Color(0xFF214756), onPrimaryContainer = Color(0xFFD5EBF1),
    secondary = Color(0xFFA9BDC5), secondaryContainer = Color(0xFF24404C), onSecondaryContainer = Color(0xFFDBE7EA),
    background = Color(0xFF0F1C24), onBackground = Color(0xFFE4EBEB), surface = Color(0xFF0F1C24), onSurface = Color(0xFFE4EBEB),
    surfaceVariant = Color(0xFF223640), onSurfaceVariant = Color(0xFF9DB0B8), outline = Color(0xFF6E848D), outlineVariant = Color(0xFF2B414C),
    surfaceContainerLowest = Color(0xFF14252E), surfaceContainerLow = Color(0xFF172A34), surfaceContainer = Color(0xFF172A34), surfaceContainerHigh = Color(0xFF1C313C), surfaceContainerHighest = Color(0xFF263D48),
    error = Color(0xFFF2A79B), errorContainer = Color(0xFF5B231B), onErrorContainer = Color(0xFFFADCD7))

val LocalDark = staticCompositionLocalOf { false }
val Serif = FontFamily.Serif

/** Une couleur par personnage, lisible sur le fond clair comme sur le fond sombre. */
@Composable fun speakerColor(index: Int): Color {
    if (index < 0) return MaterialTheme.colorScheme.onSurfaceVariant
    val l = longArrayOf(0xFFA63A50, 0xFF2C6E49, 0xFF6A4BA3, 0xFF9A5B13, 0xFF1F6AA5, 0xFF8A3B8F, 0xFF4F6B12, 0xFF0F7373)
    val d = longArrayOf(0xFFF09AAA, 0xFF8FD3A8, 0xFFC0A9F2, 0xFFE9B676, 0xFF93C5F0, 0xFFE3A3E6, 0xFFBDD37A, 0xFF7FD3D0)
    return Color((if (LocalDark.current) d else l)[index % 8])
}

@Composable fun ConteurTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = Typography()
    CompositionLocalProvider(LocalDark provides dark) {
        MaterialTheme(if (dark) Dark else Light, shapes = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)),
            typography = t.copy(
                headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
                headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 29.sp),
                titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)), content = content)
    }
}
