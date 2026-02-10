package fr.eraglyn.kayoudex

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.ui.AppNavigation
import fr.eraglyn.kayoudex.ui.home.HomeViewModel
import fr.eraglyn.kayoudex.ui.theme.KayouDexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(Dispatchers.IO) {
            val db = KayouDexDatabase.getDatabase(applicationContext)
            db.familyDao().getByName("dummy") // force open
        }
        setContent {
            KayouDexTheme {
                val repo = ServiceLocator.provideRepository(applicationContext)

                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(repo)
                )

                AppNavigation(
                    // homeViewModel = homeViewModel
                )
            }
        }
    }
}
