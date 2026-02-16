package fr.eraglyn.kayoudex.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.LocalContentColor
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.ui.home.components.AddMineralDialog
import fr.eraglyn.kayoudex.ui.home.components.AddMineralForm
import fr.eraglyn.kayoudex.ui.home.components.ConfirmDeleteDialog
import fr.eraglyn.kayoudex.ui.components.MineralPhotoDisplay
import fr.eraglyn.kayoudex.ui.components.KayouDexTopAppBar
import fr.eraglyn.kayoudex.ui.components.ErrorDialog
import fr.eraglyn.kayoudex.ui.utils.getGroupCardColor
import fr.eraglyn.kayoudex.ui.utils.getMineralCardColor
import fr.eraglyn.kayoudex.ui.utils.normalizeString

@Composable
fun HomeRoute(
    repo: KayouRepository,
    onOpenSettings: () -> Unit,
    onOpenMineralDetail: (Long) -> Unit
) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo))
    val state by vm.uiState.collectAsState()

    HomeScreen(
        state = state,
        onOpenSettings = onOpenSettings,
        onOpenMineralDetail = onOpenMineralDetail,
        onToggleDeleteMode = vm::toggleDeleteMode,
        onToggleSelection = vm::toggleSelection,
        onDeleteSelected = vm::deleteSelectedMinerals,
        onDismissError = vm::clearError,
        onAddMineral = vm::addMineral,
        onSetGroupingMode = vm::setGroupingMode
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenSettings: () -> Unit,
    onOpenMineralDetail: (Long) -> Unit,
    onToggleDeleteMode: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onDismissError: () -> Unit,
    onAddMineral: (String, String, String, Double?, Double?, Double?, String) -> Unit,
    onSetGroupingMode: (GroupingMode) -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAddMineralDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }

    // état accordéon par famille (false par défaut = replié)
    val expandedFamilies = remember { mutableStateMapOf<String, Boolean>() }

    // Filtrer les minéraux selon la recherche
    val filteredGroupedMinerals = if (searchQuery.isBlank()) {
        state.groupedMinerals
    } else {
        val normalizedQuery = normalizeString(searchQuery)
        state.groupedMinerals.mapValues { (_, minerals) ->
            minerals.filter { mineral ->
                normalizeString(mineral.name).contains(normalizedQuery, ignoreCase = true) ||
                normalizeString(mineral.familyName).contains(normalizedQuery, ignoreCase = true) ||
                normalizeString(mineral.crystalSystem).contains(normalizedQuery, ignoreCase = true) ||
                normalizeString(mineral.birefringence).contains(normalizedQuery, ignoreCase = true)
            }
        }.filterValues { it.isNotEmpty() }
    }

    // Dialogs
    ErrorDialog(
        errorMessage = state.error,
        onDismiss = onDismissError
    )

    ConfirmDeleteDialog(
        visible = showDeleteConfirmDialog,
        title = "Confirmer la suppression",
        message = "Supprimer les minéraux sélectionnés ?",
        onConfirm = {
            onDeleteSelected()
            showDeleteConfirmDialog = false
        },
        onDismiss = { showDeleteConfirmDialog = false }
    )


    AddMineralDialog(
        visible = showAddMineralDialog,
        existingFamilies = state.families,
        onDismiss = { showAddMineralDialog = false },
        onConfirm = { form: AddMineralForm ->
            onAddMineral(
                form.name,
                form.familyName,
                form.crystalSystem,
                form.hardness,
                form.optical1,
                form.optical2,
                form.birefringence
            )
            showAddMineralDialog = false
        }
    )

    Scaffold(
        topBar = {
            KayouDexTopAppBar(
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Paramètres",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            var showSortMenu by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Collectés: ${state.collectedCount}/${state.totalCount}", style = MaterialTheme.typography.titleMedium)
                    Text("Familles: ${state.families.size}", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 1. Search - Trouver
                    IconButton(onClick = {
                        isSearching = !isSearching
                        if (!isSearching) {
                            searchQuery = ""
                        }
                    }) {
                        Icon(
                            imageVector = if (isSearching) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Rechercher"
                        )
                    }

                    // 2. Filter/Sort - Organiser
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "Regroupement"
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Par famille") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_FAMILY)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_FAMILY) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Par dureté") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_HARDNESS)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_HARDNESS) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Par indice optique") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_OPTICAL_INDEX_1)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_OPTICAL_INDEX_1) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Par biréfringence") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_BIREFRINGENCE)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_BIREFRINGENCE) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Par système cristallin") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_CRYSTAL_SYSTEM)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_CRYSTAL_SYSTEM) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Par statut de collection") },
                                onClick = {
                                    onSetGroupingMode(GroupingMode.BY_COLLECTION_STATUS)
                                    showSortMenu = false
                                },
                                trailingIcon = {
                                    if (state.groupingMode == GroupingMode.BY_COLLECTION_STATUS) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                }
                            )
                        }
                    }

                    // 3. Add - Créer
                    IconButton(onClick = { showAddMineralDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Ajouter un minéral")
                    }

                    // 4. Delete - Supprimer (action destructive)
                    IconButton(onClick = onToggleDeleteMode) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Mode suppression",
                            tint = if (state.isDeleteMode) {
                                MaterialTheme.colorScheme.error
                            } else {
                                LocalContentColor.current
                            }
                        )
                    }
                }
            }

            // Champ de recherche
            if (isSearching) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Rechercher par nom ou famille...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true
                )
            }

            if (state.isDeleteMode) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showDeleteConfirmDialog = true },
                    enabled = state.selectedForDeletion.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Supprimer sélection")
                }
            }

            Spacer(Modifier.height(12.dp))

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Chargement...")
                }
            } else if (state.minerals.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucun minéral")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    filteredGroupedMinerals.forEach { (groupName, groupMinerals) ->
                        item(key = "header_$groupName") {
                            val expanded = expandedFamilies[groupName] ?: false

                            // Calculer les stats pour ce groupe
                            val collectedInGroup = groupMinerals.count {
                                (state.entryCountByMineralId[it.id] ?: 0) > 0
                            }
                            val totalInGroup = groupMinerals.size

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = getGroupCardColor(collectedInGroup, totalInGroup)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedFamilies[groupName] = !expanded
                                        }
                                        .padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = groupName,
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        text = "$collectedInGroup/$totalInGroup",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )

                                    Icon(
                                        imageVector = if (expanded) {
                                            Icons.Default.KeyboardArrowDown
                                        } else {
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight
                                        },
                                        contentDescription = null
                                    )
                                }
                            }
                        }

                        val expanded = expandedFamilies[groupName] ?: false
                        if (expanded) {
                            items(
                                items = groupMinerals,
                                key = { it.id }
                            ) { mineral ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp)
                                ) {
                                    MineralRow(
                                        mineral = mineral,
                                        isDeleteMode = state.isDeleteMode,
                                        selected = state.selectedForDeletion.contains(mineral.id),
                                        photoUri = state.firstPhotoByMineralId[mineral.id],
                                        entryCount = state.entryCountByMineralId[mineral.id] ?: 0,
                                        onClick = {
                                            if (state.isDeleteMode) onToggleSelection(mineral.id)
                                            else onOpenMineralDetail(mineral.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MineralRow(
    mineral: Mineral,
    isDeleteMode: Boolean,
    selected: Boolean,
    photoUri: String?,
    entryCount: Int,
    onClick: () -> Unit
) {
    val isCollected = entryCount > 0

    val containerColor = when {
        isDeleteMode && selected -> MaterialTheme.colorScheme.errorContainer
        else -> getMineralCardColor(isCollected)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(mineral.name, style = MaterialTheme.typography.titleMedium)
                Text(mineral.familyName, style = MaterialTheme.typography.bodyMedium)
                Text(mineral.crystalSystem, style = MaterialTheme.typography.bodySmall)
                Text("Dureté: ${mineral.hardness ?: "N/A"}", style = MaterialTheme.typography.bodySmall)

                // Afficher RI selon les valeurs disponibles
                val riText = when {
                    mineral.opticalIndex1 == null -> "RI: N/A"
                    mineral.opticalIndex2 == null || mineral.opticalIndex1 == mineral.opticalIndex2 ->
                        "RI: ${mineral.opticalIndex1}"
                    else -> "RI: ${mineral.opticalIndex1} à ${mineral.opticalIndex2}"
                }
                Text(riText, style = MaterialTheme.typography.bodySmall)

                Text("Biréfringence: ${mineral.birefringence}", style = MaterialTheme.typography.bodySmall)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MineralPhotoDisplay(
                    photoUri = photoUri,
                    size = 64.dp,
                    cornerRadius = 8.dp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$entryCount " + if (entryCount <= 1) "collecté" else "collectés",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

