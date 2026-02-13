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
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * MineralDetailViewModel - ViewModel de l'écran de détail d'un minéral
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Gérer l'affichage des détails d'un minéral spécifique
 * - Gérer la liste des spécimens de collection (entries) de ce minéral
 * - Gérer le système de focus : afficher les détails du spécimen sélectionné
 * - Orchestrer les CRUD sur les spécimens (Create, Read, Update, Delete)
 *
 * ARCHITECTURE :
 * Fait partie de la couche UI (MVVM)
 * - Dépend de : KayouRepository, mineralId (passé au constructeur)
 * - Utilisé par : MineralDetailScreen
 * - Survit aux recompositions
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PIPELINE DE DONNÉES :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * INITIALISATION (init {})
 * ────────────────────────
 * 1. observeData() appelé automatiquement
 *    │
 *    ├─→ Charge le minéral (suspend, 1 fois)
 *    │   repo.getMineralById(mineralId)
 *    │   └─→ Update _uiState.mineral
 *    │
 *    └─→ Observe les entries (Flow, continu)
 *        repo.observeEntriesByMineral(mineralId)
 *        └─→ Update _uiState.entries + gestion auto du focus
 *
 * GESTION AUTOMATIQUE DU FOCUS
 * ────────────────────────────
 * Quand les entries changent :
 * - Si aucun focus ET entries non vides → focus = première entry
 * - Si focus existe ET l'entry existe toujours → garder le focus
 * - Si focus existe MAIS l'entry est supprimée → focus = première entry restante
 * - Si aucune entry → focus = null
 *
 * ÉTAT UI (MineralDetailUiState)
 * ──────────────────────────────
 * - mineral : Mineral? - Infos du minéral (nom, famille, propriétés)
 * - entries : List<CollectionEntry> - Liste des spécimens collectés
 * - focusedEntryId : Long? - ID du spécimen dont on affiche les détails
 * - focusedEntry : CollectionEntry? [computed] - Spécimen en focus (ou premier si null)
 * - isLoading : Boolean - État de chargement
 * - error : String? - Message d'erreur
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * ACTIONS UTILISATEUR :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. setFocusedEntry(entryId)
 *    └─> Change le spécimen affiché dans le panneau de droite
 *
 * 2. addEntry(CollectionEntryCreate)
 *    Pipeline : repo.addEntry() → DB → Flow observeEntriesByMineral se met à jour
 *    └─> L'UI se rafraîchit automatiquement
 *
 * 3. updateEntry(CollectionEntry)
 *    Pipeline : repo.updateEntry() → DB → Flow se met à jour
 *
 * 4. deleteEntry(entryId)
 *    Pipeline : repo.deleteEntry()
 *             ├─> Supprime en DB
 *             ├─> Supprime la photo (via PhotoManager)
 *             └─> Flow se met à jour → gestion auto du focus sur entry restante
 *
 * 5. clearError()
 *    └─> Efface le message d'erreur
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PROPRIÉTÉ COMPUTED :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * focusedEntry : CollectionEntry?
 *   - Retourne l'entry correspondant à focusedEntryId
 *   - Si focusedEntryId n'existe pas/plus → retourne la première entry
 *   - Si aucune entry → retourne null
 *   - Évite de gérer cette logique dans l'UI
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * FLUX DE DONNÉES RÉACTIF :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * Room DB → repo.observeEntriesByMineral() → Flow<List<EntryEntity>>
 *                      ↓
 *              [Mapper toDomain()]
 *                      ↓
 *           Flow<List<CollectionEntry>>
 *                      ↓
 *            ViewModel.collect {}
 *                      ↓
 *          _uiState.value = copy(entries = ...)
 *                      ↓
 *           StateFlow<MineralDetailUiState>
 *                      ↓
 *            MineralDetailScreen
 *           (collectAsState())
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * GESTION D'ERREURS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - runCatching { } sur toutes les opérations Repository
 * - onFailure { _uiState.value = copy(error = message) }
 * - L'UI affiche une AlertDialog si error != null
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * FACTORY :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - Factory(repo, mineralId) permet d'injecter les dépendances
 * - mineralId passé depuis la navigation (argument de route)
 *
 * UTILISÉ PAR :
 * - MineralDetailScreen (via viewModel avec Factory)
 * ═══════════════════════════════════════════════════════════════════════════════════════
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
