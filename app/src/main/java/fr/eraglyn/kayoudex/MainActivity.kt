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
