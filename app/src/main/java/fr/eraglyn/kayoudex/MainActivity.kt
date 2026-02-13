package fr.eraglyn.kayoudex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.ui.AppNavigation
import fr.eraglyn.kayoudex.ui.theme.KayouDexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Point d'entrée principal de l'application Android.
 *
 * Cette activité initialise l'interface utilisateur avec Jetpack Compose et optimise
 * le chargement initial de la base de données pour éviter les lags.
 *
 * ## Responsabilités
 * - Point d'entrée unique de l'application Android
 * - Initialisation de l'interface utilisateur avec Jetpack Compose
 * - Optimisation du chargement initial de la base de données
 *
 * ## Pipeline
 * 1. `onCreate()` : Démarre l'activité
 * 2. Pré-charge la base de données en arrière-plan (Dispatchers.IO) pour éviter le lag
 * 3. `setContent()` : Initialise l'UI Compose
 *    - [KayouDexTheme] : Applique le thème de l'application
 *      - [AppNavigation] : Configure la navigation entre les écrans
 *
 * ## Optimisation
 * - Pré-ouverture de la DB avec une requête dummy pour forcer l'initialisation
 *   et éviter le délai lors du premier accès réel aux données
 *
 * @see KayouDexDatabase
 * @see AppNavigation
 * @see KayouDexTheme
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Force l'ouverture de la DB en avance pour éviter le lag au premier accès
        lifecycleScope.launch(Dispatchers.IO) {
            val db = KayouDexDatabase.getDatabase(applicationContext)
            db.familyDao().getByName("dummy")
        }
        setContent {
            KayouDexTheme {
                AppNavigation()
            }
        }
    }
}
