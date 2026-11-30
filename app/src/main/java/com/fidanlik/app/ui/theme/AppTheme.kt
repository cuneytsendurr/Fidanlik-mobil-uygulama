package com.fidanlik.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Görseldeki indigo / mavi-mor palete yakın renk şeması
private val AppColors = lightColorScheme(
    primary = Color(0xFF5B5FEF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E5FF),
    onPrimaryContainer = Color(0xFF191B6B),
    secondary = Color(0xFF7C7FF2),
    tertiary = Color(0xFFFF9800),
    background = Color(0xFFF6F7FF),
    onBackground = Color(0xFF1C1D3A),
    surface = Color.White,
    onSurface = Color(0xFF1C1D3A),
    surfaceVariant = Color(0xFFECEDFB),
    onSurfaceVariant = Color(0xFF5A5C7A),
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White   // Kartlar ve diyaloglar beyaz olur
)

// Daha yuvarlak köşeler (kartlar medium şekli kullanır)
private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        shapes = AppShapes,
        content = content
    )
}