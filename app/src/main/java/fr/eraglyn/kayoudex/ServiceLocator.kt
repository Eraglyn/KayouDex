package fr.eraglyn.kayoudex

import android.content.Context
import fr.eraglyn.kayoudex.data.KayouRepositoryImpl
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.KayouRepository

/**
 * Pattern d'injection de dépendances simplifiée pour l'application.
 *
 * Ce singleton fournit une instance unique du [KayouRepository] et du [SettingsDataStore]
 * à toute l'application, en gérant leur cycle de vie et leur initialisation de manière thread-safe.
 *
 * ## Responsabilités
 * - Fournir une instance singleton du Repository
 * - Fournir une instance singleton du SettingsDataStore
 * - Gérer le cycle de vie et l'initialisation des dépendances
 * - Centraliser la création des dépendances (Database, DAOs, DataStore)
 *
 * ## Pipeline
 * 1. `provideRepository(context)` : Point d'accès public pour le Repository
 * 2. `provideSettingsDataStore(context)` : Point d'accès public pour le DataStore
 * 3. Vérifie si les instances existent déjà (Singleton pattern)
 * 4. Si non existant :
 *    - `buildRepository(context)`
 *      - `KayouDexDatabase.getInstance()` : Récupère la DB Room
 *      - `KayouRepositoryImpl` : Crée le repo avec les 3 DAOs
 *        - familyDao
 *        - mineralDao
 *        - entryDao
 *    - `buildSettingsDataStore(context)` : Crée le DataStore des préférences
 *
 * ## Pattern
 * - Singleton thread-safe avec Double-Checked Locking (@Volatile + synchronized)
 * - Alternative légère à Hilt/Dagger pour une application de taille moyenne
 *
 * ## Utilisation
 * Utilisé par les ViewModels (HomeViewModel, MineralDetailViewModel, SettingsViewModel)
 * via leurs Factory pour obtenir une instance du Repository ou du DataStore.
 * Permet de tester facilement en mockant les dépendances.
 *
 * @see KayouRepository
 * @see KayouRepositoryImpl
 * @see KayouDexDatabase
 * @see SettingsDataStore
 */
object ServiceLocator {
    @Volatile private var repository: KayouRepository? = null
    @Volatile private var settingsDataStore: SettingsDataStore? = null

    fun provideRepository(context: Context): KayouRepository {
        return repository ?: synchronized(this) {
            repository ?: buildRepository(context.applicationContext).also { repository = it }
        }
    }

    fun provideSettingsDataStore(context: Context): SettingsDataStore {
        return settingsDataStore ?: synchronized(this) {
            settingsDataStore ?: buildSettingsDataStore(context.applicationContext).also {
                settingsDataStore = it
            }
        }
    }

    private fun buildRepository(context: Context): KayouRepository {
        val db = KayouDexDatabase.getInstance(context)
        return KayouRepositoryImpl(
            context = context.applicationContext,
            familyDao = db.familyDao(),
            mineralDao = db.mineralDao(),
            entryDao = db.entryDao()
        )
    }

    private fun buildSettingsDataStore(context: Context): SettingsDataStore {
        return SettingsDataStore(context)
    }
}
