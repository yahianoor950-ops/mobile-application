package com.example.an00_androidapplication

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

// الوضع الليلي (نفس الألوان القديمة بدون أي تغيير)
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

// الوضع النهاري: تركواز غامق عشان يبان على الخلفية الفاتحة
private val CalmTealLight = lightColorScheme(
    primary = Color(0xFF1E8F82),
    onPrimary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDEBE6),
    onSecondaryContainer = Color(0xFF0F1B24),
    background = Color(0xFFF1F7F7),
    onBackground = Color(0xFF0F1B24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1B24),
    surfaceVariant = Color(0xFFE3EEEF),
    onSurfaceVariant = Color(0xFF4A636B),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE9F2F2),
    surfaceContainerHighest = Color(0xFFE3EEEF),
    outline = Color(0xFFB7CBD0),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF)
)

@Composable
fun AppTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) CalmTeal else CalmTealLight) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}