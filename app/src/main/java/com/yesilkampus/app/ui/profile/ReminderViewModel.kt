package com.yesilkampus.app.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yesilkampus.app.data.ReminderSettings
import com.yesilkampus.app.data.ReminderStore
import com.yesilkampus.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReminderViewModel(private val store: ReminderStore, private val context: Context) : ViewModel() {
    val settings: StateFlow<ReminderSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderSettings())

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            store.setEnabled(enabled)
            val s = store.current()
            if (enabled) ReminderScheduler.schedule(context, s.hour, s.minute) else ReminderScheduler.cancel(context)
        }
    }

    fun setTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            store.setTime(hour, minute)
            if (store.current().enabled) ReminderScheduler.schedule(context, hour, minute)
        }
    }
}
