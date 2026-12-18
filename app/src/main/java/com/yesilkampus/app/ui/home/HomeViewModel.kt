package com.yesilkampus.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.ActivityDto
import com.yesilkampus.app.data.Repository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private val TURKEY = ZoneId.of("Europe/Istanbul")
private const val EDITABLE_DAYS = 30L

data class HomeUiState(
    val date: LocalDate = LocalDate.now(TURKEY),
    val loading: Boolean = true,
    val error: String? = null,
    val activities: List<ActivityDto> = emptyList(),
    val quantities: Map<String, Double> = emptyMap(),
    val uniAvgKg: Double? = null,
    val message: String? = null,
    /** Güncel kayıt serisi (gün). */
    val streak: Int = 0,
) {
    val totalKg: Double get() = activities.sumOf { (quantities[it.code] ?: 0.0) * it.factorKg }
    val isToday: Boolean get() = date == LocalDate.now(TURKEY)
    val canGoForward: Boolean get() = date.isBefore(LocalDate.now(TURKEY))
    val canGoBack: Boolean get() = date.isAfter(LocalDate.now(TURKEY).minusDays(EDITABLE_DAYS))
    fun categoryKg(category: String) =
        activities.filter { it.category == category }.sumOf { (quantities[it.code] ?: 0.0) * it.factorKg }
}

class HomeViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    /** Hızlı dokunuşları birleştirmek için aktivite başına bekleyen kayıt işleri. */
    private val pending = mutableMapOf<String, Job>()
    private var entriesJob: Job? = null

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repo.activities()
                .onSuccess { acts ->
                    _state.update { it.copy(activities = acts) }
                    loadEntries()
                }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
            repo.myStats(7).onSuccess { s -> _state.update { it.copy(uniAvgKg = s.universityDailyAvgKg) } }
            refreshStreak()
        }
    }

    private fun loadEntries() {
        val date = _state.value.date
        entriesJob?.cancel()
        entriesJob = viewModelScope.launch {
            repo.entries(date)
                .onSuccess { res ->
                    _state.update { s ->
                        if (s.date != date) s
                        else s.copy(loading = false, error = null, quantities = res.entries.associate { it.activityCode to it.quantity })
                    }
                }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun shiftDay(delta: Long) {
        val s = _state.value
        if (delta > 0 && !s.canGoForward) return
        if (delta < 0 && !s.canGoBack) return
        _state.update { it.copy(date = it.date.plusDays(delta), quantities = emptyMap(), loading = true) }
        loadEntries()
    }

    fun setQuantity(code: String, value: Double) {
        val q = value.coerceIn(0.0, 10_000.0)
        val date = _state.value.date
        _state.update { it.copy(quantities = it.quantities + (code to q)) }
        val key = "$date|$code"
        pending[key]?.cancel()
        pending[key] = viewModelScope.launch {
            delay(500)
            repo.updateEntry(date, code, q)
                .onSuccess {
                    if (date == LocalDate.now(TURKEY) && q > 0) repo.markLoggedToday(date)
                    refreshStreak()
                }
                .onFailure { e ->
                    _state.update { it.copy(message = e.message ?: "Kaydedilemedi") }
                    if (_state.value.date == date) loadEntries()
                }
            pending.remove(key)
        }
    }

    private suspend fun refreshStreak() {
        repo.achievements(LocalDate.now(TURKEY)).onSuccess { a -> _state.update { it.copy(streak = a.currentStreak) } }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
