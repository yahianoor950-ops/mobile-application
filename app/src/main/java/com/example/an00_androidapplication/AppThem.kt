package com.example.an00_androidapplication

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val CalmTeal = darkColorScheme(
    primary = Color(0xFF5EC4B6),
    onPrimary = Color(0xFF06201C),
    background = Color(0xFF0F1B24),
    onBackground = Color(0xFFE8F1F2),
    surface = Color(0xFF172733),
    onSurface = Color(0xFFE8F1F2),
    onSurfaceVariant = Color(0xFF9DB4BC),
    outline = Color(0xFF35505E),
    error = Color(0xFFFF7A7A)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CalmTeal) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}