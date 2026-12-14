package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Botanical Clinical Wellness Palette
val TealPrimary = Color(0xFF0E5F58)
val TealPrimaryDark = Color(0xFF0A4742)
val MintContainer = Color(0xFFCDEEE5)
val OnMintContainer = Color(0xFF062925)

val SageSecondary = Color(0xFF4B6B64)
val SageContainer = Color(0xFFDCEBE6)
val OnSageContainer = Color(0xFF142A25)

val TerracottaTertiary = Color(0xFFC85C42)
val TerracottaContainer = Color(0xFFFFDAD2)
val OnTerracottaContainer = Color(0xFF3E1007)

val SurfaceLight = Color(0xFFF7FAF8)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF0F5F2)
val SurfaceContainerLight = Color(0xFFE9F0EC)
val SurfaceContainerHighLight = Color(0xFFE1EAE5)
val OutlineLight = Color(0xFFBAC6C0)
val OutlineVariantLight = Color(0xFFD5E0DA)
val OnSurfaceLight = Color(0xFF15201D)
val OnSurfaceVariantLight = Color(0xFF44544F)

// Dark mode palette
val TealDarkPrimary = Color(0xFF7AD7C7)
val OnTealDarkPrimary = Color(0xFF003731)
val TealDarkContainer = Color(0xFF0B4E47)
val OnTealDarkContainer = Color(0xFF9DF3E3)

val SageDarkSecondary = Color(0xFFB3CCC5)
val OnSageDarkSecondary = Color(0xFF1F3530)
val SageDarkContainer = Color(0xFF354B46)
val OnSageDarkContainer = Color(0xFFCFE8E1)

val TerracottaDarkTertiary = Color(0xFFFFB4A3)
val OnTerracottaDarkTertiary = Color(0xFF5F1A0B)
val TerracottaDarkContainer = Color(0xFF832D1B)
val OnTerracottaDarkContainer = Color(0xFFFFDAD2)

val SurfaceDark = Color(0xFF0E1513)
val SurfaceContainerLowDark = Color(0xFF161F1C)
val SurfaceContainerDark = Color(0xFF1B2522)
val SurfaceContainerHighDark = Color(0xFF25302C)
val OutlineDark = Color(0xFF7D8E88)
val OutlineVariantDark = Color(0xFF3A4944)
val OnSurfaceDark = Color(0xFFE1EAE6)
val OnSurfaceVariantDark = Color(0xFFBAC8C2)

// Semantic Allergy Severity Levels (1 = Muy leve .. 5 = Crisis)
val SeverityLevel1 = Color(0xFF2A9D6F) // Muy leve / Sin síntomas
val SeverityLevel2 = Color(0xFF6BBF59) // Leve
val SeverityLevel3 = Color(0xFFE5A93B) // Moderado
val SeverityLevel4 = Color(0xFFE3743D) // Intenso
val SeverityLevel5 = Color(0xFFD14343) // Muy intenso / Crisis

fun severityColor(level: Int): Color = when (level) {
    1 -> SeverityLevel1
    2 -> SeverityLevel2
    3 -> SeverityLevel3
    4 -> SeverityLevel4
    5 -> SeverityLevel5
    else -> TealPrimary
}
