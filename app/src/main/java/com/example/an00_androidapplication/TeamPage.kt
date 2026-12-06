package com.example.an00_androidapplication

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Member(
    val name: String,
    val role: String,
    val color: Color,
    val leader: Boolean = false
)

private val team = listOf(
    Member("Yahia Noor Mohammed", "Team Leader", Color(0xFF4C8DFF), leader = true),
    Member("Mostafa Magdy", "Team Member", Color(0xFF3DBE7A)),
    Member("Samah Mohammed", "Team Member", Color(0xFFE59A3C)),
    Member("Hanen Abd Elhady", "Team Member", Color(0xFFB58CFF))
)

@Composable
fun TeamPage(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("رجوع") }
            Spacer(Modifier.width(12.dp))
            Text(
                "فريق العمل", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "MET Student Helper", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("مشروع مادة تطبيقات الموبايل")
                Text(
                    "المستوى الثالث - علوم حاسب",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        team.forEach { MemberCard(it) }
    }
}

@Composable
private fun MemberCard(m: Member) {
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = if (m.leader) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(m.color, 64.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(m.name, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    m.role, fontSize = 13.sp,
                    fontWeight = if (m.leader) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (m.leader) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Avatar(color: Color, diameter: Dp) {
    Box(Modifier.size(diameter).clip(CircleShape).background(color)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width
            val body = Color.White.copy(alpha = 0.92f)
            drawCircle(body, radius = w * 0.2f, center = Offset(w / 2f, w * 0.38f))
            drawOval(
                body,
                topLeft = Offset(w * 0.17f, w * 0.64f),
                size = Size(w * 0.66f, w * 0.62f)
            )
        }
    }
}

