package fr.eraglyn.kayoudex.data.backup

import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.Mineral

/**
 * Convertisseurs entre les modèles Domain et les DTOs d'export.
 *
 * Ces fonctions permettent de convertir les modèles métier en DTO sérialisables
 * pour la sauvegarde, et inversement.
 */

/**
 * Convertit une Family domain en DTO d'export.
 */
fun Family.toExportDto(): ExportFamilyDto = ExportFamilyDto(
    exportId = exportId,
    name = name
)

/**
 * Convertit un Mineral domain en DTO d'export.
 *
 * @param familyExportId ExportId de la famille correspondante
 */
fun Mineral.toExportDto(familyExportId: String): ExportMineralDto = ExportMineralDto(
    exportId = exportId,
    name = name,
    familyExportId = familyExportId,
    crystalSystem = crystalSystem,
    hardness = hardness,
    opticalIndex1 = opticalIndex1,
    opticalIndex2 = opticalIndex2,
    birefringence = birefringence
)

/**
 * Convertit une CollectionEntry domain en DTO d'export.
 *
 * @param mineralExportId ExportId du minéral correspondant
 * @param photoFileName Nom du fichier photo dans le ZIP (ou null)
 */
fun CollectionEntry.toExportDto(
    mineralExportId: String,
    photoFileName: String? = null
): ExportEntryDto = ExportEntryDto(
    exportId = exportId,
    mineralExportId = mineralExportId,
    photoFileName = photoFileName,
    color = color,
    cutState = cutState.name,
    cutShape = cutShape,
    provenance = provenance,
    description = description,
    createdAt = createdAt
)
