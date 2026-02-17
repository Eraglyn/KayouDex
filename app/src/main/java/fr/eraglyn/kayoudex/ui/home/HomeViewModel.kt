// File: app/src/main/java/fr/eraglyn/kayoudex/ui/home/HomeViewModel.kt
package fr.eraglyn.kayoudex.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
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
 * Options de regroupement pour l'affichage des minéraux.
 */
enum class GroupingMode {
    /** Regroupement par famille (défaut) */
    BY_FAMILY,
    /** Regroupement par dureté */
    BY_HARDNESS,
    /** Regroupement par indice optique 1 */
    BY_OPTICAL_INDEX_1,
    /** Regroupement par biréfringence */
    BY_BIREFRINGENCE,
    /** Regroupement par système cristallin */
    BY_CRYSTAL_SYSTEM,
    /** Regroupement par statut de collection */
    BY_COLLECTION_STATUS
}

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
 * @property groupedMinerals Minéraux regroupés selon le mode de tri actif
 * @property groupingMode Mode de regroupement actif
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
    val groupedMinerals: Map<String, List<Mineral>> = emptyMap(),
    val groupingMode: GroupingMode = GroupingMode.BY_FAMILY,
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
    val error: String?,
    val groupingMode: GroupingMode
)

class HomeViewModel(
    private val repo: KayouRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val focusedMineralId = MutableStateFlow<Long?>(null)
    private val isDeleteMode = MutableStateFlow(false)
    private val selectedForDeletion = MutableStateFlow<Set<Long>>(emptySet())
    private val errorFlow = MutableStateFlow<String?>(null)
    private val groupingMode = MutableStateFlow(GroupingMode.BY_FAMILY)

    /**
     * Flow indiquant si c'est la première utilisation de l'application.
     */
    val isFirstLaunch: StateFlow<Boolean> = settingsDataStore.isFirstLaunch
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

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
        errorFlow,
        groupingMode
    ) { focusedId, deleteMode, selected, error, mode ->
        LocalUiState(focusedId, deleteMode, selected, error, mode)
    }

    /**
     * Pipeline final : données repo + état local → HomeUiState.
     */
    val uiState: StateFlow<HomeUiState> = combine(repoDataFlow, localUiStateFlow) { repoData, localUi ->
        // Tri personnalisé pour mettre "Autres gemmes" en dernier
        val sortedMinerals = repoData.minerals.sortedWith(
            compareBy<Mineral> { if (it.familyName == "Autres gemmes") 1 else 0 }
                .thenBy { it.familyName }
                .thenBy { it.name }
        )

        val familyCollectedStats = sortedMinerals
            .groupBy { it.familyName }
            .mapValues { (_, familyMinerals) ->
                val total = familyMinerals.size
                val collected = familyMinerals.count { it.id in repoData.collectedIds }
                collected to total
            }

        // Grouper les minéraux selon le mode de regroupement actif
        val groupedMinerals = groupMinerals(sortedMinerals, localUi.groupingMode, repoData.entryCounts)

        HomeUiState(
            families = repoData.families.map { it.name }.sortedWith(
                compareBy<String> { if (it == "Autres gemmes") 1 else 0 }
                    .thenBy { it }
            ),
            minerals = sortedMinerals,
            groupedMinerals = groupedMinerals,
            groupingMode = localUi.groupingMode,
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

    /**
     * Regroupe les minéraux selon le mode de regroupement spécifié.
     * Les catégories et les minéraux sont triés selon le mode.
     */
    private fun groupMinerals(minerals: List<Mineral>, mode: GroupingMode, entryCounts: Map<Long, Int>): Map<String, List<Mineral>> {
        return when (mode) {
            GroupingMode.BY_FAMILY -> {
                minerals.groupBy { it.familyName }
                    .toSortedMap(
                        compareBy<String> { if (it == "Autres gemmes") 1 else 0 }
                            .thenBy { it }
                    )
            }
            GroupingMode.BY_HARDNESS -> {
                // Associer chaque catégorie à un ordre de tri
                val hardnessOrder = mapOf(
                    "Tendre (< 3)" to 0,
                    "Moyen (3-5)" to 1,
                    "Dur (5-7)" to 2,
                    "Très dur (≥ 7)" to 3,
                    "Dureté inconnue" to 4
                )

                minerals
                    .groupBy { mineral ->
                        mineral.hardness?.let {
                            when {
                                it < 3.0 -> "Tendre (< 3)"
                                it < 5.0 -> "Moyen (3-5)"
                                it < 7.0 -> "Dur (5-7)"
                                else -> "Très dur (≥ 7)"
                            }
                        } ?: "Dureté inconnue"
                    }
                    .mapValues { (_, groupMinerals) ->
                        // Trier les minéraux par dureté croissante dans chaque catégorie
                        groupMinerals.sortedBy { it.hardness ?: Double.MAX_VALUE }
                    }
                    .toSortedMap(compareBy { hardnessOrder[it] ?: Int.MAX_VALUE })
            }
            GroupingMode.BY_OPTICAL_INDEX_1 -> {
                // Associer chaque catégorie à un ordre de tri
                val opticalOrder = mapOf(
                    "Indice faible (< 1.5)" to 0,
                    "Indice moyen (1.5-1.7)" to 1,
                    "Indice élevé (1.7-1.9)" to 2,
                    "Indice très élevé (≥ 1.9)" to 3,
                    "Indice inconnu" to 4
                )

                minerals
                    .groupBy { mineral ->
                        mineral.opticalIndex1?.let {
                            when {
                                it < 1.5 -> "Indice faible (< 1.5)"
                                it < 1.7 -> "Indice moyen (1.5-1.7)"
                                it < 1.9 -> "Indice élevé (1.7-1.9)"
                                else -> "Indice très élevé (≥ 1.9)"
                            }
                        } ?: "Indice inconnu"
                    }
                    .mapValues { (_, groupMinerals) ->
                        // Trier les minéraux par indice optique croissant dans chaque catégorie
                        groupMinerals.sortedBy { it.opticalIndex1 ?: Double.MAX_VALUE }
                    }
                    .toSortedMap(compareBy { opticalOrder[it] ?: Int.MAX_VALUE })
            }
            GroupingMode.BY_BIREFRINGENCE -> {
                minerals
                    .groupBy { mineral ->
                        mineral.birefringence.ifBlank { "Biréfringence inconnue" }
                    }
                    .mapValues { (_, groupMinerals) ->
                        // Trier par ordre alphabétique de nom
                        groupMinerals.sortedBy { it.name }
                    }
                    .toSortedMap(compareBy { it })
            }
            GroupingMode.BY_CRYSTAL_SYSTEM -> {
                minerals
                    .groupBy { mineral ->
                        mineral.crystalSystem.ifBlank { "Autres systèmes cristallins" }
                    }
                    .mapValues { (_, groupMinerals) ->
                        // Trier par ordre alphabétique de nom
                        groupMinerals.sortedBy { it.name }
                    }
                    .toSortedMap(
                        compareBy<String> { if (it == "Autres systèmes cristallins") 1 else 0 }
                            .thenBy { it }
                    )
            }
            GroupingMode.BY_COLLECTION_STATUS -> {
                minerals
                    .groupBy { mineral ->
                        val count = entryCounts[mineral.id] ?: 0
                        if (count > 0) "Collectés" else "Non collectés"
                    }
                    .mapValues { (_, groupMinerals) ->
                        // Trier par nombre de spécimens décroissant, puis par ordre alphabétique
                        groupMinerals.sortedWith(
                            compareByDescending<Mineral> { entryCounts[it.id] ?: 0 }
                                .thenBy { it.name }
                        )
                    }
                    .toSortedMap(compareBy { if (it == "Collectés") 0 else 1 })
            }
        }
    }

    fun setFocused(mineralId: Long) {
        focusedMineralId.value = mineralId
    }

    fun setGroupingMode(mode: GroupingMode) {
        groupingMode.value = mode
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
        optical2: Double?,
        birefringence: String
    ) = viewModelScope.launch {
        runCatching {
            repo.addMineral(
                MineralCreate(
                    name = name,
                    familyName = familyName,
                    crystalSystem = crystalSystem,
                    hardness = hardness,
                    opticalIndex1 = optical1,
                    opticalIndex2 = optical2,
                    birefringence = birefringence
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

    /**
     * Complète le tutoriel et sauvegarde la qualité photo choisie.
     *
     * @param photoQuality Qualité de compression des photos (0-100)
     */
    fun completeTutorial(photoQuality: Int) = viewModelScope.launch {
        runCatching {
            settingsDataStore.setPhotoQuality(photoQuality)
            settingsDataStore.completeTutorial()
        }.onFailure { errorFlow.value = it.message ?: "Erreur lors de la sauvegarde" }
    }

    class Factory(
        private val repo: KayouRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repo, settingsDataStore) as T
        }
    }
}


