package com.example.an00_androidapplication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private fun dlDayAr(d: DayOfWeek) = when (d) {
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
}

private fun fmt12(h: Int, m: Int): String {
    val hh = if (h % 12 == 0) 12 else h % 12
    return "$hh:${"%02d".format(m)} ${if (h < 12) "ص" else "م"}"
}

private fun remainingText(now: LocalDateTime, dl: LocalDateTime): String {
    val mins = Duration.between(now, dl).toMinutes()
    val d = mins / 1440
    val h = (mins % 1440) / 60
    val m = mins % 60
    return when {
        d > 0 -> "باقي $d يوم و $h ساعة"
        h > 0 -> "باقي $h ساعة و $m دقيقة"
        else -> "باقي $m دقيقة"
    }
}

private fun fileNameOf(ctx: Context, uri: Uri): String {
    ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
        val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (i >= 0 && c.moveToFirst()) return c.getString(i)
    }
    return "ملف"
}

@Composable
fun DeliveriesPage(student: Student, db: DBHelper) {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf(db.getDeliveries(student.email)) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var showAdd by remember { mutableStateOf(false) }
    var uploadingId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(30_000)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val id = uploadingId
        uploadingId = null
        if (uri != null && id != null) {
            val d = items.firstOrNull { it.id == id }
            // تأكيد على الوقت الحقيقي وقت الرفع
            if (d == null || !LocalDateTime.parse(d.deadline).isAfter(LocalDateTime.now())) {
                Toast.makeText(ctx, "فات ميعاد التسليم", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) { }
                db.markSubmitted(id, uri.toString(), fileNameOf(ctx, uri))
                items = db.getDeliveries(student.email)
            }
        }
    }

    val (open, closed) = items.partition { LocalDateTime.parse(it.deadline).isAfter(now) }
    val sorted = open.sortedBy { it.deadline } + closed.sortedByDescending { it.deadline }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("التسليمات", style = MaterialTheme.typography.headlineMedium)

        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text("+ إضافة تسليم")
        }

        if (sorted.isEmpty()) {
            Text("مفيش تسليمات لسه", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        sorted.forEach { d ->
            DeliveryCard(
                d = d, now = now,
                onUpload = {
                    uploadingId = d.id
                    picker.launch(arrayOf("*/*"))
                },
                onDelete = {
                    db.deleteDelivery(d.id)
                    items = db.getDeliveries(student.email)
                }
            )
        }
    }

    if (showAdd) {
        AddDeliveryDialog(
            onDismiss = { showAdd = false },
            onAdd = { course, kind, deadline ->
                db.addDelivery(student.email, course, kind, deadline.toString())
                items = db.getDeliveries(student.email)
                showAdd = false
            }
        )
    }
}

@Composable
private fun DeliveryCard(d: Delivery, now: LocalDateTime, onUpload: () -> Unit, onDelete: () -> Unit) {
    val dl = LocalDateTime.parse(d.deadline)
    val expired = !dl.isAfter(now)
    val submitted = d.fileUri != null
    val bg = if (expired) lerp(MaterialTheme.colorScheme.surface, Color.Black, 0.35f)
    else MaterialTheme.colorScheme.surface

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(d.course, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Text("النوع: ${d.kind}")
            Text("آخر ميعاد: ${dlDayAr(dl.dayOfWeek)} ${dl.dayOfMonth}/${dl.monthValue} " +
                    "الساعة ${fmt12(dl.hour, dl.minute)}")

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onUpload, enabled = !expired) {
                    Text(if (submitted) "تغيير الملف" else "رفع ملف")
                }
                if (submitted) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        d.fileName ?: "ملف", fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (submitted) {
                Text("✓ تم التسليم", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            } else {
                Text("✗ لم يسلم", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
            }
            Text(
                if (expired) "فات الميعاد" else remainingText(now, dl),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onDelete) { Text("حذف") }
        }
    }
}

@Composable
private fun AddDeliveryDialog(onDismiss: () -> Unit, onAdd: (String, String, LocalDateTime) -> Unit) {
    val ctx = LocalContext.current
    var course by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
    var time by remember { mutableStateOf<LocalTime?>(null) }
    var msg by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة تسليم") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = course, onValueChange = { course = it },
                    label = { Text("اسم المادة") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kind, onValueChange = { kind = it },
                    label = { Text("نوع التسليم (واجب، تقرير، مشروع...)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val n = LocalDate.now()
                        android.app.DatePickerDialog(
                            ctx,
                            { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                            n.year, n.monthValue - 1, n.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(date?.let { "${it.dayOfMonth}/${it.monthValue}/${it.year}" } ?: "اختار تاريخ آخر ميعاد")
                }
                OutlinedButton(
                    onClick = {
                        android.app.TimePickerDialog(
                            ctx,
                            { _, h, m -> time = LocalTime.of(h, m) },
                            12, 0, false
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(time?.let { fmt12(it.hour, it.minute) } ?: "اختار الوقت")
                }
                if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val d = date
                val t = time
                when {
                    course.isBlank() -> msg = "اكتب اسم المادة"
                    kind.isBlank() -> msg = "اكتب نوع التسليم"
                    d == null || t == null -> msg = "اختار التاريخ والوقت"
                    !LocalDateTime.of(d, t).isAfter(LocalDateTime.now()) -> msg = "الميعاد لازم يكون في المستقبل"
                    else -> onAdd(course.trim(), kind.trim(), LocalDateTime.of(d, t))
                }
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

