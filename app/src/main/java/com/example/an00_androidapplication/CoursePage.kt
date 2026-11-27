package com.example.an00_androidapplication
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DAYS = listOf("السبت", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")

@Composable
fun CoursePage(student: Student, db: DBHelper, onDone: () -> Unit, onLogout: () -> Unit) {
    var schedule by remember { mutableStateOf(db.getSchedule(student.email)) }
    var editing by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(32.dp))
            Text("جدول المواد", style = MaterialTheme.typography.headlineMedium)
            Text(student.name, style = MaterialTheme.typography.titleLarge)
            Text("المستوى ${student.term}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(student.courses) { course ->
                    CourseCard(
                        course = course,
                        slot = schedule[course],
                        onEdit = { editing = course }
                    )
                }
            }

            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) { Text("تم") }

            TextButton(onClick = onLogout, modifier = Modifier.padding(vertical = 8.dp)) {
                Text("تسجيل الخروج")
            }
        }

        editing?.let { course ->
            EditDialog(
                slot = schedule[course] ?: CourseSlot(course),
                onDismiss = { editing = null },
                onSave = {
                    db.saveSlot(student.email, it)
                    schedule = db.getSchedule(student.email)
                    editing = null
                }
            )
        }
    }
}

private fun describe(day: String, time: String, place: String): String {
    val parts = listOf(day, time, place).filter { it.isNotBlank() }
    return if (parts.isEmpty()) "لم يتم التحديد" else parts.joinToString(" • ")
}

@Composable
private fun CourseCard(course: String, slot: CourseSlot?, onEdit: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(course, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("المحاضرة: " + describe(slot?.lecDay ?: "", slot?.lecTime ?: "", slot?.lecPlace ?: ""))
            Text("السكشن: " + describe(slot?.secDay ?: "", slot?.secTime ?: "", slot?.secPlace ?: ""))
            TextButton(onClick = onEdit) { Text("تعديل المواعيد") }
        }
    }
}

private fun normalizeTime(t: String): String? {
    val s = t.trim()
        .map { if (it in '٠'..'٩') '0' + (it - '٠') else it }
        .joinToString("")
        .replace('.', ':')
    if (s.isEmpty()) return ""
    val m = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(s) ?: return null
    val h = m.groupValues[1].toInt()
    val mi = m.groupValues[2].toInt()
    return if (h in 0..23 && mi in 0..59) "$h:${m.groupValues[2]}" else null
}

@Composable
private fun EditDialog(slot: CourseSlot, onDismiss: () -> Unit, onSave: (CourseSlot) -> Unit) {
    var lecDay by remember { mutableStateOf(slot.lecDay) }
    var lecTime by remember { mutableStateOf(slot.lecTime) }
    var lecPlace by remember { mutableStateOf(slot.lecPlace) }
    var secDay by remember { mutableStateOf(slot.secDay) }
    var secTime by remember { mutableStateOf(slot.secTime) }
    var secPlace by remember { mutableStateOf(slot.secPlace) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(slot.course) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SlotFields("المحاضرة", lecDay, lecTime, lecPlace,
                    { lecDay = it }, { lecTime = it }, { lecPlace = it })
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SlotFields("السكشن", secDay, secTime, secPlace,
                    { secDay = it }, { secTime = it }, { secPlace = it })
                if (error) Text("اكتب الوقت بصيغة 10:30", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val lt = normalizeTime(lecTime)
                val st = normalizeTime(secTime)
                if (lt == null || st == null) {
                    error = true
                } else {
                    onSave(
                        slot.copy(
                            lecDay = lecDay, lecTime = lt, lecPlace = lecPlace.trim(),
                            secDay = secDay, secTime = st, secPlace = secPlace.trim()
                        )
                    )
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
@Composable
private fun SlotFields(
    title: String,
    day: String, time: String, place: String,
    onDay: (String) -> Unit, onTime: (String) -> Unit, onPlace: (String) -> Unit
) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    DayPicker(day, onDay)
    OutlinedTextField(
        value = time, onValueChange = onTime,
        label = { Text("الوقت (مثال 10:30)") }, singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = place, onValueChange = onPlace,
        label = { Text("المكان") }, singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DayPicker(day: String, onDay: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(if (day.isBlank()) "اختار اليوم" else day)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DAYS.forEach { d ->
                DropdownMenuItem(text = { Text(d) }, onClick = { onDay(d); open = false })
            }
        }
    }
}