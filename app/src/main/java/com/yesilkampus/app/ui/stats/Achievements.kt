package com.yesilkampus.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yesilkampus.app.data.AchievementsResponse
import com.yesilkampus.app.data.BadgeDto
import com.yesilkampus.app.ui.components.HeroCard
import com.yesilkampus.app.ui.components.ProgressBar
import com.yesilkampus.app.ui.components.SectionTitle
import com.yesilkampus.app.ui.components.formatShortDay
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green500
import com.yesilkampus.app.ui.theme.Green50
import com.yesilkampus.app.ui.theme.Green700
import com.yesilkampus.app.ui.theme.Line
import com.yesilkampus.app.ui.theme.Mint

@Composable
fun StreakCard(a: AchievementsResponse) {
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔥", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (a.currentStreak > 0) "${a.currentStreak} günlük seri" else "Seri başlat",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    when {
                        a.currentStreak == 0 -> "Bugün bir kayıt girerek serini başlat"
                        a.loggedToday -> "Bugünü girdin, yarın devam! 🌿"
                        else -> "Serini korumak için bugünü girmeyi unutma"
                    },
                    color = Mint, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat("En uzun seri", "${a.longestStreak} gün", Modifier.weight(1f))
            MiniStat("Kayıtlı gün", "${a.loggedDays}", Modifier.weight(1f))
            MiniStat("Rozet", "${a.badges.count { it.earned }}/${a.badges.size}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = Color.White.copy(alpha = 0.15f)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, color = Mint, style = MaterialTheme.typography.bodySmall)
            Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Rozetler: kazanılanlar önce, sonra ilerlemesi en yüksek olanlar. */
@Composable
fun BadgeGrid(badges: List<BadgeDto>) {
    val sorted = badges.sortedWith(compareByDescending<BadgeDto> { it.earned }.thenByDescending { it.progress })
    Column {
        SectionTitle("Rozetlerin", trailing = "${badges.count { it.earned }} kazanıldı")
        sorted.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 10.dp),
            ) {
                pair.forEach { BadgeTile(it, Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BadgeTile(b: BadgeDto, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (b.earned) Green100 else Color.White,
        border = BorderStroke(1.dp, if (b.earned) Green500 else Line),
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(if (b.earned) Color.White else Green50),
                contentAlignment = Alignment.Center,
            ) {
                Text(b.emoji, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.alpha(if (b.earned) 1f else 0.35f))
            }
            Spacer(Modifier.height(8.dp))
            Text(b.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                minLines = 2, maxLines = 2,
                color = if (b.earned) Green700 else MaterialTheme.colorScheme.onSurface)
            Text(b.description, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant, minLines = 3, maxLines = 3)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().height(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (b.earned) {
                Text(
                    "✓ " + (b.earnedOn?.let { formatShortDay(it) + " tarihinde kazanıldı" } ?: "Kazanıldı"),
                    style = MaterialTheme.typography.bodySmall, color = Green700, fontWeight = FontWeight.SemiBold,
                )
            } else {
                ProgressBar(b.progress.toFloat(), Green500)
                Spacer(Modifier.height(4.dp))
                Text(b.progressText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            }
        }
    }
}
