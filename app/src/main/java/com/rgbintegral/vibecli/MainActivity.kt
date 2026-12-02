package com.rgbintegral.vibecli

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rgbintegral.vibecli.ui.console.ConsoleScreen
import com.rgbintegral.vibecli.ui.console.ConsoleViewModel
import com.rgbintegral.vibecli.ui.shizuku.ShizukuScreen
import com.rgbintegral.vibecli.ui.shizuku.ShizukuViewModel
import com.rgbintegral.vibecli.ui.theme.OnSurface
import com.rgbintegral.vibecli.ui.theme.OnSurfaceVariant
import com.rgbintegral.vibecli.ui.theme.PrimaryAccent
import com.rgbintegral.vibecli.ui.theme.PrimaryContainer
import com.rgbintegral.vibecli.ui.theme.RgbVibeCliTheme
import com.rgbintegral.vibecli.ui.theme.SurfaceContainer
import com.rgbintegral.vibecli.ui.tools.ToolsScreen
import com.rgbintegral.vibecli.ui.tools.ToolsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RgbVibeCliTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val application = LocalContext.current.applicationContext as Application
    val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(application)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceContainer,
                contentColor = OnSurface
            ) {
                NavigationBarItem(
                    selected = currentRoute == "console",
                    onClick = { navController.navigateSingleTop("console") },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_consola)) },
                    colors = navigationBarItemColors()
                )
                NavigationBarItem(
                    selected = currentRoute == "tools",
                    onClick = { navController.navigateSingleTop("tools") },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_herramientas)) },
                    colors = navigationBarItemColors()
                )
                NavigationBarItem(
                    selected = currentRoute == "shizuku",
                    onClick = { navController.navigateSingleTop("shizuku") },
                    icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_shizuku)) },
                    colors = navigationBarItemColors()
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "console",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("console") {
                val viewModel: ConsoleViewModel = viewModel(factory = factory)
                ConsoleScreen(viewModel)
            }
            composable("tools") {
                val viewModel: ToolsViewModel = viewModel(factory = factory)
                ToolsScreen(viewModel)
            }
            composable("shizuku") {
                val viewModel: ShizukuViewModel = viewModel(factory = factory)
                ShizukuScreen(viewModel)
            }
        }
    }
}

@Composable
private fun navigationBarItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = PrimaryAccent,
    selectedTextColor = OnSurface,
    unselectedIconColor = OnSurfaceVariant,
    unselectedTextColor = OnSurfaceVariant,
    indicatorColor = PrimaryContainer
)

private fun NavController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
