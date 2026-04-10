package fr.eraglyn.kayoudex.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.eraglyn.kayoudex.BuildConfig
import fr.eraglyn.kayoudex.ServiceLocator
import fr.eraglyn.kayoudex.ui.components.KayouDexTopAppBar

/**
 * Ecran des paramètres de l'application.
 *
 * Permet à l'utilisateur de :
 * - Configurer la qualité de compression des photos
 * - Voir l'espace disque utilisé par les photos
 * - Consulter les statistiques de la collection
 * - Réinitialiser la base de données
 * - Voir les informations de l'application (version, crédits)
 *
 * ## Responsabilités
 * - Afficher les paramètres modifiables par l'utilisateur
 * - Afficher les statistiques de la collection
 * - Gérer la confirmation de réinitialisation de la base
 * - Afficher les informations de l'application
 *
 * ## Architecture
 * Fait partie de la couche PRESENTATION (Compose UI)
 * - Dépend de : [SettingsViewModel]
 * - Appelé par : Navigation principale de l'application
 *
 * ## Pipeline
 * User Action → SettingsScreen → SettingsViewModel → Repository/DataStore
 *
 * @param onBack Callback pour retourner à l'écran précédent
 * @param onShowTutorial Callback pour afficher le tutoriel
 *
 * @see SettingsViewModel
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onShowTutorial: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModelFactory(
            repository = ServiceLocator.provideRepository(context),
            settingsDataStore = ServiceLocator.provideSettingsDataStore(context),
            context = context
        )
    )

    val uiState by viewModel.uiState.collectAsState()

    // Launcher pour créer un fichier de sauvegarde
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.performExportBackup(uri)
        } else {
            viewModel.updateBackupMessage("Export annulé", false)
        }
    }

    // Launcher pour sélectionner un fichier de sauvegarde à restaurer
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.performRestoreBackup(uri)
        } else {
            viewModel.updateBackupMessage("Restauration annulée", false)
        }
    }

    Scaffold(
        topBar = {
            KayouDexTopAppBar(
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                onNavigationClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section Photos
            SettingsSection(title = "Photos") {
                Text(
                    text = "Qualite de compression",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                PhotoQualityOption(
                    label = "Faible (60%)",
                    quality = PhotoQuality.LOW,
                    currentQuality = uiState.photoQuality,
                    onSelect = { viewModel.setPhotoQuality(PhotoQuality.LOW) }
                )
                PhotoQualityOption(
                    label = "Moyenne (80%)",
                    quality = PhotoQuality.MEDIUM,
                    currentQuality = uiState.photoQuality,
                    onSelect = { viewModel.setPhotoQuality(PhotoQuality.MEDIUM) }
                )
                PhotoQualityOption(
                    label = "Haute (95%)",
                    quality = PhotoQuality.HIGH,
                    currentQuality = uiState.photoQuality,
                    onSelect = { viewModel.setPhotoQuality(PhotoQuality.HIGH) }
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Espace utilise : ${uiState.storageUsedMB} MB",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Section Base de données
            SettingsSection(title = "Base de données") {
                Text(
                    text = "Statistiques de la collection",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                StatisticRow("Familles", "${uiState.totalFamilies}")
                StatisticRow("Mineraux", "${uiState.totalMinerals}")
                StatisticRow("Specimens", "${uiState.totalEntries}")

                Spacer(modifier = Modifier.height(8.dp))

                // Bouton pour réinitialiser avec les données par défaut
                Button(
                    onClick = { viewModel.showResetConfirmation() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isClearing && !uiState.isResetting
                ) {
                    if (uiState.isResetting) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .width(20.dp)
                                .height(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Reinitialiser les données")
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bouton pour vider la base de données
                Button(
                    onClick = { viewModel.showClearConfirmation() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isClearing && !uiState.isResetting
                ) {
                    if (uiState.isClearing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .width(20.dp)
                                .height(20.dp),
                            color = MaterialTheme.colorScheme.onError
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Vider la base de donnees")
                }
            }

            // Section Sauvegarde/Restauration
            SettingsSection(title = "Sauvegarde et Restauration") {
                Text(
                    text = "Gerez vos donnees",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Exportez une copie complete de vos donnees avec les photos, " +
                            "ou restaurez une sauvegarde anterieure.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        exportLauncher.launch(fr.eraglyn.kayoudex.data.backup.BackupJsonSerializer.generateExportFileName())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isExportingBackup
                ) {
                    if (uiState.isExportingBackup) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .width(20.dp)
                                .height(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Exporter mes donnees")
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        restoreLauncher.launch(arrayOf("application/zip"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isRestoringBackup
                ) {
                    if (uiState.isRestoringBackup) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .width(20.dp)
                                .height(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Restaurer une sauvegarde")
                }

                // Afficher les messages de statut
                if (uiState.backupMessage.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.isBackupSuccess)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = uiState.backupMessage,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isBackupSuccess)
                                MaterialTheme.colorScheme.onPrimaryContainer
                            else
                                MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            SettingsSection(title = "Tutoriel") {
                Text(
                    text = "Revoir le tutoriel de l'application",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onShowTutorial,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Relancer le tutoriel")
                }
            }

            // Section À propos
            SettingsSection(title = "A propos") {
                InfoRow("Version", BuildConfig.VERSION_NAME)

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Credits",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Developpé par Eraglyn",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Bibliotheques open source",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• Jetpack Compose\n• Room Database\n• Kotlin Coroutines \n• Coil  \n• DataStore",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Dialog de confirmation de vidage
    if (uiState.showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.hideClearConfirmation() },
            title = { Text("Vider la base de donnees") },
            text = {
                Text(
                    "Cette action supprimera definitivement toutes les donnees de l'application " +
                            "(familles, mineraux et specimens). La base sera completement vide.\n\n" +
                            "Etes-vous sur de vouloir continuer ?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.clearDatabase() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Vider")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideClearConfirmation() }) {
                    Text("Annuler")
                }
            }
        )
    }

    // Dialog de confirmation de réinitialisation
    if (uiState.showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.hideResetConfirmation() },
            title = { Text("Reinitialiser avec les donnees par defaut") },
            text = {
                Text(
                    "Cette action supprimera definitivement toutes vos donnees personnelles " +
                            "et rechargera la base avec les mineraux par defaut du fichier JSON.\n\n" +
                            "Etes-vous sur de vouloir continuer ?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.resetDatabaseWithDefaults() },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Reinitialiser")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideResetConfirmation() }) {
                    Text("Annuler")
                }
            }
        )
    }
}

/**
 * Section de paramètres avec titre et contenu.
 */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider()
            content()
        }
    }
}

/**
 * Option de sélection de qualité photo avec RadioButton.
 */
@Composable
private fun PhotoQualityOption(
    label: String,
    quality: PhotoQuality,
    currentQuality: Int,
    onSelect: () -> Unit
) {
    val qualityValue = when (quality) {
        PhotoQuality.LOW -> fr.eraglyn.kayoudex.data.preferences.SettingsDataStore.QUALITY_LOW
        PhotoQuality.MEDIUM -> fr.eraglyn.kayoudex.data.preferences.SettingsDataStore.QUALITY_MEDIUM
        PhotoQuality.HIGH -> fr.eraglyn.kayoudex.data.preferences.SettingsDataStore.QUALITY_HIGH
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = currentQuality == qualityValue,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * Ligne d'information avec label et valeur.
 */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Ligne de statistique avec label et valeur.
 */
@Composable
private fun StatisticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
