package com.example.an00_androidapplication

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

private fun remNorm(s: String) = s.trim().lowercase()
    .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
    .replace("ة", "ه").replace("ى", "ي")

private val DAY_NAMES = mapOf(
    "السبت" to DayOfWeek.SATURDAY, "الاحد" to DayOfWeek.SUNDAY,
    "الاثنين" to DayOfWeek.MONDAY, "الثلاثاء" to DayOfWeek.TUESDAY,
    "الاربعاء" to DayOfWeek.WEDNESDAY, "الخميس" to DayOfWeek.THURSDAY,
    "الجمعه" to DayOfWeek.FRIDAY
)

private fun remDay(stored: String): DayOfWeek? {
    val n = remNorm(stored)
    if (n.isEmpty()) return null
    DAY_NAMES[n]?.let { return it }
    return DayOfWeek.values().firstOrNull {
        it.name.lowercase() == n || it.name.lowercase().take(3) == n
    }
}

private fun remMinutes(time: String): Int? {
    val p = time.trim().split(":")
    var h = p.getOrNull(0)?.toIntOrNull() ?: return null
    val m = p.getOrNull(1)?.toIntOrNull() ?: 0
    if (h in 1..7) h += 12
    return h * 60 + m
}

private fun fmtTime(h: Int, m: Int): String {
    val hh = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.ENGLISH, "%d:%02d %s", hh, m, if (h < 12) "ص" else "م")
}

object Reminders {
    private const val CHANNEL = "reminders"
    private const val ACTION = "com.example.an00_androidapplication.REMINDER"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "التذكيرات", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تذكير بالمحاضرات والسكاشن وديدلاين التسليمات"
            }
        )
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        if (!canNotify(ctx)) return
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) { }
    }

    fun setOwner(ctx: Context, email: String, db: DBHelper) {
        prefs(ctx).edit().putString("remEmail", email).apply()
        rescheduleAll(ctx, db)
    }

    fun clearOwner(ctx: Context) {
        cancelAll(ctx)
        prefs(ctx).edit().remove("remEmail").apply()
    }

    private fun pending(ctx: Context, code: Int, title: String?, text: String?, flag: Int): PendingIntent? {
        val i = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION)
        if (title != null) {
            i.putExtra("title", title)
            i.putExtra("text", text ?: "")
            i.putExtra("code", code)
        }
        return PendingIntent.getBroadcast(ctx, code, i, flag or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val p = prefs(ctx)
        p.getStringSet("remKeys", emptySet())?.forEach { s ->
            val code = s.toIntOrNull() ?: return@forEach
            pending(ctx, code, null, null, PendingIntent.FLAG_NO_CREATE)?.let {
                am.cancel(it)
                it.cancel()
            }
        }
        p.edit().remove("remKeys").apply()
    }

    private fun schedule(
        ctx: Context, am: AlarmManager, keys: MutableSet<String>,
        key: String, at: LocalDateTime, title: String, text: String
    ) {
        val code = key.hashCode()
        val pi = pending(ctx, code, title, text, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        keys.add(code.toString())
    }

    private fun classAlarm(
        ctx: Context, am: AlarmManager, keys: MutableSet<String>, now: LocalDateTime, lead: Int,
        course: String, kindAr: String, type: String, day: String, time: String, place: String
    ) {
        val dow = remDay(day) ?: return
        val mins = remMinutes(time) ?: return
        var date = now.toLocalDate()
        repeat(8) {
            if (date.dayOfWeek == dow) {
                val start = date.atStartOfDay().plusMinutes(mins.toLong())
                val fire = start.minusMinutes(lead.toLong())
                if (fire.isAfter(now)) {
                    schedule(
                        ctx, am, keys, "c|$course|$type", fire,
                        "$kindAr $course بعد ربع ساعة",
                        "المكان: " + place.ifBlank { "غير محدد" } + " • " + fmtTime(start.hour, start.minute)
                    )
                    return
                }
            }
            date = date.plusDays(1)
        }
    }

    fun rescheduleAll(ctx: Context, db: DBHelper = DBHelper(ctx)) {
        cancelAll(ctx)
        val p = prefs(ctx)
        val email = p.getString("remEmail", null) ?: return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val keys = mutableSetOf<String>()
        val now = LocalDateTime.now()

        if (p.getBoolean("remClass", false)) {
            val lead = 15
            db.getSchedule(email).values.forEach { s ->
                classAlarm(ctx, am, keys, now, lead, s.course, "محاضرة", "lec", s.lecDay, s.lecTime, s.lecPlace)
                classAlarm(ctx, am, keys, now, lead, s.course, "سكشن", "sec", s.secDay, s.secTime, s.secPlace)
            }
        }

        if (p.getBoolean("remDel", false)) {
            db.getDeliveries(email).filter { it.fileUri == null }.forEach { d ->
                val day = LocalDateTime.parse(d.deadline).toLocalDate()
                val before = day.minusDays(1).atTime(9, 0)
                val onDay = day.atTime(9, 0)
                if (before.isAfter(now)) {
                    schedule(
                        ctx, am, keys, "d|${d.id}|1", before,
                        "تسليم بكرة: ${d.kind}", "${d.course} • آخر ميعاد بكرة"
                    )
                }
                if (onDay.isAfter(now)) {
                    schedule(
                        ctx, am, keys, "d|${d.id}|0", onDay,
                        "آخر يوم لتسليم: ${d.kind}", "${d.course} • سلّمه النهاردة"
                    )
                }
            }
        }
        p.edit().putStringSet("remKeys", keys).apply()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: return
        Reminders.show(ctx, intent.getIntExtra("code", 0), title, intent.getStringExtra("text") ?: "")
        Reminders.rescheduleAll(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.rescheduleAll(ctx)
    }
}