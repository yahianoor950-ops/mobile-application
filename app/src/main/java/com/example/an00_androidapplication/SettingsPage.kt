package com.example.an00_androidapplication

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsPage(
    student: Student,
    db: DBHelper,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDeleted: () -> Unit
) {
    var showTeam by remember { mutableStateOf(false) }
    if (showTeam) {
        TeamPage(onBack = { showTeam = false })
        return
    }

    val ctx = LocalContext.current
    var oldPass by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var canNotify by remember { mutableStateOf(Reminders.canNotify(ctx)) }
    val askPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        canNotify = granted
        if (granted) Reminders.rescheduleAll(ctx, db)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الإعدادات", fontSize = 22.sp)
        Text(student.name)
        Text(student.email)

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("الوضع الليلي")
            Switch(checked = dark, onCheckedChange = onDark)
        }

        if (!canNotify && Build.VERSION.SDK_INT >= 33) {
            OutlinedButton(
                onClick = { askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("تفعيل الإشعارات") }
        }

        HorizontalDivider()
        Text("تغيير كلمة المرور")
        OutlinedTextField(
            value = oldPass,
            onValueChange = { oldPass = it },
            label = { Text("كلمة المرور الحالية") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = newPass,
            onValueChange = { newPass = it },
            label = { Text("كلمة المرور الجديدة") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                message = when {
                    newPass.length < 6 -> "كلمة المرور لازم تكون 6 حروف على الأقل"
                    db.changePassword(student.email, oldPass, newPass) -> {
                        oldPass = ""
                        newPass = ""
                        "تم تغيير كلمة المرور"
                    }
                    else -> "كلمة المرور الحالية غير صحيحة"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("حفظ") }
        if (message.isNotEmpty()) Text(message)

        HorizontalDivider()
        OutlinedButton(onClick = { showTeam = true }, modifier = Modifier.fillMaxWidth()) {
            Text("فريق العمل")
        }
        OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
            Text("مسح بياناتي")
        }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
            Text("تسجيل الخروج")
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("مسح البيانات") },
            text = { Text("هيتم مسح المواعيد والغياب والتسليمات. الحساب هيفضل موجود.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    db.clearUserData(student.email)
                    onDeleted()
                }) { Text("مسح") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") }
            }
        )
    }
}
