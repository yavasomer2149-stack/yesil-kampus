package com.yesilkampus.app.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yesilkampus.app.data.UserDto
import com.yesilkampus.app.ui.admin.AdminScreen
import com.yesilkampus.app.ui.admin.AdminUniversityScreen
import com.yesilkampus.app.ui.admin.UniAdminsScreen
import com.yesilkampus.app.ui.profile.ReminderViewModel
import com.yesilkampus.app.reminder.ReminderScheduler
import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.yesilkampus.app.ui.auth.HabitsScreen
import com.yesilkampus.app.ui.auth.LoginScreen
import com.yesilkampus.app.ui.auth.RegisterScreen
import com.yesilkampus.app.ui.components.ErrorBox
import com.yesilkampus.app.ui.components.LoadingBox
import com.yesilkampus.app.ui.home.HomeScreen
import com.yesilkampus.app.ui.profile.ProfileScreen
import com.yesilkampus.app.ui.stats.StatsScreen
import com.yesilkampus.app.ui.theme.Green100
import com.yesilkampus.app.ui.theme.Green700

@Composable
fun YesilKampusRoot() {
    val session = appViewModel { SessionViewModel(it) }
    val state by session.state.collectAsStateWithLifecycle()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val s = state) {
            SessionState.Loading -> LoadingBox()
            is SessionState.Error -> ErrorBox(s.message, onRetry = session::bootstrap)
            SessionState.LoggedOut -> AuthFlow(session)
            is SessionState.LoggedIn ->
                if (!s.user.onboarded && !s.user.isAdmin) {
                    val form by session.form.collectAsStateWithLifecycle()
                    HabitsScreen(
                        initial = s.user.habits,
                        onboarding = true,
                        form = form,
                        onSave = { session.saveHabits(it) },
                        onBack = null,
                    )
                } else {
                    MainScaffold(s.user, session)
                }
        }
    }
}

@Composable
private fun AuthFlow(session: SessionViewModel) {
    var showRegister by rememberSaveable { mutableStateOf(false) }
    if (showRegister) {
        RegisterScreen(session, onLoginClick = { session.clearError(); showRegister = false })
    } else {
        LoginScreen(session, onRegisterClick = { session.clearError(); showRegister = true })
    }
}

data class AppTab(val route: String, val label: String, val icon: ImageVector)

/**
 * Ana yönetici panelle açılır; üniversite yöneticisi önce kendi kayıtlarını görür,
 * Yönetim sekmesi kendi üniversitesinin paneline açılır.
 */
fun appTabs(isAdmin: Boolean, isUniAdmin: Boolean = false): List<AppTab> = buildList {
    if (isAdmin) add(AppTab("admin", "Yönetim", Icons.Filled.Settings))
    add(AppTab("today", "Bugün", Icons.Filled.Home))
    add(AppTab("stats", "İstatistik", Icons.Filled.DateRange))
    if (isUniAdmin) add(AppTab("admin", "Yönetim", Icons.Filled.Settings))
    add(AppTab("profile", "Profil", Icons.Filled.Person))
}

@Composable
fun AppBottomBar(tabs: List<AppTab>, currentRoute: String?, onSelect: (String) -> Unit) {
    NavigationBar(containerColor = Color.White) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route ||
                (tab.route == "admin" && currentRoute?.startsWith("admin/") == true)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab.route) },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Green700,
                    selectedTextColor = Green700,
                    indicatorColor = Green100,
                ),
            )
        }
    }
}

@Composable
private fun MainScaffold(user: UserDto, session: SessionViewModel) {
    val nav = rememberNavController()
    val tabs = remember(user.role, user.universityId) {
        appTabs(user.isAdmin, isUniAdmin = !user.isAdmin && user.hasAdminPanel)
    }
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute != "habits") {
                AppBottomBar(tabs, currentRoute) { route ->
                    nav.navigate(route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = tabs.first().route,
            modifier = Modifier.padding(padding),
        ) {
            composable("today") { HomeScreen(user) }
            composable("stats") { StatsScreen() }
            composable("profile") {
                ProfileRoute(user, onEditHabits = { nav.navigate("habits") }, onLogout = session::logout)
            }
            composable("habits") {
                val form by session.form.collectAsStateWithLifecycle()
                HabitsScreen(
                    initial = user.habits,
                    onboarding = false,
                    form = form,
                    onSave = { session.saveHabits(it) { nav.popBackStack() } },
                    onBack = { nav.popBackStack() },
                )
            }
            composable("admin") {
                if (user.isAdmin) {
                    AdminScreen(
                        onUniversityClick = { id -> nav.navigate("admin/uni/$id") },
                        onManagersClick = { nav.navigate("admin/managers") },
                    )
                } else if (user.universityId != null) {
                    // Üniversite yöneticisi: doğrudan kendi üniversitesinin paneli
                    AdminUniversityScreen(universityId = user.universityId, onBack = null)
                }
            }
            composable("admin/managers") { UniAdminsScreen(onBack = { nav.popBackStack() }) }
            composable(
                "admin/uni/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType }),
            ) { entry ->
                AdminUniversityScreen(
                    universityId = entry.arguments?.getInt("id") ?: 0,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

/** Profil + günlük hatırlatıcı; Android 13+ bildirim iznini açarken ister. */
@Composable
private fun ProfileRoute(user: UserDto, onEditHabits: () -> Unit, onLogout: () -> Unit) {
    val vm = containerViewModel { ReminderViewModel(it.reminderStore, it.appContext) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            vm.setEnabled(true)
        } else {
            Toast.makeText(context, "Hatırlatıcı için bildirim izni gerekli. Ayarlardan açabilirsin.", Toast.LENGTH_LONG).show()
        }
    }
    ProfileScreen(
        user = user,
        reminder = settings,
        onReminderToggle = { on ->
            if (on && !ReminderScheduler.canNotify(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                vm.setEnabled(on)
            }
        },
        onReminderTime = vm::setTime,
        onEditHabits = onEditHabits,
        onLogout = onLogout,
    )
}
