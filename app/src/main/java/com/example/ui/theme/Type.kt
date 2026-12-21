package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFontFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
  Font(R.font.space_grotesk, FontWeight.Bold),
)

val PlusJakartaSansFontFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

enum class AppFontChoice(val label: String) {
  SPACE_GROTESK("Space Grotesk"),
  PLUS_JAKARTA("Plus Jakarta"),
  JETBRAINS_MONO("JetBrains Mono"),
}

fun buildAppTypography(
  fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
  scale: Float = 1.0f,
): Typography {
  val bodyFamily =
    when (fontChoice) {
      AppFontChoice.SPACE_GROTESK -> SpaceGroteskFontFamily
      AppFontChoice.PLUS_JAKARTA -> PlusJakartaSansFontFamily
      AppFontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    }
  val displayFamily =
    when (fontChoice) {
      AppFontChoice.JETBRAINS_MONO -> JetBrainsMonoFontFamily
      else -> SpaceGroteskFontFamily
    }
  val s = scale.coerceIn(0.85f, 1.25f)

  return Typography(
    displaySmall =
      TextStyle(
        fontFamily = displayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (30f * s).sp,
        lineHeight = (36f * s).sp,
        letterSpacing = (-0.6).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = displayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (24f * s).sp,
        lineHeight = (30f * s).sp,
        letterSpacing = (-0.4).sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = displayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (20f * s).sp,
        lineHeight = (26f * s).sp,
        letterSpacing = (-0.25).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = displayFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (18f * s).sp,
        lineHeight = (24f * s).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * s).sp,
        lineHeight = (21f * s).sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13f * s).sp,
        lineHeight = (18f * s).sp,
        letterSpacing = 0.1.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (15f * s).sp,
        lineHeight = (22f * s).sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * s).sp,
        lineHeight = (20f * s).sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * s).sp,
        lineHeight = (17f * s).sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = bodyFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (13f * s).sp,
        lineHeight = (18f * s).sp,
      ),
    labelMedium =
      TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * s).sp,
        lineHeight = (15f * s).sp,
        letterSpacing = 0.2.sp,
      ),
    labelSmall =
      TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (10f * s).sp,
        lineHeight = (14f * s).sp,
        letterSpacing = 0.3.sp,
      ),
  )
}

fun buildCodeStyle(codeFontSizeSp: Float): TextStyle =
  TextStyle(
    fontFamily = JetBrainsMonoFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = codeFontSizeSp.coerceIn(10f, 16f).sp,
    lineHeight = (codeFontSizeSp.coerceIn(10f, 16f) * 1.48f).sp,
  )
