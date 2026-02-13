package fr.eraglyn.kayoudex

import android.content.Context
import fr.eraglyn.kayoudex.data.KayouRepositoryImpl
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.domain.KayouRepository

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * ServiceLocator - Pattern d'injection de dépendances simplifiée
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Fournir une instance singleton du Repository à toute l'application
 * - Gérer le cycle de vie et l'initialisation du Repository
 * - Centraliser la création des dépendances (Database, DAOs)
 *
 * PIPELINE :
 * 1. provideRepository(context) : Point d'accès public
 * 2. Vérifie si le Repository existe déjà (Singleton pattern)
 * 3. Si non existant :
 *    └─> buildRepository(context)
 *        ├─> KayouDexDatabase.getInstance() : Récupère la DB Room
 *        └─> KayouRepositoryImpl : Crée le repo avec les 3 DAOs
 *            ├─> familyDao
 *            ├─> mineralDao
 *            └─> entryDao
 *
 * PATTERN :
 * - Singleton thread-safe avec Double-Checked Locking (@Volatile + synchronized)
 * - Alternative légère à Hilt/Dagger pour une application de taille moyenne
 *
 * UTILISÉ PAR :
 * - ViewModels (HomeViewModel, MineralDetailViewModel) via leurs Factory
 * - Permet de tester facilement en mockant le Repository
 * ═══════════════════════════════════════════════════════════════════════════════════════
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
