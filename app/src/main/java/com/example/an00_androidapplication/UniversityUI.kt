package com.example.an00_androidapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val UNI_SHORT = "MET"
const val UNI_NAME_EN = "Misr Engineering & Technology"
const val UNI_PORTAL = "Student Portal"

@Composable
fun UniLogo(size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        MetLogo(width = size * 0.80f)
    }
}

@Composable
fun brandBrush(): Brush {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return Brush.verticalGradient(
        if (dark) listOf(Color(0xFF14505A), Color(0xFF0F1B24))
        else listOf(Color(0xFF2AA898), Color(0xFF0E5A57))
    )
}

@Composable
fun UniBrand(compact: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        UniLogo(if (compact) 72.dp else 112.dp)
        Text(
            UNI_SHORT, fontSize = if (compact) 24.sp else 34.sp,
            fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = 4.sp
        )
        Text(
            UNI_NAME_EN, fontSize = if (compact) 12.sp else 14.sp,
            color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center
        )
        Box(
            Modifier.clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.18f))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(UNI_PORTAL, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    Box(Modifier.fillMaxSize().background(brandBrush())) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier.weight(1f).fillMaxWidth().statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                UniBrand(compact = false, modifier = Modifier.padding(horizontal = 24.dp))
            }
            Surface(
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            ) {
                Column(
                    Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("بوابة الطالب الذكية", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "تابع جدولك وغيابك وتسليماتك في مكان واحد",
                        fontSize = 14.sp, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Feature(Icons.Outlined.CalendarMonth, "الجداول", Modifier.weight(1f))
                        Feature(Icons.Outlined.EventAvailable, "الغياب", Modifier.weight(1f))
                        Feature(Icons.Outlined.Description, "التسليمات", Modifier.weight(1f))
                    }
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("ابدأ الآن", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
                    Text(
                        "© $UNI_SHORT • مشروع مادة تطبيقات الموبايل",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}