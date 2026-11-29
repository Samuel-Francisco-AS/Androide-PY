package com.samuel.androidepy.ui

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared geometry for the Industrial Futurist visual language.
 * Kept in the theme package so shell and destination surfaces use one definition.
 */
internal object AndroidePyGeometry {
    val Control = CutCornerShape(
        topStart = 0.dp,
        topEnd = 6.dp,
        bottomEnd = 0.dp,
        bottomStart = 6.dp
    )
    val Panel = CutCornerShape(
        topStart = 0.dp,
        topEnd = 10.dp,
        bottomEnd = 0.dp,
        bottomStart = 10.dp
    )
    val Drawer = CutCornerShape(topEnd = 12.dp, bottomEnd = 12.dp)
}

private val IndustrialColors = darkColorScheme(
    primary = Color(0xFFF0B83E),
    onPrimary = Color(0xFF201707),
    primaryContainer = Color(0xFF332714),
    onPrimaryContainer = Color(0xFFF1EDE4),
    secondary = Color(0xFFD6A44C),
    onSecondary = Color(0xFF201707),
    secondaryContainer = Color(0xFF342817),
    onSecondaryContainer = Color(0xFFF1EDE4),
    tertiary = Color(0xFF79C2A0),
    onTertiary = Color(0xFF092017),
    background = Color(0xFF070908),
    onBackground = Color(0xFFF1EDE4),
    surface = Color(0xFF131613),
    onSurface = Color(0xFFF1EDE4),
    surfaceVariant = Color(0xFF1C1E19),
    onSurfaceVariant = Color(0xFFB9B2A5),
    surfaceTint = Color(0xFFF0B83E),
    outline = Color(0xFF383327),
    outlineVariant = Color(0xFF2B2A23),
    error = Color(0xFFE38F83),
    onError = Color(0xFF2A100D),
    errorContainer = Color(0xFF44211C),
    onErrorContainer = Color(0xFFFFDAD4)
)

private val IndustrialTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        ),
        labelSmall = base.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.7.sp
        )
    )
}

private val IndustrialShapes = Shapes(
    extraSmall = CutCornerShape(2.dp),
    small = CutCornerShape(4.dp),
    medium = AndroidePyGeometry.Control,
    large = CutCornerShape(8.dp),
    extraLarge = AndroidePyGeometry.Panel
)

@Composable
fun AndroidePyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IndustrialColors,
        typography = IndustrialTypography,
        shapes = IndustrialShapes,
        content = content
    )
}
