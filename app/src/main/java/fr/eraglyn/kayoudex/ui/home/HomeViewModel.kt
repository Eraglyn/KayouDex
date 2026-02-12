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


