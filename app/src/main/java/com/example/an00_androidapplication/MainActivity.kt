package com.example.an00_androidapplication
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        setContent {
            var dark by remember { mutableStateOf(prefs.getBoolean("dark", true)) }
            AppTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val db = remember { DBHelper(this@MainActivity) }
                    var screen by remember { mutableStateOf("welcome") }
                    var student by remember { mutableStateOf<Student?>(null) }
                    var startTab by remember { mutableStateOf(0) }

                    when (screen) {
                        "welcome" -> WelcomeScreen(onNext = { screen = "login" })

                        "login" -> LoginScreen(
                            db = db,
                            onSuccess = { student = it; startTab = 0; screen = "main" },
                            onGoSignUp = { screen = "signup" }
                        )

                        "signup" -> signUp(
                            db = db,
                            onDone = { st -> student = st; startTab = 1; screen = "main" },
                            onBack = { screen = "login" }
                        )

                        "main" -> MainShell(
                            student = student!!,
                            db = db,
                            startTab = startTab,
                            prefs = prefs,
                            dark = dark,
                            onDark = { dark = it; prefs.edit().putBoolean("dark", it).apply() },
                            onLogout = {
                                Reminders.clearOwner(this@MainActivity)
                                student = null
                                screen = "login"
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    student: Student,
    db: DBHelper,
    startTab: Int,
    prefs: SharedPreferences,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var tab by remember { mutableStateOf(startTab) }
    var forceEdit by remember { mutableStateOf(false) }
    LaunchedEffect(tab) { if (tab == 1) forceEdit = false }
    val ctx = LocalContext.current

    LaunchedEffect(student.email) { Reminders.setOwner(ctx, student.email, db) }
    val items = listOf(
        "الرئيسية" to Icons.Filled.Home,
        "الجداول" to Icons.Filled.CalendarMonth,
        "الغياب" to Icons.Filled.EventBusy,
        "التسليمات" to Icons.Filled.Assignment,
        "الإعدادات" to Icons.Filled.Settings
    )
    Scaffold(
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, label) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { inner ->
        Box(Modifier.padding(inner).fillMaxSize()) {
            when (tab) {
                0 -> {
                    val sched = db.getSchedule(student.email)
                    runAutoAbsent(db, student.email, sched)
                    val recs = db.getAttendance(student.email)
                    val lecAbs = typeAbsences(student, sched, recs, "lec")
                    val secAbs = typeAbsences(student, sched, recs, "sec")
                    val over = lecAbs.filter { it.ratio >= LEC_LIMIT_PCT }.map { it.course + " (محاضرات)" } +
                            secAbs.filter { it.ratio >= SEC_LIMIT_PCT }.map { it.course + " (سكاشن)" }
                    val near = lecAbs.filter {
                        it.ratio < LEC_LIMIT_PCT && (it.absent + 1) * 100f / it.total >= LEC_LIMIT_PCT
                    }.map { it.course + " (محاضرات)" } + secAbs.filter {
                        it.ratio < SEC_LIMIT_PCT && (it.absent + 1) * 100f / it.total >= SEC_LIMIT_PCT
                    }.map { it.course + " (سكاشن)" }
                    HelloStudent(
                        student, db,
                        absenceWarning = when {
                            over.isNotEmpty() -> "وصلت لحد الغياب في: " + over.joinToString("، ")
                            near.isNotEmpty() -> "غيابة كمان وتوصل لحد الغياب في: " + near.joinToString("، ")
                            else -> null
                        },
                        deliveriesCount = db.getDeliveries(student.email).count {
                            it.fileUri == null &&
                                    java.time.LocalDateTime.parse(it.deadline).isAfter(java.time.LocalDateTime.now())
                        },
                        absenceLimit = "${(lecAbs + secAbs).maxOfOrNull { it.percent } ?: 0}%"
                    )
                }
                1 -> SchedulesTab(student, db, startTab, forceEdit, onLogout)
                2 -> AbsencePage(student, db)
                3 -> DeliveriesPage(student, db)
                else -> SettingsPage(
                    student = student,
                    db = db,
                    dark = dark,
                    onDark = onDark,
                    onLogout = onLogout,
                    onDeleted = { forceEdit = true; tab = 1 }
                )
            }
        }
    }
}
@Composable
private fun SchedulesTab(student: Student, db: DBHelper, startTab: Int, forceEdit: Boolean, onLogout: () -> Unit) {
    var editing by remember {
        mutableStateOf(
            forceEdit || (startTab == 1 && db.getSchedule(student.email).values.none {
                it.lecDay.isNotBlank() || it.secDay.isNotBlank()
            })
        )
    }

    if (editing) {
        CoursePage(student, db, onDone = { editing = false }, onLogout = onLogout)
    } else {
        SchedulePage(student, db, onEditClick = { editing = true })
    }
}