package fr.eraglyn.kayoudex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import fr.eraglyn.kayoudex.ui.AppNavigation
import fr.eraglyn.kayoudex.ui.theme.KayouDexTheme

/**
 * Point d'entrée principal de l'interface utilisateur.
 *
 * Responsabilités :
 * - démarrer l'activité ;
 * - calculer la WindowSizeClass pour l'UI responsive ;
 * - afficher l'arbre Compose.
 *
 * Important :
 * la logique d'initialisation de la base n'est plus gérée ici.
 * Elle est désormais déléguée à KayouDexApplication au démarrage de l'application.
 */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)

            KayouDexTheme {
                AppNavigation(windowSizeClass = windowSizeClass)
            }
        }
    }
}