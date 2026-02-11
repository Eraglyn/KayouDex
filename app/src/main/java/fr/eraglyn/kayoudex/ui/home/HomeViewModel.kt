// File: app/src/main/java/fr/eraglyn/kayoudex/ui/home/HomeViewModel.kt
package fr.eraglyn.kayoudex.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
    val familyCollectedStats: Map<String, Pair<Int, Int>> = emptyMap(), // family -> (collectés, total)
    val firstPhotoByMineralId: Map<Long, String?> = emptyMap(),         // mineralId -> first photo uri (ou null)
    val focusedMineralId: Long? = null,
    val isDeleteMode: Boolean = false,
    val selectedForDeletion: Set<Long> = emptySet(),
    val isLoading: Boolean = true,
    val error: String? = null
)

class HomeViewModel(
    private val repo: KayouRepository
) : ViewModel() {

    private val focusedMineralId = MutableStateFlow<Long?>(null)
    private val isDeleteMode = MutableStateFlow(false)
    private val selectedForDeletion = MutableStateFlow<Set<Long>>(emptySet())
    private val errorFlow = MutableStateFlow<String?>(null)

    /**
     * Pipeline unique:
     * - données métier
     * - stats globales/familles
     * - map des premières photos
     * - état UI local (focus, delete mode, selection, erreurs)
     */
    val uiState: StateFlow<HomeUiState> =
        repo.observeFamilies()
            .combine(repo.observeMinerals()) { families, minerals ->
                families to minerals
            }
            .combine(repo.observeCollectedMineralCount()) { (families, minerals), collectedCount ->
                Triple(families, minerals, collectedCount)
            }
            .combine(repo.observeCollectedMineralIds()) { (families, minerals, collectedCount), collectedIds ->
                Quadruple(families, minerals, collectedCount, collectedIds)
            }
            .combine(repo.observeFirstPhotoUriByMineralId()) { (families, minerals, collectedCount, collectedIds), firstPhotos ->
                Quintuple(families, minerals, collectedCount, collectedIds, firstPhotos)
            }
            .combine(focusedMineralId) { (families, minerals, collectedCount, collectedIds, firstPhotos), focusedId ->
                Sextuple(families, minerals, collectedCount, collectedIds, firstPhotos, focusedId)
            }
            .combine(isDeleteMode) { (families, minerals, collectedCount, collectedIds, firstPhotos, focusedId), deleteMode ->
                Septuple(families, minerals, collectedCount, collectedIds, firstPhotos, focusedId, deleteMode)
            }
            .combine(selectedForDeletion) { (families, minerals, collectedCount, collectedIds, firstPhotos, focusedId, deleteMode), selected ->
                Octuple(families, minerals, collectedCount, collectedIds, firstPhotos, focusedId, deleteMode, selected)
            }
            .combine(errorFlow) { (families, minerals, collectedCount, collectedIds, firstPhotos, focusedId, deleteMode, selected), error ->

                val sortedMinerals = minerals.sortedWith(compareBy({ it.familyName }, { it.name }))

                // Stats par famille : collectés / total
                val familyCollectedStats = sortedMinerals
                    .groupBy { it.familyName }
                    .mapValues { (_, familyMinerals) ->
                        val total = familyMinerals.size
                        val collected = familyMinerals.count { it.id in collectedIds }
                        collected to total
                    }

                HomeUiState(
                    families = families.map { it.name }.sorted(),
                    minerals = sortedMinerals,
                    collectedCount = collectedCount,
                    totalCount = sortedMinerals.size,
                    familyCollectedStats = familyCollectedStats,
                    firstPhotoByMineralId = firstPhotos,
                    focusedMineralId = focusedId,
                    isDeleteMode = deleteMode,
                    selectedForDeletion = selected,
                    isLoading = false,
                    error = error
                )
            }
            .stateIn(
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

/**
 * Conteneurs utilitaires pour éviter les Pair/Triple imbriqués illisibles.
 */
private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

private data class Sextuple<A, B, C, D, E, F>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
    val sixth: F
)

private data class Septuple<A, B, C, D, E, F, G>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
    val sixth: F,
    val seventh: G
)

private data class Octuple<A, B, C, D, E, F, G, H>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
    val sixth: F,
    val seventh: G,
    val eighth: H
)
