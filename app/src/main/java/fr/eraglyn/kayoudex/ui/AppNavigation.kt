package fr.eraglyn.kayoudex.ui

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import fr.eraglyn.kayoudex.ui.tutorial.TutorialDialog
import kotlinx.coroutines.launch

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
    val settingsDataStore = ServiceLocator.provideSettingsDataStore(context)
    val coroutineScope = rememberCoroutineScope()

    // État pour afficher le tutoriel manuellement depuis les paramètres
    var showTutorialManually by remember { mutableStateOf(false) }

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeRoute(
                repo = repo,
                settingsDataStore = settingsDataStore,
                windowSizeClass = windowSizeClass,
                onOpenSettings = { navController.navigate("settings") },
                onOpenMineralDetail = { id -> navController.navigate("mineral/$id") }
            )
        }

        composable("settings") {
            SettingsScreen(
                onBack = { navController.safePopBackStack() },
                onShowTutorial = { showTutorialManually = true }
            )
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

    // Afficher le tutoriel si demandé manuellement
    if (showTutorialManually) {
        TutorialDialog(
            windowSizeClass = windowSizeClass,
            onDismiss = { showTutorialManually = false },
            onPhotoQualitySelected = { quality ->
                // Sauvegarder la qualité photo si l'utilisateur la change
                coroutineScope.launch {
                    settingsDataStore.setPhotoQuality(quality)
                }
            }
        )
    }
}
