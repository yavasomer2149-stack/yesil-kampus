package com.yesilkampus.app.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.AchievementsResponse
import com.yesilkampus.app.data.MyStatsResponse
import java.time.LocalDate
import java.time.ZoneId
import com.yesilkampus.app.data.Repository
import com.yesilkampus.app.ui.appViewModel
import com.yesilkampus.app.ui.components.CategoryBreakdown
import com.yesilkampus.app.ui.components.DailyBarChart
import com.yesilkampus.app.ui.components.ErrorBox
import com.yesilkampus.app.ui.components.LoadingBox
import com.yesilkampus.app.ui.components.PeriodChips
import com.yesilkampus.app.ui.components.SectionTitle
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.components.StatTile
import com.yesilkampus.app.ui.components.formatKg
import com.yesilkampus.app.ui.theme.Green700
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StatsUiState(
    val days: Int = 7,
    val loading: Boolean = true,
    val error: String? = null,
    val stats: MyStatsResponse? = null,
    val achievements: AchievementsResponse? = null,
)

class StatsViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init { load() }

    fun setDays(days: Int) {
        _state.update { it.copy(days = days) }
        load()
    }

    fun load() {
        val days = _state.value.days
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repo.myStats(days)
                .onSuccess { s -> _state.update { if (it.days == days) it.copy(loading = false, stats = s) else it } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
            repo.achievements(LocalDate.now(ZoneId.of("Europe/Istanbul")))
                .onSuccess { a -> _state.update { it.copy(achievements = a) } }
        }
    }
}

/** En büyük kategoriye göre kısa öneriler. */
private val Tips = mapOf(
    "TRANSPORT" to "Kısa mesafelerde yürümek ya da toplu taşıma kullanmak ulaşım kaynaklı emisyonunu yarıdan fazla düşürebilir.",
    "FOOD" to "Haftada birkaç kırmızı etli öğünü tavuk veya baklagille değiştirmek en etkili adımlardan biri.",
    "ENERGY" to "Klimayı 1–2 °C daha ılımlı ayarlamak ve duş süresini kısaltmak enerji ayak izini hızla azaltır.",
    "WASTE" to "Kendi matara ve kupanı taşı; karton bardak ve pet şişe kullanımını sıfıra indirebilirsin.",
)

@Composable
fun StatsScreen() {
    val vm = appViewModel { StatsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    StatsContent(state, onDays = vm::setDays, onRetry = vm::load)
}

@Composable
fun StatsContent(state: StatsUiState, onDays: (Int) -> Unit, onRetry: () -> Unit) {
    val stats = state.stats

    if (stats == null) {
        if (state.error != null) ErrorBox(state.error!!, onRetry = onRetry, modifier = Modifier.statusBarsPadding())
        else LoadingBox()
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("İstatistiklerim", style = MaterialTheme.typography.headlineMedium, color = Green700,
                modifier = Modifier.padding(horizontal = 4.dp))
        }
        state.achievements?.let { a ->
            item { StreakCard(a) }
            item { BadgeGrid(a.badges) }
        }
        item { PeriodChips(state.days, listOf(7 to "7 gün", 30 to "30 gün", 365 to "1 yıl"), onDays) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Dönem toplamı", formatKg(stats.periodKg), Modifier.weight(1f))
                StatTile("Günlük ortalama", formatKg(stats.dailyAvgKg), Modifier.weight(1f))
            }
        }
        stats.universityDailyAvgKg?.let { uniAvg ->
            item {
                SoftCard {
                    Text("🎓 Üniversitenle karşılaştır", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    val better = stats.dailyAvgKg <= uniAvg
                    Text(
                        "Senin günlük ortalaman ${formatKg(stats.dailyAvgKg)}, üniversite ortalaması ${formatKg(uniAvg)}. " +
                            if (better) "Harika gidiyorsun! 🌿" else "Biraz daha azaltabilirsin 💪",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item {
            SoftCard {
                SectionTitle("Günlük dağılım")
                DailyBarChart(stats.daily)
            }
        }
        item {
            SoftCard {
                SectionTitle("Kategorilere göre")
                CategoryBreakdown(stats.byCategory)
            }
        }
        stats.byCategory.firstOrNull { it.kg > 0 }?.let { top ->
            Tips[top.category]?.let { tip ->
                item {
                    SoftCard {
                        Text("💡 Sana özel öneri", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        if (state.loading) item { Column(Modifier.padding(8.dp)) { LoadingBox(Modifier.height(40.dp)) } }
    }
}
