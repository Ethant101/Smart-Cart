package com.example.smartcart.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.List
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel
import com.example.smartcart.ui.screens.BuildListScreen
import com.example.smartcart.ui.screens.DashboardScreen
import com.example.smartcart.ui.screens.OptimizedRouteScreen
import com.example.smartcart.ui.screens.RunsLogScreen
import com.example.smartcart.ui.screens.ShoppingRunScreen
import com.example.smartcart.ui.screens.SummaryScreen

private data class BottomTab(
    val route: String,
    val icon: @Composable () -> Unit,
)

@Composable
fun SmartCartNavHost(
    vm: SmartCartViewModel,
    navController: NavHostController = rememberNavController(),
) {
    val tabs = listOf(
        BottomTab(Routes.RunsLog, { Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(34.dp)) }),
        BottomTab(Routes.Dashboard, { Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(34.dp)) }),
        BottomTab(Routes.Build, { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(34.dp)) }),
    )
    val showBottomBarRoutes = tabs.map { it.route }.toSet()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentDestination?.route in showBottomBarRoutes
    val keepBuildPrefill by vm.buildPrefillFromRunAgain.collectAsState()

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(modifier = Modifier.height(96.dp)) {
                    tabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab.route == Routes.Build) {
                                    if (!keepBuildPrefill) {
                                        vm.resetShoppingSession()
                                    } else {
                                        vm.consumeBuildPrefillFromRunAgain()
                                    }
                                }
                                navController.navigate(tab.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                }
                            },
                            icon = tab.icon,
                            alwaysShowLabel = false,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Dashboard,
        ) {
            composable(Routes.RunsLog) {
                RunsLogScreen(
                    vm = vm,
                    onOpenRunSummary = { runId ->
                        navController.navigate(Routes.logSummary(runId))
                    },
                    contentPadding = innerPadding,
                )
            }
            composable(Routes.Dashboard) {
                DashboardScreen(vm = vm, contentPadding = innerPadding)
            }
            composable(Routes.Build) {
                BuildListScreen(
                    vm = vm,
                    onOptimized = { navController.navigate(Routes.Optimized) },
                    contentPadding = innerPadding,
                )
            }
            composable(Routes.Optimized) {
                OptimizedRouteScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                    onStartRun = { navController.navigate(Routes.Run) },
                )
            }
            composable(Routes.Run) {
                ShoppingRunScreen(
                    vm = vm,
                    onNavigateToSummary = {
                        navController.navigate(Routes.Summary) {
                            launchSingleTop = true
                            popUpTo(Routes.Run) { inclusive = true }
                        }
                    },
                    onAbort = { navController.popBackStack() },
                )
            }
            composable(Routes.Summary) {
                SummaryScreen(vm = vm, navController = navController)
            }
            composable(
                route = Routes.LogSummary,
                arguments = listOf(navArgument("runId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val runId = backStackEntry.arguments?.getLong("runId")
                if (runId != null) {
                    SummaryScreen(vm = vm, navController = navController, logRunId = runId)
                }
            }
        }
    }
}
