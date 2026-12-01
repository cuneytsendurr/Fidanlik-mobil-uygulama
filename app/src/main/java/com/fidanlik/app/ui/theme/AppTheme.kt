package com.fidanlik.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Doğal Yaprak Yeşili (#2E7D32), temiz beyaz zemin ve yumuşak adaçayı (sage) kart tonları
private val AppColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEAD5),
    onPrimaryContainer = Color(0xFF163518),
    secondary = Color(0xFF557A46),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFF4EC),
    onSecondaryContainer = Color(0xFF1E351B),
    tertiary = Color(0xFFFF9800),
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1B2219),
    surface = Color.White,
    onSurface = Color(0xFF1B2219),
    surfaceVariant = Color(0xFFF3F6F0),
    onSurfaceVariant = Color(0xFF6B7568),
    surfaceContainerLow = Color(0xFFF8FAF6),
    surfaceContainer = Color(0xFFF3F6F0),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = Color(0xFFDCE3D8),
    outlineVariant = Color(0xFFEAF0E6)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
