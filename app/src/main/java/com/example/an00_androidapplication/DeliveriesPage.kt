package com.example.an00_androidapplication

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

private fun dlDayAr(d: DayOfWeek) = when (d) {
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
}

private val MONTHS_AR = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
)

private fun dateAr(d: LocalDate) =
    "${dlDayAr(d.dayOfWeek)} ${d.dayOfMonth} ${MONTHS_AR[d.monthValue - 1]} ${d.year}"

private fun daysLeftText(today: LocalDate, dl: LocalDate, expired: Boolean): String {
    if (expired) return "انتهى الميعاد"
    val n = ChronoUnit.DAYS.between(today, dl)
    return when {
        n <= 0 -> "آخر يوم النهاردة"
        n == 1L -> "باقي يوم واحد"
        else -> "باقي $n يوم"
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

        sorted.forEachIndexed { i, d ->
            DeliveryCard(
                index = i + 1, d = d, now = now,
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

private fun openFile(ctx: Context, uriStr: String) {
    try {
        val uri = Uri.parse(uriStr)
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, ctx.contentResolver.getType(uri) ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(i)
    } catch (e: Exception) {
        Toast.makeText(ctx, "مش قادر أفتح الملف", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun DeliveryCard(
    index: Int, d: Delivery, now: LocalDateTime,
    onUpload: () -> Unit, onDelete: () -> Unit
) {
    val ctx = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val dl = LocalDateTime.parse(d.deadline)
    val expired = !dl.isAfter(now)
    val submitted = d.fileUri != null
    var showDetails by remember { mutableStateOf(false) }
    val isDark = scheme.background.luminance() < 0.5f

    val bg = when {
        submitted -> scheme.surface
        expired -> lerp(scheme.surface, Color.Black, if (isDark) 0.35f else 0.10f)
        else -> lerp(scheme.surface, Color.Black, if (isDark) 0.18f else 0.05f)
    }
    val border = if (submitted) BorderStroke(2.dp, scheme.onSurface)
    else BorderStroke(1.dp, scheme.outline)

    val errorColors = ButtonDefaults.buttonColors(
        containerColor = scheme.error, contentColor = scheme.onError
    )

    Card(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = border
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            InfoRow("#", index.toString())
            DashedDivider()
            InfoRow("العنوان", d.kind)
            DashedDivider()
            InfoRow("اسم المادة", d.course)
            DashedDivider()
            InfoRow("تاريخ الإضافة", d.added?.let { dateAr(LocalDate.parse(it)) } ?: "-")
            DashedDivider()
            InfoRow("آخر موعد للتسليم", dateAr(dl.toLocalDate()))
            if (submitted) {
                DashedDivider()
                InfoRow("الملف المسلَّم") {
                    Text(
                        d.fileName ?: "ملف", Modifier.weight(1f), fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End
                    )
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { d.fileUri?.let { openFile(ctx, it) } }) { Text("عرض") }
                }
            }
            DashedDivider()
            InfoRow("إجراءات") {
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { showDetails = true }) {
                        Icon(Icons.Filled.Visibility, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("التفاصيل")
                    }
                    when {
                        !expired -> Button(onClick = onUpload) {
                            Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسليم")
                        }
                        submitted -> Button(
                            onClick = {}, enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = scheme.primary.copy(alpha = 0.22f),
                                disabledContentColor = scheme.primary
                            )
                        ) { Text("تم التسليم") }
                        else -> Button(
                            onClick = {}, enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = scheme.error.copy(alpha = 0.22f),
                                disabledContentColor = scheme.error
                            )
                        ) { Text("انتهى") }
                    }
                    Button(onClick = onDelete, colors = errorColors) { Text("حذف") }
                }
            }
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text("تفاصيل التسليم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailLine("العنوان", d.kind)
                    DetailLine("اسم المادة", d.course)
                    DetailLine("تاريخ الإضافة", d.added?.let { dateAr(LocalDate.parse(it)) } ?: "-")
                    DetailLine("آخر موعد للتسليم", dateAr(dl.toLocalDate()))
                    DetailLine("المتبقي", daysLeftText(now.toLocalDate(), dl.toLocalDate(), expired))
                    DetailLine("الملف المسلَّم", d.fileName ?: "لا يوجد")
                }
            },
            confirmButton = { TextButton(onClick = { showDetails = false }) { Text("إغلاق") } }
        )
    }
}

@Composable
private fun InfoRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(104.dp)
        )
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    InfoRow(label) {
        Text(value, Modifier.weight(1f), fontSize = 15.sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun DashedDivider() {
    val c = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            c, Offset(0f, 0f), Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(112.dp)
        )
        Text(value, Modifier.weight(1f), fontSize = 14.sp)
    }
}

@Composable
private fun AddDeliveryDialog(onDismiss: () -> Unit, onAdd: (String, String, LocalDateTime) -> Unit) {
    val ctx = LocalContext.current
    var course by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(null) }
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
                    label = { Text("عنوان التسليم (مثال: تقرير المشروع)") }, singleLine = true,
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
                    Text(date?.let { dateAr(it) } ?: "اختار تاريخ آخر ميعاد")
                }
                if (msg.isNotEmpty()) Text(msg, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val d = date
                when {
                    course.isBlank() -> msg = "اكتب اسم المادة"
                    kind.isBlank() -> msg = "اكتب عنوان التسليم"
                    d == null -> msg = "اختار تاريخ آخر ميعاد"
                    d.isBefore(LocalDate.now()) -> msg = "اختار تاريخ النهاردة أو بعده"
                    // التاريخ بس: الميعاد بيخلص في آخر اليوم
                    else -> onAdd(course.trim(), kind.trim(), LocalDateTime.of(d, LocalTime.of(23, 59)))
                }
            }) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}