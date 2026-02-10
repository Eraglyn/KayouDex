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

    // Version compatible avec toutes les versions de coroutines:
    // on combine progressivement au lieu d'utiliser combine(7 flows)
    val uiState: StateFlow<HomeUiState> =
        repo.observeFamilies()
            .combine(repo.observeMinerals()) { families, minerals ->
                families to minerals
            }
            .combine(repo.observeCollectedMineralCount()) { (families, minerals), collectedCount ->
                Triple(families, minerals, collectedCount)
            }
            .combine(focusedMineralId) { (families, minerals, collectedCount), focusedId ->
                Quadruple(families, minerals, collectedCount, focusedId)
            }
            .combine(isDeleteMode) { (families, minerals, collectedCount, focusedId), deleteMode ->
                Quintuple(families, minerals, collectedCount, focusedId, deleteMode)
            }
            .combine(selectedForDeletion) { (families, minerals, collectedCount, focusedId, deleteMode), selected ->
                Sextuple(families, minerals, collectedCount, focusedId, deleteMode, selected)
            }
            .combine(errorFlow) { (families, minerals, collectedCount, focusedId, deleteMode, selected), error ->
                HomeUiState(
                    families = families.map { it.name }.sorted(),
                    minerals = minerals.sortedWith(compareBy({ it.familyName }, { it.name })),
                    collectedCount = collectedCount,
                    totalCount = minerals.size,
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
 * Petits conteneurs internes pour éviter Pair/Triple imbriqués illisibles.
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
