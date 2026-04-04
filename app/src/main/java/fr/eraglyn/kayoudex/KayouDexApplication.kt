package fr.eraglyn.kayoudex

import android.app.Application
import android.util.Log
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Classe Application de KayouDex.
 *
 * Responsabilités :
 * - initialiser proprement l'application au démarrage ;
 * - ouvrir la base Room le plus tôt possible ;
 * - garantir un bootstrap cohérent des données par défaut ;
 * - synchroniser un drapeau logique d'initialisation dans DataStore.
 *
 * Important :
 * cette classe ne doit pas modifier une base déjà correctement initialisée
 * lors des lancements suivants.
 */
class KayouDexApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        applicationScope.launch {
            runCatching {
                bootstrapDatabaseIfNeeded()
            }.onFailure { error ->
                Log.e(TAG, "Erreur pendant le bootstrap applicatif : ${error.message}", error)
            }
        }
    }

    private suspend fun bootstrapDatabaseIfNeeded() {
        val settingsDataStore = ServiceLocator.provideSettingsDataStore(applicationContext)
        val database = KayouDexDatabase.getDatabase(applicationContext)

        val familyCount = database.familyDao().countAll()
        val mineralCount = database.mineralDao().countAll()
        val isMarkedInitialized = settingsDataStore.isDatabaseDefaultsInitialized.first()

        when {
            familyCount == 0 && mineralCount == 0 -> {
                Log.d(
                    TAG,
                    "Base vide détectée au démarrage. Chargement des données par défaut."
                )

                KayouDexDatabase.loadDefaultData(applicationContext)
                settingsDataStore.markDatabaseDefaultsInitialized()

                Log.d(TAG, "Bootstrap initial terminé avec succès.")
            }

            familyCount > 0 && mineralCount > 0 -> {
                if (!isMarkedInitialized) {
                    settingsDataStore.markDatabaseDefaultsInitialized()
                    Log.d(
                        TAG,
                        "Base déjà remplie. Drapeau d'initialisation resynchronisé."
                    )
                } else {
                    Log.d(TAG, "Base déjà initialisée. Aucun rechargement effectué.")
                }
            }

            else -> {
                // État incohérent : une table clé est vide et l'autre non.
                // On n'écrit rien automatiquement pour éviter d'aggraver la situation.
                Log.w(
                    TAG,
                    "État partiellement initialisé détecté : families=$familyCount, minerals=$mineralCount. " +
                            "Aucune réinitialisation automatique effectuée."
                )
            }
        }
    }

    companion object {
        private const val TAG = "KayouDexApplication"
    }
}