package com.proset.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.proset.app.AppContainer
import com.proset.app.ui.AppViewModelFactory
import com.proset.app.ui.history.HistoryRoute
import com.proset.app.ui.history.HistoryViewModel
import com.proset.app.ui.nutrition.NutritionRoute
import com.proset.app.ui.nutrition.NutritionViewModel
import com.proset.app.ui.routine.RoutineRoute
import com.proset.app.ui.routine.RoutineViewModel
import com.proset.app.ui.settings.SettingsRoute
import com.proset.app.ui.settings.SettingsViewModel
import com.proset.app.ui.setup.SetupRoute
import com.proset.app.ui.setup.SetupViewModel
import com.proset.app.ui.splash.LaunchSplash
import com.proset.app.ui.theme.VoltLime
import com.proset.app.ui.today.TodayRoute
import com.proset.app.ui.today.TodayViewModel
import kotlinx.coroutines.flow.map

private object Routes {
    const val Setup = "setup"
    const val Today = "today"
    const val Nutrition = "nutrition"
    const val Routine = "routine"
    const val History = "history"
    const val Settings = "settings"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun ProSetRoot(container: AppContainer, openTab: String? = null) {
    val factory = remember(container) { AppViewModelFactory(container) }
    val onboarded by container.preferences.onboarded
        .map<Boolean, Boolean?> { it }
        .collectAsStateWithLifecycle(initialValue = null)
    val nutritionOn by container.preferences.config
        .map { it?.nutritionEnabled != false }
        .collectAsStateWithLifecycle(initialValue = true)
    var splash by remember { mutableStateOf(true) }
    if (splash) {
        LaunchSplash { splash = false }
        return
    }
    if (onboarded == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VoltLime)
        }
        return
    }
    val navController = rememberNavController()
    val start = if (onboarded == true) Routes.Today else Routes.Setup
    val tabs = buildList {
        add(Tab(Routes.Today, "Hoje", Icons.Outlined.FitnessCenter))
        if (nutritionOn) add(Tab(Routes.Nutrition, "Nutrição", Icons.Outlined.Restaurant))
        add(Tab(Routes.Routine, "Rotina", Icons.Outlined.CalendarMonth))
        add(Tab(Routes.History, "Painel", Icons.Outlined.History))
        add(Tab(Routes.Settings, "Ajustes", Icons.Outlined.Settings))
    }
    val backStack by navController.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = current != Routes.Setup
    LaunchedEffect(openTab, onboarded, nutritionOn) {
        if (onboarded != true) return@LaunchedEffect
        val dest = when (openTab) {
            Routes.Nutrition -> if (nutritionOn) Routes.Nutrition else Routes.Today
            Routes.Today -> Routes.Today
            else -> null
        } ?: return@LaunchedEffect
        navController.navigate(dest) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.Setup) {
                val vm: SetupViewModel = viewModel(factory = factory)
                SetupRoute(
                    viewModel = vm,
                    onFinished = {
                        navController.navigate(Routes.Today) {
                            popUpTo(Routes.Setup) { inclusive = true }
                        }
                    },
                    onCancel = if (onboarded == true) {
                        { navController.popBackStack() }
                    } else null
                )
            }
            composable(Routes.Today) {
                val vm: TodayViewModel = viewModel(factory = factory)
                TodayRoute(
                    vm,
                    onGoToSetup = { navController.navigate(Routes.Setup) },
                    onGoToHistory = {
                        navController.navigate(Routes.History) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Routes.Nutrition) {
                val vm: NutritionViewModel = viewModel(factory = factory)
                NutritionRoute(vm)
            }
            composable(Routes.Routine) {
                val vm: RoutineViewModel = viewModel(factory = factory)
                RoutineRoute(vm)
            }
            composable(Routes.History) {
                val vm: HistoryViewModel = viewModel(factory = factory)
                HistoryRoute(vm)
            }
            composable(Routes.Settings) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsRoute(
                    viewModel = vm,
                    onAdjust = {
                        navController.navigate(Routes.Setup)
                    },
                    onReset = {
                        navController.navigate(Routes.Setup) {
                            popUpTo(Routes.Today) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
