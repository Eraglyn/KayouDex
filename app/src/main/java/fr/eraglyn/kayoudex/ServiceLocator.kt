package fr.eraglyn.kayoudex

import android.content.Context
import fr.eraglyn.kayoudex.data.KayouRepositoryImpl
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.domain.KayouRepository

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
