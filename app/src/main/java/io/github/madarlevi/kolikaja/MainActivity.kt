// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 madarlevi

package io.github.madarlevi.kolikaja

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.madarlevi.kolikaja.api.models.DormitoryRole
import io.github.madarlevi.kolikaja.core.auth.DormitoryRef
import io.github.madarlevi.kolikaja.core.ui.LoadingState
import io.github.madarlevi.kolikaja.core.ui.appContainer
import io.github.madarlevi.kolikaja.core.ui.theme.KoliKajaTheme
import io.github.madarlevi.kolikaja.feature.about.AboutFlow
import io.github.madarlevi.kolikaja.feature.admin.AdminHomeScreen
import io.github.madarlevi.kolikaja.feature.admin.AdminMembersScreen
import io.github.madarlevi.kolikaja.feature.admin.AdminNavigation
import io.github.madarlevi.kolikaja.feature.admin.AdminReportsScreen
import io.github.madarlevi.kolikaja.feature.admin.AdminSanctionsScreen
import io.github.madarlevi.kolikaja.feature.admin.AdminSettingsScreen
import io.github.madarlevi.kolikaja.feature.admin.DormitoryInfo
import io.github.madarlevi.kolikaja.feature.admin.isStaff
import io.github.madarlevi.kolikaja.feature.admin.loadDormitoryInfo
import io.github.madarlevi.kolikaja.feature.auth.AuthScreen
import io.github.madarlevi.kolikaja.feature.dormitories.DormitoriesScreen
import io.github.madarlevi.kolikaja.feature.meal.MealScreen
import io.github.madarlevi.kolikaja.feature.menu.MenuNavigation
import io.github.madarlevi.kolikaja.feature.menu.MenuScreen
import io.github.madarlevi.kolikaja.feature.server.ServerScreen
import io.github.madarlevi.kolikaja.feature.settings.PreferencesScreen
import io.github.madarlevi.kolikaja.feature.settings.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            KoliKajaTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KoliKajaApp()
                }
            }
        }
    }
}

/**
 * The app follows the stored state: no server → server screen, no session → login, no
 * dormitory → dormitory list, otherwise the menu. Losing the session (logout, revoked refresh)
 * returns to the login screen automatically.
 */
@Composable
fun KoliKajaApp() {
    val sessionManager = appContainer().sessionManager
    val state by sessionManager.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!sessionManager.state.value.loaded) sessionManager.load() }
    val dormitory = state.dormitory
    val serverUrl = state.serverUrl
    // Screens and ViewModels are scoped to the server and user they were created for.
    val scopeKey = "$serverUrl|${state.session?.userId}"
    var showAbout by rememberSaveable { mutableStateOf(false) }
    when {
        !state.loaded -> LoadingState()
        showAbout -> AboutFlow(serverUrl, onClose = { showAbout = false })
        serverUrl == null -> ServerScreen(onAbout = { showAbout = true })
        state.session == null -> AuthScreen(serverUrl, onAbout = { showAbout = true })
        dormitory == null -> DormitoriesScreen(scopeKey)
        else -> key(scopeKey, dormitory.id) { MainNavigation(serverUrl, dormitory) }
    }
}

@Composable
private fun MainNavigation(serverUrl: String, dormitory: DormitoryRef) {
    val nav = rememberNavController()
    val container = appContainer()
    val info by produceState(DormitoryInfo(), dormitory.id) { value = loadDormitoryInfo(container, dormitory.id) }
    NavHost(navController = nav, startDestination = "menu") {
        composable("menu") {
            MenuScreen(
                dormitory = dormitory,
                timezone = info.timezone,
                navigation = MenuNavigation(
                    onOpenMeal = { nav.navigate("meal/$it") },
                    onSettings = { nav.navigate("settings") },
                    onMealPreferences = { nav.navigate("meal-preferences") }
                )
            )
        }
        composable("meal/{mealId}") { entry ->
            val mealId = entry.arguments?.getString("mealId").orEmpty()
            MealScreen(dormitory.id, mealId, info.role.isStaff(), onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onAbout = { nav.navigate("about") },
                onMealPreferences = { nav.navigate("meal-preferences") },
                onAdmin = if (info.role.isStaff()) ({ nav.navigate("admin") }) else null
            )
        }
        composable("meal-preferences") { PreferencesScreen(dormitory.id, onBack = { nav.popBackStack() }) }
        composable("about") { AboutFlow(serverUrl, onClose = { nav.popBackStack() }) }
        adminGraph(nav, dormitory.id) { info.role }
    }
}

/** The admin panel screens; they are reachable only from the settings screen of moderators and administrators. */
private fun NavGraphBuilder.adminGraph(nav: NavHostController, dormitoryId: String, role: () -> DormitoryRole?) {
    val back = { nav.popBackStack() }
    composable("admin") {
        val navigation = AdminNavigation(
            onSettings = { nav.navigate("admin/settings") },
            onReports = { nav.navigate("admin/reports") },
            onSanctions = { nav.navigate("admin/sanctions") },
            onMembers = { nav.navigate("admin/members") }
        )
        AdminHomeScreen(role(), navigation, onBack = { back() })
    }
    composable("admin/settings") { AdminSettingsScreen(dormitoryId, onBack = { back() }) }
    composable("admin/reports") { AdminReportsScreen(dormitoryId, onBack = { back() }) }
    composable("admin/sanctions") { AdminSanctionsScreen(dormitoryId, onBack = { back() }) }
    composable("admin/members") { AdminMembersScreen(dormitoryId, role(), onBack = { back() }) }
}
