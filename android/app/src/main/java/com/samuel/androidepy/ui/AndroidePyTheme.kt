package com.samuel.androidepy.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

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

@Composable
fun AndroidePyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = IndustrialColors,
        shapes = androidx.compose.material3.Shapes(
            extraSmall = RoundedCornerShape(4.dp),
            small = RoundedCornerShape(6.dp),
            medium = RoundedCornerShape(10.dp),
            large = RoundedCornerShape(12.dp),
            extraLarge = RoundedCornerShape(16.dp)
        ),
        content = content
    )
}
