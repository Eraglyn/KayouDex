package fr.eraglyn.kayoudex.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.ui.components.MineralPhotoDisplay
import fr.eraglyn.kayoudex.ui.utils.DeviceType
import fr.eraglyn.kayoudex.ui.utils.getGroupCardColor
import fr.eraglyn.kayoudex.ui.utils.getMineralCardColor

/**
 * Fichier: ResponsiveMineralList.kt
 * Rôle: Composants responsifs pour l'affichage des minéraux selon la taille de l'écran
 *
 * Pipeline:
 * 1. Reçoit le DeviceType et les données groupées
 * 2. Choisit entre liste (Compact) ou grille (Medium/Expanded)
 * 3. Affiche les groupes avec leurs minéraux
 *
 * Composants:
 * - ResponsiveMineralList: Orchestrateur principal
 * - MineralListView: Vue liste pour téléphones
 * - MineralGridView: Vue grille pour tablettes
 */

/**
 * Liste responsive de minéraux qui s'adapte à la taille de l'écran.
 *
 * - Compact: Liste verticale simple
 * - Medium: Grille 2 colonnes
 * - Expanded: Grille 3 colonnes
 *
 * @param deviceType Type de dispositif actuel
 * @param groupedMinerals Minéraux groupés par catégorie
 * @param expandedGroups Map des groupes expandus/collapsés
 * @param selectedForDeletion IDs des minéraux sélectionnés pour suppression
 * @param firstPhotoByMineralId Map des photos par minéral
 * @param entryCountByMineralId Map du nombre d'entrées par minéral
 * @param isDeleteMode Mode suppression actif ou non
 * @param onToggleGroup Callback pour expand/collapse un groupe
 * @param onMineralClick Callback au clic sur un minéral
 * @param onToggleSelection Callback pour sélection en mode suppression
 */
@Composable
fun ResponsiveMineralList(
    deviceType: DeviceType,
    groupedMinerals: Map<String, List<Mineral>>,
    expandedGroups: Map<String, Boolean>,
    selectedForDeletion: Set<Long>,
    firstPhotoByMineralId: Map<Long, String?>,
    entryCountByMineralId: Map<Long, Int>,
    isDeleteMode: Boolean,
    onToggleGroup: (String) -> Unit,
    onMineralClick: (Mineral) -> Unit,
    onToggleSelection: (Long) -> Unit
) {
    when (deviceType) {
        DeviceType.COMPACT -> {
            // Liste simple pour téléphones
            MineralListView(
                groupedMinerals = groupedMinerals,
                expandedGroups = expandedGroups,
                selectedForDeletion = selectedForDeletion,
                firstPhotoByMineralId = firstPhotoByMineralId,
                entryCountByMineralId = entryCountByMineralId,
                isDeleteMode = isDeleteMode,
                onToggleGroup = onToggleGroup,
                onMineralClick = onMineralClick,
                onToggleSelection = onToggleSelection
            )
        }
        DeviceType.MEDIUM,
        DeviceType.EXPANDED -> {
            // Grille pour tablettes et paysage
            val columns = if (deviceType == DeviceType.MEDIUM) 2 else 3
            MineralGridView(
                columns = columns,
                groupedMinerals = groupedMinerals,
                expandedGroups = expandedGroups,
                selectedForDeletion = selectedForDeletion,
                firstPhotoByMineralId = firstPhotoByMineralId,
                entryCountByMineralId = entryCountByMineralId,
                isDeleteMode = isDeleteMode,
                onToggleGroup = onToggleGroup,
                onMineralClick = onMineralClick,
                onToggleSelection = onToggleSelection
            )
        }
    }
}

/**
 * Vue en liste verticale pour les écrans compacts.
 */
