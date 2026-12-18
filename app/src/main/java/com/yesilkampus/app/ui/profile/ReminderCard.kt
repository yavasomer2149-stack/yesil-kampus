package com.yesilkampus.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yesilkampus.app.data.ReminderSettings
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line

fun formatTime(hour: Int, minute: Int) = "%02d:%02d".format(hour, minute)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderCard(
    settings: ReminderSettings,
    onToggle: (Boolean) -> Unit,
    onTimeChange: (Int, Int) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔔", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Günlük hatırlatıcı", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.enabled) "Her gün ${formatTime(settings.hour, settings.minute)}'de, o günü girmediysen"
                    else "Kapalı",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = settings.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = Green500),
            )
        }
        if (settings.enabled) {
            Spacer(Modifier.height(12.dp))
            Surface(
                onClick = { picking = true },
                shape = MaterialTheme.shapes.medium,
                color = Green100,
                border = BorderStroke(1.dp, Line),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Saat", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(formatTime(settings.hour, settings.minute), style = MaterialTheme.typography.titleLarge, color = Green700)
                    Text("  ›", style = MaterialTheme.typography.titleLarge, color = Green700)
                }
            }
        }
    }

    if (picking) {
        val state = rememberTimePickerState(initialHour = settings.hour, initialMinute = settings.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("Hatırlatma saati") },
            text = {
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        selectorColor = Green500,
                        timeSelectorSelectedContainerColor = Green100,
                        timeSelectorSelectedContentColor = Green700,
                        clockDialColor = Color(0xFFF3FBF6),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onTimeChange(state.hour, state.minute); picking = false }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Vazgeç") } },
        )
    }
}
