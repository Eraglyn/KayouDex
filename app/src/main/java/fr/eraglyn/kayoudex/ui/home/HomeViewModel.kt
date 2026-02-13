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
 * ViewModel pour l'écran d'accueil de l'application.
 *
 * Ce ViewModel gère l'état UI de l'écran d'accueil, orchestre les données réactives
 * depuis le Repository, et expose un seul StateFlow pour simplifier l'UI.
 *
 * ## Responsabilités
 * - Gérer l'état UI de l'écran d'accueil (liste des minéraux et familles)
 * - Orchestrer les données réactives depuis le Repository
 * - Gérer les interactions utilisateur (focus, sélection, suppression)
 * - Exposer un seul StateFlow<HomeUiState> pour simplifier l'UI
 *
 * ## Architecture
 * Fait partie de la couche UI (MVVM - Model View ViewModel)
 * - Dépend de : [KayouRepository] (interface Domain)
 * - Utilisé par : [HomeScreen] (Composable UI)
 * - Survit aux recompositions et rotations d'écran
 *
 * ## Pipeline de données réactif
 *
 * ### Étape 1 : Collecte des données du Repository
 * Combine plusieurs Flow du Repository en 2 étapes (combine limité à 5 paramètres) :
 * - observeFamilies(), observeMinerals(), observeCollectedMineralCount(),
 *   observeCollectedMineralIds(), observeFirstPhotoUriByMineralId()
 * - observeEntryCountByMineralId()
 *
 * ### Étape 2 : Collecte de l'état local UI
 * Combine les états mutables : focusedMineralId, isDeleteMode, selectedForDeletion, errorFlow
 *
 * ### Étape 3 : Fusion finale
 * RepoData + LocalUiState → combine() → HomeUiState
 * - Tri des minéraux par (famille, nom)
 * - Calcul des stats par famille
 * - Agrégation des compteurs
 * → StateFlow<HomeUiState> → HomeScreen.collectAsState()
 *
 * ## État UI
 * [HomeUiState] contient :
 * - `families` : Noms des familles triés
 * - `minerals` : Tous les minéraux triés
 * - `collectedCount` : Nombre de minéraux ayant ≥1 spécimen
 * - `totalCount` : Nombre total de minéraux
 * - `familyCollectedStats` : Map<FamilyName, Pair<Collected, Total>>
 * - `firstPhotoByMineralId` : Map pour afficher les photos
 * - `entryCountByMineralId` : Nombre de spécimens par minéral
 * - `focusedMineralId`, `isDeleteMode`, `selectedForDeletion`, etc.
 *
 * ## Actions utilisateur
 * - `setFocused(mineralId)` : Change le minéral en focus
 * - `toggleDeleteMode()` : Active/désactive le mode suppression
 * - `toggleSelection(mineralId)` : Gère la sélection pour suppression
 * - `addMineral(...)` : Crée un nouveau minéral
 * - `deleteSelectedMinerals()`, `deleteAllMinerals()` : Suppressions
 * - `clearError()` : Efface le message d'erreur
 *
 * ## Optimisations
 * - **StateFlow avec WhileSubscribed(5000)** : Économise batterie et ressources
 * - **Calcul des stats en pipeline** : Évite les recalculs dans l'UI
 * - **Combine au lieu de multiples collectAsState** : Réduit les recompositions
 * - **ViewModelScope** : Annulation automatique des coroutines
 *
 * ## Gestion d'erreurs
 * - runCatching {} sur toutes les opérations Repository
 * - onFailure { errorFlow.value = message }
 * - L'UI affiche une AlertDialog si error != null
 *
 * @param repo Repository pour accéder aux données
 *
 * @see HomeScreen
 * @see KayouRepository
 * @see HomeUiState
 */

/**
 * État UI pour l'écran d'accueil.
 *
 * @property families Liste des noms de familles triés
 * @property minerals Liste de tous les minéraux triés par (famille, nom)
 * @property collectedCount Nombre de minéraux ayant au moins un spécimen
 * @property totalCount Nombre total de minéraux
 * @property familyCollectedStats Map<FamilyName, Pair<Collected, Total>> pour afficher les stats
 * @property firstPhotoByMineralId Map<MineralId, PhotoUri?> pour afficher les photos
 * @property entryCountByMineralId Map<MineralId, Count> nombre de spécimens par minéral
 * @property focusedMineralId ID du minéral actuellement sélectionné
 * @property isDeleteMode Mode suppression activé/désactivé
 * @property selectedForDeletion Set des IDs des minéraux sélectionnés pour suppression
 * @property isLoading État de chargement
 * @property error Message d'erreur à afficher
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


