package com.yesilkampus.app.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.Repository
import com.yesilkampus.app.data.UniAdminDto
import com.yesilkampus.app.data.UniversityDto
import com.yesilkampus.app.ui.appViewModel
import com.yesilkampus.app.ui.auth.UniversityPickerDialog
import com.yesilkampus.app.ui.components.EmojiBadge
import com.yesilkampus.app.ui.components.SectionTitle
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UniAdminsUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val admins: List<UniAdminDto> = emptyList(),
    val universities: List<UniversityDto> = emptyList(),
)

class UniAdminsViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow(UniAdminsUiState())
    val state: StateFlow<UniAdminsUiState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch { repo.universities().onSuccess { u -> _state.update { it.copy(universities = u) } } }
    }

    fun load() {
        viewModelScope.launch {
            repo.uniAdmins()
                .onSuccess { list -> _state.update { it.copy(loading = false, admins = list) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun add(email: String, universityId: Int?, onDone: () -> Unit) {
        if (email.isBlank() || universityId == null) {
            _state.update { it.copy(error = "E-posta ve üniversite gerekli", info = null) }
            return
        }
        _state.update { it.copy(saving = true, error = null, info = null) }
        viewModelScope.launch {
            repo.addUniAdmin(email, universityId)
                .onSuccess { a ->
                    _state.update {
                        it.copy(
                            saving = false,
                            info = "${a.fullName}, ${a.universityName} yöneticisi yapıldı",
                            admins = (it.admins.filterNot { x -> x.userId == a.userId } + a)
                                .sortedWith(compareBy({ x -> x.universityName }, { x -> x.fullName })),
                        )
                    }
                    onDone()
                }
                .onFailure { e -> _state.update { it.copy(saving = false, error = e.message) } }
        }
    }

    fun remove(admin: UniAdminDto) {
        viewModelScope.launch {
            repo.removeUniAdmin(admin.userId)
                .onSuccess {
                    _state.update {
                        it.copy(admins = it.admins - admin, info = "${admin.fullName} artık yönetici değil", error = null)
                    }
                }
                .onFailure { e -> _state.update { it.copy(error = e.message, info = null) } }
        }
    }
}

@Composable
fun UniAdminsScreen(onBack: () -> Unit) {
    val vm = appViewModel { UniAdminsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    UniAdminsContent(state, onBack = onBack, onAdd = vm::add, onRemove = vm::remove)
}

@Composable
fun UniAdminsContent(
    state: UniAdminsUiState,
    onBack: () -> Unit,
    onAdd: (email: String, universityId: Int?, onDone: () -> Unit) -> Unit,
    onRemove: (UniAdminDto) -> Unit,
    initialEmail: String = "",
    initialUniversityId: Int? = null,
) {
    var email by remember { mutableStateOf(initialEmail) }
    var universityId by remember { mutableStateOf(initialUniversityId) }
    var picking by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf<UniAdminDto?>(null) }
    val selected = state.universities.firstOrNull { it.id == universityId }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(start = 4.dp, top = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            Text("Üniversite yöneticileri", style = MaterialTheme.typography.titleLarge, color = Green700)
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Üniversite yöneticisi yalnızca kendi üniversitesinin panelini görür. Atanacak kişinin önce uygulamaya kayıt olmuş olması gerekir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item {
                SoftCard {
                    Text("Yönetici ata", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        label = { Text("Kullanıcının e-postası") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { picking = true },
                        shape = MaterialTheme.shapes.small,
                        color = if (selected != null) Green100 else Color.White,
                        border = BorderStroke(1.dp, if (selected != null) Green500 else Line),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("🎓  ")
                            Text(
                                selected?.name ?: "Üniversite seç",
                                modifier = Modifier.weight(1f),
                                fontWeight = if (selected != null) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected != null) Green700 else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("▾", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    state.error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp))
                    }
                    state.info?.let {
                        Text("✓ $it", color = Green700, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onAdd(email, universityId) { email = ""; universityId = null } },
                        enabled = !state.saving,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        if (state.saving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text("Yönetici yap")
                    }
                }
            }
            item { SectionTitle("Mevcut yöneticiler", trailing = "${state.admins.size} kişi") }
            if (state.loading) {
                item { CircularProgressIndicator(Modifier.padding(16.dp)) }
            } else if (state.admins.isEmpty()) {
                item {
                    Text("Henüz üniversite yöneticisi atanmadı.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
            items(state.admins, key = { it.userId }) { admin ->
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge("👤", size = 40)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(admin.fullName, style = MaterialTheme.typography.titleMedium)
                            Text(admin.email, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(admin.universityName, style = MaterialTheme.typography.bodySmall, color = Green700)
                        }
                        TextButton(onClick = { confirmRemove = admin }) {
                            Text("Kaldır", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        UniversityPickerDialog(
            universities = state.universities,
            onDismiss = { picking = false },
            onPick = { universityId = it.id; picking = false },
        )
    }
    confirmRemove?.let { admin ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text("Yetki kaldırılsın mı?") },
            text = { Text("${admin.fullName} artık ${admin.universityName} panelini göremeyecek. Hesabı ve kayıtları silinmez.") },
            confirmButton = {
                TextButton(onClick = { onRemove(admin); confirmRemove = null }) {
                    Text("Kaldır", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = null }) { Text("Vazgeç") } },
        )
    }
}
