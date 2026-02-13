package fr.eraglyn.kayoudex.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Gestionnaire des préférences de l'application via DataStore.
 *
 * Gère les paramètres utilisateur persistants :
 * - Qualité de compression des photos
 *
 * ## Responsabilités
 * - Lire/écrire les préférences utilisateur de manière typée
 * - Exposer les préférences via Flow réactifs
 * - Fournir des valeurs par défaut
 *
 * ## Architecture
 * Fait partie de la couche DATA
 * - Dépend de : DataStore Preferences
 * - Utilisé par : [SettingsViewModel]
 *
 * @see SettingsViewModel
 */
class SettingsDataStore(private val context: Context) {

    companion object {
        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

        private val PHOTO_QUALITY_KEY = intPreferencesKey("photo_quality")

        // Valeurs de qualité de compression (0-100)
        const val QUALITY_LOW = 60
        const val QUALITY_MEDIUM = 80
        const val QUALITY_HIGH = 95
        const val QUALITY_DEFAULT = QUALITY_MEDIUM
    }

    /**
     * Observe la qualité de compression des photos.
     *
     * @return Flow émettant la qualité (0-100)
     */
    val photoQuality: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[PHOTO_QUALITY_KEY] ?: QUALITY_DEFAULT
        }

    /**
     * Met à jour la qualité de compression des photos.
     *
     * @param quality Qualité de compression (0-100)
     */
    suspend fun setPhotoQuality(quality: Int) {
        context.dataStore.edit { preferences ->
            preferences[PHOTO_QUALITY_KEY] = quality.coerceIn(0, 100)
        }
    }
}
