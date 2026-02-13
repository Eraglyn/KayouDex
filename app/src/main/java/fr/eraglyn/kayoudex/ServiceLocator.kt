package fr.eraglyn.kayoudex

import android.content.Context
import fr.eraglyn.kayoudex.data.KayouRepositoryImpl
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.domain.KayouRepository

/**
 * Pattern d'injection de dépendances simplifiée pour l'application.
 *
 * Ce singleton fournit une instance unique du [KayouRepository] à toute l'application,
 * en gérant son cycle de vie et son initialisation de manière thread-safe.
 *
 * ## Responsabilités
 * - Fournir une instance singleton du Repository
 * - Gérer le cycle de vie et l'initialisation du Repository
 * - Centraliser la création des dépendances (Database, DAOs)
 *
 * ## Pipeline
 * 1. `provideRepository(context)` : Point d'accès public
 * 2. Vérifie si le Repository existe déjà (Singleton pattern)
 * 3. Si non existant :
 *    - `buildRepository(context)`
 *      - `KayouDexDatabase.getInstance()` : Récupère la DB Room
 *      - `KayouRepositoryImpl` : Crée le repo avec les 3 DAOs
 *        - familyDao
 *        - mineralDao
 *        - entryDao
 *
 * ## Pattern
 * - Singleton thread-safe avec Double-Checked Locking (@Volatile + synchronized)
 * - Alternative légère à Hilt/Dagger pour une application de taille moyenne
 *
 * ## Utilisation
 * Utilisé par les ViewModels (HomeViewModel, MineralDetailViewModel) via leurs Factory
 * pour obtenir une instance du Repository. Permet de tester facilement en mockant le Repository.
 *
 * @see KayouRepository
 * @see KayouRepositoryImpl
 * @see KayouDexDatabase
 */
object ServiceLocator {
    @Volatile private var repository: KayouRepository? = null

    fun provideRepository(context: Context): KayouRepository {
        return repository ?: synchronized(this) {
            repository ?: buildRepository(context.applicationContext).also { repository = it }
        }
    }

    private fun buildRepository(context: Context): KayouRepository {
        val db = KayouDexDatabase.getInstance(context)
        return KayouRepositoryImpl(
            familyDao = db.familyDao(),
            mineralDao = db.mineralDao(),
            entryDao = db.entryDao()
        )
    }
}
