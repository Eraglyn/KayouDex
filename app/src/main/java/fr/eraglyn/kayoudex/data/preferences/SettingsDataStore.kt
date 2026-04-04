package fr.eraglyn.kayoudex.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Gestionnaire des préférences persistantes de l'application via DataStore.
 *
 * Responsabilités :
 * - stocker la qualité de compression des photos ;
 * - stocker l'état du tutoriel (premier lancement) ;
 * - stocker l'état d'initialisation des données par défaut de la base ;
 * - exposer ces préférences sous forme de Flow réactifs ;
 * - fournir des méthodes d'écriture explicites et sûres.
 */
class SettingsDataStore(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private const val DATASTORE_NAME = "settings"

        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
            name = DATASTORE_NAME
        )

        private val PHOTO_QUALITY_KEY = intPreferencesKey("photo_quality")
        private val FIRST_LAUNCH_KEY = booleanPreferencesKey("first_launch")
        private val DATABASE_DEFAULTS_INITIALIZED_KEY =
            booleanPreferencesKey("database_defaults_initialized")

        // Valeurs de qualité de compression (0-100)
        const val QUALITY_LOW = 60
        const val QUALITY_MEDIUM = 80
        const val QUALITY_HIGH = 95
        const val QUALITY_DEFAULT = QUALITY_MEDIUM
    }

    /**
     * Flux brut des préférences, protégé contre les erreurs de lecture.
     */
    private val preferencesFlow: Flow<Preferences> =
        appContext.dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }

    /**
     * Observe la qualité de compression des photos.
     *
     * @return Flow émettant la qualité (0-100).
     */
    val photoQuality: Flow<Int> =
        preferencesFlow.map { preferences ->
            preferences[PHOTO_QUALITY_KEY] ?: QUALITY_DEFAULT
        }

    /**
     * Observe si c'est le premier lancement pour le tutoriel.
     *
     * true  = tutoriel à afficher
     * false = tutoriel déjà complété
     */
    val isFirstLaunch: Flow<Boolean> =
        preferencesFlow.map { preferences ->
            preferences[FIRST_LAUNCH_KEY] ?: true
        }

    /**
     * Observe si les données par défaut de la base ont déjà été initialisées.
     *
     * true  = l'initialisation logique a déjà été marquée comme faite
     * false = aucune initialisation logique enregistrée
     */
    val isDatabaseDefaultsInitialized: Flow<Boolean> =
        preferencesFlow.map { preferences ->
            preferences[DATABASE_DEFAULTS_INITIALIZED_KEY] ?: false
        }

    /**
     * Met à jour la qualité de compression des photos.
     *
     * @param quality qualité de compression (0-100).
     */
    suspend fun setPhotoQuality(quality: Int) {
        appContext.dataStore.edit { preferences ->
            preferences[PHOTO_QUALITY_KEY] = quality.coerceIn(0, 100)
        }
    }

    /**
     * Marque le tutoriel comme complété.
     */
    suspend fun completeTutorial() {
        appContext.dataStore.edit { preferences ->
            preferences[FIRST_LAUNCH_KEY] = false
        }
    }

    /**
     * Réactive l'état "premier lancement".
     * Utile si tu veux relancer le tutoriel volontairement.
     */
    suspend fun markFirstLaunch() {
        appContext.dataStore.edit { preferences ->
            preferences[FIRST_LAUNCH_KEY] = true
        }
    }

    /**
     * Marque les données par défaut de la base comme initialisées.
     */
    suspend fun markDatabaseDefaultsInitialized() {
        appContext.dataStore.edit { preferences ->
            preferences[DATABASE_DEFAULTS_INITIALIZED_KEY] = true
        }
    }

    /**
     * Réinitialise le drapeau d'initialisation logique de la base.
     *
     * À appeler si tu vides complètement la base et veux forcer
     * un nouveau bootstrap contrôlé ensuite.
     */
    suspend fun clearDatabaseInitializationFlag() {
        appContext.dataStore.edit { preferences ->
            preferences[DATABASE_DEFAULTS_INITIALIZED_KEY] = false
        }
    }

    /**
     * Remet l'ensemble des préférences applicatives à zéro.
     *
     * À utiliser seulement pour un reset global explicite.
     */
    suspend fun clearAll() {
        appContext.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}