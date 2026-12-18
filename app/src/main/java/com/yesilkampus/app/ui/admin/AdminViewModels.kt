package com.yesilkampus.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.AdminOverview
import com.yesilkampus.app.data.Repository
import com.yesilkampus.app.data.UniversityDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUiState(
    val days: Int = 30,
    val loading: Boolean = true,
    val error: String? = null,
    val overview: AdminOverview? = null,
    val query: String = "",
    val onlyActive: Boolean = false,
)

class AdminViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init { load() }

    fun setDays(days: Int) {
        _state.update { it.copy(days = days) }
        load()
    }

    fun setQuery(q: String) = _state.update { it.copy(query = q) }
    fun toggleOnlyActive() = _state.update { it.copy(onlyActive = !it.onlyActive) }

    fun load() {
        val days = _state.value.days
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repo.adminOverview(days)
                .onSuccess { o -> _state.update { if (it.days == days) it.copy(loading = false, overview = o) else it } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }
}

data class UniversityDetailState(
    val days: Int = 30,
    val loading: Boolean = true,
    val error: String? = null,
    val detail: UniversityDetail? = null,
)

class AdminUniversityViewModel(private val repo: Repository, private val universityId: Int) : ViewModel() {
    private val _state = MutableStateFlow(UniversityDetailState())
    val state: StateFlow<UniversityDetailState> = _state.asStateFlow()

    init { load() }

    fun setDays(days: Int) {
        _state.update { it.copy(days = days) }
        load()
    }

    fun load() {
        val days = _state.value.days
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repo.adminUniversity(universityId, days)
                .onSuccess { d -> _state.update { if (it.days == days) it.copy(loading = false, detail = d) else it } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message) } }
        }
    }
}
