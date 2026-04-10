package fr.eraglyn.kayoudex.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.KayouRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel pour l'écran des paramètres de l'application.
 *
 * Gère les préférences utilisateur, les statistiques de la collection,
 * et les opérations de maintenance (réinitialisation de la base).
 *
 * ## Responsabilités
 * - Exposer les préférences de l'application (qualité photo)
 * - Calculer les statistiques de la collection
 * - Gérer la réinitialisation de la base de données
 * - Fournir les informations de l'application (version, crédits)
 *
 * ## Architecture
 * Fait partie de la couche PRESENTATION (MVVM)
 * - Dépend de : [KayouRepository], [SettingsDataStore]
 * - Utilisé par : [SettingsScreen]
 *
 * ## Pipeline
 * SettingsScreen → SettingsViewModel → Repository/DataStore → Database
 *
 * @property repository Repository pour accéder aux données
 * @property settingsDataStore DataStore pour les préférences
 * @property context Contexte Android pour accéder au système de fichiers
 *
 * @see SettingsScreen
 * @see SettingsDataStore
 * @see KayouRepository
 */
class SettingsViewModel(
    private val repository: KayouRepository,
    private val settingsDataStore: SettingsDataStore,
    context: Context
) : ViewModel() {

    private val applicationContext = context.applicationContext
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
        loadStatistics()
    }

    /**
     * Charge les préférences de l'application.
     */
    private fun loadSettings() {
        viewModelScope.launch {
            settingsDataStore.photoQuality.collect { quality ->
                _uiState.value = _uiState.value.copy(photoQuality = quality)
            }
        }
    }

    /**
     * Charge les statistiques de la collection.
     */
    private fun loadStatistics() {
        viewModelScope.launch {
            val familyCount = repository.countFamilies()
            val mineralCount = repository.countMinerals()
            val entryCount = repository.countEntries()
            val storageUsed = calculateStorageUsed()

            _uiState.value = _uiState.value.copy(
                totalFamilies = familyCount,
                totalMinerals = mineralCount,
                totalEntries = entryCount,
                storageUsedMB = storageUsed
            )
        }
    }

    /**
     * Calcule l'espace disque utilisé par les photos (en MB).
     */
    private fun calculateStorageUsed(): Long {
        val photosDir = File(applicationContext.filesDir, "mineral_photos")
        if (!photosDir.exists()) return 0

        val totalBytes = photosDir.walkTopDown()
            .filter { it.isFile }
            .sumOf { it.length() }

        return totalBytes / (1024 * 1024) // Convertir en MB
    }

    /**
     * Change la qualité de compression des photos.
     *
     * @param quality Nouvelle qualité (LOW, MEDIUM, HIGH)
     */
    fun setPhotoQuality(quality: PhotoQuality) {
        viewModelScope.launch {
            val qualityValue = when (quality) {
                PhotoQuality.LOW -> SettingsDataStore.QUALITY_LOW
                PhotoQuality.MEDIUM -> SettingsDataStore.QUALITY_MEDIUM
                PhotoQuality.HIGH -> SettingsDataStore.QUALITY_HIGH
            }
            settingsDataStore.setPhotoQuality(qualityValue)
        }
    }

    /**
     * Vide complètement la base de données.
     *
     * ATTENTION : Supprime toutes les données de manière irréversible.
     */
    fun clearDatabase() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearing = true)
            try {
                repository.clearDatabase()
                loadStatistics() // Recharger les stats après vidage
            } finally {
                _uiState.value = _uiState.value.copy(
                    isClearing = false,
                    showClearConfirmation = false
                )
            }
        }
    }

    /**
     * Réinitialise la base de données avec les données par défaut.
     *
     * ATTENTION : Supprime toutes les données et recharge le fichier JSON par défaut.
     */
    fun resetDatabaseWithDefaults() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isResetting = true)
            try {
                repository.resetDatabaseWithDefaults()
                loadStatistics() // Recharger les stats après reset
            } finally {
                _uiState.value = _uiState.value.copy(
                    isResetting = false,
                    showResetConfirmation = false
                )
            }
        }
    }

    /**
     * Affiche la boîte de dialogue de confirmation de vidage.
     */
    fun showClearConfirmation() {
        _uiState.value = _uiState.value.copy(showClearConfirmation = true)
    }

    /**
     * Cache la boîte de dialogue de confirmation de vidage.
     */
    fun hideClearConfirmation() {
        _uiState.value = _uiState.value.copy(showClearConfirmation = false)
    }

    /**
     * Affiche la boîte de dialogue de confirmation de réinitialisation.
     */
    fun showResetConfirmation() {
        _uiState.value = _uiState.value.copy(showResetConfirmation = true)
    }

    /**
     * Cache la boîte de dialogue de confirmation de réinitialisation.
     */
    fun hideResetConfirmation() {
        _uiState.value = _uiState.value.copy(showResetConfirmation = false)
    }

    /**
     * Met à jour le message de statut du backup.
     *
     * @param message Message à afficher
     * @param success true si l'opération a réussi, false sinon
     */
    fun updateBackupMessage(message: String, success: Boolean) {
        _uiState.value = _uiState.value.copy(
            backupMessage = message,
            isBackupSuccess = success,
            isExportingBackup = false,
            isRestoringBackup = false
        )
    }

    /**
     * Effectue l'export du backup vers l'Uri spécifié.
     *
     * @param uri Uri de destination du fichier ZIP
     */
    fun performExportBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isExportingBackup = true)
                val result = repository.exportBackupToUri(uri)

                val message = when (result) {
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.Success -> {
                        "Export réussi : ${result.familiesCount} familles, " +
                                "${result.mineralsCount} minéraux, " +
                                "${result.entriesCount} entrées, " +
                                "${result.photosCount} photos"
                    }
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.Failure -> {
                        "Erreur lors de l'export : ${result.error}"
                    }
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.ValidationError -> {
                        "Erreur de validation : ${result.error}"
                    }
                }

                _uiState.value = _uiState.value.copy(
                    isExportingBackup = false,
                    backupMessage = message,
                    isBackupSuccess = result is fr.eraglyn.kayoudex.data.backup.BackupResult.Success
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isExportingBackup = false,
                    backupMessage = "Erreur : ${e.message}",
                    isBackupSuccess = false
                )
            }
        }
    }

    /**
     * Effectue la restauration du backup depuis l'Uri spécifié.
     *
     * @param uri Uri du fichier ZIP à restaurer
     */
    fun performRestoreBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isRestoringBackup = true)
                val result = repository.restoreBackupFromUri(uri)

                val message = when (result) {
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.Success -> {
                        "Restauration réussie : ${result.familiesCount} familles, " +
                                "${result.mineralsCount} minéraux, " +
                                "${result.entriesCount} entrées, " +
                                "${result.photosCount} photos"
                    }
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.Failure -> {
                        "Erreur lors de la restauration : ${result.error}"
                    }
                    is fr.eraglyn.kayoudex.data.backup.BackupResult.ValidationError -> {
                        "Erreur de validation : ${result.error}\n" +
                                result.details.joinToString("\n")
                    }
                }

                _uiState.value = _uiState.value.copy(
                    isRestoringBackup = false,
                    backupMessage = message,
                    isBackupSuccess = result is fr.eraglyn.kayoudex.data.backup.BackupResult.Success
                )

                // Recharger les statistiques si la restauration a réussi
                if (result is fr.eraglyn.kayoudex.data.backup.BackupResult.Success) {
                    loadStatistics()
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isRestoringBackup = false,
                    backupMessage = "Erreur : ${e.message}",
                    isBackupSuccess = false
                )
            }
        }
    }
}

