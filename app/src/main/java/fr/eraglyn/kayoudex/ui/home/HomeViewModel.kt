// File: app/src/main/java/fr/eraglyn/kayoudex/ui/home/HomeViewModel.kt
package fr.eraglyn.kayoudex.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.domain.MineralCreate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * HomeViewModel - ViewModel de l'écran d'accueil
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Gérer l'état UI de l'écran d'accueil (liste des minéraux et familles)
 * - Orchestrer les données réactives depuis le Repository
 * - Gérer les interactions utilisateur (focus, sélection, suppression)
 * - Exposer un seul StateFlow<HomeUiState> pour simplifier l'UI
 *
 * ARCHITECTURE :
 * Fait partie de la couche UI (MVVM - Model View ViewModel)
 * - Dépend de : KayouRepository (interface Domain)
 * - Utilisé par : HomeScreen (Composable UI)
 * - Survit aux recompositions et rotations d'écran
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PIPELINE DE DONNÉES RÉACTIF :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * ÉTAPE 1 : COLLECTE DES DONNÉES DU REPOSITORY
 * ─────────────────────────────────────────────
 * repo.observeFamilies()                  ┐
 * repo.observeMinerals()                  │
 * repo.observeCollectedMineralCount()     ├─→ combine() → RepoDataPartial
 * repo.observeCollectedMineralIds()       │
 * repo.observeFirstPhotoUriByMineralId()  ┘
 *                    ↓
 *          combine avec
 *                    ↓
 * repo.observeEntryCountByMineralId() ────→ RepoData
 *
 * NOTE : combine() limité à 5 paramètres, d'où le chaînage en 2 étapes
 *
 * ÉTAPE 2 : COLLECTE DE L'ÉTAT LOCAL UI
 * ──────────────────────────────────────
 * focusedMineralId (MutableStateFlow)     ┐
 * isDeleteMode (MutableStateFlow)         ├─→ combine() → LocalUiState
 * selectedForDeletion (MutableStateFlow)  │
 * errorFlow (MutableStateFlow)            ┘
 *
 * ÉTAPE 3 : FUSION FINALE
 * ───────────────────────
 * RepoData + LocalUiState ────→ combine() ────→ HomeUiState
 *                                    │
 *                                    ├─→ Tri des minéraux
 *                                    ├─→ Calcul des stats par famille
 *                                    ├─→ Agrégation des compteurs
 *                                    └─→ StateFlow<HomeUiState>
 *                                              ↓
 *                                        HomeScreen
 *                                     (collectAsState)
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * ÉTAT UI (HomeUiState) :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - families : List<String> - Noms des familles triés
 * - minerals : List<Mineral> - Tous les minéraux triés par (famille, nom)
 * - collectedCount : Int - Nombre de minéraux ayant ≥1 spécimen
 * - totalCount : Int - Nombre total de minéraux
 * - familyCollectedStats : Map<FamilyName, Pair<Collected, Total>>
 *   └─> Permet d'afficher "3/5" à côté de chaque famille
 * - firstPhotoByMineralId : Map<MineralId, PhotoUri?>
 *   └─> Photo à afficher pour chaque minéral
 * - entryCountByMineralId : Map<MineralId, Count>
 *   └─> Nombre de spécimens par minéral
 * - focusedMineralId : Long? - Minéral actuellement sélectionné
 * - isDeleteMode : Boolean - Mode suppression activé/désactivé
 * - selectedForDeletion : Set<Long> - IDs des minéraux sélectionnés pour suppression
 * - isLoading : Boolean - État de chargement
 * - error : String? - Message d'erreur à afficher
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * ACTIONS UTILISATEUR :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. setFocused(mineralId) : Change le minéral en focus
 * 2. toggleDeleteMode() : Active/désactive le mode suppression
 * 3. toggleSelection(mineralId) : Ajoute/retire un minéral de la sélection
 * 4. addMineral(...) : Crée un nouveau minéral (via Repository)
 * 5. deleteSelectedMinerals() : Supprime les minéraux sélectionnés
 * 6. deleteAllMinerals() : Supprime tous les minéraux
 * 7. clearError() : Efface le message d'erreur
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * OPTIMISATIONS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. STATEFLOW AVEC WHILESUBSCRIBED(5000)
 *    - Les Flow du Repository sont stoppés après 5s d'inactivité UI
 *    - Économise batterie et ressources
 *
 * 2. CALCUL DES STATS EN PIPELINE
 *    - familyCollectedStats calculé dans le combine()
 *    - Évite de recalculer dans l'UI à chaque recomposition
 *
 * 3. COMBINE AU LIEU DE MULTIPLES COLLECTASSTATE
 *    - Un seul StateFlow pour l'UI au lieu de 8+ collectAsState()
 *    - Réduit les recompositions inutiles
 *
 * 4. VIEWMODELSCOPE
 *    - Toutes les coroutines sont annulées automatiquement quand le ViewModel est détruit
 *    - Pas de fuite mémoire
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * GESTION D'ERREURS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - runCatching { } sur toutes les opérations Repository
 * - onFailure { errorFlow.value = message }
 * - L'UI affiche une AlertDialog si error != null
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * FACTORY :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - HomeViewModel.Factory(repo) permet de passer le Repository au ViewModel
 * - Utilisé par viewModel(factory = ...) dans HomeRoute
 *
 * UTILISÉ PAR :
 * - HomeRoute → HomeScreen (Composables)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 */

