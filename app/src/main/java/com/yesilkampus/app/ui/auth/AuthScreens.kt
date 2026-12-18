package com.yesilkampus.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yesilkampus.app.data.UniversityDto
import com.yesilkampus.app.ui.FormState
import com.yesilkampus.app.ui.SessionViewModel
import com.yesilkampus.app.ui.components.TR
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line

@Composable
private fun AuthLayout(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(88.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Green500, Green700))),
            contentAlignment = Alignment.Center,
        ) { Text("🌿", style = MaterialTheme.typography.headlineLarge) }
        Spacer(Modifier.height(16.dp))
        Text("Yeşil Kampüs", style = MaterialTheme.typography.headlineMedium, color = Green700)
        Spacer(Modifier.height(4.dp))
        Text(
            "Kampüsünün karbon ayak izini birlikte azaltalım",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Surface(shape = MaterialTheme.shapes.large, color = Color.White, shadowElevation = 1.dp) {
            Column(Modifier.padding(20.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                content()
            }
        }
    }
}

@Composable
private fun FormError(error: String?) {
    if (error != null) {
        Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(vertical = 8.dp))
    }
}

@Composable
private fun SubmitButton(text: String, loading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !loading,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        else Text(text)
    }
}

@Composable
fun LoginScreen(session: SessionViewModel, onRegisterClick: () -> Unit) {
    val form by session.form.collectAsStateWithLifecycle()
    LoginContent(form, onLogin = session::login, onRegisterClick = onRegisterClick)
}

@Composable
fun LoginContent(
    form: FormState,
    onLogin: (email: String, password: String) -> Unit,
    onRegisterClick: () -> Unit,
    initialEmail: String = "",
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf("") }

    AuthLayout("Giriş yap", "Hesabınla devam et") {
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("E-posta") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Şifre") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        FormError(form.error)
        Spacer(Modifier.height(12.dp))
        SubmitButton("Giriş yap", form.loading) { onLogin(email, password) }
        TextButton(onClick = onRegisterClick, modifier = Modifier.fillMaxWidth()) {
            Text("Hesabın yok mu? Kayıt ol")
        }
    }
}

@Composable
fun RegisterScreen(session: SessionViewModel, onLoginClick: () -> Unit) {
    val form by session.form.collectAsStateWithLifecycle()
    val universities by session.universities.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { session.loadUniversities() }
    RegisterContent(form, universities, onRegister = session::register, onLoginClick = onLoginClick)
}

@Composable
fun RegisterContent(
    form: FormState,
    universities: List<UniversityDto>,
    onRegister: (fullName: String, email: String, password: String, universityId: Int?, faculty: String) -> Unit,
    onLoginClick: () -> Unit,
    initialFullName: String = "",
    initialEmail: String = "",
    initialUniversityId: Int? = null,
    initialFaculty: String = "",
) {
    var fullName by rememberSaveable { mutableStateOf(initialFullName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var password by rememberSaveable { mutableStateOf("") }
    var faculty by rememberSaveable { mutableStateOf(initialFaculty) }
    var universityId by rememberSaveable { mutableStateOf(initialUniversityId) }
    var pickerOpen by remember { mutableStateOf(false) }
    val selected = universities.firstOrNull { it.id == universityId }

    AuthLayout("Kayıt ol", "Üniversiteni seç, ayak izini takip etmeye başla") {
        OutlinedTextField(
            value = fullName, onValueChange = { fullName = it },
            label = { Text("Ad soyad") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("E-posta") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Şifre (en az 6 karakter)") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        // Üniversite seçici
        Surface(
            onClick = { pickerOpen = true },
            shape = MaterialTheme.shapes.small,
            color = if (selected != null) Green100 else Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, if (selected != null) Green500 else Line),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🎓  ")
                Column(Modifier.weight(1f)) {
                    Text(
                        selected?.name ?: "Üniversiteni seç",
                        fontWeight = if (selected != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected != null) Green700 else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (selected != null) Text(selected.city, style = MaterialTheme.typography.bodySmall)
                }
                Text("▾", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = faculty, onValueChange = { faculty = it },
            label = { Text("Fakülte / birim (isteğe bağlı)") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        FormError(form.error)
        Spacer(Modifier.height(12.dp))
        SubmitButton("Kayıt ol", form.loading) {
            onRegister(fullName, email, password, universityId, faculty)
        }
        TextButton(onClick = onLoginClick, modifier = Modifier.fillMaxWidth()) {
            Text("Zaten hesabın var mı? Giriş yap")
        }
    }

    if (pickerOpen) {
        UniversityPickerDialog(
            universities = universities,
            onDismiss = { pickerOpen = false },
            onPick = { universityId = it.id; pickerOpen = false },
        )
    }
}

@Composable
internal fun UniversityPickerDialog(
    universities: List<UniversityDto>,
    onDismiss: () -> Unit,
    onPick: (UniversityDto) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, universities) {
        val q = query.trim().lowercase(TR)
        if (q.isEmpty()) universities
        else universities.filter { it.name.lowercase(TR).contains(q) || it.city.lowercase(TR).contains(q) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.large, color = Color.White) {
            Column(Modifier.padding(16.dp).heightIn(max = 520.dp)) {
                Text("Üniversite seç", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Ara: Bandırma, İstanbul…") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                if (universities.isEmpty()) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                LazyColumn {
                    items(filtered, key = { it.id }) { uni ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(uni) }.padding(vertical = 12.dp, horizontal = 4.dp),
                        ) {
                            Text(uni.name, style = MaterialTheme.typography.bodyLarge)
                            Text(uni.city, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = Line)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Kapat") }
                }
            }
        }
    }
}
