package com.yesilkampus.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yesilkampus.app.YesilKampusApp
import com.yesilkampus.app.data.Repository

/** Repository'yi ViewModel'e veren küçük yardımcı. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (Repository) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as YesilKampusApp
    return viewModel(
        key = key,
        factory = viewModelFactory { initializer { create(app.container.repository) } },
    )
}

/** Repository dışındaki bağımlılıklara (ör. uygulama bağlamı) ihtiyaç duyan ViewModel'ler için. */
@Composable
inline fun <reified VM : ViewModel> containerViewModel(
    crossinline create: (com.yesilkampus.app.AppContainer) -> VM,
): VM {
    val app = LocalContext.current.applicationContext as YesilKampusApp
    return viewModel(factory = viewModelFactory { initializer { create(app.container) } })
}
