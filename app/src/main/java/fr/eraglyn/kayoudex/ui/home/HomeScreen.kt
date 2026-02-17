package fr.eraglyn.kayoudex.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.LocalContentColor
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.ui.home.components.AddMineralDialog
import fr.eraglyn.kayoudex.ui.home.components.AddMineralForm
import fr.eraglyn.kayoudex.ui.home.components.ConfirmDeleteDialog
import fr.eraglyn.kayoudex.ui.home.components.ResponsiveMineralList
import fr.eraglyn.kayoudex.ui.components.KayouDexTopAppBar
import fr.eraglyn.kayoudex.ui.components.ErrorDialog
import fr.eraglyn.kayoudex.ui.tutorial.TutorialDialog
import fr.eraglyn.kayoudex.ui.utils.DeviceType
import fr.eraglyn.kayoudex.ui.utils.normalizeString
import fr.eraglyn.kayoudex.ui.utils.toDeviceType

/**
 * Point d'entrée composable pour l'écran d'accueil.
 *
 * Cette fonction crée le ViewModel et collecte son état pour le transmettre à [HomeScreen].
 * Elle sert de pont entre la navigation et l'écran UI.
 *
 * @param repo Repository pour accéder aux données
 * @param settingsDataStore DataStore pour les préférences utilisateur
 * @param windowSizeClass Classe de taille de fenêtre pour la responsivité
 * @param onOpenSettings Callback pour naviguer vers les paramètres
 * @param onOpenMineralDetail Callback pour naviguer vers les détails d'un minéral
 */
@Composable
fun HomeRoute(
    repo: KayouRepository,
    settingsDataStore: SettingsDataStore,
    windowSizeClass: WindowSizeClass,
    onOpenSettings: () -> Unit,
    onOpenMineralDetail: (Long) -> Unit
) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(repo, settingsDataStore))
    val state by vm.uiState.collectAsState()
    val isFirstLaunch by vm.isFirstLaunch.collectAsState()
    val deviceType = windowSizeClass.toDeviceType()

    // Afficher le tutoriel si c'est la première utilisation
    if (isFirstLaunch) {
        TutorialDialog(
            windowSizeClass = windowSizeClass,
            onDismiss = { },
            onPhotoQualitySelected = { quality ->
                vm.completeTutorial(quality)
            }
        )
    }

    HomeScreen(
        state = state,
        deviceType = deviceType,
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

/**
 * Écran d'accueil de l'application KayouDex.
 *
 * Affiche la collection de minéraux sous forme de liste ou grille selon la taille de l'écran,
 * avec des fonctionnalités de recherche, filtrage, tri, et gestion de la collection.
 *
 * ## Fonctionnalités
 * - Affichage responsive (liste/grille selon l'appareil)
 * - Regroupement par famille, dureté, indice optique, biréfringence, système cristallin, statut
 * - Recherche en temps réel par nom, famille, système cristallin, biréfringence
 * - Mode suppression avec sélection multiple
 * - Ajout de nouveaux minéraux
 * - Navigation vers les détails des minéraux
 *
 * ## Architecture responsive
 * - **Compact** (portrait) : Liste simple (1 colonne)
 * - **Medium** (paysage) : Grille (2 colonnes)
 * - **Expanded** (tablette) : Grille (3 colonnes)
 *
 * @param state État UI contenant les minéraux, familles, stats, etc.
 * @param deviceType Type de dispositif (COMPACT, MEDIUM, EXPANDED)
 * @param onOpenSettings Callback pour ouvrir les paramètres
 * @param onOpenMineralDetail Callback pour ouvrir les détails d'un minéral
 * @param onToggleDeleteMode Callback pour activer/désactiver le mode suppression
 * @param onToggleSelection Callback pour sélectionner/désélectionner un minéral
 * @param onDeleteSelected Callback pour supprimer les minéraux sélectionnés
 * @param onDismissError Callback pour effacer le message d'erreur
 * @param onAddMineral Callback pour ajouter un nouveau minéral
 * @param onSetGroupingMode Callback pour changer le mode de regroupement
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    deviceType: DeviceType,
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
                ResponsiveMineralList(
                    deviceType = deviceType,
                    groupedMinerals = filteredGroupedMinerals,
                    expandedGroups = expandedFamilies,
                    selectedForDeletion = state.selectedForDeletion,
                    firstPhotoByMineralId = state.firstPhotoByMineralId,
                    entryCountByMineralId = state.entryCountByMineralId,
                    isDeleteMode = state.isDeleteMode,
                    onToggleGroup = { groupName ->
                        val expanded = expandedFamilies[groupName] ?: false
                        expandedFamilies[groupName] = !expanded
                    },
                    onMineralClick = { mineral -> onOpenMineralDetail(mineral.id) },
                    onToggleSelection = onToggleSelection
                )
            }
        }
    }
}
