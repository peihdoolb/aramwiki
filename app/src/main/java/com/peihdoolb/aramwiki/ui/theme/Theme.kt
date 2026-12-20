package com.peihdoolb.aramwiki.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AramColors {
    val Background = Color(0xFF0B1020)
    val Surface = Color(0xFF121931)
    val SurfaceElevated = Color(0xFF1A2444)
    val SurfaceMuted = Color(0xFF0F162B)
    val Border = Color(0xFF28355E)
    val BorderLight = Color(0xFF3A4C80)

    val Gold = Color(0xFFF0C869)
    val GoldSoft = Color(0x33F0C869)
    val Cyan = Color(0xFF38BDF8)
    val CyanSoft = Color(0x2838BDF8)
    val Emerald = Color(0xFF34D399)
    val EmeraldSoft = Color(0x2634D399)
    val Rose = Color(0xFFFB7185)
    val RoseSoft = Color(0x2EFA4B68)
    val Purple = Color(0xFFA78BFA)
    val PurpleSoft = Color(0x2CA78BFA)
    val Amber = Color(0xFFFBBF24)
    val AmberSoft = Color(0x28FBBF24)

    val TextPrimary = Color(0xFFEEF2FF)
    val TextSecondary = Color(0xFFA9B7D9)
    val TextMuted = Color(0xFF7282A8)

    fun tierColor(tier: String): Color = when (tier.uppercase()) {
        "EX" -> Color(0xFFFB7185)
        "T0" -> Color(0xFFFB7185)
        "S+" -> Color(0xFFF5C542)
        "T1" -> Color(0xFF38BDF8)
        "S" -> Color(0xFFC084FC)
        "A+" -> Color(0xFF38BDF8)
        "A" -> Color(0xFF60A5FA)
        "B" -> Color(0xFF34D399)
        "C" -> Color(0xFF94A3B8)
        "ĐẶC BIỆT" -> Color(0xFFA78BFA)
        else -> Color(0xFF64748B)
    }

    fun tierBg(tier: String): Color = tierColor(tier).copy(alpha = 0.18f)
}

private val DarkColors = darkColorScheme(
    primary = AramColors.Gold,
    onPrimary = Color(0xFF1A1405),
    primaryContainer = Color(0xFF332910),
    onPrimaryContainer = AramColors.Gold,
    secondary = AramColors.Cyan,
    onSecondary = Color(0xFF041D2E),
    secondaryContainer = Color(0xFF0E2B44),
    onSecondaryContainer = AramColors.Cyan,
    background = AramColors.Background,
    onBackground = AramColors.TextPrimary,
    surface = AramColors.Surface,
    onSurface = AramColors.TextPrimary,
    surfaceVariant = AramColors.SurfaceElevated,
    onSurfaceVariant = AramColors.TextSecondary,
    outline = AramColors.Border,
    outlineVariant = Color(0xFF1E2948),
    error = AramColors.Rose
)

private val AppTypography = Typography(
    titleLarge = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, color = AramColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = AramColors.TextPrimary),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AramColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, color = AramColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp, color = AramColors.TextSecondary),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, color = AramColors.TextMuted),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun AramWikiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = AppTypography,
        content = content
    )
}
