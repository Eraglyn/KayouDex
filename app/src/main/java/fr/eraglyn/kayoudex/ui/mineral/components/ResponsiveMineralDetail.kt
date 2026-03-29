package fr.eraglyn.kayoudex.ui.mineral.components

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.ui.utils.DeviceType

/**
 * Fichier: ResponsiveMineralDetail.kt
 * Rôle: Layouts responsifs pour l'écran de détails d'un minéral
 *
 * Pipeline:
 * 1. Reçoit le DeviceType et les données du minéral
 * 2. Choisit entre layout vertical (Compact) ou horizontal (Medium/Expanded)
 * 3. Affiche les informations et la liste des spécimens
 *
 * Layouts:
 * - Compact: Layout vertical classique (liste au-dessus, détails en dessous)
 * - Medium/Expanded: Layout master-detail (liste à gauche, détails à droite)
 */

/**
 * Layout responsive pour les détails d'un minéral.
 *
 * - Compact: Layout vertical (téléphone portrait)
 * - Medium: Layout master-detail horizontal (téléphone paysage)
 * - Expanded: Layout master-detail horizontal (tablette)
 *
 * @param deviceType Type de dispositif actuel
 * @param mineral Minéral affiché
 * @param entries Liste des spécimens collectés
 * @param focusedEntry Spécimen actuellement en focus
 * @param focusedEntryId ID du spécimen en focus
 * @param onShowAddDialog Callback pour afficher le dialog d'ajout
 * @param onShowDetailDialog Callback pour afficher le dialog de détail complet
 * @param onFocusEntry Callback pour changer le focus
 * @param onEdit Callback pour éditer un spécimen
 * @param onDelete Callback pour supprimer un spécimen
 */
