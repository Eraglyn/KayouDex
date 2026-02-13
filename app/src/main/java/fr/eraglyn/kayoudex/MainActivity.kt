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
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * MainActivity - Point d'entrée de l'application
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Point d'entrée unique de l'application Android
 * - Initialisation de l'interface utilisateur avec Jetpack Compose
 * - Optimisation du chargement initial de la base de données
 *
 * PIPELINE :
 * 1. onCreate() : Démarre l'activité
 * 2. Pré-charge la base de données en arrière-plan (Dispatchers.IO) pour éviter le lag
 * 3. setContent() : Initialise l'UI Compose
 *    └─> KayouDexTheme : Applique le thème de l'application
 *        └─> AppNavigation : Configure la navigation entre les écrans
 *
 * OPTIMISATION :
 * - Pré-ouverture de la DB avec une requête dummy pour forcer l'initialisation
 *   et éviter le délai lors du premier accès réel aux données
 *
 * DÉPENDANCES :
 * - KayouDexDatabase : Base de données Room
 * - AppNavigation : Système de navigation
 * - KayouDexTheme : Thème visuel
 * ═══════════════════════════════════════════════════════════════════════════════════════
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