@Composable
private fun MineralListView(
    groupedMinerals: Map<String, List<Mineral>>,
    expandedGroups: Map<String, Boolean>,
    selectedForDeletion: Set<Long>,
    firstPhotoByMineralId: Map<Long, String?>,
    entryCountByMineralId: Map<Long, Int>,
    isDeleteMode: Boolean,
    onToggleGroup: (String) -> Unit,
    onMineralClick: (Mineral) -> Unit,
    onToggleSelection: (Long) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
    ) {
        groupedMinerals.forEach { (groupName, groupMinerals) ->
            item(key = "header_$groupName") {
                GroupHeader(
                    groupName = groupName,
                    groupMinerals = groupMinerals,
                    isExpanded = expandedGroups[groupName] ?: false,
                    entryCountByMineralId = entryCountByMineralId,
                    onToggle = { onToggleGroup(groupName) }
                )
            }

            val expanded = expandedGroups[groupName] ?: false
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
                        MineralCardContent(
                            mineral = mineral,
                            isDeleteMode = isDeleteMode,
                            selected = selectedForDeletion.contains(mineral.id),
                            photoUri = firstPhotoByMineralId[mineral.id],
                            entryCount = entryCountByMineralId[mineral.id] ?: 0,
                            onClick = {
                                if (isDeleteMode) onToggleSelection(mineral.id)
                                else onMineralClick(mineral)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Vue en grille pour les écrans moyens et grands.
 */
@Composable
private fun MineralGridView(
    columns: Int,
    groupedMinerals: Map<String, List<Mineral>>,
    expandedGroups: Map<String, Boolean>,
    selectedForDeletion: Set<Long>,
    firstPhotoByMineralId: Map<Long, String?>,
    entryCountByMineralId: Map<Long, Int>,
    isDeleteMode: Boolean,
    onToggleGroup: (String) -> Unit,
    onMineralClick: (Mineral) -> Unit,
    onToggleSelection: (Long) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        groupedMinerals.forEach { (groupName, groupMinerals) ->
            item(key = "header_$groupName") {
                GroupHeader(
                    groupName = groupName,
                    groupMinerals = groupMinerals,
                    isExpanded = expandedGroups[groupName] ?: false,
                    entryCountByMineralId = entryCountByMineralId,
                    onToggle = { onToggleGroup(groupName) }
                )
            }

            val expanded = expandedGroups[groupName] ?: false
            if (expanded) {
                // Diviser les minéraux en lignes pour la grille
                val mineralRows = groupMinerals.chunked(columns)

                items(
                    items = mineralRows,
                    key = { row -> "row_${row.firstOrNull()?.id ?: 0}" }
                ) { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { mineral ->
                            Box(modifier = Modifier.weight(1f)) {
                                MineralCardContent(
                                    mineral = mineral,
                                    isDeleteMode = isDeleteMode,
                                    selected = selectedForDeletion.contains(mineral.id),
                                    photoUri = firstPhotoByMineralId[mineral.id],
                                    entryCount = entryCountByMineralId[mineral.id] ?: 0,
                                    onClick = {
                                        if (isDeleteMode) onToggleSelection(mineral.id)
                                        else onMineralClick(mineral)
                                    }
                                )
                            }
                        }
                        // Ajouter des espaces vides pour les colonnes manquantes
                        repeat(columns - row.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * En-tête de groupe (famille, dureté, etc.) avec compteur et icône expand/collapse.
 */
@Composable
private fun GroupHeader(
    groupName: String,
    groupMinerals: List<Mineral>,
    isExpanded: Boolean,
    entryCountByMineralId: Map<Long, Int>,
    onToggle: () -> Unit
) {
    val collectedInGroup = groupMinerals.count {
        (entryCountByMineralId[it.id] ?: 0) > 0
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
                .clickable { onToggle() }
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
                imageVector = if (isExpanded) {
                    Icons.Default.KeyboardArrowDown
                } else {
                    Icons.AutoMirrored.Filled.KeyboardArrowRight
                },
                contentDescription = null
            )
        }
    }
}

/**
 * Carte d'affichage d'un minéral (contenu réutilisable pour liste et grille).
 */
@Composable
private fun MineralCardContent(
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