data class HomeUiState(
    val families: List<String> = emptyList(),
    val minerals: List<Mineral> = emptyList(),
    val collectedCount: Int = 0,
    val totalCount: Int = 0,
    val familyCollectedStats: Map<String, Pair<Int, Int>> = emptyMap(),
    val firstPhotoByMineralId: Map<Long, String?> = emptyMap(),
    val entryCountByMineralId: Map<Long, Int> = emptyMap(),
    val focusedMineralId: Long? = null,
    val isDeleteMode: Boolean = false,
    val selectedForDeletion: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val error: String? = null
)

/**
 * Données partielles pour le chaînage des combines (max 5 params).
 */
private data class RepoDataPartial(
    val families: List<Family>,
    val minerals: List<Mineral>,
    val collectedCount: Int,
    val collectedIds: Set<Long>,
    val firstPhotos: Map<Long, String?>
)

/**
 * Données provenant du Repository (observables DB).
 */
private data class RepoData(
    val families: List<Family>,
    val minerals: List<Mineral>,
    val collectedCount: Int,
    val collectedIds: Set<Long>,
    val firstPhotos: Map<Long, String?>,
    val entryCounts: Map<Long, Int>
)

/**
 * État local UI (non persisté).
 */
private data class LocalUiState(
    val focusedId: Long?,
    val deleteMode: Boolean,
    val selected: Set<Long>,
    val error: String?
)

class HomeViewModel(
    private val repo: KayouRepository
) : ViewModel() {

    private val focusedMineralId = MutableStateFlow<Long?>(null)
    private val isDeleteMode = MutableStateFlow(false)
    private val selectedForDeletion = MutableStateFlow<Set<Long>>(emptySet())
    private val errorFlow = MutableStateFlow<String?>(null)

    /**
     * Combine les données du Repository en un seul flux (chaîné car combine max 5 params).
     */
    private val repoDataFlow = combine(
        repo.observeFamilies(),
        repo.observeMinerals(),
        repo.observeCollectedMineralCount(),
        repo.observeCollectedMineralIds(),
        repo.observeFirstPhotoUriByMineralId()
    ) { families, minerals, collectedCount, collectedIds, firstPhotos ->
        RepoDataPartial(families, minerals, collectedCount, collectedIds, firstPhotos)
    }.combine(repo.observeEntryCountByMineralId()) { partial, entryCounts ->
        RepoData(
            partial.families,
            partial.minerals,
            partial.collectedCount,
            partial.collectedIds,
            partial.firstPhotos,
            entryCounts
        )
    }

    /**
     * Combine l'état local UI en un seul flux.
     */
    private val localUiStateFlow = combine(
        focusedMineralId,
        isDeleteMode,
        selectedForDeletion,
        errorFlow
    ) { focusedId, deleteMode, selected, error ->
        LocalUiState(focusedId, deleteMode, selected, error)
    }

    /**
     * Pipeline final : données repo + état local → HomeUiState.
     */
    val uiState: StateFlow<HomeUiState> = combine(repoDataFlow, localUiStateFlow) { repoData, localUi ->
        val sortedMinerals = repoData.minerals.sortedWith(compareBy({ it.familyName }, { it.name }))

        val familyCollectedStats = sortedMinerals
            .groupBy { it.familyName }
            .mapValues { (_, familyMinerals) ->
                val total = familyMinerals.size
                val collected = familyMinerals.count { it.id in repoData.collectedIds }
                collected to total
            }

        HomeUiState(
            families = repoData.families.map { it.name }.sorted(),
            minerals = sortedMinerals,
            collectedCount = repoData.collectedCount,
            totalCount = sortedMinerals.size,
            familyCollectedStats = familyCollectedStats,
            firstPhotoByMineralId = repoData.firstPhotos,
            entryCountByMineralId = repoData.entryCounts,
            focusedMineralId = localUi.focusedId,
            isDeleteMode = localUi.deleteMode,
            selectedForDeletion = localUi.selected,
            isLoading = false,
            error = localUi.error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun setFocused(mineralId: Long) {
        focusedMineralId.value = mineralId
    }

    fun toggleDeleteMode() {
        val newMode = !isDeleteMode.value
        isDeleteMode.value = newMode
        if (!newMode) selectedForDeletion.value = emptySet()
    }

    fun toggleSelection(mineralId: Long) {
        val set = selectedForDeletion.value.toMutableSet()
        if (!set.add(mineralId)) set.remove(mineralId)
        selectedForDeletion.value = set
    }

    fun clearError() {
        errorFlow.value = null
    }

    fun addMineral(
        name: String,
        familyName: String,
        crystalSystem: String,
        hardness: Double?,
        optical1: Double?,
        optical2: Double?
    ) = viewModelScope.launch {
        runCatching {
            repo.addMineral(
                MineralCreate(
                    name = name,
                    familyName = familyName,
                    crystalSystem = crystalSystem,
                    hardness = hardness,
                    opticalIndex1 = optical1,
                    opticalIndex2 = optical2
                )
            )
        }.onFailure { errorFlow.value = it.message ?: "Erreur ajout minéral" }
    }

    fun deleteSelectedMinerals() = viewModelScope.launch {
        val ids = selectedForDeletion.value.toList()
        runCatching { ids.forEach { repo.deleteMineral(it) } }
            .onSuccess {
                selectedForDeletion.value = emptySet()
                isDeleteMode.value = false
            }
            .onFailure { errorFlow.value = it.message ?: "Erreur suppression" }
    }

    fun deleteAllMinerals() = viewModelScope.launch {
        runCatching { repo.deleteAllMinerals() }
            .onFailure { errorFlow.value = it.message ?: "Erreur suppression totale" }
    }

    class Factory(private val repo: KayouRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repo) as T
        }
    }
}


