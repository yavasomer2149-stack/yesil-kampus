package com.yesilkampus.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yesilkampus.app.data.ReminderSettings
import com.yesilkampus.app.data.UserDto
import com.yesilkampus.app.ui.auth.HabitQuestions
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700

@Composable
fun ProfileScreen(
    user: UserDto,
    reminder: ReminderSettings,
    onReminderToggle: (Boolean) -> Unit,
    onReminderTime: (Int, Int) -> Unit,
    onEditHabits: () -> Unit,
    onLogout: () -> Unit,
) {
    var confirmLogout by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Green500, Green700))),
                contentAlignment = Alignment.Center,
            ) {
                val initials = user.fullName.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
                Text(initials, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(user.fullName, style = MaterialTheme.typography.titleLarge)
            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (user.isAdmin) {
                Text("Yönetici", style = MaterialTheme.typography.labelLarge, color = Green500, modifier = Modifier.padding(top = 4.dp))
            }
        }

        SoftCard {
            InfoRow("🎓", "Üniversite", user.universityName ?: "—")
            Spacer(Modifier.height(10.dp))
            InfoRow("🏛️", "Fakülte / birim", user.faculty ?: "Belirtilmemiş")
        }

        SoftCard {
            Text("Alışkanlıkların", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (user.habits.isEmpty()) {
                Text("Henüz anketi doldurmadın.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                HabitQuestions.forEach { q ->
                    val label = q.options.firstOrNull { it.value == user.habits[q.key] }?.label ?: "—"
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${q.emoji}  ", style = MaterialTheme.typography.bodyMedium)
                        Text(q.question, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("  $label", style = MaterialTheme.typography.bodyMedium, color = Green700)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = onEditHabits, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Text("Alışkanlıklarımı güncelle")
            }
        }

        ReminderCard(reminder, onReminderToggle, onReminderTime)

        SoftCard {
            Text("ℹ️ Hesaplama hakkında", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Her aktivite, uluslararası kaynaklardan derlenen yaklaşık bir emisyon katsayısıyla (kg CO₂e) çarpılır. " +
                    "Sonuçlar farkındalık amaçlıdır; kesin ölçüm yerine geçmez.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedButton(
            onClick = { confirmLogout = true },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text("Çıkış yap") }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Çıkış yapılsın mı?") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; onLogout() }) { Text("Çıkış yap") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun InfoRow(emoji: String, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.size(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
