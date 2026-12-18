package com.yesilkampus.app.ui.home

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yesilkampus.app.data.ActivityDto
import com.yesilkampus.app.data.UserDto
import com.yesilkampus.app.ui.appViewModel
import com.yesilkampus.app.ui.components.Categories
import com.yesilkampus.app.ui.components.EmojiBadge
import com.yesilkampus.app.ui.components.ErrorBox
import com.yesilkampus.app.ui.components.HeroCard
import com.yesilkampus.app.ui.components.LoadingBox
import com.yesilkampus.app.ui.components.SectionTitle
import com.yesilkampus.app.ui.components.SoftCard
import com.yesilkampus.app.ui.components.formatDay
import com.yesilkampus.app.ui.components.formatFactor
import com.yesilkampus.app.ui.components.formatKg
import com.yesilkampus.app.ui.components.formatQty
import com.yesilkampus.app.ui.components.treeDays
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green50
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line
import com.yesilkampus.app.ui.theme.Mint

@Composable
fun HomeScreen(user: UserDto) {
    val vm = appViewModel { HomeViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            vm.consumeMessage()
        }
    }

    HomeContent(
        user = user,
        state = state,
        onRetry = vm::load,
        onShiftDay = vm::shiftDay,
        onSetQuantity = vm::setQuantity,
    )
}

/** Durumdan bağımsız içerik: önizleme ve ekran görüntüsü testlerinde de kullanılır. */
@Composable
fun HomeContent(
    user: UserDto,
    state: HomeUiState,
    onRetry: () -> Unit,
    onShiftDay: (Long) -> Unit,
    onSetQuantity: (String, Double) -> Unit,
    initiallyShowOthers: Boolean = false,
) {
    var showOthers by rememberSaveable { mutableStateOf(initiallyShowOthers) }
    var editing by remember { mutableStateOf<ActivityDto?>(null) }

    if (state.error != null && state.activities.isEmpty()) {
        ErrorBox(state.error!!, onRetry = onRetry, modifier = Modifier.statusBarsPadding())
        return
    }

    val relevant = state.activities.filter { it.isRelevantFor(user.habits) }
    val others = state.activities.filterNot { it.isRelevantFor(user.habits) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text("Merhaba, ${user.firstName} 🌿", style = MaterialTheme.typography.headlineMedium, color = Green700)
                user.universityName?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { DateSwitcher(state, onPrev = { onShiftDay(-1) }, onNext = { onShiftDay(1) }) }
        item { TotalCard(state) }

        if (state.loading && state.activities.isEmpty()) {
            item { LoadingBox(Modifier.height(200.dp)) }
        }

        Categories.forEach { cat ->
            val acts = relevant.filter { it.category == cat.key }
            if (acts.isNotEmpty()) {
                item(key = "h-${cat.key}") {
                    SectionTitle("${cat.emoji}  ${cat.label}", trailing = formatKg(state.categoryKg(cat.key)))
                }
                item(key = "c-${cat.key}") {
                    ActivityCard(acts, state.quantities, onSetQuantity) { editing = it }
                }
            }
        }

        if (others.isNotEmpty()) {
            item(key = "others-toggle") {
                TextButton(onClick = { showOthers = !showOthers }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showOthers) "Diğer aktiviteleri gizle ▴" else "Diğer aktiviteler (${others.size}) ▾")
                }
            }
            if (showOthers) {
                item(key = "others") {
                    ActivityCard(others, state.quantities, onSetQuantity) { editing = it }
                }
            }
        }

        item {
            Text(
                "Değerler yaklaşık emisyon katsayılarıyla (kg CO₂e) hesaplanır. Sayaçlar otomatik kaydedilir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
        }
    }

    editing?.let { act ->
        QuantityDialog(
            activity = act,
            current = state.quantities[act.code] ?: 0.0,
            onDismiss = { editing = null },
            onConfirm = { onSetQuantity(act.code, it); editing = null },
        )
    }
}

@Composable
private fun DateSwitcher(state: HomeUiState, onPrev: () -> Unit, onNext: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = Color.White, border = BorderStroke(1.dp, Line)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev, enabled = state.canGoBack) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Önceki gün")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (state.isToday) "Bugün" else "Geçmiş gün", style = MaterialTheme.typography.labelLarge, color = Green500)
                Text(formatDay(state.date), style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onNext, enabled = state.canGoForward) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sonraki gün")
            }
        }
    }
}

