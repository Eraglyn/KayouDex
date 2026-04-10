package fr.eraglyn.kayoudex.data.backup

import android.util.Log

/**
 * Validateur pour les archives de sauvegarde.
 *
 * Responsabilités :
 * - Vérifier la présence et la cohérence des fichiers JSON
 * - Valider le format et la version du manifest
 * - Vérifier l'intégrité des relations entre objets
 * - Valider les comptes et les références croisées
 */
object BackupValidator {

    private const val TAG = "BackupValidator"

    /**
     * Valide un manifest d'export.
     *
     * Vérifie :
     * - la version du format
     * - la présence de métadonnées obligatoires
     *
     * @return BackupValidationResult.Valid si OK, Invalid sinon
     */
    fun validateManifest(manifest: ExportManifestDto): BackupValidationResult {
        val errors = mutableListOf<String>()

        // Vérifier la version du format
        if (manifest.formatVersion != ExportManifestDto.CURRENT_FORMAT_VERSION) {
            errors.add(
                "Format version incompatible : " +
                        "expected ${ExportManifestDto.CURRENT_FORMAT_VERSION}, " +
                        "got ${manifest.formatVersion}"
            )
        }

        // Vérifier les métadonnées obligatoires
        if (manifest.appVersion.isBlank()) {
            errors.add("appVersion est obligatoire")
        }

        if (manifest.exportedAt.isBlank()) {
            errors.add("exportedAt est obligatoire")
        }

        if (manifest.roomSchemaVersion <= 0) {
            errors.add("roomSchemaVersion doit être positif")
        }

        // Vérifier les comptes
        if (manifest.counts.familiesCount < 0 || manifest.counts.mineralsCount < 0 ||
            manifest.counts.entriesCount < 0 || manifest.counts.photosCount < 0
        ) {
            errors.add("Les comptes ne peuvent pas être négatifs")
        }

        return if (errors.isEmpty()) {
            BackupValidationResult.Valid(manifest)
        } else {
            BackupValidationResult.Invalid(errors)
        }
    }

    /**
     * Valide la cohérence d'un bundle d'export complet.
     *
     * Vérifie :
     * - le manifest
     * - l'existence des familles référencées par les minéraux
     * - l'existence des minéraux référencés par les entrées
     * - la cohérence des comptes
     *
     * @return BackupValidationResult.Valid si OK, Invalid sinon
     */
    fun validateBundle(bundle: ExportBundleDto): BackupValidationResult {
        val errors = mutableListOf<String>()

        // Valider le manifest
        when (val manifestResult = validateManifest(bundle.manifest)) {
            is BackupValidationResult.Invalid -> return manifestResult
            is BackupValidationResult.Valid -> {
                Log.d(TAG, "Manifest validé")
            }
        }

        // Vérifier les comptes
        if (bundle.families.size != bundle.manifest.counts.familiesCount) {
            errors.add(
                "Mismatch familles : manifest dit ${bundle.manifest.counts.familiesCount}, " +
                        "mais ${bundle.families.size} trouvées"
            )
        }

        if (bundle.minerals.size != bundle.manifest.counts.mineralsCount) {
            errors.add(
                "Mismatch minéraux : manifest dit ${bundle.manifest.counts.mineralsCount}, " +
                        "mais ${bundle.minerals.size} trouvés"
            )
        }

        if (bundle.entries.size != bundle.manifest.counts.entriesCount) {
            errors.add(
                "Mismatch entrées : manifest dit ${bundle.manifest.counts.entriesCount}, " +
                        "mais ${bundle.entries.size} trouvées"
            )
        }

        // Construire un index des IDs stables
        val familyIds = bundle.families.map { it.exportId }.toSet()
        val mineralIds = bundle.minerals.map { it.exportId }.toSet()

        // Vérifier que chaque minéral référence une famille existante
        for (mineral in bundle.minerals) {
            if (mineral.familyExportId !in familyIds) {
                errors.add(
                    "Minéral '${mineral.name}' référence une famille inexistante : " +
                            "${mineral.familyExportId}"
                )
            }
        }

        // Vérifier que chaque entrée référence un minéral existant
        for (entry in bundle.entries) {
            if (entry.mineralExportId !in mineralIds) {
                errors.add(
                    "Entrée ${entry.exportId} référence un minéral inexistant : " +
                            "${entry.mineralExportId}"
                )
            }
        }

        // Vérifier les noms uniques des familles
        val familyNames = bundle.families.map { it.name }
        val duplicateFamilies = familyNames.groupingBy { it }
            .eachCount()
            .filter { it.value > 1 }
            .keys
        if (duplicateFamilies.isNotEmpty()) {
            errors.add(
                "Familles en doublon : $duplicateFamilies"
            )
        }

        // Vérifier les noms uniques des minéraux par famille
        val mineralsByFamily = bundle.minerals.groupBy { it.familyExportId }
        for ((familyId, mineralsInFamily) in mineralsByFamily) {
            val mineralNames = mineralsInFamily.map { it.name }
            val duplicates = mineralNames.groupingBy { it }
                .eachCount()
                .filter { it.value > 1 }
                .keys
            if (duplicates.isNotEmpty()) {
                errors.add(
                    "Minéraux en doublon dans la famille $familyId : $duplicates"
                )
            }
        }

        return if (errors.isEmpty()) {
            Log.d(TAG, "Bundle validé avec succès")
            BackupValidationResult.Valid(bundle.manifest)
        } else {
            BackupValidationResult.Invalid(errors)
        }
    }

    /**
     * Valide une structure de ZIP minimale (sans ouvrir ni parser les JSON).
     *
     * Vérifie la présence des fichiers obligatoires.
     *
     * @param entryNames Noms des fichiers trouvés dans le ZIP
     * @return BackupValidationResult.Valid si OK, Invalid sinon
     */
    fun validateZipStructure(entryNames: Set<String>): BackupValidationResult {
        val errors = mutableListOf<String>()

        // Fichiers obligatoires
        val required = setOf(
            "manifest.json",
            "data/families.json",
            "data/minerals.json",
            "data/entries.json",
            "data/settings.json"
        )

        for (requiredFile in required) {
            if (requiredFile !in entryNames) {
                errors.add("Fichier obligatoire manquant : $requiredFile")
            }
        }

        return if (errors.isEmpty()) {
            BackupValidationResult.Valid(ExportManifestDto(appVersion = "", exportedAt = "", roomSchemaVersion = 0, counts = ExportCountsDto(0, 0, 0, 0)))
        } else {
            BackupValidationResult.Invalid(errors)
        }
    }

    /**
     * Valide la liste des photos référencées par les entrées.
     *
     * @param entries Liste des entrées d'export
     * @param availablePhotos Ensemble des noms de fichiers photo disponibles
     * @return Paire de (photos trouvées, photos manquantes)
     */
    fun validatePhotosReferences(
        entries: List<ExportEntryDto>,
        availablePhotos: Set<String>
    ): Pair<Int, List<String>> {
        val referencedPhotos = entries.mapNotNull { it.photoFileName }.toSet()
        val missingPhotos = referencedPhotos.filter { it !in availablePhotos }

        return Pair(referencedPhotos.size - missingPhotos.size, missingPhotos)
    }
}
