package com.yesilkampus.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yesilkampus.app.data.CategoryValue
import com.yesilkampus.app.data.DailyValue
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line

/** Beyaz, ince kenarlıklı kart. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Line, MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = Color.White,
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

/** Yeşil degrade vurgulu kart. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(Green500, Green700)))
            .padding(20.dp),
    ) {
        Column(content = content)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmojiBadge(emoji: String, background: Color = Green100, size: Int = 44) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🍂", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(12.dp))
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("Tekrar dene") }
    }
}

@Composable
fun PeriodChips(selected: Int, options: List<Pair<Int, String>>, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (days, label) ->
            FilterChip(
                selected = selected == days,
                onClick = { onSelect(days) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Green500,
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

/** Basit sütun grafik (günlük değerler). */
@Composable
fun DailyBarChart(values: List<DailyValue>, modifier: Modifier = Modifier, barColor: Color = Green500) {
    val max = (values.maxOfOrNull { it.kg } ?: 0.0).coerceAtLeast(0.001)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
            // taban çizgisi
            drawLine(Line, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 2f)
            values.forEachIndexed { i, v ->
                val h = (v.kg.coerceAtLeast(0.0) / max * (size.height - 8.dp.toPx())).toFloat()
                val x = i * slot + (slot - barWidth) / 2
                drawRoundRect(
                    color = if (v.kg > 0) barColor else Green100,
                    topLeft = Offset(x, size.height - h.coerceAtLeast(3f)),
                    size = Size(barWidth, h.coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
            }
        }
        if (values.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(formatShortDay(values.first().date), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(formatShortDay(values.last().date), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Kategori dağılımı: yatay çubuklar. */
@Composable
fun CategoryBreakdown(values: List<CategoryValue>) {
    val total = values.sumOf { it.kg.coerceAtLeast(0.0) }.coerceAtLeast(0.001)
    if (values.isEmpty()) {
        Text("Bu dönemde henüz veri yok.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        values.forEach { v ->
            val info = categoryInfo(v.category)
            val ratio = (v.kg.coerceAtLeast(0.0) / total).toFloat()
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${info.emoji}  ${info.label}", style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatKg(v.kg), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("  %${(ratio * 100).toInt()}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp),
                        textAlign = TextAlign.End)
                }
                Spacer(Modifier.height(6.dp))
                ProgressBar(ratio, info.color)
            }
        }
    }
}

@Composable
fun ProgressBar(ratio: Float, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.15f)),
    ) {
        Box(
            Modifier.fillMaxWidth(ratio.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(50)).background(color),
        )
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.border(1.dp, Line, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = Color.White,
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = Green700)
        }
    }
}
