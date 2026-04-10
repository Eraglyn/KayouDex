package fr.eraglyn.kayoudex.data.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import fr.eraglyn.kayoudex.utils.PhotoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStreamWriter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exporteur pour la sauvegarde des données de KayouDex.
 *
 * Responsabilités :
 * - Récupérer les données métier (familles, minéraux, entrées)
 * - Sérialiser en JSON
 * - Inclure les photos dans l'archive
 * - Empaqueter dans un ZIP via le Storage Access Framework
 * - Générer un manifest avec métadonnées
 */
class BackupExporter(
    private val context: Context
) {

    private val appContext = context.applicationContext

    /**
     * Export complet des données en JSON + photos dans un ZIP.
     *
     * Workflow :
     * 1. Récupérer toutes les données métier
     * 2. Générer les DTO d'export
     * 3. Sérialiser en JSON
     * 4. Copier les photos référencées
     * 5. Écrire tout dans le ZIP via Uri
     *
     * @param uri Uri du fichier ZIP à créer (obtenu via ACTION_CREATE_DOCUMENT)
     * @param families Données des familles
     * @param minerals Données des minéraux
     * @param entries Données des entrées
     * @param settings Données utilisateur
     * @param photoUrisByEntryId Map (entryId → photoUri) des photos réelles
     * @return BackupResult
     */
    suspend fun exportToZip(
        uri: Uri,
        families: List<ExportFamilyDto>,
        minerals: List<ExportMineralDto>,
        entries: List<ExportEntryDto>,
        settings: ExportSettingsDto,
        photoUrisByEntryId: Map<Long, String?> = emptyMap()
    ): BackupResult = withContext(Dispatchers.IO) {
        return@withContext try {
            Log.d(TAG, "Démarrage de l'export vers $uri")

            // Créer le manifest
            val photosExported = mutableListOf<String>()
            val photosMissing = mutableListOf<String>()

            val manifest = ExportManifestDto(
                formatVersion = ExportManifestDto.CURRENT_FORMAT_VERSION,
                appVersion = getAppVersion(),
                exportedAt = BackupJsonSerializer.getCurrentTimestamp(),
                roomSchemaVersion = ROOM_SCHEMA_VERSION,
                counts = ExportCountsDto(
                    familiesCount = families.size,
                    mineralsCount = minerals.size,
                    entriesCount = entries.size,
                    photosCount = 0, // Sera rempli après comptage
                    photosNotFoundCount = 0
                )
            )

            // Ouvrir l'OutputStream du Uri
            val outputStream = appContext.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Impossible d'ouvrir l'OutputStream pour $uri")

            outputStream.use { os ->
                ZipOutputStream(BufferedOutputStream(os)).use { zos ->
                    // 1. Écrire les JSON dans data/
                    writeZipEntry(zos, "data/families.json", BackupJsonSerializer.serializeFamilies(families))
                    writeZipEntry(zos, "data/minerals.json", BackupJsonSerializer.serializeMinerals(minerals))
                    writeZipEntry(zos, "data/entries.json", BackupJsonSerializer.serializeEntries(entries))
                    writeZipEntry(zos, "data/settings.json", BackupJsonSerializer.serializeSettings(settings))

                    // 2. Copier les photos référencées par les entrées
                    for ((entryId, photoUri) in photoUrisByEntryId) {
                        if (photoUri.isNullOrBlank()) continue

                        try {
                            val photoFile = File(photoUri)
                            if (photoFile.exists()) {
                                val fileName = photoFile.name
                                writePhotoToZip(zos, photoFile, fileName)
                                photosExported.add(fileName)
                                Log.d(TAG, "Photo ajoutée : $fileName")
                            } else {
                                photosMissing.add(photoUri)
                                Log.w(TAG, "Photo manquante : $photoUri")
                            }
                        } catch (e: Exception) {
                            photosMissing.add(photoUri)
                            Log.w(TAG, "Erreur lors de l'ajout de photo : $photoUri", e)
                        }
                    }

                    // 3. Écrire le manifest (en dernier)
                    val finalManifest = manifest.copy(
                        counts = manifest.counts.copy(
                            photosCount = photosExported.size,
                            photosNotFoundCount = photosMissing.size
                        )
                    )
                    writeZipEntry(zos, "manifest.json", BackupJsonSerializer.serializeManifest(finalManifest))

                    zos.flush()
                }
            }

            Log.d(
                TAG,
                "Export réussi : " +
                        "${families.size} familles, " +
                        "${minerals.size} minéraux, " +
                        "${entries.size} entrées, " +
                        "${photosExported.size} photos, " +
                        "${photosMissing.size} photos manquantes"
            )

            BackupResult.Success(
                message = "Export réussi",
                familiesCount = families.size,
                mineralsCount = minerals.size,
                entriesCount = entries.size,
                photosCount = photosExported.size,
                photosNotFoundCount = photosMissing.size
            )
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors de l'export", e)
            BackupResult.Failure(
                error = "Erreur lors de l'export : ${e.message}",
                cause = e
            )
        }
    }

    /**
     * Écrit une entrée JSON dans le ZIP.
     */
    private fun writeZipEntry(
        zos: ZipOutputStream,
        entryName: String,
        content: String
    ) {
        val entry = ZipEntry(entryName)
        zos.putNextEntry(entry)

        val writer = OutputStreamWriter(zos, Charsets.UTF_8)
        writer.write(content)
        writer.flush()

        zos.closeEntry()
    }

    /**
     * Écrit une photo dans le ZIP sous le chemin photos/<fileName>.
     */
    private fun writePhotoToZip(
        zos: ZipOutputStream,
        photoFile: File,
        fileName: String
    ) {
        val entry = ZipEntry("photos/$fileName")
        entry.size = photoFile.length()
        zos.putNextEntry(entry)

        photoFile.inputStream().use { input ->
            input.copyTo(zos)
        }

        zos.closeEntry()
    }

    /**
     * Retourne la version de l'application.
     */
    private fun getAppVersion(): String {
        return try {
            val packageInfo = appContext.packageManager.getPackageInfo(appContext.packageName, 0)
            packageInfo.versionName ?: "unknown"
        } catch (e: Exception) {
            "unknown"
        }
    }

    companion object {
        private const val TAG = "BackupExporter"

        // À mettre à jour si le schéma Room change
        private const val ROOM_SCHEMA_VERSION = 5
    }
}
