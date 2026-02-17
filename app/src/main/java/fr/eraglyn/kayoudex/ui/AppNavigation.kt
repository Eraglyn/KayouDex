package fr.eraglyn.kayoudex.ui

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.eraglyn.kayoudex.ServiceLocator
import fr.eraglyn.kayoudex.ui.home.HomeRoute
import fr.eraglyn.kayoudex.ui.mineral.MineralDetailRoute
import fr.eraglyn.kayoudex.ui.settings.SettingsScreen

/**
 * Navigation sécurisée pour éviter les doubles clics.
 *
 * Vérifie que la navigation arrière est possible avant de l'effectuer.
 * Cela évite les crashes ou écrans blancs lors de doubles clics rapides.
 */
private fun NavController.safePopBackStack() {
    if (currentBackStackEntry != null && previousBackStackEntry != null) {
        popBackStack()
    }
}

@Composable
fun AppNavigation(windowSizeClass: WindowSizeClass) {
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
                windowSizeClass = windowSizeClass,
                onOpenSettings = { navController.navigate("settings") },
                onOpenMineralDetail = { id -> navController.navigate("mineral/$id") }
            )
        }

        composable("settings") {
            SettingsScreen(onBack = { navController.safePopBackStack() })
        }

        composable(
            route = "mineral/{mineralId}",
            arguments = listOf(navArgument("mineralId") { type = NavType.LongType })
        ) { backStackEntry ->
            val mineralId = backStackEntry.arguments?.getLong("mineralId") ?: return@composable
            MineralDetailRoute(
                mineralId = mineralId,
                repo = repo,
                windowSizeClass = windowSizeClass,
                onBack = { navController.safePopBackStack() }
            )
        }
    }
}
