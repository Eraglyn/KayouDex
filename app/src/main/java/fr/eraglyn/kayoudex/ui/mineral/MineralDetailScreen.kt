// File: app/src/main/java/fr/eraglyn/kayoudex/ui/mineral/MineralDetailScreen.kt
package fr.eraglyn.kayoudex.ui.mineral

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.ui.mineral.components.AddEntryDialog
import fr.eraglyn.kayoudex.ui.mineral.components.EditEntryDialog
import fr.eraglyn.kayoudex.ui.mineral.components.MineralDetailDialog
import fr.eraglyn.kayoudex.ui.mineral.components.ResponsiveMineralDetailLayout
import fr.eraglyn.kayoudex.ui.components.KayouDexTopAppBar
import fr.eraglyn.kayoudex.ui.components.ErrorDialog
import fr.eraglyn.kayoudex.ui.components.ConfirmationDialog
import fr.eraglyn.kayoudex.ui.utils.DeviceType
import fr.eraglyn.kayoudex.ui.utils.toDeviceType

/**
 * Point d'entrée composable pour l'écran de détails d'un minéral.
 *
 * Cette fonction crée le ViewModel spécifique au minéral et collecte son état
 * pour le transmettre à [MineralDetailScreen]. Elle convertit également la
 * taille de fenêtre en type de dispositif pour le layout responsive.
 *
 * @param mineralId ID du minéral à afficher
 * @param repo Repository pour accéder aux données
 * @param windowSizeClass Classe de taille de fenêtre pour la responsivité
 * @param onBack Callback pour retourner à l'écran précédent
 */
@Composable
fun MineralDetailRoute(
    mineralId: Long,
    repo: KayouRepository,
    windowSizeClass: WindowSizeClass,
    onBack: () -> Unit
) {
    val vm: MineralDetailViewModel = viewModel(
        factory = MineralDetailViewModel.Factory(repo, mineralId)
    )
    val state by vm.uiState.collectAsState()
    val deviceType = windowSizeClass.toDeviceType()

    MineralDetailScreen(
        state = state,
        mineralId = mineralId,
        deviceType = deviceType,
        onBack = onBack,
        onAddEntry = vm::addEntry,
        onUpdateEntry = vm::updateEntry,
        onDeleteEntry = vm::deleteEntry,
        onFocusEntry = vm::setFocusedEntry,
        onDismissError = vm::clearError
    )
}

/**
 * Écran de détails d'un minéral avec gestion des spécimens de collection.
 *
 * Affiche les informations détaillées d'un minéral et la liste de ses spécimens
 * (kayous) collectés, avec un système de focus pour visualiser les détails du
 * spécimen sélectionné.
 *
 * ## Fonctionnalités
 * - Affichage des propriétés du minéral (nom, famille, système cristallin, etc.)
 * - Liste des spécimens collectés avec photo, couleur, état, forme, provenance
 * - Système de focus : clic pour voir les détails d'un spécimen
 * - CRUD sur les spécimens : ajout, modification, suppression
 * - Dialog de détail complet en plein écran (clic sur le cadre du spécimen en focus)
 *
 * ## Architecture responsive
 * - **Compact** (portrait) : Layout vertical avec cadre cliquable en haut, liste en bas
 * - **Medium** (paysage) : Layout horizontal master-detail (liste 40% + détails 60%)
 * - **Expanded** (tablette) : Layout horizontal master-detail (liste 40% + détails 60%)
 *
 * Dans les layouts horizontaux, les détails sont organisés en deux colonnes :
 * - Colonne gauche : Caractéristiques du minéral et du spécimen
 * - Colonne droite : Photo du spécimen
 *
 * @param state État UI contenant le minéral, les spécimens, le focus, etc.
 * @param mineralId ID du minéral (utilisé pour les dialogs)
 * @param deviceType Type de dispositif (COMPACT, MEDIUM, EXPANDED)
 * @param onBack Callback pour retourner à l'écran précédent
 * @param onAddEntry Callback pour ajouter un nouveau spécimen
 * @param onUpdateEntry Callback pour modifier un spécimen existant
 * @param onDeleteEntry Callback pour supprimer un spécimen
 * @param onFocusEntry Callback pour changer le spécimen en focus
 * @param onDismissError Callback pour effacer le message d'erreur
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineralDetailScreen(
    state: MineralDetailUiState,
    mineralId: Long,
    deviceType: DeviceType,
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

        Box(modifier = Modifier.padding(inner)) {
            ResponsiveMineralDetailLayout(
                deviceType = deviceType,
                mineral = mineral,
                entries = state.entries,
                focusedEntry = state.focusedEntry,
                focusedEntryId = state.focusedEntryId ?: -1L,
                onShowAddDialog = { showAddDialog = true },
                onShowDetailDialog = { showDetailDialog = true },
                onFocusEntry = onFocusEntry,
                onEdit = { entry -> entryToEdit = entry },
                onDelete = { id -> entryToDeleteId = id }
            )
        }
    }
}
