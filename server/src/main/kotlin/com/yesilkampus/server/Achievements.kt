package com.yesilkampus.server

import java.time.LocalDate
import kotlin.math.min

/** Bir günün kayıtları: aktivite kodu → miktar, ve günün toplam kg değeri. */
data class DayLog(val date: LocalDate, val quantities: Map<String, Double>, val totalKg: Double)

private val PLASTIC_CODES = setOf("plastic_bottle", "plastic_bag", "paper_cup")

private class Tracker(val target: Double) {
    var best = 0.0
    var earnedOn: LocalDate? = null
    fun update(value: Double, date: LocalDate) {
        if (value > best) best = value
        if (earnedOn == null && value >= target) earnedOn = date
    }
}

private fun fmt(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else String.format(java.util.Locale.ROOT, "%.1f", v)

/**
 * Seri ve rozetleri, kullanıcının tüm günlük kayıtlarından kronolojik olarak hesaplar.
 * "Kayıtlı gün" = en az bir aktivite girilmiş gün.
 */
fun computeAchievements(days: List<DayLog>, habits: Map<String, String>, today: LocalDate): AchievementsResponse {
    val sorted = days.sortedBy { it.date }

    val streak = Tracker(7.0)
    val streak30 = Tracker(30.0)
    val smokeFree = Tracker(7.0)
    val plasticFree = Tracker(7.0)
    val green = Tracker(50.0)
    val recycle = Tracker(50.0)
    val lowCarbon = Tracker(5.0)
    val first = Tracker(1.0)

    var prev: LocalDate? = null
    var run = 0
    var smokeRun = 0
    var plasticRun = 0
    var walkKm = 0.0
    var recycled = 0.0
    var lowDays = 0

    sorted.forEachIndexed { index, day ->
        val consecutive = prev != null && prev!!.plusDays(1) == day.date
        run = if (consecutive) run + 1 else 1

        val smokeFreeDay = (day.quantities["cigarette"] ?: 0.0) == 0.0
        smokeRun = if (!smokeFreeDay) 0 else if (consecutive) smokeRun + 1 else 1

        val plasticFreeDay = PLASTIC_CODES.all { (day.quantities[it] ?: 0.0) == 0.0 }
        plasticRun = if (!plasticFreeDay) 0 else if (consecutive) plasticRun + 1 else 1

        walkKm += day.quantities["walk_km"] ?: 0.0
        recycled += day.quantities["recycled_item"] ?: 0.0
        if (day.totalKg < 2.0) lowDays++

        first.update((index + 1).toDouble(), day.date)
        streak.update(run.toDouble(), day.date)
        streak30.update(run.toDouble(), day.date)
        smokeFree.update(smokeRun.toDouble(), day.date)
        plasticFree.update(plasticRun.toDouble(), day.date)
        green.update(walkKm, day.date)
        recycle.update(recycled, day.date)
        lowCarbon.update(lowDays.toDouble(), day.date)
        prev = day.date
    }

    // Güncel seri: bugün ya da dün biten kesintisiz kayıt dizisi (bugün henüz girilmediyse seri bozulmuş sayılmaz).
    val dates = sorted.map { it.date }.toSet()
    val loggedToday = today in dates
    var cursor = if (loggedToday) today else today.minusDays(1)
    var current = 0
    while (cursor in dates) {
        current++
        cursor = cursor.minusDays(1)
    }

    fun badge(code: String, emoji: String, title: String, description: String, t: Tracker, unit: String) = BadgeDto(
        code = code,
        emoji = emoji,
        title = title,
        description = description,
        earned = t.earnedOn != null,
        earnedOn = t.earnedOn?.toString(),
        progress = min(t.best / t.target, 1.0),
        progressText = "${fmt(min(t.best, t.target))}/${fmt(t.target)} $unit",
    )

    val badges = buildList {
        add(badge("first_step", "🌱", "İlk adım", "İlk kaydını gir", first, "gün"))
        add(badge("streak_7", "🔥", "Bir hafta seri", "7 gün üst üste kayıt gir", streak, "gün"))
        add(badge("streak_30", "🏆", "30 günlük seri", "30 gün üst üste kayıt gir", streak30, "gün"))
        if (habits["smoking"] == "yes") {
            add(badge("smoke_free_7", "🚭", "Bir hafta sigarasız", "7 gün üst üste sigarasız gün kaydet", smokeFree, "gün"))
        }
        add(badge("plastic_free_7", "🌊", "Plastiksiz hafta", "7 gün üst üste pet şişe, poşet ve karton bardak kullanma", plasticFree, "gün"))
        add(badge("green_commuter", "🚲", "Yeşil ulaşım", "Toplam 50 km yürü ya da bisiklet sür", green, "km"))
        add(badge("recycler", "♻️", "Geri dönüşüm kahramanı", "50 atığı geri dönüşüme at", recycle, "adet"))
        add(badge("low_carbon_5", "🍃", "Düşük karbon", "5 gün 2 kg CO₂e'nin altında kal", lowCarbon, "gün"))
    }

    return AchievementsResponse(
        currentStreak = current,
        longestStreak = streak.best.toInt(),
        loggedDays = sorted.size,
        loggedToday = loggedToday,
        badges = badges,
    )
}
