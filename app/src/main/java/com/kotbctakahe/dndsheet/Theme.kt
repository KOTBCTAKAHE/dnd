package com.kotbctakahe.dndsheet

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

data class Pal(
    val light: Boolean,
    val bg: Color, val panel: Color, val panel2: Color, val line: Color,
    val text: Color, val muted: Color,
    val gold: Color, val gold2: Color, val onGold: Color,
    val red: Color, val green: Color, val blue: Color, val violet: Color,
    val sunk: Color, val hpTop: Color, val onBg: Color,
    val redBg: Color, val redTx: Color, val greenBg: Color, val greenTx: Color, val blueBg: Color, val blueTx: Color,
    val minus: Color, val plus: Color, val tempTx: Color, val condTx: Color,
)

val DarkPal = Pal(
    false,
    Color(0xFF14110F), Color(0xFF1E1916), Color(0xFF28211D), Color(0xFF3A2F28),
    Color(0xFFF1E7DA), Color(0xFFA6978A),
    Color(0xFFD9AD5B), Color(0xFFF0CF86), Color(0xFF2A1B0B),
    Color(0xFFD0503F), Color(0xFF71B062), Color(0xFF6C9BD8), Color(0xFFA07AD8),
    Color(0xFF0D0B0A), Color(0xFF2A1D19), Color(0xFF3A2C17),
    Color(0xFF8E2F24), Color(0xFFFFF3F0), Color(0xFF2F4A29), Color(0xFFEAF7E5), Color(0xFF22354F), Color(0xFFE6EFFF),
    Color(0xFFF09A8E), Color(0xFFA6DC98), Color(0xFFBCD3F2), Color(0xFFF3B2A8),
)
val LightPal = Pal(
    true,
    Color(0xFFF3F0EA), Color(0xFFFFFFFF), Color(0xFFF4F0E9), Color(0xFFE2D9CC),
    Color(0xFF221C17), Color(0xFF766A5E),
    Color(0xFFC08F35), Color(0xFF8D6116), Color(0xFFFFFFFF),
    Color(0xFFC2412F), Color(0xFF3F8A35), Color(0xFF3B6FB5), Color(0xFF7A55B8),
    Color(0xFFE7E1D7), Color(0xFFFFF5EF), Color(0xFFFBEFD6),
    Color(0xFFFDE3DE), Color(0xFF9B2A1C), Color(0xFFE1F1DC), Color(0xFF2C6425), Color(0xFFDDE8F7), Color(0xFF234F8A),
    Color(0xFFC2412F), Color(0xFF3F8A35), Color(0xFF2F5D99), Color(0xFF9B2A1C),
)
val ParchPal = Pal(
    true,
    Color(0xFFE9DCBC), Color(0xFFF5EAD0), Color(0xFFECDFC0), Color(0xFFCDB486),
    Color(0xFF3A2A18), Color(0xFF7A6344),
    Color(0xFFA8752A), Color(0xFF7C4F12), Color(0xFFFFF6E2),
    Color(0xFFA5372A), Color(0xFF4D7A32), Color(0xFF3E6491), Color(0xFF6E4A9C),
    Color(0xFFDCCAA2), Color(0xFFF3E2C0), Color(0xFFECD59F),
    Color(0xFFECC8B8), Color(0xFF7A2418), Color(0xFFD6E1BD), Color(0xFF33521F), Color(0xFFCDDAE6), Color(0xFF28476B),
    Color(0xFFA5372A), Color(0xFF4D7A32), Color(0xFF2F5174), Color(0xFF7A2418),
)

val THEMES: Map<String, Pair<String, Pal>> = linkedMapOf(
    "dark" to ("Тёмная" to DarkPal),
    "light" to ("Светлая" to LightPal),
    "parchment" to ("Пергамент" to ParchPal),
)

val LocalPal = staticCompositionLocalOf { DarkPal }
val Serif = FontFamily.Serif
val GoldA = Color(0xFFF0CF86)
val GoldB = Color(0xFFD9AD5B)

@Composable
fun AppTheme(pal: Pal, content: @Composable () -> Unit) {
    val scheme = if (pal.light) lightColorScheme(
        primary = pal.gold, onPrimary = pal.onGold, secondary = pal.gold2, onSecondary = pal.onGold,
        background = pal.bg, onBackground = pal.text, surface = pal.panel, onSurface = pal.text,
        surfaceVariant = pal.panel2, onSurfaceVariant = pal.muted, outline = pal.line, outlineVariant = pal.line, error = pal.red,
        surfaceContainerLowest = pal.bg, surfaceContainerLow = pal.panel, surfaceContainer = pal.panel,
        surfaceContainerHigh = pal.panel2, surfaceContainerHighest = pal.panel2,
    ) else darkColorScheme(
        primary = pal.gold, onPrimary = pal.onGold, secondary = pal.gold2, onSecondary = pal.onGold,
        background = pal.bg, onBackground = pal.text, surface = pal.panel, onSurface = pal.text,
        surfaceVariant = pal.panel2, onSurfaceVariant = pal.muted, outline = pal.line, outlineVariant = pal.line, error = pal.red,
        surfaceContainerLowest = pal.bg, surfaceContainerLow = pal.panel, surfaceContainer = pal.panel,
        surfaceContainerHigh = pal.panel2, surfaceContainerHighest = pal.panel2,
    )
    CompositionLocalProvider(LocalPal provides pal) { MaterialTheme(colorScheme = scheme, content = content) }
}
