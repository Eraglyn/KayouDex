package fr.eraglyn.kayoudex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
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
 * 3. Calcule la WindowSizeClass pour l'adaptation responsive
 * 4. `setContent()` : Initialise l'UI Compose
 *    - [KayouDexTheme] : Applique le thème de l'application
 *      - [AppNavigation] : Configure la navigation entre les écrans (reçoit WindowSizeClass)
 *
 * ## Optimisation
 * - Pré-ouverture de la DB avec une requête dummy pour forcer l'initialisation
 *   et éviter le délai lors du premier accès réel aux données
 * - Adaptation automatique de l'UI selon la taille de l'écran (responsive)
 *
 * @see KayouDexDatabase
 * @see AppNavigation
 * @see KayouDexTheme
 */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force l'ouverture de la DB en avance et vérifie qu'elle est initialisée
        lifecycleScope.launch(Dispatchers.IO) {
            val db = KayouDexDatabase.getDatabase(applicationContext)

            // Vérifier si la base de données est vide
            val familyCount = db.familyDao().countAll()
            val mineralCount = db.mineralDao().countAll()

            if (familyCount == 0 && mineralCount == 0) {
                // La base est vide, charger les données par défaut
                android.util.Log.d("MainActivity", "Base de données vide, chargement des données par défaut...")
                KayouDexDatabase.loadDefaultData(applicationContext)
                android.util.Log.d("MainActivity", "Données chargées avec succès")
            } else {
                android.util.Log.d("MainActivity", "Base de données déjà initialisée (Familles: $familyCount, Minéraux: $mineralCount)")
            }
        }

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            KayouDexTheme {
                AppNavigation(windowSizeClass = windowSizeClass)
            }
        }
    }
}
