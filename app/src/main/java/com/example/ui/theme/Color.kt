package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// fAI.lol Signature Neon Lime Minimalist palette
val FaiBg = Color(0xFF050805)
val FaiSurface = Color(0xFF0A0F0A)
val FaiContainerLow = Color(0xFF0D130D)
val FaiContainer = Color(0xFF111811)
val FaiContainerHigh = Color(0xFF172017)
val FaiContainerHighest = Color(0xFF1F2B1F)
val FaiHairline = Color(0xFF1E2B1E)
val FaiOutline = Color(0xFF314431)

val NeonLime = Color(0xFF80FF1A)
val NeonLimeOn = Color(0xFF0A1D00)
val NeonLimeContainer = Color(0xFF1A3306)
val NeonLimeOnContainer = Color(0xFFD9FFAD)

val MintAccent = Color(0xFF38F2AF)
val CyanAccent = Color(0xFF4CE1FF)
val AmberStatus = Color(0xFFFFBE4F)
val AmberContainerDark = Color(0xFF352507)
val CoralError = Color(0xFFFF5C6C)
val CoralContainer = Color(0xFF47121A)
val VioletAccent = Color(0xFFB388FF)

val WhiteText = Color(0xFFF3F6F3)
val MutedSageText = Color(0xFF93A393)

// Light Paper palette
val PaperBg = Color(0xFFF4F6F4)
val PaperSurface = Color(0xFFFFFFFF)
val PaperContainerLow = Color(0xFFEDF1ED)
val PaperContainer = Color(0xFFE5EAE5)
val PaperContainerHigh = Color(0xFFDCE3DC)
val PaperContainerHighest = Color(0xFFD0D9D0)
val PaperHairline = Color(0xFFCBD4CB)
val PaperText = Color(0xFF0A120A)
val PaperMutedText = Color(0xFF4C5C4C)
val DeepLimeLight = Color(0xFF2B8A00)
val DeepLimeContainerLight = Color(0xFFD6F7C2)

// Syntax tokens
val CodeBgDark = Color(0xFF040704)
val CodeBgLight = Color(0xFF0C120C)
val SyntaxKey = Color(0xFF6CE6FF)
val SyntaxString = Color(0xFF80FF1A)
val SyntaxNumber = Color(0xFFFFC55C)
val SyntaxBool = Color(0xFFC29BFF)
val SyntaxPunct = Color(0xFF6F846F)
val SyntaxText = Color(0xFFE8F0E8)

// Curated custom accent swatches (hex string -> Color)
val AccentSwatches: List<Pair<String, Color>> =
  listOf(
    "" to Color.Transparent, // Preset default
    "#80FF1A" to Color(0xFF80FF1A), // fAI Lime
    "#38F2AF" to Color(0xFF38F2AF), // Mint
    "#4CE1FF" to Color(0xFF4CE1FF), // Cyber Cyan
    "#FFB830" to Color(0xFFFFB830), // Signal Amber
    "#B388FF" to Color(0xFFB388FF), // Violet
    "#FF5C93" to Color(0xFFFF5C93), // Hot Coral
    "#FF6E40" to Color(0xFFFF6E40), // Flame Orange
    "#F5F7F5" to Color(0xFFF5F7F5), // Pure White
    "#64B5F6" to Color(0xFF64B5F6), // Sky Blue
  )

fun parseHexColor(hex: String): Color? {
  val clean = hex.trim().removePrefix("#")
  if (clean.length != 6) return null
  return runCatching {
    Color(android.graphics.Color.parseColor("#$clean"))
  }.getOrNull()
}
