// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/MineralDetailViewModel.kt
package fr.eraglyn.kayoudex.ui.mineral

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel pour l'écran de détail d'un minéral.
 *
 * Ce ViewModel gère l'affichage des détails d'un minéral spécifique, la liste de ses
 * spécimens de collection, et le système de focus pour afficher les détails du spécimen
 * sélectionné.
 *
 * ## Responsabilités
 * - Gérer l'affichage des détails d'un minéral spécifique
 * - Gérer la liste des spécimens de collection (entries) de ce minéral
 * - Gérer le système de focus : afficher les détails du spécimen sélectionné
 * - Orchestrer les CRUD sur les spécimens (Create, Read, Update, Delete)
 *
 * ## Architecture
 * Fait partie de la couche UI (MVVM)
 * - Dépend de : [KayouRepository], mineralId (passé au constructeur)
 * - Utilisé par : [MineralDetailScreen]
 * - Survit aux recompositions
 *
 * ## Pipeline de données
 *
 * ### Initialisation
 * 1. `observeData()` appelé automatiquement
 *    - Charge le minéral (suspend, 1 fois) : `repo.getMineralById(mineralId)`
 *      - Update `_uiState.mineral`
 *    - Observe les entries (Flow, continu) : `repo.observeEntriesByMineral(mineralId)`
 *      - Update `_uiState.entries` + gestion auto du focus
 *
 * ### Gestion automatique du focus
 * Quand les entries changent :
 * - Si aucun focus ET entries non vides → focus = première entry
 * - Si focus existe ET l'entry existe toujours → garder le focus
 * - Si focus existe MAIS l'entry est supprimée → focus = première entry restante
 * - Si aucune entry → focus = null
 *
 * ## État UI
 * [MineralDetailUiState] contient :
 * - `mineral` : Infos du minéral (nom, famille, propriétés)
 * - `entries` : Liste des spécimens collectés
 * - `focusedEntryId` : ID du spécimen dont on affiche les détails
 * - `focusedEntry` : Spécimen en focus (ou premier si null)
 * - `isLoading` : État de chargement
 * - `error` : Message d'erreur
 *
 * ## Actions utilisateur
 * - `setFocusedEntry(entryId)` : Change le spécimen affiché
 * - `addEntry(CollectionEntryCreate)` : Ajoute un nouveau spécimen
 * - `updateEntry(CollectionEntry)` : Modifie un spécimen existant
 * - `deleteEntry(entryId)` : Supprime un spécimen
 *
 * @param repo Repository pour accéder aux données
 * @param mineralId ID du minéral à afficher
 *
 * @see MineralDetailScreen
 * @see KayouRepository
 * @see MineralDetailUiState
 */

/**
 * État UI pour l'écran de détail d'un minéral.
 *
 * @property mineral Informations du minéral affiché
 * @property entries Liste des spécimens de collection de ce minéral
 * @property focusedEntryId ID du spécimen actuellement en focus
 * @property isLoading Indique si les données sont en cours de chargement
 * @property error Message d'erreur éventuel
 */

data class MineralDetailUiState(
    val mineral: Mineral? = null,
    val entries: List<CollectionEntry> = emptyList(),
    val focusedEntryId: Long? = null,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val focusedEntry: CollectionEntry?
        get() = entries.firstOrNull { it.id == focusedEntryId } ?: entries.firstOrNull()
}

class MineralDetailViewModel(
    private val repo: KayouRepository,
    private val mineralId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(MineralDetailUiState())
    val uiState: StateFlow<MineralDetailUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        // Charge le minéral une fois
        viewModelScope.launch {
            runCatching { repo.getMineralById(mineralId) }
                .onSuccess { mineral ->
                    _uiState.value = _uiState.value.copy(
                        mineral = mineral,
                        isLoading = false
                    )
                }
                .onFailure { e ->
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = e.message ?: "Erreur chargement minéral"
                    )
                }
        }

        // Observe les entrées en continu
        viewModelScope.launch {
            repo.observeEntriesByMineral(mineralId).collect { entries ->
                val currentFocus = _uiState.value.focusedEntryId
                val newFocus = when {
                    currentFocus == null && entries.isNotEmpty() -> entries.first().id
                    currentFocus != null && entries.any { it.id == currentFocus } -> currentFocus
                    entries.isNotEmpty() -> entries.first().id
                    else -> null
                }

                _uiState.value = _uiState.value.copy(
                    entries = entries,
                    focusedEntryId = newFocus
                )
            }
        }
    }

    fun setFocusedEntry(entryId: Long) {
        _uiState.value = _uiState.value.copy(focusedEntryId = entryId)
    }

    fun addEntry(input: CollectionEntryCreate) {
        viewModelScope.launch {
            runCatching { repo.addEntry(input) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        error = it.message ?: "Erreur ajout entrée"
                    )
                }
        }
    }

    fun updateEntry(entry: CollectionEntry) {
        viewModelScope.launch {
            runCatching { repo.updateEntry(entry) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        error = it.message ?: "Erreur modification entrée"
                    )
                }
        }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch {
            runCatching { repo.deleteEntry(entryId) }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        error = it.message ?: "Erreur suppression entrée"
                    )
                }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    class Factory(
        private val repo: KayouRepository,
        private val mineralId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MineralDetailViewModel(repo, mineralId) as T
        }
    }
}
