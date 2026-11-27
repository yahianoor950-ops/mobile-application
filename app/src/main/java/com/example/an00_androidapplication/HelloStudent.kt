package com.example.an00_androidapplication
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

private data class TodayItem(val time: String, val course: String, val place: String)

private fun dayAr(d: DayOfWeek) = when (d) {
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
}

private fun String.norm() = trim().lowercase()
    .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
    .replace("ة", "ه").replace("ى", "ي")

private fun matchesDay(stored: String, d: DayOfWeek): Boolean {
    if (stored.isBlank()) return false
    val n = stored.norm()
    val en = d.name.lowercase()
    return n == dayAr(d).norm() || n == en || n == en.take(3)
}

// بيحوّل الوقت المخزّن (ساعة بدون صباحًا/مساءً) لدقايق من نص الليل، مع افتراض
// إن محاضرات الجامعة من الصبح للمغرب بس: الساعات من 1 لـ 7 معناها بعد الضهر (+12)،
// ومن 8 لـ 12 معناها صباحًا زي ما هي من غير تعديل.
private fun startMinutes(time: String): Int? {
    if (time.isBlank()) return null
    val parts = time.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val realHour = if (h in 1..7) h + 12 else h
    return realHour * 60 + m
}

// المحاضرة بتتحسب "انتهت" بعد ساعة ونص من بدايتها
private fun isEnded(time: String): Boolean {
    val start = startMinutes(time) ?: return false
    val now = LocalTime.now()
    val nowMinutes = now.hour * 60 + now.minute
    return nowMinutes > start + 90
}

@Composable
fun HelloStudent(
    s: Student,
    db: DBHelper,
    absenceWarning: String? = null,
    deliveriesCount: Int? = null,
    absenceLimit: String? = null
) {
    val today = LocalDate.now().dayOfWeek
    val schedule = remember { db.getSchedule(s.email) }

    val lectures = schedule.values
        .filter { matchesDay(it.lecDay, today) }
        .map { TodayItem(it.lecTime, it.course, it.lecPlace) }
        .sortedBy { it.time }
    val sections = schedule.values
        .filter { matchesDay(it.secDay, today) }
        .map { TodayItem(it.secTime, it.course, it.secPlace) }
        .sortedBy { it.time }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        // Header
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp)) {
                Text("أهلا ${s.name}", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(4.dp))
                Text("${dayAr(today)}، خلي يومك منظم",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            // كارت الطالب
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(s.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("المستوي: ${s.term}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (absenceWarning != null) {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.15f))) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(absenceWarning, color = MaterialTheme.colorScheme.error)
                    }
                }
            }


            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Filled.MenuBook, lectures.size.toString(), "محاضرات اليوم", Modifier.weight(1f))
                StatCard(Icons.Filled.Science, sections.size.toString(), "سكاشن اليوم", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Filled.Assignment, deliveriesCount?.toString() ?: "--", "التسليمات", Modifier.weight(1f))
                StatCard(Icons.Filled.EventBusy, absenceLimit ?: "--", "حد الغياب", Modifier.weight(1f))
            }

            TodaySection("محاضرات النهاردة", lectures)
            TodaySection("سكاشن النهاردة", sections)
        }
    }
}

@Composable
private fun StatCard(icon: ImageVector, number: String, label: String, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(number, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TodaySection(title: String, items: List<TodayItem>) {
    Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
    if (items.isEmpty()) {
        Text("مفيش النهارده", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    items.forEach {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(it.time, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(it.course, fontWeight = FontWeight.SemiBold)
                    Text(it.place, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isEnded(it.time)) {
                    Text(
                        "انتهت",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}