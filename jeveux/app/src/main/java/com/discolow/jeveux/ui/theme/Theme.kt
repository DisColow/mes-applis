package com.discolow.jeveux.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.discolow.jeveux.R

/** Couleurs vives et chaudes sur fond clair : corail, jaune soleil, turquoise, violet doux. */
object Jv {
    val Coral = Color(0xFFFF6B5B)
    val CoralDark = Color(0xFFD9473A)
    val CoralLight = Color(0xFFFFE1DC)
    val Sun = Color(0xFFFFC53D)
    val SunLight = Color(0xFFFFF1C7)
    val Turquoise = Color(0xFF1FB5A8)
    val TurquoiseLight = Color(0xFFD3F4EF)
    val Violet = Color(0xFF8E7CF0)
    val VioletLight = Color(0xFFE9E4FF)
    val Cream = Color(0xFFFFFAF3)
    val Ink = Color(0xFF2B2233)
    val InkSoft = Color(0xFF6B6075)
    val Line = Color(0xFFEDE3D8)

    /** Une couleur par niveau de défi, du minuscule (1) à « ça fait peur » (5). */
    fun level(n: Int) = when (n) {
        1 -> Turquoise
        2 -> Color(0xFF5BBF5F)
        3 -> Sun
        4 -> Color(0xFFFF9447)
        else -> Coral
    }
}

private val scheme = lightColorScheme(
    primary = Jv.Coral,
    onPrimary = Color.White,
    primaryContainer = Jv.CoralLight,
    onPrimaryContainer = Color(0xFF5C1710),
    secondary = Jv.Turquoise,
    onSecondary = Color.White,
    secondaryContainer = Jv.TurquoiseLight,
    onSecondaryContainer = Color(0xFF00413B),
    tertiary = Jv.Violet,
    onTertiary = Color.White,
    tertiaryContainer = Jv.VioletLight,
    onTertiaryContainer = Color(0xFF2C1F7A),
    background = Jv.Cream,
    onBackground = Jv.Ink,
    surface = Jv.Cream,
    onSurface = Jv.Ink,
    surfaceVariant = Color(0xFFF6EDE3),
    onSurfaceVariant = Jv.InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFCF8),
    surfaceContainer = Color(0xFFFFF4E8),
    surfaceContainerHigh = Color(0xFFFFEFDF),
    surfaceContainerHighest = Color(0xFFFCE8D5),
    outline = Color(0xFFCBBFB3),
    outlineVariant = Jv.Line,
    error = Color(0xFFC62E2E),
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Nunito : une typographie ronde et lisible. */
val Nunito = FontFamily(nunito(400), nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))

private fun style(size: Int, weight: Int, line: Int) =
    TextStyle(fontFamily = Nunito, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp)

private val typography = Typography(
    displaySmall = style(34, 900, 40),
    headlineLarge = style(30, 900, 36),
    headlineMedium = style(26, 800, 32),
    headlineSmall = style(22, 800, 28),
    titleLarge = style(20, 800, 26),
    titleMedium = style(17, 700, 23),
    titleSmall = style(15, 700, 20),
    bodyLarge = style(16, 500, 23),
    bodyMedium = style(15, 500, 21),
    bodySmall = style(13, 500, 18),
    labelLarge = style(15, 800, 20),
    labelMedium = style(13, 700, 17),
    labelSmall = style(12, 700, 16),
)

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun JeVeuxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
}