/**
 * État de l'UI pour l'écran des paramètres.
 *
 * @property photoQuality Qualité de compression actuelle des photos
 * @property totalFamilies Nombre total de familles dans le référentiel
 * @property totalMinerals Nombre total de minéraux dans le référentiel
 * @property totalEntries Nombre total de spécimens dans la collection
 * @property storageUsedMB Espace disque utilisé par les photos (en MB)
 * @property isClearing Indique si un vidage de la base est en cours
 * @property isResetting Indique si une réinitialisation est en cours
 * @property showClearConfirmation Affiche la boîte de dialogue de confirmation de vidage
 * @property showResetConfirmation Affiche la boîte de dialogue de confirmation de réinitialisation
 * @property isExportingBackup Indique si un export de backup est en cours
 * @property isRestoringBackup Indique si une restauration de backup est en cours
 * @property backupMessage Message de statut pour les opérations de backup/restore
 * @property isBackupSuccess true si le dernier backup/restore a réussi, false sinon
 */
data class SettingsUiState(
    val photoQuality: Int = SettingsDataStore.QUALITY_DEFAULT,
    val totalFamilies: Int = 0,
    val totalMinerals: Int = 0,
    val totalEntries: Int = 0,
    val storageUsedMB: Long = 0,
    val isClearing: Boolean = false,
    val isResetting: Boolean = false,
    val showClearConfirmation: Boolean = false,
    val showResetConfirmation: Boolean = false,
    val isExportingBackup: Boolean = false,
    val isRestoringBackup: Boolean = false,
    val backupMessage: String = "",
    val isBackupSuccess: Boolean = false
)

/**
 * Enumération des niveaux de qualité de compression des photos.
 */
enum class PhotoQuality {
    LOW, MEDIUM, HIGH
}
