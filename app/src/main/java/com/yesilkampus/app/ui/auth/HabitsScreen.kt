package com.yesilkampus.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.yesilkampus.app.ui.FormState
import com.yesilkampus.app.ui.components.EmojiBadge
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700

data class HabitOption(val value: String, val label: String)
data class HabitQuestion(val key: String, val emoji: String, val question: String, val options: List<HabitOption>)

private val yesNo = listOf(HabitOption("yes", "Evet"), HabitOption("no", "Hayır"))

/**
 * Alışkanlık anketi. Cevaplar, ana ekranda hangi sayaçların öne çıkacağını belirler
 * (sunucudaki aktivitelerin habitKey / habitValues alanlarıyla eşleşir).
 */
val HabitQuestions = listOf(
    HabitQuestion(
        "transport", "🚌", "Kampüse / işe genellikle nasıl gidiyorsun?",
        listOf(
            HabitOption("walk", "Yürüyerek / bisikletle"),
            HabitOption("bus", "Otobüs / servis"),
            HabitOption("car", "Otomobil"),
            HabitOption("motorcycle", "Motosiklet"),
            HabitOption("mixed", "Karışık"),
        ),
    ),
    HabitQuestion("smoking", "🚬", "Sigara kullanıyor musun?", yesNo),
    HabitQuestion(
        "coffee", "☕", "Günde kaç fincan kahve içiyorsun?",
        listOf(HabitOption("none", "Hiç"), HabitOption("1-2", "1–2 fincan"), HabitOption("3+", "3 ve üzeri")),
    ),
    HabitQuestion("tea", "🍵", "Çay içer misin?", yesNo),
    HabitQuestion(
        "diet", "🍴", "Beslenme tarzın nasıl?",
        listOf(
            HabitOption("meat", "Bol etli"),
            HabitOption("mixed", "Karışık"),
            HabitOption("vegetarian", "Vejetaryen / vegan"),
        ),
    ),
    HabitQuestion(
        "plastic", "🧴", "Pet şişe su satın alır mısın?",
        listOf(HabitOption("yes", "Evet, sık sık"), HabitOption("no", "Hayır, matara kullanırım")),
    ),
    HabitQuestion("ac", "❄️", "Klima ya da elektrikli ısıtıcı kullanır mısın?", yesNo),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsScreen(
    initial: Map<String, String>,
    onboarding: Boolean,
    form: FormState,
    onSave: (Map<String, String>) -> Unit,
    onBack: (() -> Unit)?,
) {
    val answers = remember { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    val complete = HabitQuestions.all { answers[it.key] != null }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            } else {
                Spacer(Modifier.size(12.dp))
            }
            Column {
                Text(
                    if (onboarding) "Seni biraz tanıyalım 🌱" else "Alışkanlıkların",
                    style = MaterialTheme.typography.headlineMedium, color = Green700,
                )
            }
        }
        Text(
            "Cevaplarına göre günlük sayaçlarını kişiselleştireceğiz. İstediğin zaman profilinden değiştirebilirsin.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(HabitQuestions, key = { it.key }) { q ->
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge(q.emoji, size = 40)
                        Spacer(Modifier.size(12.dp))
                        Text(q.question, style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        q.options.forEach { opt ->
                            FilterChip(
                                selected = answers[q.key] == opt.value,
                                onClick = { answers[q.key] = opt.value },
                                label = { Text(opt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Green500,
                                    selectedLabelColor = Color.White,
                                ),
                            )
                        }
                    }
                }
            }
        }
        Surface(color = Color.White, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                if (form.error != null) {
                    Text(form.error, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                }
                Button(
                    onClick = { onSave(answers.toMap()) },
                    enabled = complete && !form.loading,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    if (form.loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text(if (onboarding) "Kaydet ve başla" else "Kaydet")
                }
                if (!complete) {
                    Text(
                        "${HabitQuestions.count { answers[it.key] != null }}/${HabitQuestions.size} soru cevaplandı",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp),
                    )
                }
            }
        }
    }
}
