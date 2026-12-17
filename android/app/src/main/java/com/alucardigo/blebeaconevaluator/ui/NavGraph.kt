package com.alucardigo.blebeaconevaluator.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.*
import com.alucardigo.blebeaconevaluator.R
import com.alucardigo.blebeaconevaluator.ui.screens.*

sealed class Screen(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    data object Home    : Screen("home",    R.string.nav_home,    Icons.Default.Home)
    data object Scanner : Screen("scanner", R.string.nav_scanner, Icons.Default.Search)
    data object Tests   : Screen("tests",   R.string.nav_tests,   Icons.Default.CheckCircle)
    data object Manual  : Screen("manual",  R.string.nav_manual,  Icons.Default.Info)
}

val TABS = listOf(Screen.Home, Screen.Scanner, Screen.Tests, Screen.Manual)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentDest = currentBackStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                TABS.forEach { screen ->
                    NavigationBarItem(
                        selected = currentDest?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(stringResource(screen.labelRes)) }
                    )
                }
            }
        }
    ) { inner ->
        NavHost(navController, startDestination = Screen.Home.route, modifier = Modifier.padding(inner)) {
            composable(Screen.Home.route)    { HomeScreen(navController) }
            composable(Screen.Scanner.route) { ScannerScreen(navController) }
            composable(Screen.Tests.route)   { TestsScreen(navController) }
            composable(Screen.Manual.route)  { ManualScreen() }
            composable("beacon/{mac}") { back ->
                BeaconDetailScreen(mac = back.arguments?.getString("mac") ?: "", navController)
            }
        }
    }
}
