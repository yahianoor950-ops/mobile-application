package com.example.an00_androidapplication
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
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

                        "main" -> MainShell(student!!, db, startTab) {
                            student = null
                            screen = "login"
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(student: Student, db: DBHelper, startTab: Int, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(startTab) }
    val items = listOf(
        "الرئيسية" to Icons.Filled.Home,
        "الجداول" to Icons.Filled.CalendarMonth,
        "الغياب" to Icons.Filled.EventBusy,
        "التسليمات" to Icons.Filled.Assignment,
        "المعدل" to Icons.Filled.BarChart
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
                0 -> HelloStudent(
                    student, db,
                    deliveriesCount = db.getDeliveries(student.email).count {
                        it.fileUri == null &&
                                java.time.LocalDateTime.parse(it.deadline).isAfter(java.time.LocalDateTime.now())
                    }
                )
                1 -> SchedulesTab(student, db, startTab, onLogout)
                2 -> AbsencePage(student, db)
                3 -> DeliveriesPage(student, db)
                else -> ComingSoon(items[tab].first)
            }
        }
    }
}
@Composable
private fun SchedulesTab(student: Student, db: DBHelper, startTab: Int, onLogout: () -> Unit) {
    var editing by remember {
        mutableStateOf(
            startTab == 1 && db.getSchedule(student.email).values.none {
                it.lecDay.isNotBlank() || it.secDay.isNotBlank()
            }
        )
    }

    if (editing) {
        CoursePage(student, db, onDone = { editing = false }, onLogout = onLogout)
    } else {
        SchedulePage(student, db, onEditClick = { editing = true })
    }
}

@Composable
fun ComingSoon(title: String) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("قريبًا")
    }
}

@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MET STUDENT HELPER", fontSize = 28.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onNext) { Text("Next") }
    }
}