package com.example.an00_androidapplication

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

data class Student(
    val name: String,
    val age: Int,
    val term: String,
    val email: String,
    val coursesCount: Int,
    val courses: List<String>
)

data class CourseSlot(
    val course: String,
    val lecDay: String = "",
    val lecTime: String = "",
    val lecPlace: String = "",
    val secDay: String = "",
    val secTime: String = "",
    val secPlace: String = ""
)
data class AttRecord(
    val course: String,
    val type: String,
    val date: String,
    val status: String
)
data class Delivery(
    val id: Long,
    val course: String,
    val kind: String,
    val deadline: String,
    val fileName: String?,
    val fileUri: String?,
    val added: String? = null
)
class DBHelper(context: Context) :
    SQLiteOpenHelper(context, "student_db", null, 5) {

    private val appCtx: Context = context.applicationContext

    // بعد أي تعديل في المواعيد أو التسليمات بنجهز التذكيرات من جديد
    private fun resync() {
        try { Reminders.rescheduleAll(appCtx, this) } catch (_: Exception) { }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE students(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                age INTEGER NOT NULL,
                term TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE,
                password TEXT NOT NULL,
                courses_count INTEGER NOT NULL,
                courses TEXT NOT NULL
            )"""
        )
        createSchedule(db)
        createAttendance(db)
        createDeliveries(db)
    }

    private fun createSchedule(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS schedule(
                email TEXT NOT NULL,
                course TEXT NOT NULL,
                lec_day TEXT, lec_time TEXT, lec_place TEXT,
                sec_day TEXT, sec_time TEXT, sec_place TEXT,
                PRIMARY KEY (email, course)
            )"""
        )
    }


    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        if (old < 2) createSchedule(db)
        if (old < 3) createAttendance(db)
        if (old < 4) createDeliveries(db)
        if (old == 4) db.execSQL("ALTER TABLE deliveries ADD COLUMN added TEXT")
    }

    private fun hash(p: String): String =
        MessageDigest.getInstance("SHA-256").digest(p.toByteArray())
            .joinToString("") { "%02x".format(it) }

    fun signUp(
        name: String, age: Int, term: String, email: String,
        password: String, courses: List<String>
    ): Boolean {
        val cv = ContentValues().apply {
            put("name", name)
            put("age", age)
            put("term", term)
            put("email", email.trim().lowercase())
            put("password", hash(password))
            put("courses_count", courses.size)
            put("courses", courses.joinToString("||"))
        }
        return writableDatabase.insert("students", null, cv) != -1L
    }

    fun login(email: String, password: String): Student? {
        val c = readableDatabase.rawQuery(
            "SELECT name, age, term, email, courses_count, courses " +
                    "FROM students WHERE email=? AND password=?",
            arrayOf(email.trim().lowercase(), hash(password))
        )
        c.use {
            if (!it.moveToFirst()) return null
            return Student(
                name = it.getString(0),
                age = it.getInt(1),
                term = it.getString(2),
                email = it.getString(3),
                coursesCount = it.getInt(4),
                courses = it.getString(5).split("||").filter { s -> s.isNotBlank() }
            )
        }
    }



    fun saveSlot(email: String, s: CourseSlot) {
        val cv = ContentValues().apply {
            put("email", email)
            put("course", s.course)
            put("lec_day", s.lecDay)
            put("lec_time", s.lecTime)
            put("lec_place", s.lecPlace)
            put("sec_day", s.secDay)
            put("sec_time", s.secTime)
            put("sec_place", s.secPlace)
        }
        writableDatabase.insertWithOnConflict(
            "schedule", null, cv, SQLiteDatabase.CONFLICT_REPLACE
        )
        resync()
    }

    fun getSchedule(email: String): Map<String, CourseSlot> {
        val result = mutableMapOf<String, CourseSlot>()
        val c = readableDatabase.rawQuery(
            "SELECT course, lec_day, lec_time, lec_place, sec_day, sec_time, sec_place " +
                    "FROM schedule WHERE email=?",
            arrayOf(email)
        )
        c.use {
            while (it.moveToNext()) {
                val slot = CourseSlot(
                    course = it.getString(0),
                    lecDay = it.getString(1) ?: "",
                    lecTime = it.getString(2) ?: "",
                    lecPlace = it.getString(3) ?: "",
                    secDay = it.getString(4) ?: "",
                    secTime = it.getString(5) ?: "",
                    secPlace = it.getString(6) ?: ""
                )
                result[slot.course] = slot
            }
        }
        return result
    }

    private fun createAttendance(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS attendance(
                email TEXT NOT NULL, course TEXT NOT NULL, type TEXT NOT NULL,
                date TEXT NOT NULL, status TEXT NOT NULL,
                PRIMARY KEY (email, course, type, date)
            )"""
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS att_start(
                email TEXT PRIMARY KEY, start_date TEXT NOT NULL
            )"""
        )
    }

    fun setAttendance(
        email: String, course: String, type: String,
        date: String, status: String, overwrite: Boolean
    ) {
        val cv = ContentValues().apply {
            put("email", email); put("course", course); put("type", type)
            put("date", date); put("status", status)
        }
        writableDatabase.insertWithOnConflict(
            "attendance", null, cv,
            if (overwrite) SQLiteDatabase.CONFLICT_REPLACE else SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    // إلغاء تسجيل حضور حصة (لو الطالب شال العلامة وهو لسه جوه وقت الحصة)
    fun clearAttendance(email: String, course: String, type: String, date: String) {
        writableDatabase.delete(
            "attendance", "email=? AND course=? AND type=? AND date=?",
            arrayOf(email, course, type, date)
        )
    }

    fun getAttendance(email: String): List<AttRecord> {
        val list = mutableListOf<AttRecord>()
        val c = readableDatabase.rawQuery(
            "SELECT course, type, date, status FROM attendance WHERE email=?",
            arrayOf(email)
        )
        c.use {
            while (it.moveToNext()) {
                list.add(AttRecord(it.getString(0), it.getString(1), it.getString(2), it.getString(3)))
            }
        }
        return list
    }

    fun trackingStart(email: String): String {
        val c = readableDatabase.rawQuery(
            "SELECT start_date FROM att_start WHERE email=?", arrayOf(email)
        )
        c.use { if (it.moveToFirst()) return it.getString(0) }
        val today = java.time.LocalDate.now().toString()
        val cv = ContentValues().apply {
            put("email", email); put("start_date", today)
        }
        writableDatabase.insert("att_start", null, cv)
        return today
    }

    private fun createDeliveries(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS deliveries(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT NOT NULL, course TEXT NOT NULL, kind TEXT NOT NULL,
                deadline TEXT NOT NULL, file_uri TEXT, file_name TEXT, added TEXT
            )"""
        )
    }

    fun addDelivery(email: String, course: String, kind: String, deadline: String) {
        val cv = ContentValues().apply {
            put("email", email); put("course", course)
            put("kind", kind); put("deadline", deadline)
            put("added", java.time.LocalDate.now().toString())
        }
        writableDatabase.insert("deliveries", null, cv)
        resync()
    }

    fun getDeliveries(email: String): List<Delivery> {
        val list = mutableListOf<Delivery>()
        val c = readableDatabase.rawQuery(
            "SELECT id, course, kind, deadline, file_name, file_uri, added " +
                    "FROM deliveries WHERE email=?",
            arrayOf(email)
        )
        c.use {
            while (it.moveToNext()) {
                list.add(
                    Delivery(
                        id = it.getLong(0),
                        course = it.getString(1),
                        kind = it.getString(2),
                        deadline = it.getString(3),
                        fileName = if (it.isNull(4)) null else it.getString(4),
                        fileUri = if (it.isNull(5)) null else it.getString(5),
                        added = if (it.isNull(6)) null else it.getString(6)
                    )
                )
            }
        }
        return list
    }

    fun markSubmitted(id: Long, uri: String, name: String) {
        val cv = ContentValues().apply {
            put("file_uri", uri); put("file_name", name)
        }
        writableDatabase.update("deliveries", cv, "id=?", arrayOf(id.toString()))
        resync()
    }

    fun deleteDelivery(id: Long) {
        writableDatabase.delete("deliveries", "id=?", arrayOf(id.toString()))
        resync()
    }

    // تغيير كلمة المرور: بيرجع true لو القديمة صح واتغيرت
    fun changePassword(email: String, oldPass: String, newPass: String): Boolean {
        val cv = ContentValues().apply { put("password", hash(newPass)) }
        return writableDatabase.update(
            "students", cv, "email=? AND password=?",
            arrayOf(email.trim().lowercase(), hash(oldPass))
        ) > 0
    }

    // مسح كل بيانات الطالب (المواعيد والغياب والتسليمات) مع الإبقاء على حسابه
    fun clearUserData(email: String) {
        val db = writableDatabase
        val e = arrayOf(email.trim().lowercase())
        db.delete("schedule", "email=?", e)
        db.delete("attendance", "email=?", e)
        db.delete("att_start", "email=?", e)
        db.delete("deliveries", "email=?", e)
        resync()
    }
}