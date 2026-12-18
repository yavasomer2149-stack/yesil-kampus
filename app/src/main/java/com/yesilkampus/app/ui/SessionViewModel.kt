package com.yesilkampus.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.ApiError
import com.yesilkampus.app.data.Repository
import com.yesilkampus.app.data.UniversityDto
import com.yesilkampus.app.data.UserDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class Error(val message: String) : SessionState
    data class LoggedIn(val user: UserDto) : SessionState
}

data class FormState(val loading: Boolean = false, val error: String? = null)

class SessionViewModel(private val repo: Repository) : ViewModel() {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _form = MutableStateFlow(FormState())
    val form: StateFlow<FormState> = _form.asStateFlow()

    private val _universities = MutableStateFlow<List<UniversityDto>>(emptyList())
    val universities: StateFlow<List<UniversityDto>> = _universities.asStateFlow()

    init {
        bootstrap()
        viewModelScope.launch {
            repo.unauthorized.collect { if (_state.value is SessionState.LoggedIn) logout() }
        }
    }

    fun bootstrap() {
        _state.value = SessionState.Loading
        viewModelScope.launch {
            if (repo.savedToken() == null) {
                _state.value = SessionState.LoggedOut
                return@launch
            }
            repo.me()
                .onSuccess { _state.value = SessionState.LoggedIn(it) }
                .onFailure { e ->
                    if ((e as? ApiError)?.code == 401) {
                        repo.logout()
                        _state.value = SessionState.LoggedOut
                    } else {
                        _state.value = SessionState.Error(e.message ?: "Bağlantı hatası")
                    }
                }
        }
    }

    fun loadUniversities() {
        if (_universities.value.isNotEmpty()) return
        viewModelScope.launch {
            repo.universities()
                .onSuccess { _universities.value = it }
                .onFailure { e -> _form.update { it.copy(error = e.message) } }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _form.value = FormState(error = "E-posta ve şifre gerekli")
            return
        }
        submit { repo.login(email, password) }
    }

    fun register(fullName: String, email: String, password: String, universityId: Int?, faculty: String) {
        val error = when {
            fullName.isBlank() -> "Ad soyad gerekli"
            !email.contains('@') -> "Geçerli bir e-posta girin"
            password.length < 6 -> "Şifre en az 6 karakter olmalı"
            universityId == null -> "Üniversiteni seç"
            else -> null
        }
        if (error != null) {
            _form.value = FormState(error = error)
            return
        }
        submit { repo.register(email, password, fullName, universityId!!, faculty.ifBlank { null }) }
    }

    fun saveHabits(habits: Map<String, String>, onDone: () -> Unit = {}) {
        submit(onSuccess = onDone) { repo.updateHabits(habits) }
    }

    private fun submit(onSuccess: () -> Unit = {}, block: suspend () -> Result<UserDto>) {
        if (_form.value.loading) return
        _form.value = FormState(loading = true)
        viewModelScope.launch {
            block()
                .onSuccess {
                    _form.value = FormState()
                    _state.value = SessionState.LoggedIn(it)
                    onSuccess()
                }
                .onFailure { e -> _form.value = FormState(error = e.message) }
        }
    }

    fun clearError() = _form.update { it.copy(error = null) }

    fun logout() {
        viewModelScope.launch {
            repo.logout()
            _form.value = FormState()
            _state.value = SessionState.LoggedOut
        }
    }
}
