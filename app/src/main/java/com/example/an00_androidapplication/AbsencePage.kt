package com.example.an00_androidapplication

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

private fun absDayAr(d: DayOfWeek) = when (d) {
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
}

private fun absNorm(s: String) = s.trim().lowercase()
    .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
    .replace("ة", "ه").replace("ى", "ي")

private fun absMatchesDay(stored: String, d: DayOfWeek): Boolean {
    if (stored.isBlank()) return false
    val n = absNorm(stored)
    val en = d.name.lowercase()
    return n == absNorm(absDayAr(d)) || n == en || n == en.take(3)
}

private fun startMinutes(t: String): Int? {
    val p = t.trim().split(":")
    var h = p.getOrNull(0)?.toIntOrNull() ?: return null
    val m = p.getOrNull(1)?.toIntOrNull() ?: 0
    if (h in 1..7) h += 12
    return h * 60 + m
}

private data class Occ(
    val course: String, val type: String,
    val time: String, val place: String, val startMin: Int
)

private fun slotsFor(schedule: Map<String, CourseSlot>, d: DayOfWeek): List<Occ> {
    val out = mutableListOf<Occ>()
    for (s in schedule.values) {
        if (absMatchesDay(s.lecDay, d)) {
            val m = startMinutes(s.lecTime)
            if (m != null) out.add(Occ(s.course, "lec", s.lecTime, s.lecPlace, m))
        }
        if (absMatchesDay(s.secDay, d)) {
            val m = startMinutes(s.secTime)
            if (m != null) out.add(Occ(s.course, "sec", s.secTime, s.secPlace, m))
        }
    }
    return out.sortedBy { it.startMin }
}

private const val CLASS_MINUTES = 90
private const val GRACE_MINUTES = 10
private fun closeMinute(startMin: Int) = startMin + CLASS_MINUTES + GRACE_MINUTES
private fun phaseOf(nowMin: Int, startMin: Int) = when {
    nowMin < startMin -> 0
    nowMin < closeMinute(startMin) -> 1
    else -> 2
}

private fun runAutoAbsent(db: DBHelper, email: String, schedule: Map<String, CourseSlot>) {
    val now = LocalDateTime.now()
    val nowMin = now.hour * 60 + now.minute
    val start = LocalDate.parse(db.trackingStart(email))
    val have = db.getAttendance(email).map { "${it.course}|${it.type}|${it.date}" }.toHashSet()

    var d = start
    while (!d.isAfter(now.toLocalDate())) {
        for (o in slotsFor(schedule, d.dayOfWeek)) {
            if ("${o.course}|${o.type}|$d" in have) continue
            val closed = d.isBefore(now.toLocalDate()) || phaseOf(nowMin, o.startMin) == 2
            if (closed) db.setAttendance(email, o.course, o.type, d.toString(), "A", false)
        }
        d = d.plusDays(1)
    }
}

@Composable
fun AbsencePage(student: Student, db: DBHelper) {
    val schedule = remember { db.getSchedule(student.email) }
    var records by remember { mutableStateOf(emptyList<AttRecord>()) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var tab by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            runAutoAbsent(db, student.email, schedule)
            records = db.getAttendance(student.email)
            now = LocalDateTime.now()
            delay(15_000)
        }
    }

    val type = if (tab == 0) "lec" else "sec"
    val today = now.toLocalDate()
    val nowMin = now.hour * 60 + now.minute
    val todayItems = slotsFor(schedule, today.dayOfWeek).filter { it.type == type }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الغياب", style = MaterialTheme.typography.headlineMedium)

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("غياب المحاضرات") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("غياب السكاشن") })
        }

        Text(
            if (tab == 0) "محاضرات النهاردة" else "سكاشن النهاردة",
            fontSize = 17.sp, fontWeight = FontWeight.Bold
        )
        if (todayItems.isEmpty()) {
            Text("مفيش النهارده", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        todayItems.forEach { o ->
            val rec = records.firstOrNull {
                it.course == o.course && it.type == o.type && it.date == today.toString()
            }
            TodayCard(
                o = o,
                status = rec?.status,
                phase = phaseOf(nowMin, o.startMin),
                remaining = o.startMin + 10 - nowMin
            ) { st ->
                val n = LocalDateTime.now()
                if (phaseOf(n.hour * 60 + n.minute, o.startMin) == 1) {
                    db.setAttendance(student.email, o.course, o.type, today.toString(), st, true)
                    records = db.getAttendance(student.email)
                }
            }
        }

        Text("سجل الحضور", fontSize = 17.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 8.dp))
        AttendanceTable(records)
    }
}

@Composable
private fun TodayCard(
    o: Occ, status: String?, phase: Int, remaining: Int, onMark: (String) -> Unit
) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(o.time, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(o.course, fontWeight = FontWeight.SemiBold)
                    Text(o.place, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = status == "P",
                    enabled = phase == 1,
                    onCheckedChange = { if (it) onMark("P") }
                )
                Text("حاضر")
                Spacer(Modifier.width(16.dp))
                Checkbox(
                    checked = status == "A",
                    enabled = phase == 1,
                    onCheckedChange = { if (it) onMark("A") }
                )
                Text("غائب")
            }
            Text(
                when (phase) {
                    0 -> "التسجيل بيفتح الساعة ${o.time}"
                    1 -> "باقي $remaining دقيقة للتسجيل"
                    else -> if (status == "P") "تم تسجيل حضورك" else "اتسجلت غائب"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AttendanceTable(records: List<AttRecord>) {
    if (records.isEmpty()) {
        Text("لسه مفيش سجل", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text("المادة", Modifier.weight(2f), fontWeight = FontWeight.Bold)
                Text("النوع", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text("اليوم", Modifier.weight(1.4f), fontWeight = FontWeight.Bold)
                Text("الحالة", Modifier.weight(0.8f), fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(Modifier.padding(vertical = 6.dp))
            records
                .sortedWith(compareByDescending<AttRecord> { it.date }.thenBy { it.course })
                .forEach { r ->
                    val d = LocalDate.parse(r.date)
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(r.course, Modifier.weight(2f), fontSize = 13.sp)
                        Text(if (r.type == "lec") "محاضرة" else "سكشن", Modifier.weight(1f), fontSize = 13.sp)
                        Text("${absDayAr(d.dayOfWeek)} ${d.dayOfMonth}/${d.monthValue}",
                            Modifier.weight(1.4f), fontSize = 13.sp)
                        if (r.status == "P") {
                            Text("✓", Modifier.weight(0.8f), color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold)
                        } else {
                            Text("✗", Modifier.weight(0.8f), color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
        }
    }
}

