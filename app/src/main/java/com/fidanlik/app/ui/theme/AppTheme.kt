package com.fidanlik.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Doğal Yaprak Yeşili (#2E7D32) ve açık yeşil tonlarında renk şeması
private val AppColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EED8),
    onPrimaryContainer = Color(0xFF143D16),
    secondary = Color(0xFF4CAF50),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F5E9),
    onSecondaryContainer = Color(0xFF1B5E20),
    tertiary = Color(0xFFFF9800),
    onTertiary = Color.White,
    background = Color(0xFFF1F8F2),
    onBackground = Color(0xFF162918),
    surface = Color.White,
    onSurface = Color(0xFF162918),
    surfaceVariant = Color(0xFFE4F1E5),
    onSurfaceVariant = Color(0xFF4A634D),
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,   // Kartlar ve diyaloglar beyaz olur
    outline = Color(0xFFC4DBC6),
    outlineVariant = Color(0xFFDAE9DB)
)

// Dashboard ile uyumlu yuvarlak köşeler
private val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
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