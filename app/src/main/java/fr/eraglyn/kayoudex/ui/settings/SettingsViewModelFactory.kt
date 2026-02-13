package fr.eraglyn.kayoudex.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.KayouRepository

/**
 * Factory pour la création du [SettingsViewModel].
 *
 * Permet d'injecter les dépendances nécessaires au ViewModel lors de sa création.
 *
 * ## Responsabilités
 * - Créer une instance de [SettingsViewModel] avec ses dépendances
 * - Gérer le cycle de vie du ViewModel via ViewModelProvider
 *
 * ## Architecture
 * Fait partie de la couche PRESENTATION (MVVM)
 * - Utilisé par : Compose UI (viewModel() function)
 * - Crée : [SettingsViewModel]
 *
 * @property repository Repository pour accéder aux données
 * @property settingsDataStore DataStore pour les préférences
 * @property context Contexte Android pour accéder au système de fichiers
 *
 * @see SettingsViewModel
 */
class SettingsViewModelFactory(
    private val repository: KayouRepository,
    private val settingsDataStore: SettingsDataStore,
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            return SettingsViewModel(repository, settingsDataStore, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
