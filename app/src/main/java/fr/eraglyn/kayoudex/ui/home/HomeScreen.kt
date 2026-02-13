package fr.eraglyn.kayoudex.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.eraglyn.kayoudex.R
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.ui.home.components.AddMineralDialog
import fr.eraglyn.kayoudex.ui.home.components.AddMineralForm
import fr.eraglyn.kayoudex.ui.home.components.ConfirmDeleteDialog
import fr.eraglyn.kayoudex.ui.components.MineralPhotoDisplay
import fr.eraglyn.kayoudex.ui.theme.AmethystPurple
import fr.eraglyn.kayoudex.ui.theme.CollectedFamilyDark
import fr.eraglyn.kayoudex.ui.theme.CollectedFamilyLight
import fr.eraglyn.kayoudex.ui.theme.CollectedMineralDark
import fr.eraglyn.kayoudex.ui.theme.CollectedMineralLight
import fr.eraglyn.kayoudex.ui.theme.MineralCardDark
import fr.eraglyn.kayoudex.ui.theme.MineralCardLight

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
        onDeleteAll = vm::deleteAllMinerals,
        onDismissError = vm::clearError,
        onAddMineral = vm::addMineral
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
    onDeleteAll: () -> Unit,
    onDismissError: () -> Unit,
    onAddMineral: (String, String, String, Double?, Double?, Double?) -> Unit
) {
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAddMineralDialog by remember { mutableStateOf(false) }

    // état accordéon par famille (false par défaut = replié)
    val expandedFamilies = remember { mutableStateMapOf<String, Boolean>() }

    state.error?.let { msg ->
        AlertDialog(
            onDismissRequest = onDismissError,
            title = { Text("Erreur") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = onDismissError) { Text("OK") } }
        )
    }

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

    ConfirmDeleteDialog(
        visible = showDeleteAllDialog,
        title = "Confirmer la suppression",
        message = "Supprimer tous les minéraux ?",
        onConfirm = {
            onDeleteAll()
            showDeleteAllDialog = false
        },
        onDismiss = { showDeleteAllDialog = false }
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
                form.optical2
            )
            showAddMineralDialog = false
        }
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.geode_icon),
                            contentDescription = "Icône géode",
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "KayouDex",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(Modifier.size(8.dp))
                        Image(
                            painter = painterResource(id = R.drawable.geode_icon),
                            contentDescription = "Icône géode",
                            modifier = Modifier.size(32.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = AmethystPurple,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Minéraux: ${state.totalCount}", style = MaterialTheme.typography.titleMedium)
                    Text("Collectés: ${state.collectedCount}", style = MaterialTheme.typography.bodyMedium)
                    Text("Familles: ${state.families.size}", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { showAddMineralDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Ajouter un minéral")
                    }
                    IconButton(onClick = onToggleDeleteMode) {
                        Icon(Icons.Default.Delete, contentDescription = "Mode suppression")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Paramètres")
                    }
                }
            }

            if (state.isDeleteMode) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showDeleteConfirmDialog = true },
                        enabled = state.selectedForDeletion.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Supprimer sélection")
                    }
                    Button(
                        onClick = { showDeleteAllDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tout supprimer")
                    }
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
                val grouped = state.minerals.groupBy { it.familyName }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    grouped.forEach { (family, familyMinerals) ->
                        item(key = "header_$family") {
                            val expanded = expandedFamilies[family] ?: false

                            // Repris depuis HomeUiState.familyCollectedStats
                            // format: family -> Pair(collected, total)
                            val stats = state.familyCollectedStats[family]
                            val collectedInFamily = stats?.first ?: 0
                            val totalInFamily = stats?.second ?: familyMinerals.size
                            val isFamilyComplete = collectedInFamily == totalInFamily && totalInFamily > 0
                            val isDarkTheme = isSystemInDarkTheme()

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isFamilyComplete) {
                                        if (isDarkTheme) CollectedFamilyDark else CollectedFamilyLight
                                    } else {
                                        if (isDarkTheme) MineralCardDark else MineralCardLight
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedFamilies[family] = !expanded
                                        }
                                        .padding(vertical = 10.dp, horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = family,
                                        style = MaterialTheme.typography.titleLarge,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Text(
                                        text = "$collectedInFamily/$totalInFamily",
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

                        val expanded = expandedFamilies[family] ?: false
                        if (expanded) {
                    items(
                            items = familyMinerals,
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
    val isDarkTheme = isSystemInDarkTheme()

    val containerColor = when {
        isDeleteMode && selected -> MaterialTheme.colorScheme.errorContainer
        isCollected -> if (isDarkTheme) CollectedMineralDark else CollectedMineralLight
        else -> MaterialTheme.colorScheme.surface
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
                Text("RI: ${mineral.opticalIndex1 ?: "N/A"} / ${mineral.opticalIndex2 ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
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
                    text = "$entryCount" + if (entryCount <= 1) " entrée" else " entrées",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

