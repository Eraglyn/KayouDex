package fr.eraglyn.kayoudex.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.eraglyn.kayoudex.ServiceLocator
import fr.eraglyn.kayoudex.ui.home.HomeRoute
import fr.eraglyn.kayoudex.ui.mineral.MineralDetailRoute
import fr.eraglyn.kayoudex.ui.settings.SettingsScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val repo = ServiceLocator.provideRepository(context)

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeRoute(
                repo = repo,
                onOpenSettings = { navController.navigate("settings") },
                onOpenMineralDetail = { id -> navController.navigate("mineral/$id") }
            )
        }

        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = "mineral/{mineralId}",
            arguments = listOf(navArgument("mineralId") { type = NavType.LongType })
        ) { backStackEntry ->
            val mineralId = backStackEntry.arguments?.getLong("mineralId") ?: return@composable
            MineralDetailRoute(
                mineralId = mineralId,
                repo = repo,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
