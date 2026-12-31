package com.discolow.sotaque.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discolow.sotaque.R

/** Le bleu des azulejos, le rouge et l'ocre du coq de Barcelos, la chaux des murs. */
class Teintes(
    val azulejo: Color, val azulejoFonce: Color, val ocre: Color, val rouge: Color, val vert: Color,
    val ocreClair: Color, val rougeClair: Color, val vertClair: Color, val bleuClair: Color, val sombre: Boolean,
)
private val Jour = Teintes(Color(0xFF1B4B9B), Color(0xFF12336D), Color(0xFFF2B134), Color(0xFFC93B2B), Color(0xFF2F7A4D),
    Color(0xFFFCEBC5), Color(0xFFFBE0DB), Color(0xFFDDF0E2), Color(0xFFE0EAF9), false)
private val Nuit = Teintes(Color(0xFF2A5DB4), Color(0xFF14284E), Color(0xFFF2B134), Color(0xFFFF8A7A), Color(0xFF7FD19B),
    Color(0xFF45371A), Color(0xFF4B2521), Color(0xFF1D3D2A), Color(0xFF1D3157), true)
val LocalTeintes = staticCompositionLocalOf { Jour }

private val Clair = lightColorScheme(
    primary = Color(0xFF1B4B9B), onPrimary = Color.White, primaryContainer = Color(0xFFE0EAF9), onPrimaryContainer = Color(0xFF12336D),
    secondary = Color(0xFF8A5B00), onSecondary = Color.White, secondaryContainer = Color(0xFFFCEBC5), onSecondaryContainer = Color(0xFF4A3100),
    background = Color(0xFFFBF6EC), onBackground = Color(0xFF1D2433), surface = Color(0xFFFBF6EC), onSurface = Color(0xFF1D2433),
    surfaceVariant = Color(0xFFEFE7D8), onSurfaceVariant = Color(0xFF5A6072), outline = Color(0xFF8C8FA0), outlineVariant = Color(0xFFE2D9C8),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFF1EADC), error = Color(0xFFB3322F))
private val Sombre = darkColorScheme(
    primary = Color(0xFFA9C6FA), onPrimary = Color(0xFF0B2654), primaryContainer = Color(0xFF1D3157), onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFFF2C66D), onSecondary = Color(0xFF3A2700), secondaryContainer = Color(0xFF45371A), onSecondaryContainer = Color(0xFFFCEBC5),
    background = Color(0xFF0E1626), onBackground = Color(0xFFE8EAF2), surface = Color(0xFF0E1626), onSurface = Color(0xFFE8EAF2),
    surfaceVariant = Color(0xFF26314A), onSurfaceVariant = Color(0xFFB0B7CA), outline = Color(0xFF7C849A), outlineVariant = Color(0xFF2B3650),
    surfaceContainerLowest = Color(0xFF162036), surfaceContainerLow = Color(0xFF18233A), surfaceContainer = Color(0xFF18233A),
    surfaceContainerHigh = Color(0xFF1E2A44), surfaceContainerHighest = Color(0xFF26314A), error = Color(0xFFFF9C90))

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
private val Nunito = FontFamily(nunito(400), nunito(500), nunito(600), nunito(700), nunito(800))
/** Pour les titres et le portugais : on reconnaît d'un coup d'œil la langue qu'on apprend. */
val Serif = FontFamily(Font(R.font.young_serif))

private fun t(taille: Int, ligne: Int, w: Int = 400, f: FontFamily = Nunito) =
    TextStyle(fontFamily = f, fontWeight = FontWeight(w), fontSize = taille.sp, lineHeight = ligne.sp)

@Composable fun Theme(sombre: Boolean = isSystemInDarkTheme(), contenu: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTeintes provides if (sombre) Nuit else Jour) {
        MaterialTheme(
            if (sombre) Sombre else Clair,
            shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(30.dp)),
            typography = Typography(
                displaySmall = t(34, 42, f = Serif), headlineMedium = t(27, 34, f = Serif), headlineSmall = t(23, 30, f = Serif),
                titleLarge = t(20, 27, f = Serif), titleMedium = t(17, 23, 700), titleSmall = t(15, 20, 700),
                bodyLarge = t(17, 25), bodyMedium = t(15, 22), bodySmall = t(13, 18),
                labelLarge = t(16, 20, 700), labelMedium = t(13, 17, 600), labelSmall = t(12, 15, 600)),
            content = contenu)
    }
}
