package com.yesilkampus.app.ui.components

import androidx.compose.ui.graphics.Color
import com.yesilkampus.app.ui.theme.EnergyColor
import com.yesilkampus.app.ui.theme.FoodColor
import com.yesilkampus.app.ui.theme.TransportColor
import com.yesilkampus.app.ui.theme.WasteColor
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val TR: Locale = Locale.forLanguageTag("tr-TR")

/** 0,42 kg  ·  1,25 t */
fun formatKg(kg: Double): String =
    if (kotlin.math.abs(kg) >= 1000) String.format(TR, "%.2f t", kg / 1000)
    else String.format(TR, "%.2f kg", kg)

fun formatQty(q: Double): String =
    if (q % 1.0 == 0.0) q.toLong().toString() else String.format(TR, "%.1f", q)

fun formatFactor(kg: Double): String = when {
    kg == 0.0 -> "emisyonsuz"
    kg < 0 -> String.format(TR, "%.3f kg tasarruf", -kg)
    kg < 0.1 -> String.format(TR, "%.0f g", kg * 1000)
    else -> String.format(TR, "%.2f kg", kg)
}

private val dayFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TR)
private val shortDay = DateTimeFormatter.ofPattern("d MMM", TR)
fun formatDay(date: LocalDate): String = date.format(dayFormatter)
fun formatShortDay(iso: String): String = LocalDate.parse(iso).format(shortDay)

/** Bir ağaç yılda yaklaşık 22 kg CO2 emer. */
fun treeDays(kg: Double): Int = kotlin.math.ceil(kg / (22.0 / 365.0)).toInt()

data class CategoryInfo(val key: String, val label: String, val emoji: String, val color: Color)

val Categories = listOf(
    CategoryInfo("TRANSPORT", "Ulaşım", "🚗", TransportColor),
    CategoryInfo("FOOD", "Yeme-İçme", "🍴", FoodColor),
    CategoryInfo("ENERGY", "Enerji & Cihaz", "⚡", EnergyColor),
    CategoryInfo("WASTE", "Tüketim & Atık", "🗑️", WasteColor),
)

fun categoryInfo(key: String): CategoryInfo =
    Categories.firstOrNull { it.key == key } ?: CategoryInfo(key, key, "•", WasteColor)