@Composable
fun ResponsiveMineralDetailLayout(
    deviceType: DeviceType,
    mineral: Mineral,
    entries: List<CollectionEntry>,
    focusedEntry: CollectionEntry?,
    focusedEntryId: Long,
    onShowAddDialog: () -> Unit,
    onShowDetailDialog: () -> Unit,
    onFocusEntry: (Long) -> Unit,
    onEdit: (CollectionEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    when (deviceType) {
        DeviceType.COMPACT -> {
            // Layout vertical pour téléphones en portrait
            VerticalMineralDetailLayout(
                mineral = mineral,
                entries = entries,
                focusedEntry = focusedEntry,
                focusedEntryId = focusedEntryId,
                onShowAddDialog = onShowAddDialog,
                onShowDetailDialog = onShowDetailDialog,
                onFocusEntry = onFocusEntry,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
        DeviceType.MEDIUM,
        DeviceType.EXPANDED -> {
            // Layout master-detail horizontal pour paysage et tablettes
            HorizontalMineralDetailLayout(
                mineral = mineral,
                entries = entries,
                focusedEntry = focusedEntry,
                focusedEntryId = focusedEntryId,
                onShowAddDialog = onShowAddDialog,
                onFocusEntry = onFocusEntry,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

/**
 * Layout vertical pour téléphones (Compact/Medium).
 *
 * Affiche un cadre cliquable avec les infos du minéral et du spécimen en focus,
 * suivi de la liste des spécimens.
 */
@Composable
private fun VerticalMineralDetailLayout(
    mineral: Mineral,
    entries: List<CollectionEntry>,
    focusedEntry: CollectionEntry?,
    focusedEntryId: Long,
    onShowAddDialog: () -> Unit,
    onShowDetailDialog: () -> Unit,
    onFocusEntry: (Long) -> Unit,
    onEdit: (CollectionEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        OutlinedCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (focusedEntry != null) {
                    onShowDetailDialog()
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
                    Text(mineral.name, style = MaterialTheme.typography.headlineSmall)
                    Text("Famille : ${mineral.familyName}", style = MaterialTheme.typography.bodyMedium)

                    Spacer(Modifier.height(8.dp))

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
                    MineralPhoto(
                        photoUri = focusedEntry?.photoUri,
                        size = 64.dp,
                        cornerRadius = 8.dp
                    )

                    val f = focusedEntry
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
                text = "Kayou collectés : ${entries.size}",
                style = MaterialTheme.typography.titleLarge
            )

            IconButton(onClick = onShowAddDialog) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Ajouter un kayou"
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Aucun kayou à afficher.")
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = entries,
                    key = { it.id }
                ) { entry ->
                    EntryItem(
                        entry = entry,
                        isFocused = focusedEntryId == entry.id,
                        onClick = {
                            if (focusedEntryId == entry.id) {
                                onShowDetailDialog()
                            } else {
                                onFocusEntry(entry.id)
                            }
                        },
                        onEdit = {
                            onFocusEntry(entry.id)
                            onEdit(entry)
                        },
                        onDelete = {
                            onFocusEntry(entry.id)
                            onDelete(entry.id)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Layout horizontal master-detail pour tablettes (Expanded).
 *
 * Affiche la liste des spécimens à gauche (40%) et les détails complets
 * du spécimen en focus à droite (60%).
 */
@Composable
private fun HorizontalMineralDetailLayout(
    mineral: Mineral,
    entries: List<CollectionEntry>,
    focusedEntry: CollectionEntry?,
    focusedEntryId: Long,
    onShowAddDialog: () -> Unit,
    onFocusEntry: (Long) -> Unit,
    onEdit: (CollectionEntry) -> Unit,
    onDelete: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Panneau gauche : Liste des spécimens (40%)
        Column(
            modifier = Modifier
                .weight(0.4f)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kayou collectés : ${entries.size}",
                    style = MaterialTheme.typography.titleLarge
                )

                IconButton(onClick = onShowAddDialog) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Ajouter un kayou"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (entries.isEmpty()) {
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
                        items = entries,
                        key = { it.id }
                    ) { entry ->
                        EntryItem(
                            entry = entry,
                            isFocused = focusedEntryId == entry.id,
                            onClick = { onFocusEntry(entry.id) },
                            onEdit = {
                                onFocusEntry(entry.id)
                                onEdit(entry)
                            },
                            onDelete = {
                                onFocusEntry(entry.id)
                                onDelete(entry.id)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Panneau droit : Détails du spécimen en focus (60%)
        Column(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxSize()
        ) {
            if (focusedEntry != null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Layout en deux colonnes : infos à gauche, photo à droite
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Colonne gauche : Caractéristiques
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        mineral.name,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                    Text(
                                        "Famille : ${mineral.familyName}",
                                        style = MaterialTheme.typography.bodyLarge
                                    )

                                    // Caractéristiques du minéral
                                    CharacteristicsSection(
                                        title = "Caractéristiques du minéral :"
                                    ) {
                                        CharacteristicText("Système cristallin : ${mineral.crystalSystem}")
                                        CharacteristicText("Dureté : ${mineral.hardness?.toString() ?: "N/A"}")
                                        CharacteristicText("Indice optique min : ${mineral.opticalIndex1?.toString() ?: "N/A"}")
                                        CharacteristicText("Indice optique max : ${mineral.opticalIndex2?.toString() ?: "N/A"}")
                                        CharacteristicText("Biréfringence : ${mineral.birefringence}")
                                        CharacteristicText("Couleur : ${focusedEntry.color ?: "N/A"}")
                                        CharacteristicText(
                                            "État : ${when (focusedEntry.cutState) {
                                                CutState.CUT -> "Taillée"
                                                CutState.RAW -> "Brute"
                                            }}"
                                        )
                                        if (focusedEntry.cutState == CutState.CUT) {
                                            CharacteristicText("Forme : ${focusedEntry.cutShape ?: "N/A"}")
                                        }
                                        CharacteristicText("Provenance : ${focusedEntry.provenance ?: "N/A"}")
                                        CharacteristicText("Description : ${focusedEntry.description ?: "N/A"}")
                                    }
                                }

                                // Colonne droite : Photo
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    MineralPhoto(
                                        photoUri = focusedEntry.photoUri,
                                        size = 250.dp,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(250.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Sélectionnez un spécimen pour voir ses détails",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
    }
}