@Composable
private fun TotalCard(state: HomeUiState) {
    val total = state.totalKg
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (state.isToday) "Bugünkü karbon ayak izin" else "O günkü karbon ayak izin",
                color = Mint, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
            if (state.streak > 0) {
                Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.18f)) {
                    Text(
                        "🔥 ${state.streak} günlük seri",
                        color = Color.White, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(formatKg(total).substringBeforeLast(' '), color = Color.White,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold))
            Text(" ${formatKg(total).substringAfterLast(' ')} CO₂e", color = Mint,
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        val trees = treeDays(total.coerceAtLeast(0.0))
        Text(
            if (total <= 0.0) "Henüz kayıt yok — sayaçları kullanarak gününü gir 🌱"
            else "🌳 Bunu dengelemek için yaklaşık $trees ağacın bir günlük emilimi gerekir",
            color = Color.White, style = MaterialTheme.typography.bodyMedium,
        )
        state.uniAvgKg?.let { avg ->
            Spacer(Modifier.height(6.dp))
            val diff = total - avg
            val text = when {
                total <= 0.0 -> "Üniversite ortalaması: ${formatKg(avg)} / gün"
                diff <= 0 -> "Üniversite ortalamasının ${formatKg(-diff)} altındasın 👏"
                else -> "Üniversite ortalamasının ${formatKg(diff)} üstündesin"
            }
            Text(text, color = Mint, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ActivityCard(
    activities: List<ActivityDto>,
    quantities: Map<String, Double>,
    onChange: (String, Double) -> Unit,
    onEdit: (ActivityDto) -> Unit,
) {
    SoftCard {
        activities.forEachIndexed { index, act ->
            if (index > 0) HorizontalDivider(color = Line, modifier = Modifier.padding(vertical = 10.dp))
            ActivityRow(
                activity = act,
                quantity = quantities[act.code] ?: 0.0,
                onChange = { onChange(act.code, it) },
                onEdit = { onEdit(act) },
            )
        }
    }
}

@Composable
private fun ActivityRow(activity: ActivityDto, quantity: Double, onChange: (Double) -> Unit, onEdit: () -> Unit) {
    val active = quantity > 0
    Row(verticalAlignment = Alignment.CenterVertically) {
        EmojiBadge(activity.emoji, background = if (active) Green100 else Green50)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(activity.name, style = MaterialTheme.typography.titleMedium)
            Text(
                if (active) "${formatKg(quantity * activity.factorKg)} · ${formatFactor(activity.factorKg)}/${activity.unit}"
                else "${formatFactor(activity.factorKg)} / ${activity.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = if (active) Green700 else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        CounterButton("−", enabled = quantity > 0) { onChange((quantity - activity.step).coerceAtLeast(0.0)) }
        Surface(onClick = onEdit, shape = MaterialTheme.shapes.small, color = Color.Transparent) {
            Column(Modifier.width(56.dp).padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(formatQty(quantity), style = MaterialTheme.typography.titleLarge,
                    color = if (active) Green700 else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(activity.unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        CounterButton("+", enabled = true, filled = true) { onChange(quantity + activity.step) }
    }
}

@Composable
private fun CounterButton(symbol: String, enabled: Boolean, filled: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (filled) Green500 else Color.White,
        border = if (filled) null else BorderStroke(1.dp, if (enabled) Green500 else Line),
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                symbol,
                style = MaterialTheme.typography.titleLarge,
                color = when {
                    filled -> Color.White
                    enabled -> Green500
                    else -> Line
                },
            )
        }
    }
}

@Composable
private fun QuantityDialog(activity: ActivityDto, current: Double, onDismiss: () -> Unit, onConfirm: (Double) -> Unit) {
    var text by remember { mutableStateOf(if (current == 0.0) "" else formatQty(current)) }
    val parsed = text.replace(',', '.').toDoubleOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${activity.emoji}  ${activity.name}") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Miktar (${activity.unit})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (parsed != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("≈ ${formatKg(parsed * activity.factorKg)} CO₂e", color = Green700)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(parsed ?: 0.0) }, enabled = text.isBlank() || (parsed != null && parsed >= 0)) {
                Text("Kaydet")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } },
    )
}
