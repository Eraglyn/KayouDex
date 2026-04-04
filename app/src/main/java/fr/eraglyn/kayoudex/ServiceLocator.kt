package fr.eraglyn.kayoudex

import android.content.Context
import fr.eraglyn.kayoudex.data.KayouRepositoryImpl
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.KayouRepository

/**
 * Localisateur de dépendances léger pour l'application.
 *
 * Responsabilités :
 * - fournir une instance singleton du Repository ;
 * - fournir une instance singleton du SettingsDataStore ;
 * - centraliser la création des dépendances applicatives ;
 * - garantir l'usage du contexte applicatif uniquement.
 */
object ServiceLocator {

    @Volatile
    private var repository: KayouRepository? = null

    @Volatile
    private var settingsDataStore: SettingsDataStore? = null

    fun provideRepository(context: Context): KayouRepository {
        val appContext = context.applicationContext
        return repository ?: synchronized(this) {
            repository ?: buildRepository(appContext).also { repository = it }
        }
    }

    fun provideSettingsDataStore(context: Context): SettingsDataStore {
        val appContext = context.applicationContext
        return settingsDataStore ?: synchronized(this) {
            settingsDataStore ?: buildSettingsDataStore(appContext).also {
                settingsDataStore = it
            }
        }
    }

    private fun buildRepository(appContext: Context): KayouRepository {
        val db = KayouDexDatabase.getDatabase(appContext)

        return KayouRepositoryImpl(
            context = appContext,
            familyDao = db.familyDao(),
            mineralDao = db.mineralDao(),
            entryDao = db.entryDao()
        )
    }

    private fun buildSettingsDataStore(appContext: Context): SettingsDataStore {
        return SettingsDataStore(appContext)
    }

    /**
     * Utile pour les tests ou pour recréer proprement les singletons
     * dans un environnement contrôlé.
     */
    fun resetForTests() {
        synchronized(this) {
            repository = null
            settingsDataStore = null
        }
    }
}