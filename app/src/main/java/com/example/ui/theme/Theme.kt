package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemePreset(
  val displayName: String,
  val isLight: Boolean,
  val bg: Color,
  val surface: Color,
  val container: Color,
  val containerHigh: Color,
  val hairline: Color,
  val primary: Color,
  val secondary: Color,
  val tertiary: Color,
) {
  NEON_LIME(
    displayName = "Neon Lime",
    isLight = false,
    bg = FaiBg,
    surface = FaiSurface,
    container = FaiContainer,
    containerHigh = FaiContainerHigh,
    hairline = FaiHairline,
    primary = NeonLime,
    secondary = Color(0xFFB5FF70),
    tertiary = CyanAccent,
  ),
  MONOCHROME(
    displayName = "OLED Mono",
    isLight = false,
    bg = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    container = Color(0xFF121212),
    containerHigh = Color(0xFF1B1B1B),
    hairline = Color(0xFF262626),
    primary = Color(0xFFF5F5F5),
    secondary = Color(0xFFB8B8B8),
    tertiary = Color(0xFF80FF1A),
  ),
  EMERALD(
    displayName = "Emerald",
    isLight = false,
    bg = Color(0xFF060E0B),
    surface = Color(0xFF0B1511),
    container = Color(0xFF101F19),
    containerHigh = Color(0xFF172B23),
    hairline = Color(0xFF1F382E),
    primary = MintAccent,
    secondary = CyanAccent,
    tertiary = VioletAccent,
  ),
  ICE_CYAN(
    displayName = "Ice Cyan",
    isLight = false,
    bg = Color(0xFF050A10),
    surface = Color(0xFF0B121B),
    container = Color(0xFF101A26),
    containerHigh = Color(0xFF172536),
    hairline = Color(0xFF1F3147),
    primary = CyanAccent,
    secondary = Color(0xFF9EEEFF),
    tertiary = VioletAccent,
  ),
  SIGNAL_AMBER(
    displayName = "Amber",
    isLight = false,
    bg = Color(0xFF0C0905),
    surface = Color(0xFF14100A),
    container = Color(0xFF1B150E),
    containerHigh = Color(0xFF261E14),
    hairline = Color(0xFF362A1B),
    primary = AmberStatus,
    secondary = Color(0xFFFFD885),
    tertiary = NeonLime,
  ),
  VIOLET_GLASS(
    displayName = "Violet",
    isLight = false,
    bg = Color(0xFF090611),
    surface = Color(0xFF100B1C),
    container = Color(0xFF161026),
    containerHigh = Color(0xFF211838),
    hairline = Color(0xFF2F234E),
    primary = VioletAccent,
    secondary = Color(0xFFD8C2FF),
    tertiary = CyanAccent,
  ),
  PAPER_LIGHT(
    displayName = "Paper Light",
    isLight = true,
    bg = PaperBg,
    surface = PaperSurface,
    container = PaperContainer,
    containerHigh = PaperContainerHigh,
    hairline = PaperHairline,
    primary = DeepLimeLight,
    secondary = Color(0xFF026E55),
    tertiary = Color(0xFF5637BA),
  ),
}

enum class UiDensity(val label: String, val cardPad: Dp, val listGap: Dp) {
  COMPACT("Compact", 10.dp, 8.dp),
  COZY("Cozy", 14.dp, 12.dp),
  SPACIOUS("Spacious", 18.dp, 16.dp),
}

enum class AnimationMode(val label: String) {
  FULL("Full Effects"),
  MINIMAL("Minimal"),
  OFF("Off"),
}

@Immutable
data class StudioColors(
  val isDark: Boolean,
  val amber: Color,
  val amberContainer: Color,
  val codeSurface: Color,
  val hairline: Color,
  val glowPrimary: Color,
  val glowSecondary: Color,
  val density: UiDensity,
  val cornerRadius: Dp,
  val codeFontSizeSp: Float,
  val borderWidth: Dp,
  val animationMode: AnimationMode,
  val showGlow: Boolean,
)

private val DefaultStudioColors =
  StudioColors(
    isDark = true,
    amber = AmberStatus,
    amberContainer = AmberContainerDark,
    codeSurface = CodeBgDark,
    hairline = FaiHairline,
    glowPrimary = Color(0x2880FF1A),
    glowSecondary = Color(0x164CE1FF),
    density = UiDensity.COZY,
    cornerRadius = 14.dp,
    codeFontSizeSp = 12f,
    borderWidth = 1.dp,
    animationMode = AnimationMode.FULL,
    showGlow = true,
  )

val LocalStudioColors = staticCompositionLocalOf { DefaultStudioColors }

