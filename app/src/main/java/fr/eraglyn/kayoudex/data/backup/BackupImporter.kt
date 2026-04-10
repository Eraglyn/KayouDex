package fr.eraglyn.kayoudex.data.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.utils.PhotoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

/**
 * Importeur pour la restauration des données de sauvegarde de KayouDex.
 *
 * Responsabilités :
 * - Lire le ZIP via le Storage Access Framework
 * - Valider complètement le contenu avant toute modification
 * - Restaurer les photos dans un répertoire temporaire d'abord
 * - Restaurer les données en transaction Room
 * - Gérer les erreurs et le rollback
 *
 * Stratégie de sécurité :
 * - Aucune donnée locale n'est supprimée avant validation complète
 * - Les photos sont copiées dans un dossier temporaire avant l'insertion en DB
 * - Toute erreur pendant la restauration annule la transaction
 * - Les données existantes sont préservées si la restauration échoue
 */
class BackupImporter(
    private val context: Context
) {

    private val appContext = context.applicationContext
    private val settingsDataStore = SettingsDataStore(appContext)

    /**
     * Restaure une sauvegarde depuis un Uri de fichier ZIP.
     *
     * Workflow complet :
     * 1. Créer un répertoire temporaire
     * 2. Lire le ZIP en mémoire
     * 3. Valider complètement la structure et cohérence
     * 4. Extraire les photos dans le répertoire temporaire
     * 5. Si validation OK :
     *    a. Vider les tables existantes dans le bon ordre
     *    b. Restaurer les familles
     *    c. Restaurer les minéraux
     *    d. Restaurer les entrées avec re-résolution des IDs
     *    e. Copier les photos du répertoire temporaire vers le stockage interne
     *    f. Mettre à jour les paramètres
     * 6. Si erreur : rollback, nettoyer le dossier temporaire et préserver l'état précédent
     *
     * @param uri Uri du fichier ZIP à restaurer (obtenu via ACTION_OPEN_DOCUMENT)
     * @return BackupResult
     */
    suspend fun restoreFromZip(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        var tempDir: File? = null
        return@withContext try {
            Log.d(TAG, "Démarrage de la restauration depuis $uri")

            // Créer un répertoire temporaire pour les opérations
            tempDir = PhotoManager.createBackupTempDirectory(appContext)
            Log.d(TAG, "Répertoire temporaire créé : ${tempDir.absolutePath}")

            // Étape 1 : Lire et parser le ZIP en mémoire
            val (zipEntries, bundleData, photoFiles) = readZipContent(uri, tempDir)

            // Étape 2 : Valider la structure du ZIP
            val structureValidation = BackupValidator.validateZipStructure(zipEntries.keys)
            if (structureValidation is BackupValidationResult.Invalid) {
                Log.w(TAG, "Structure ZIP invalide")
                return@withContext BackupResult.ValidationError(
                    error = "Archive invalide",
                    details = structureValidation.errors
                )
            }

            // Étape 3 : Parser les JSON
            val manifest = BackupJsonSerializer.deserializeManifest(bundleData["manifest.json"]!!)
            val families = BackupJsonSerializer.deserializeFamilies(bundleData["data/families.json"]!!)
            val minerals = BackupJsonSerializer.deserializeMinerals(bundleData["data/minerals.json"]!!)
            val entries = BackupJsonSerializer.deserializeEntries(bundleData["data/entries.json"]!!)
            val settings = BackupJsonSerializer.deserializeSettings(bundleData["data/settings.json"]!!)

            // Construire le bundle pour validation
            val bundle = ExportBundleDto(
                manifest = manifest,
                families = families,
                minerals = minerals,
                entries = entries,
                settings = settings
            )

            // Étape 4 : Valider la cohérence du bundle
            val bundleValidation = BackupValidator.validateBundle(bundle)
            if (bundleValidation is BackupValidationResult.Invalid) {
                Log.w(TAG, "Bundle invalide")
                return@withContext BackupResult.ValidationError(
                    error = "Données de sauvegarde incohérentes",
                    details = bundleValidation.errors
                )
            }

            // Valider les photos référencées
            val availablePhotos = photoFiles.keys
            val (photosFound, photosMissing) = BackupValidator.validatePhotosReferences(entries, availablePhotos)
            if (photosMissing.isNotEmpty()) {
                Log.w(TAG, "Photos manquantes : ${photosMissing.size}")
            }

            Log.d(TAG, "Validation réussie. Restauration en cours...")

            // Étape 5 : Restaurer en transaction
            val database = KayouDexDatabase.getDatabase(appContext)
            val familyDao = database.familyDao()
            val mineralDao = database.mineralDao()
            val entryDao = database.entryDao()

            var restoredFamilies = 0
            var restoredMinerals = 0
            var restoredEntries = 0
            var photosRestored = 0

            // Créer les maps des IDs avant la transaction
            val familyExportIdToRoomId = mutableMapOf<String, Long>()
            val mineralExportIdToRoomId = mutableMapOf<String, Long>()
            val entryExportIdToRoomId = mutableMapOf<String, Long>()

            database.withTransaction {
                // Vider les tables existantes dans le bon ordre (respect des clés étrangères)
                entryDao.deleteAll()
                mineralDao.deleteAll()
                familyDao.deleteAll()


                // Restaurer les familles
                for (familyDto in families) {
                    val familyEntity = FamilyEntity(
                        exportId = familyDto.exportId,
                        name = familyDto.name
                    )
                    val roomId = familyDao.insert(familyEntity)
                    familyExportIdToRoomId[familyDto.exportId] = roomId
                    restoredFamilies++
                }

                // Restaurer les minéraux
                for (mineralDto in minerals) {
                    val familyRoomId = familyExportIdToRoomId[mineralDto.familyExportId]
                        ?: throw IllegalStateException(
                            "Famille manquante pour minéral ${mineralDto.name}"
                        )

                    val mineralEntity = MineralEntity(
                        exportId = mineralDto.exportId,
                        name = mineralDto.name,
                        familyId = familyRoomId,
                        crystalSystem = mineralDto.crystalSystem,
                        hardness = mineralDto.hardness,
                        opticalIndex1 = mineralDto.opticalIndex1,
                        opticalIndex2 = mineralDto.opticalIndex2,
                        birefringence = mineralDto.birefringence
                    )
                    val roomId = mineralDao.insert(mineralEntity)
                    mineralExportIdToRoomId[mineralDto.exportId] = roomId
                    restoredMinerals++
                }

                // Restaurer les entrées (données métier uniquement, photos seront copiées après)
                for (entryDto in entries) {
                    val mineralRoomId = mineralExportIdToRoomId[entryDto.mineralExportId]
                        ?: throw IllegalStateException(
                            "Minéral manquant pour entrée ${entryDto.exportId}"
                        )

                    val entryEntity = EntryEntity(
                        exportId = entryDto.exportId,
                        mineralId = mineralRoomId,
                        photoUri = null, // À remplir après copie des photos
                        color = entryDto.color,
                        cutState = entryDto.cutState,
                        cutShape = entryDto.cutShape,
                        provenance = entryDto.provenance,
                        description = entryDto.description,
                        createdAt = entryDto.createdAt
                    )
                    val roomId = entryDao.insert(entryEntity)
                    entryExportIdToRoomId[entryDto.exportId] = roomId
                    restoredEntries++
                }
            }

            // Étape 6 : Copier les photos depuis le répertoire temporaire
            for ((photoFileName, photoFile) in photoFiles) {
                try {
                    val internalPath = PhotoManager.copyPhotoFromFile(
                        appContext,
                        photoFile,
                        photoFileName
                    )

                    if (internalPath != null) {
                        // Trouver l'entrée correspondante et mettre à jour la photoUri
                        val entryWithThisPhoto = entries.find { it.photoFileName == photoFileName }
                        if (entryWithThisPhoto != null) {
                            val entryRoomId = entryExportIdToRoomId[entryWithThisPhoto.exportId]
                            if (entryRoomId != null) {
                                val entry = entryDao.getById(entryRoomId)
                                if (entry != null) {
                                    entryDao.update(entry.copy(photoUri = internalPath))
                                    photosRestored++
                                    Log.d(TAG, "Photo restaurée : $photoFileName -> $internalPath")
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Erreur lors de la copie de la photo $photoFileName", e)
                }
            }

            // Étape 7 : Mettre à jour les paramètres
            settingsDataStore.setPhotoQuality(settings.photoQuality)
            settingsDataStore.markDatabaseDefaultsInitialized()

            Log.d(
                TAG,
                "Restauration réussie : " +
                        "$restoredFamilies familles, " +
                        "$restoredMinerals minéraux, " +
                        "$restoredEntries entrées, " +
                        "$photosRestored photos"
            )

            BackupResult.Success(
                message = "Restauration réussie",
                familiesCount = restoredFamilies,
                mineralsCount = restoredMinerals,
                entriesCount = restoredEntries,
                photosCount = photosRestored
            )
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors de la restauration", e)
            BackupResult.Failure(
                error = "Erreur lors de la restauration : ${e.message}",
                cause = e
            )
        } finally {
            // Nettoyer le répertoire temporaire
            if (tempDir != null && tempDir.exists()) {
                PhotoManager.deleteDirectoryRecursively(tempDir)
                Log.d(TAG, "Répertoire temporaire supprimé")
            }
        }
    }

    /**
     * Lit le contenu du ZIP en mémoire et extrait les photos dans un répertoire temporaire.
     *
     * @param uri Uri du ZIP
     * @param tempDir Répertoire temporaire pour les photos
     * @return Triple de (entryNames, contenuParEntryName, photosExtraites)
     */
    private suspend fun readZipContent(
        uri: Uri,
        tempDir: File
    ): Triple<Map<String, Long>, Map<String, String>, Map<String, File>> = withContext(Dispatchers.IO) {
        val entryNames = mutableMapOf<String, Long>()
        val contents = mutableMapOf<String, String>()
        val photoFiles = mutableMapOf<String, File>()

        val inputStream = appContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Impossible d'ouvrir l'InputStream pour $uri")

        inputStream.use { ins ->
            ZipInputStream(BufferedInputStream(ins)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    entryNames[entry.name] = entry.size
                    when {
                        entry.isDirectory -> {
                            // Ignorer les répertoires
                        }
                        entry.name.startsWith("photos/") -> {
                            // Extraire les photos dans le répertoire temporaire
                            val fileName = entry.name.substringAfterLast("/")
                            val photoFile = File(tempDir, fileName)
                            zis.copyTo(photoFile.outputStream())
                            photoFiles[fileName] = photoFile
                            Log.d(TAG, "Photo extraite : $fileName")
                        }
                        else -> {
                            // Parser les JSON
                            val reader = InputStreamReader(zis, Charsets.UTF_8)
                            contents[entry.name] = reader.readText()
                        }
                    }
                    entry = zis.nextEntry
                }
            }
        }

        Triple(entryNames, contents, photoFiles)
    }

    companion object {
        private const val TAG = "BackupImporter"
    }
}
