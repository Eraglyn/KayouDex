// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/MineralDetailScreen.kt
package fr.eraglyn.kayoudex.ui.mineral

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.ui.mineral.components.AddEntryDialog
import fr.eraglyn.kayoudex.ui.mineral.components.EditEntryDialog
import fr.eraglyn.kayoudex.ui.mineral.components.EntryItem
import fr.eraglyn.kayoudex.ui.mineral.components.MineralDetailDialog
import fr.eraglyn.kayoudex.ui.mineral.components.MineralPhoto
import fr.eraglyn.kayoudex.ui.components.KayouDexTopAppBar
import fr.eraglyn.kayoudex.ui.components.ErrorDialog
import fr.eraglyn.kayoudex.ui.components.ConfirmationDialog

@Composable
fun MineralDetailRoute(
    mineralId: Long,
    repo: KayouRepository,
    onBack: () -> Unit
) {
    val vm: MineralDetailViewModel = viewModel(
        factory = MineralDetailViewModel.Factory(repo, mineralId)
    )
    val state by vm.uiState.collectAsState()

    MineralDetailScreen(
        state = state,
        mineralId = mineralId,
        onBack = onBack,
        onAddEntry = vm::addEntry,
        onUpdateEntry = vm::updateEntry,
        onDeleteEntry = vm::deleteEntry,
        onFocusEntry = vm::setFocusedEntry,
        onDismissError = vm::clearError
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineralDetailScreen(
    state: MineralDetailUiState,
    mineralId: Long,
    onBack: () -> Unit,
    onAddEntry: (CollectionEntryCreate) -> Unit,
    onUpdateEntry: (CollectionEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onFocusEntry: (Long) -> Unit,
    onDismissError: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<CollectionEntry?>(null) }
    var entryToDeleteId by remember { mutableLongStateOf(-1L) }
    var showDetailDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddEntryDialog(
            mineralId = mineralId,
            onDismiss = { showAddDialog = false },
            onConfirm = {
                onAddEntry(it)
                showAddDialog = false
            }
        )
    }

    entryToEdit?.let { entry ->
        EditEntryDialog(
            entry = entry,
            onDismiss = { entryToEdit = null },
            onConfirm = {
                onUpdateEntry(it)
                entryToEdit = null
            }
        )
    }

    ConfirmationDialog(
        visible = entryToDeleteId != -1L,
        title = "Confirmer la suppression",
        message = "Supprimer cette entrée de collection ?",
        confirmButtonText = "Supprimer",
        onConfirm = {
            onDeleteEntry(entryToDeleteId)
            entryToDeleteId = -1L
        },
        onDismiss = { entryToDeleteId = -1L }
    )

    ErrorDialog(
        errorMessage = state.error,
        onDismiss = onDismissError
    )

    if (showDetailDialog && state.mineral != null && state.focusedEntry != null) {
        MineralDetailDialog(
            mineral = state.mineral,
            focusedEntry = state.focusedEntry!!,
            onDismiss = { showDetailDialog = false }
        )
    }

    Scaffold(
        topBar = {
            KayouDexTopAppBar(
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                onNavigationClick = onBack
            )
        }
    ) { inner ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .padding(inner)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Chargement...")
            }
            return@Scaffold
        }

        val mineral = state.mineral
        if (mineral == null) {
            Box(
                modifier = Modifier
                    .padding(inner)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Minéral introuvable")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(inner)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (state.focusedEntry != null) {
                        showDetailDialog = true
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Colonne gauche : infos minéral
                    Column(modifier = Modifier.weight(1f)) {
                        // Titre et famille
                        Text(mineral.name, style = MaterialTheme.typography.headlineSmall)
                        Text("Famille : ${mineral.familyName}", style = MaterialTheme.typography.bodyMedium)

                        Spacer(Modifier.height(8.dp))

                        // Caractéristiques
                        Text("Système cristallin : ${mineral.crystalSystem}", style = MaterialTheme.typography.bodySmall)
                        Text("Dureté : ${mineral.hardness?.toString() ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                        Text("Indice optique min : ${mineral.opticalIndex1?.toString() ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                        Text("Indice optique max : ${mineral.opticalIndex2?.toString() ?: "N/A"}", style = MaterialTheme.typography.bodySmall)
                        Text("Biréfringence : ${mineral.birefringence}", style = MaterialTheme.typography.bodySmall)
                    }

                    // Colonne droite : entrée en focus
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Photo
                        MineralPhoto(
                            photoUri = state.focusedEntry?.photoUri,
                            size = 64.dp,
                            cornerRadius = 8.dp
                        )

                        // Caractéristiques focus
                        val f = state.focusedEntry
                        if (f != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(f.color ?: "N/A", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    when (f.cutState) {
                                        CutState.CUT -> f.cutShape ?: "Taillée"
                                        CutState.RAW -> "Brute"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(f.provenance ?: "N/A", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kayou collectés : ${state.entries.size}",
                    style = MaterialTheme.typography.titleLarge
                )

                IconButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Ajouter un kayou"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (state.entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Aucun kayou à afficher.")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = state.entries,
                        key = { it.id }
                    ) { entry ->
                        EntryItem(
                            entry = entry,
                            isFocused = state.focusedEntryId == entry.id,
                            onClick = {
                                if (state.focusedEntryId == entry.id) {
                                    // Si déjà en focus, ouvrir le dialog de détail
                                    showDetailDialog = true
                                } else {
                                    // Sinon, mettre en focus
                                    onFocusEntry(entry.id)
                                }
                            },
                            onEdit = {
                                onFocusEntry(entry.id)
                                entryToEdit = entry
                            },
                            onDelete = {
                                onFocusEntry(entry.id)
                                entryToDeleteId = entry.id
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
