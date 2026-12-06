package com.example.an00_androidapplication
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate

private val SCHEDULE_DAYS = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

private val LEC_COLOR = Color(0xFF4C8DFF)
private val SEC_COLOR = Color(0xFF3DBE7A)

private data class ScheduleEvent(
    val time: String,
    val course: String,
    val isLec: Boolean,
    val place: String
)
private fun timeToMinutes(t: String): Int {
    if (t.isBlank()) return Int.MAX_VALUE
    val parts = t.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return Int.MAX_VALUE
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val realHour = if (h in 1..7) h + 12 else h
    return realHour * 60 + m
}

private fun prettyTime(t: String): String {
    val mins = timeToMinutes(t)
    if (mins == Int.MAX_VALUE) return "الوقت غير محدد"
    val h = mins / 60
    val m = mins % 60
    val hh = if (h % 12 == 0) 12 else h % 12
    return "$hh:${String.format(java.util.Locale.ENGLISH, "%02d", m)} ${if (h < 12) "ص" else "م"}"
}

@Composable
fun SchedulePage(student: Student, db: DBHelper, onEditClick: () -> Unit) {
    val schedule = db.getSchedule(student.email)
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            today = LocalDate.now()
        }
    }
    val todayIdx = (today.dayOfWeek.value + 1) % 7

    val eventsByDay = SCHEDULE_DAYS.associateWith { day ->
        schedule.values.flatMap { slot ->
            buildList {
                if (slot.lecDay == day) add(ScheduleEvent(slot.lecTime, slot.course, true, slot.lecPlace))
                if (slot.secDay == day) add(ScheduleEvent(slot.secTime, slot.course, false, slot.secPlace))
            }
        }.sortedBy { timeToMinutes(it.time) }
    }
    val hasAny = eventsByDay.values.any { it.isNotEmpty() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("الجدول الدراسي", style = MaterialTheme.typography.headlineMedium)
                Text(student.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onEditClick) {
                Icon(Icons.Filled.Edit, contentDescription = "تعديل المواعيد")
            }
        }

        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (!hasAny) {
                item {
                    Text(
                        "لسه ما حددتش مواعيد. دوس على القلم فوق.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SCHEDULE_DAYS.forEach { day ->
                val list = eventsByDay[day] ?: emptyList()
                if (list.isNotEmpty()) {
                    item { DayHeader(day, isToday = SCHEDULE_DAYS.indexOf(day) == todayIdx) }
                    items(list) { e ->
                        Box(Modifier.padding(bottom = 10.dp)) { ScheduleCard(e) }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun DayHeader(day: String, isToday: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isToday) primary.copy(alpha = 0.18f) else Color.Transparent)
            .padding(
                horizontal = if (isToday) 12.dp else 0.dp,
                vertical = if (isToday) 8.dp else 0.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            day, fontWeight = FontWeight.Bold, fontSize = 17.sp,
            color = if (isToday) primary else Color.Unspecified
        )
        if (isToday) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primary)
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    "النهاردة", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        HorizontalDivider(
            Modifier.weight(1f),
            color = if (isToday) primary else DividerDefaults.color
        )
    }
}

@Composable
private fun ScheduleCard(e: ScheduleEvent) {
    val color = if (e.isLec) LEC_COLOR else SEC_COLOR
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.14f))
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(color))
            Column(
                Modifier.padding(12.dp).weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        prettyTime(e.time), fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(color)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            if (e.isLec) "محاضرة" else "سكشن",
                            fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White
                        )
                    }
                }
                Text(e.course, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = color, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        e.place.ifBlank { "المكان غير محدد" },
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}