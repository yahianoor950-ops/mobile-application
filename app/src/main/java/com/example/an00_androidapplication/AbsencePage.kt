package com.example.an00_androidapplication

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
private const val GRACE_MINUTES = 0
private fun closeMinute(startMin: Int) = startMin + CLASS_MINUTES + GRACE_MINUTES
private fun phaseOf(nowMin: Int, startMin: Int) = when {
    nowMin < startMin -> 0
    nowMin < closeMinute(startMin) -> 1
    else -> 2
}

private val NAME_W = 128.dp
private val CELL_W = 46.dp
private val ROW_H = 64.dp
private val HEAD_H = 36.dp

fun runAutoAbsent(db: DBHelper, email: String, schedule: Map<String, CourseSlot>) {
    val now = LocalDateTime.now()
    val nowMin = now.hour * 60 + now.minute
    val start = LocalDate.parse(db.trackingStart(email))
    val existing = db.getAttendance(email)
    val have = existing.map { "${it.course}|${it.type}|${it.date}" }.toHashSet()
    val counts = HashMap<String, Int>()
    existing.forEach {
        val k = "${it.course}|${it.type}"
        counts[k] = (counts[k] ?: 0) + 1
    }

    var d = start
    while (!d.isAfter(now.toLocalDate())) {
        for (o in slotsFor(schedule, d.dayOfWeek)) {
            val key = "${o.course}|${o.type}|$d"
            val ck = "${o.course}|${o.type}"
            if (key in have || (counts[ck] ?: 0) >= SESSIONS) continue
            val closed = d.isBefore(now.toLocalDate()) || phaseOf(nowMin, o.startMin) == 2
            if (closed) {
                db.setAttendance(email, o.course, o.type, d.toString(), "A", false)
                have.add(key)
                counts[ck] = (counts[ck] ?: 0) + 1
            }
        }
        d = d.plusDays(1)
    }
}

@Composable
fun AbsencePage(student: Student, db: DBHelper) {
    val schedule = remember { db.getSchedule(student.email) }
    var records by remember { mutableStateOf(emptyList<AttRecord>()) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            runAutoAbsent(db, student.email, schedule)
            records = db.getAttendance(student.email)
            now = LocalDateTime.now()
            delay(15_000)
        }
    }

    val today = now.toLocalDate()
    val nowMin = now.hour * 60 + now.minute
    val todayOcc = slotsFor(schedule, today.dayOfWeek)
    val live = todayOcc.filter { phaseOf(nowMin, it.startMin) == 1 }
    val next = todayOcc.firstOrNull { phaseOf(nowMin, it.startMin) == 0 }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text("الغياب", style = MaterialTheme.typography.headlineMedium)
            Text(
                "تابع حضورك في كل حصة", fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LiveCard(live, next, todayOcc.isNotEmpty())

        AttTable("المحاضرات", "lec", student, db, schedule, records, todayOcc, nowMin, today) {
            records = it
        }
        AttTable("السكاشن", "sec", student, db, schedule, records, todayOcc, nowMin, today) {
            records = it
        }

        AbsenceSummary(
            "نسبة غياب المحاضرات",
            typeAbsences(student, schedule, records, "lec"), LEC_LIMIT_PCT
        )
        AbsenceSummary(
            "نسبة غياب السكاشن",
            typeAbsences(student, schedule, records, "sec"), SEC_LIMIT_PCT
        )
    }
}

