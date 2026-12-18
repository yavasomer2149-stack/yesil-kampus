package com.yesilkampus.app.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yesilkampus.app.data.UniversitySummary
import com.yesilkampus.app.ui.appViewModel
import com.yesilkampus.app.ui.components.CategoryBreakdown
import com.yesilkampus.app.ui.components.DailyBarChart
import com.yesilkampus.app.ui.components.EmojiBadge
import com.yesilkampus.app.ui.components.ErrorBox
import com.yesilkampus.app.ui.components.HeroCard
import com.yesilkampus.app.ui.components.LoadingBox
import com.yesilkampus.app.ui.components.PeriodChips
import com.yesilkampus.app.ui.components.ProgressBar
import com.yesilkampus.app.ui.components.SectionTitle
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.components.StatTile
import com.yesilkampus.app.ui.components.TR
import com.yesilkampus.app.ui.components.formatKg
import com.yesilkampus.app.ui.components.formatQty
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line
import com.yesilkampus.app.ui.theme.Mint

/** Panelde en üstte sabitlenen odak üniversite. */
private const val FOCUS_UNIVERSITY = "Bandırma Onyedi Eylül"

private val PeriodOptions = listOf(7 to "7 gün", 30 to "30 gün", 365 to "1 yıl")

@Composable
fun AdminScreen(onUniversityClick: (Int) -> Unit, onManagersClick: () -> Unit) {
    val vm = appViewModel { AdminViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    AdminContent(
        state = state,
        onReload = vm::load,
        onDays = vm::setDays,
        onQuery = vm::setQuery,
        onToggleOnlyActive = vm::toggleOnlyActive,
        onUniversityClick = onUniversityClick,
        onManagersClick = onManagersClick,
    )
}

@Composable
fun AdminContent(
    state: AdminUiState,
    onReload: () -> Unit,
    onDays: (Int) -> Unit,
    onQuery: (String) -> Unit,
    onToggleOnlyActive: () -> Unit,
    onUniversityClick: (Int) -> Unit,
    onManagersClick: () -> Unit = {},
) {
    val overview = state.overview

    if (overview == null) {
        if (state.error != null) ErrorBox(state.error!!, onRetry = onReload, modifier = Modifier.statusBarsPadding())
        else LoadingBox()
        return
    }

    val focus = overview.universities.firstOrNull { it.name.contains(FOCUS_UNIVERSITY, ignoreCase = true) }
    val maxKg = overview.universities.maxOfOrNull { it.totalKg }?.coerceAtLeast(0.001) ?: 1.0
    val q = state.query.trim().lowercase(TR)
    val list = overview.universities
        .filter { !state.onlyActive || it.activeUsers > 0 }
        .filter { q.isEmpty() || it.name.lowercase(TR).contains(q) || it.city.lowercase(TR).contains(q) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text("Yönetim Paneli", style = MaterialTheme.typography.headlineMedium, color = Green700)
                    Text("Tüm üniversitelerin karbon ayak izi", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onReload) { Icon(Icons.Filled.Refresh, contentDescription = "Yenile") }
            }
        }
        item {
            Surface(
                onClick = onManagersClick,
                shape = MaterialTheme.shapes.medium,
                color = Color.White,
                border = BorderStroke(1.dp, Line),
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("👥", size = 36)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Üniversite yöneticileri", style = MaterialTheme.typography.titleMedium)
                        Text("Her üniversiteye kendi panelini gören yönetici ata", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.headlineMedium, color = Green700)
                }
            }
        }
        item { PeriodChips(state.days, PeriodOptions, onDays) }
        if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }

        item {
            HeroCard {
                Text("Toplam karbon ayak izi · son ${overview.days} gün", color = Mint, style = MaterialTheme.typography.bodyMedium)
                Text(formatKg(overview.totalKg) + " CO₂e", color = Color.White,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold))
                Spacer(Modifier.height(8.dp))
                Text(
                    "${overview.totalUsers} kayıtlı kullanıcı · ${overview.activeUsers} aktif · " +
                        "${overview.universities.count { it.activeUsers > 0 }} üniversitede veri var",
                    color = Color.White, style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        if (focus != null) {
            item {
                SectionTitle("📍 Odak üniversite")
                FocusCard(focus, overview.universities.indexOf(focus) + 1) { onUniversityClick(focus.id) }
            }
        }

        item {
            SoftCard {
                SectionTitle("Kategorilere göre (tüm üniversiteler)")
                CategoryBreakdown(overview.byCategory)
            }
        }

        item {
            SectionTitle("Üniversite sıralaması", trailing = "${list.size} üniversite")
            OutlinedTextField(
                value = state.query,
                onValueChange = onQuery,
                placeholder = { Text("Üniversite ya da şehir ara") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            FilterChip(
                selected = state.onlyActive,
                onClick = onToggleOnlyActive,
                label = { Text("Sadece veri girilenler") },
            )
        }

        items(list, key = { it.id }) { uni ->
            UniversityRow(
                rank = overview.universities.indexOf(uni) + 1,
                uni = uni,
                ratio = (uni.totalKg / maxKg).toFloat(),
                highlighted = uni.id == focus?.id,
                onClick = { onUniversityClick(uni.id) },
            )
        }
    }
}

@Composable
private fun FocusCard(uni: UniversitySummary, rank: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = Green100,
        border = BorderStroke(1.5.dp, Green500),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiBadge("🎓", background = Color.White)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(uni.name, style = MaterialTheme.typography.titleMedium, color = Green700)
                    Text("${uni.city} · sıralamada $rank.", style = MaterialTheme.typography.bodySmall)
                }
                Text("›", style = MaterialTheme.typography.headlineMedium, color = Green700)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Toplam", formatKg(uni.totalKg), Modifier.weight(1f))
                StatTile("Kişi başı", formatKg(uni.perUserKg), Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("Kayıtlı", "${uni.userCount}", Modifier.weight(1f))
                StatTile("Aktif", "${uni.activeUsers}", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun UniversityRow(rank: Int, uni: UniversitySummary, ratio: Float, highlighted: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = Color.White,
        border = BorderStroke(1.dp, if (highlighted) Green500 else Line),
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).then(Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = CircleShape, color = if (rank <= 3 && uni.totalKg > 0) Green500 else Green100) {
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                            Text("$rank", style = MaterialTheme.typography.labelLarge,
                                color = if (rank <= 3 && uni.totalKg > 0) Color.White else Green700)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(uni.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${uni.city} · ${uni.userCount} kayıtlı · ${uni.activeUsers} aktif",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatKg(uni.totalKg), style = MaterialTheme.typography.titleMedium, color = Green700)
                    Text("${formatKg(uni.perUserKg)}/kişi", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(ratio, Green500)
        }
    }
}

@Composable
fun AdminUniversityScreen(universityId: Int, onBack: (() -> Unit)?) {
    val vm = appViewModel(key = "uni-$universityId") { AdminUniversityViewModel(it, universityId) }
    val state by vm.state.collectAsStateWithLifecycle()
    AdminUniversityContent(state, onBack = onBack, onRetry = vm::load, onDays = vm::setDays)
}

@Composable
fun AdminUniversityContent(
    state: UniversityDetailState,
    onBack: (() -> Unit)?,
    onRetry: () -> Unit,
    onDays: (Int) -> Unit,
) {
    val detail = state.detail

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.padding(start = 4.dp, top = 4.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Text(detail?.university?.name ?: "Üniversite", style = MaterialTheme.typography.titleLarge,
                color = Green700, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (detail == null) {
            if (state.error != null) ErrorBox(state.error!!, onRetry = onRetry) else LoadingBox()
        } else {
            UniversityDetailContent(state, detail, onDays)
        }
    }
}

@Composable
private fun UniversityDetailContent(
    state: UniversityDetailState,
    detail: com.yesilkampus.app.data.UniversityDetail,
    onDays: (Int) -> Unit,
) {
        val uni = detail.university
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { PeriodChips(state.days, PeriodOptions, onDays) }
            if (state.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            item {
                HeroCard {
                    Text("${uni.city} · son ${detail.days} gün", color = Mint, style = MaterialTheme.typography.bodyMedium)
                    Text(formatKg(uni.totalKg) + " CO₂e", color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold))
                    Spacer(Modifier.height(6.dp))
                    Text("Aktif kullanıcı başına ${formatKg(uni.perUserKg)}", color = Color.White,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Kayıtlı kullanıcı", "${uni.userCount}", Modifier.weight(1f))
                    StatTile("Aktif kullanıcı", "${uni.activeUsers}", Modifier.weight(1f))
                }
            }
            item {
                SoftCard {
                    SectionTitle("Günlük toplam")
                    DailyBarChart(detail.daily)
                }
            }
            item {
                SoftCard {
                    SectionTitle("Kategorilere göre")
                    CategoryBreakdown(detail.byCategory)
                }
            }
            item {
                SoftCard {
                    SectionTitle("En çok emisyon yaratan aktiviteler")
                    if (detail.topActivities.isEmpty()) {
                        Text("Bu dönemde veri yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    detail.topActivities.forEachIndexed { i, a ->
                        if (i > 0) HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EmojiBadge(a.emoji, size = 36)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, style = MaterialTheme.typography.bodyLarge)
                                Text("${formatQty(a.quantity)} ${a.unit}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatKg(a.kg), style = MaterialTheme.typography.titleMedium, color = Green700)
                        }
                    }
                }
            }
            item {
                SoftCard {
                    SectionTitle("Fakülte / birim kırılımı")
                    if (detail.byFaculty.isEmpty()) {
                        Text("Bu dönemde veri yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val maxF = detail.byFaculty.maxOfOrNull { it.kg }?.coerceAtLeast(0.001) ?: 1.0
                    detail.byFaculty.forEach { f ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row {
                                Text(f.faculty, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("${f.userCount} kişi · ${formatKg(f.kg)}", style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(4.dp))
                            ProgressBar((f.kg / maxF).toFloat(), Green500)
                        }
                    }
                }
            }
        }
    }