@Composable
fun FaiTheme(
  preset: ThemePreset = ThemePreset.NEON_LIME,
  customAccentHex: String = "",
  fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA,
  fontScale: Float = 1.0f,
  codeFontSizeSp: Float = 12f,
  cornerRadiusDp: Float = 14f,
  density: UiDensity = UiDensity.COZY,
  glowIntensity: Float = 0.7f,
  showBorderHighlight: Boolean = true,
  animationMode: AnimationMode = AnimationMode.FULL,
  content: @Composable () -> Unit,
) {
  val accentOverride = parseHexColor(customAccentHex)
  val primary = accentOverride ?: preset.primary
  val isLight = preset.isLight
  val onPrimary = if (primary.luminance() > 0.45f) Color(0xFF071104) else Color(0xFFF6FAF6)
  val primaryContainer =
    if (isLight) primary.copy(alpha = 0.16f)
    else lerpColor(preset.bg, primary, 0.22f)
  val onPrimaryContainer = if (isLight) Color(0xFF0A1608) else lerpColor(primary, Color.White, 0.65f)
  val secondaryContainer =
    if (isLight) preset.secondary.copy(alpha = 0.15f)
    else lerpColor(preset.bg, preset.secondary, 0.20f)
  val onSecondaryContainer = if (isLight) Color(0xFF0A1608) else lerpColor(preset.secondary, Color.White, 0.65f)
  val tertiaryContainer =
    if (isLight) preset.tertiary.copy(alpha = 0.15f)
    else lerpColor(preset.bg, preset.tertiary, 0.22f)
  val onTertiaryContainer = if (isLight) Color(0xFF0D0A1A) else lerpColor(preset.tertiary, Color.White, 0.65f)

  val colorScheme =
    if (isLight) {
      lightColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = preset.secondary,
        onSecondary = Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = preset.tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = preset.bg,
        onBackground = PaperText,
        surface = preset.surface,
        onSurface = PaperText,
        surfaceVariant = preset.containerHigh,
        onSurfaceVariant = PaperMutedText,
        surfaceContainerLowest = PaperSurface,
        surfaceContainerLow = PaperContainerLow,
        surfaceContainer = preset.container,
        surfaceContainerHigh = preset.containerHigh,
        surfaceContainerHighest = PaperContainerHighest,
        outline = Color(0xFF839483),
        outlineVariant = preset.hairline,
        error = Color(0xFFBA1A2D),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD8),
        onErrorContainer = Color(0xFF410008),
      )
    } else {
      darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = preset.secondary,
        onSecondary = Color(0xFF081408),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = preset.tertiary,
        onTertiary = Color(0xFF0E081C),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = preset.bg,
        onBackground = WhiteText,
        surface = preset.surface,
        onSurface = WhiteText,
        surfaceVariant = preset.containerHigh,
        onSurfaceVariant = MutedSageText,
        surfaceContainerLowest = preset.bg,
        surfaceContainerLow = lerpColor(preset.bg, preset.container, 0.55f),
        surfaceContainer = preset.container,
        surfaceContainerHigh = preset.containerHigh,
        surfaceContainerHighest = lerpColor(preset.containerHigh, Color.White, 0.06f),
        outline = lerpColor(preset.hairline, Color.White, 0.14f),
        outlineVariant = preset.hairline,
        error = CoralError,
        onError = Color(0xFF2B0309),
        errorContainer = CoralContainer,
        onErrorContainer = Color(0xFFFFD8DC),
      )
    }

  val safeGlow = glowIntensity.coerceIn(0f, 1.5f)
  val studioColors =
    StudioColors(
      isDark = !isLight,
      amber = if (isLight) Color(0xFF9E6100) else AmberStatus,
      amberContainer = if (isLight) Color(0xFFFFE7BA) else AmberContainerDark,
      codeSurface = if (isLight) CodeBgLight else CodeBgDark,
      hairline = preset.hairline,
      glowPrimary = primary.copy(alpha = (if (isLight) 0.06f else 0.13f) * safeGlow),
      glowSecondary = preset.tertiary.copy(alpha = (if (isLight) 0.05f else 0.08f) * safeGlow),
      density = density,
      cornerRadius = cornerRadiusDp.coerceIn(6f, 24f).dp,
      codeFontSizeSp = codeFontSizeSp.coerceIn(10f, 16f),
      borderWidth = if (showBorderHighlight) 1.dp else 0.dp,
      animationMode = animationMode,
      showGlow = safeGlow > 0.02f,
    )

  val r = cornerRadiusDp.coerceIn(6f, 24f)
  val shapes =
    Shapes(
      extraSmall = RoundedCornerShape((r * 0.4f).dp),
      small = RoundedCornerShape((r * 0.7f).dp),
      medium = RoundedCornerShape(r.dp),
      large = RoundedCornerShape((r * 1.25f).coerceAtMost(28f).dp),
      extraLarge = RoundedCornerShape((r * 1.6f).coerceAtMost(32f).dp),
    )

  CompositionLocalProvider(LocalStudioColors provides studioColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildAppTypography(fontChoice, fontScale),
      shapes = shapes,
      content = content,
    )
  }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
  val f = fraction.coerceIn(0f, 1f)
  return Color(
    red = start.red + (end.red - start.red) * f,
    green = start.green + (end.green - start.green) * f,
    blue = start.blue + (end.blue - start.blue) * f,
    alpha = start.alpha + (end.alpha - start.alpha) * f,
  )
}
