package fr.eraglyn.kayoudex.data.backup

/**
 * DTO utilisé pour sérialiser/désérialiser les données de sauvegarde.
 *
 * Ces objets permettent une représentation logique et stable des données,
 * indépendante du schéma Room interne.
 */

/**
 * Structure du manifest d'une sauvegarde.
 *
 * Contient les métadonnées nécessaires pour valider et comprendre le contenu du backup.
 */
data class ExportManifestDto(
    // Identifiant du format de sauvegarde
    val formatVersion: Int = CURRENT_FORMAT_VERSION,

    // Version de l'application au moment de l'export
    val appVersion: String,

    // Timestamp ISO-8601 de l'export
    val exportedAt: String,

    // Version du schéma Room au moment de l'export
    // Utile pour tracker les évolutions futures
    val roomSchemaVersion: Int,

    // Comptages pour validation rapide
    val counts: ExportCountsDto,

    // Notes optionnelles (ex : "Manuel sauvegarde avant réinstall")
    val notes: String? = null
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
    }
}

/**
 * Comptages des éléments exportés.
 */
data class ExportCountsDto(
    val familiesCount: Int,
    val mineralsCount: Int,
    val entriesCount: Int,
    val photosCount: Int,
    val photosNotFoundCount: Int = 0
)

/**
 * DTO pour représenter une famille minérale.
 */
data class ExportFamilyDto(
    // Identifiant stable pour le re-matching lors de l'import
    val exportId: String,

    // Nom de la famille
    val name: String
)

/**
 * DTO pour représenter un minéral.
 */
data class ExportMineralDto(
    // Identifiant stable pour le re-matching lors de l'import
    val exportId: String,

    // Nom du minéral
    val name: String,

    // Référence à la famille via son exportId
    val familyExportId: String,

    // Propriétés minéralogiques
    val crystalSystem: String,
    val hardness: Double? = null,
    val opticalIndex1: Double? = null,
    val opticalIndex2: Double? = null,
    val birefringence: String
)

/**
 * DTO pour représenter une entrée de collection (spécimen).
 */
data class ExportEntryDto(
    // Identifiant stable pour le re-matching lors de l'import
    val exportId: String,

    // Référence au minéral via son exportId
    val mineralExportId: String,

    // Nom du fichier photo s'il y en a une (stockée dans photos/ du ZIP)
    val photoFileName: String? = null,

    // Propriétés du spécimen
    val color: String? = null,
    val cutState: String, // "RAW" ou "CUT"
    val cutShape: String? = null,
    val provenance: String? = null,
    val description: String? = null,

    // Timestamp de création original (pour cohérence)
    val createdAt: Long
)

/**
 * DTO pour les paramètres utilisateur à exporter.
 */
data class ExportSettingsDto(
    // Qualité de compression des photos (0-100)
    val photoQuality: Int = 80,

    // Autres paramètres pertinents selon l'évolution future
    val notes: String? = null
)

/**
 * Bundle complet d'export, racine de la structure JSON.
 */
data class ExportBundleDto(
    val manifest: ExportManifestDto,
    val families: List<ExportFamilyDto>,
    val minerals: List<ExportMineralDto>,
    val entries: List<ExportEntryDto>,
    val settings: ExportSettingsDto
)

/**
 * Résultat d'une opération de sauvegarde/restauration.
 */
sealed class BackupResult {
    data class Success(
        val message: String,
        val familiesCount: Int = 0,
        val mineralsCount: Int = 0,
        val entriesCount: Int = 0,
        val photosCount: Int = 0,
        val photosNotFoundCount: Int = 0
    ) : BackupResult()

    data class Failure(
        val error: String,
        val cause: Throwable? = null
    ) : BackupResult()

    data class ValidationError(
        val error: String,
        val details: List<String> = emptyList()
    ) : BackupResult()
}

/**
 * Résultat de validation d'une archive de sauvegarde.
 */
sealed class BackupValidationResult {
    data class Valid(
        val manifest: ExportManifestDto,
        val details: String = ""
    ) : BackupValidationResult()

    data class Invalid(
        val errors: List<String>
    ) : BackupValidationResult()
}
