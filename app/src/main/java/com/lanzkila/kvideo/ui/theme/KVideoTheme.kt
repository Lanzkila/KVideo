package com.lanzkila.kvideo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KVideoDarkColors = darkColorScheme(
    primary = Color(0xFF79D5F5),
    onPrimary = Color(0xFF003544),
    primaryContainer = Color(0xFF124D61),
    onPrimaryContainer = Color(0xFFC4F0FF),
    secondary = Color(0xFFB6C9D3),
    onSecondary = Color(0xFF20333C),
    secondaryContainer = Color(0xFF344B56),
    onSecondaryContainer = Color(0xFFD2E8F0),
    tertiary = Color(0xFFB8D7C0),
    onTertiary = Color(0xFF20372A),
    background = Color(0xFF0B1116),
    onBackground = Color(0xFFE4EDF1),
    surface = Color(0xFF111A20),
    onSurface = Color(0xFFE4EDF1),
    surfaceVariant = Color(0xFF293942),
    onSurfaceVariant = Color(0xFFB8C8CF),
    outline = Color(0xFF71858F),
    outlineVariant = Color(0xFF3B4C55),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val KVideoLightColors = lightColorScheme(
    primary = Color(0xFF086A83),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBDEBFA),
    onPrimaryContainer = Color(0xFF001F29),
    secondary = Color(0xFF4A626D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0E7EF),
    onSecondaryContainer = Color(0xFF071F27),
    tertiary = Color(0xFF42664B),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F9FB),
    onBackground = Color(0xFF171D21),
    surface = Color(0xFFFAFCFD),
    onSurface = Color(0xFF171D21),
    surfaceVariant = Color(0xFFDCE7EC),
    onSurfaceVariant = Color(0xFF3F5058),
    outline = Color(0xFF6E7E86),
    outlineVariant = Color(0xFFBCCBD1),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

private val KVideoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KVideoTheme(
    content: @Composable () -> Unit,
) {
    val colorScheme = if (isSystemInDarkTheme()) {
        KVideoDarkColors
    } else {
        KVideoLightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = KVideoShapes,
        content = content,
    )
}
