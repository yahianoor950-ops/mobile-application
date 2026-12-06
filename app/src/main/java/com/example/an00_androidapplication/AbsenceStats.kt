package com.example.an00_androidapplication

const val SESSIONS = 12

const val LEC_LIMIT_PCT = 25
const val SEC_LIMIT_PCT = 25

data class CourseAbsence(val course: String, val absent: Int, val total: Int) {
    val ratio: Float get() = if (total == 0) 0f else absent * 100f / total
    val percent: Int get() = Math.round(ratio)
}
fun typeAbsences(
    student: Student,
    schedule: Map<String, CourseSlot>,
    records: List<AttRecord>,
    type: String
): List<CourseAbsence> = student.courses.mapNotNull { c ->
    val s = schedule[c] ?: return@mapNotNull null
    val day = if (type == "lec") s.lecDay else s.secDay
    if (day.isBlank()) return@mapNotNull null
    val absent = records.filter { it.course == c && it.type == type }
        .sortedBy { it.date }.take(SESSIONS).count { it.status == "A" }
    CourseAbsence(c, absent, SESSIONS)
}