private fun kindAr(type: String) = if (type == "lec") "محاضرة" else "سكشن"
@Composable
private fun LiveCard(live: List<Occ>, next: Occ?, hasToday: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val active = live.isNotEmpty()
    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = if (active) CardDefaults.cardColors(containerColor = scheme.primary.copy(alpha = 0.14f))
        else CardDefaults.cardColors(),
        border = if (active) BorderStroke(1.5.dp, scheme.primary) else null
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier.padding(top = 6.dp).size(10.dp).clip(RoundedCornerShape(50))
                    .background(if (active) scheme.primary else scheme.outline)
            )
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (active) "حصة شغالة دلوقتي" else "مفيش حصة شغالة دلوقتي",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = if (active) scheme.primary else scheme.onSurface
                )
                if (active) {
                    live.forEach {
                        Text(
                            it.course + " • " + kindAr(it.type) +
                                    (if (it.place.isNotBlank()) " • " + it.place else ""),
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        "علّم حضورك من المربع المضيء في الجدول قبل ما الوقت يخلص",
                        fontSize = 12.sp, color = scheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        when {
                            next != null -> "الحصة الجاية: " + next.course + " (" + kindAr(next.type) +
                                    ") الساعة " + next.time
                            hasToday -> "خلصت حصص النهاردة"
                            else -> "مفيش حصص النهاردة"
                        },
                        fontSize = 13.sp, color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun Modifier.bottomBorder(color: Color, enabled: Boolean = true): Modifier =
    if (!enabled) this else this.drawBehind {
        val th = 1.dp.toPx()
        drawLine(color, Offset(0f, size.height - th / 2), Offset(size.width, size.height - th / 2), th)
    }

@Composable
private fun AttTable(
    title: String,
    type: String,
    student: Student,
    db: DBHelper,
    schedule: Map<String, CourseSlot>,
    records: List<AttRecord>,
    todayOcc: List<Occ>,
    nowMin: Int,
    today: LocalDate,
    onRecords: (List<AttRecord>) -> Unit
) {
    val courses = student.courses.filter {
        val s = schedule[it]
        s != null && (if (type == "lec") s.lecDay else s.secDay).isNotBlank()
    }
    val scheme = MaterialTheme.colorScheme
    val line = scheme.outline.copy(alpha = 0.45f)
    val scroll = rememberScrollState()

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("✓ حضور", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.primary)
                Spacer(Modifier.width(12.dp))
                Text("✗ غياب", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = scheme.error)
            }

            if (courses.isEmpty()) {
                Text(
                    "لسه ما حددتش مواعيد " + title + " من تاب الجداول.",
                    fontSize = 13.sp, color = scheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth()) {
                    // عمود أسماء المواد (ثابت)
                    Column(Modifier.width(NAME_W)) {
                        Box(
                            Modifier.fillMaxWidth().height(HEAD_H).bottomBorder(line),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text("المادة", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                        }
                        courses.forEachIndexed { idx, c ->
                            val absent = records.count {
                                it.course == c && it.type == type && it.status == "A"
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .height(ROW_H)
                                    .bottomBorder(line, idx < courses.lastIndex)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    c, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "غياب: $absent", fontSize = 12.sp,
                                    color = if (absent > 0) scheme.error else scheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(Modifier.horizontalScroll(scroll)) {
                        Row(Modifier.bottomBorder(line)) {
                            for (i in 1..SESSIONS) {
                                Box(
                                    Modifier.width(CELL_W).height(HEAD_H),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$i", fontSize = 12.sp, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                        courses.forEachIndexed { idx, c ->
                            val sess = records
                                .filter { it.course == c && it.type == type }
                                .sortedBy { it.date }
                            val occ = todayOcc.firstOrNull { it.course == c && it.type == type }
                            val startMin = occ?.startMin
                            val inWindow = startMin != null && phaseOf(nowMin, startMin) == 1
                            val todayStr = today.toString()
                            val todayIdx = sess.indexOfFirst { it.date == todayStr }
                            val toggleIdx = when {
                                !inWindow -> -1
                                todayIdx >= 0 -> if (todayIdx < SESSIONS) todayIdx else -1
                                sess.size < SESSIONS -> sess.size
                                else -> -1
                            }

                            Row(Modifier.bottomBorder(line, idx < courses.lastIndex)) {
                                for (i in 0 until SESSIONS) {
                                    AttCell(
                                        status = sess.getOrNull(i)?.status,
                                        active = i == toggleIdx
                                    ) { checked ->
                                        val n = LocalDateTime.now()
                                        if (startMin != null &&
                                            phaseOf(n.hour * 60 + n.minute, startMin) == 1
                                        ) {
                                            if (checked) {
                                                db.setAttendance(student.email, c, type, todayStr, "P", true)
                                            } else {
                                                db.clearAttendance(student.email, c, type, todayStr)
                                            }
                                            onRecords(db.getAttendance(student.email))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun AbsenceSummary(title: String, items: List<CourseAbsence>, limit: Int) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "الحد المسموح $limit%", fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (items.isEmpty()) {
                Text(
                    "لسه ما حددتش مواعيد من تاب الجداول",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items.forEach { a ->
                val color = when {
                    a.ratio >= limit -> MaterialTheme.colorScheme.error
                    a.ratio >= limit * 0.6f -> Color(0xFFF0B54A)
                    else -> MaterialTheme.colorScheme.primary
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(a.course, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(color.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text("${a.percent}%", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = color)
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (a.ratio / limit).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = color,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                    Text(
                        "غياب ${a.absent} من ${a.total} حصة", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AttCell(status: String?, active: Boolean, onToggle: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(10.dp)
    val present = status == "P"
    val absent = status == "A" && !active
    val bg = when {
        present -> scheme.primary
        absent -> scheme.error.copy(alpha = 0.16f)
        active -> scheme.primary.copy(alpha = 0.10f)
        else -> Color.Transparent
    }
    val borderColor = when {
        present -> scheme.primary
        absent -> scheme.error
        active -> scheme.primary
        else -> scheme.outline.copy(alpha = 0.5f)
    }
    Box(Modifier.width(CELL_W).height(ROW_H), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(34.dp)
                .clip(shape)
                .background(bg)
                .border(if (active) 2.dp else 1.dp, borderColor, shape)
                .then(if (active) Modifier.clickable { onToggle(!present) } else Modifier),
            contentAlignment = Alignment.Center
        ) {
            when {
                present -> Text("✓", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = scheme.onPrimary)
                absent -> Text("✗", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = scheme.error)
                active -> Text("✓", fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    color = scheme.primary.copy(alpha = 0.35f))
                else -> {}
            }
        }
    }
}