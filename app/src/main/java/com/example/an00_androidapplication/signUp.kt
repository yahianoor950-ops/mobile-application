package com.example.an00_androidapplication

import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ARABIC_ONLY = Regex("^[\u0600-\u06FF\\s]+$")
private val ARABIC_WITH_DIGITS = Regex("^[\u0600-\u06FF0-9\\s]+$")

@Composable
fun signUp(db: DBHelper, onDone: (Student) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var term by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    val courses = remember { mutableStateListOf<String>() }

    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { nameFocus.requestFocus() }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UniLogo(48.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(UNI_SHORT, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                    Text(UNI_PORTAL, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("إنشاء حساب طالب", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text("الاسم") }, singleLine = true,
                isError = name.isNotBlank() && !ARABIC_ONLY.matches(name.trim()),
                supportingText = {
                    if (name.isNotBlank() && !ARABIC_ONLY.matches(name.trim()))
                        Text("اكتب الاسم بحروف عربية فقط")
                },
                modifier = Modifier.fillMaxWidth().focusRequester(nameFocus)
            )
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("الإيميل") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = age, onValueChange = { age = it.filter(Char::isDigit).take(2) },
                label = { Text("السن") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("كلمة المرور (6 أحرف على الأقل)") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm, onValueChange = { confirm = it },
                label = { Text("تأكيد كلمة المرور") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = confirm.isNotEmpty() && confirm != password,
                supportingText = {
                    if (confirm.isNotEmpty() && confirm != password) Text("كلمتا المرور غير متطابقتين")
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = term, onValueChange = { term = it },
                label = { Text("الفصل الدراسي") }, singleLine = true,
                isError = term.isNotBlank() && !ARABIC_WITH_DIGITS.matches(term.trim()),
                supportingText = {
                    if (term.isNotBlank() && !ARABIC_WITH_DIGITS.matches(term.trim()))
                        Text("اكتب الفصل الدراسي بالعربي")
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = count,
                onValueChange = { v ->
                    count = v.filter(Char::isDigit).take(2)
                    val n = (count.toIntOrNull() ?: 0).coerceAtMost(12)
                    while (courses.size < n) courses.add("")
                    while (courses.size > n) courses.removeAt(courses.lastIndex)
                },
                label = { Text("عدد المواد") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            courses.forEachIndexed { i, course ->
                OutlinedTextField(
                    value = course, onValueChange = { courses[i] = it },
                    label = { Text("المادة ${i + 1}") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    when {
                        name.isBlank() || !ARABIC_ONLY.matches(name.trim()) -> toast("اكتب الاسم بالعربي")
                        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> toast("الإيميل غير صحيح")
                        (age.toIntOrNull() ?: 0) !in 15..99 -> toast("اكتب سن صحيح")
                        password.length < 6 -> toast("كلمة المرور لازم 6 أحرف على الأقل")
                        password != confirm -> toast("كلمتا المرور غير متطابقتين")
                        term.isBlank() || !ARABIC_WITH_DIGITS.matches(term.trim()) -> toast("اكتب الفصل الدراسي بالعربي")
                        courses.isEmpty() -> toast("اكتب عدد المواد")
                        courses.any { it.isBlank() } -> toast("اكتب أسماء كل المواد")
                        else -> {
                            val ok = db.signUp(
                                name.trim(), age.toInt(), term.trim(),
                                email, password, courses.map { it.trim() }
                            )
                            if (ok) {
                                toast("تم إنشاء الحساب")
                                db.login(email, password)?.let { onDone(it) }
                            } else toast("الإيميل مسجل قبل كده")
                        }
                    }
                }
            ) { Text("إنشاء الحساب") }

            TextButton(onClick = onBack) { Text("رجوع لتسجيل الدخول") }
        }
    }
}