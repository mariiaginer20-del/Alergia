package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Editorial Warm Cream & Ink Wellness Palette (inspired by reference)
val WarmCreamBg = Color(0xFFF7F3EA)
val WarmCreamSurface = Color(0xFFFFFDF8)
val WarmCreamLow = Color(0xFFEFEAE0)
val WarmCreamHigh = Color(0xFFE7E1D4)
val WarmHairline = Color(0xFFDCD5C7)

val CharcoalInk = Color(0xFF181715)
val CharcoalMuted = Color(0xFF5D5A54)
val CharcoalSubtle = Color(0xFF8B867D)

// Signature Pastel Shapes & Highlights
val PastelYellow = Color(0xFFF2DA6E)
val PastelYellowSoft = Color(0xFFF9ECC0)
val PastelPink = Color(0xFFF4C2DF)
val PastelPinkSoft = Color(0xFFFAE2F0)
val PastelOlive = Color(0xFFB8C779)
val PastelOliveSoft = Color(0xFFE1E9BF)
val PastelBlue = Color(0xFFB8CEE8)
val PastelBlueSoft = Color(0xFFDEE9F6)
val PastelCoral = Color(0xFFE88B6E)

// Dark Mode Warm Obsidian Palette
val DarkWarmBg = Color(0xFF161513)
val DarkWarmSurface = Color(0xFF1F1D1A)
val DarkWarmLow = Color(0xFF272420)
val DarkWarmHigh = Color(0xFF312D28)
val DarkWarmOutline = Color(0xFF47423B)
val DarkWarmText = Color(0xFFF5F1E8)
val DarkWarmMuted = Color(0xFFB8B2A6)

// Semantic Allergy Severity Levels (1 = Muy leve .. 5 = Crisis)
val SeverityLevel1 = Color(0xFF8FAE53) // Olive sage
val SeverityLevel2 = Color(0xFF7FA8D9) // Soft periwinkle blue
val SeverityLevel3 = Color(0xFFE5C443) // Butter yellow
val SeverityLevel4 = Color(0xFFE48957) // Warm apricot coral
val SeverityLevel5 = Color(0xFFD15362) // Deep berry rose

fun severityColor(level: Int): Color = when (level) {
    1 -> SeverityLevel1
    2 -> SeverityLevel2
    3 -> SeverityLevel3
    4 -> SeverityLevel4
    5 -> SeverityLevel5
    else -> CharcoalInk
}

fun severityPastelBg(level: Int): Color = when (level) {
    1 -> PastelOliveSoft
    2 -> PastelBlueSoft
    3 -> PastelYellowSoft
    4 -> Color(0xFFFBE1D3)
    5 -> PastelPinkSoft
    else -> WarmCreamLow
}
