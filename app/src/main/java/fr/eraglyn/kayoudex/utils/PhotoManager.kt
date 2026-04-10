package fr.eraglyn.kayoudex.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Gestionnaire de photos pour les spécimens de minéraux.
 *
 * Gère le cycle de vie complet des photos : copie depuis la galerie vers le stockage interne,
 * suppression lors de la suppression d'un spécimen, et vérification d'existence.
 *
 * Les photos sont stockées dans le répertoire privé de l'application (`files/mineral_photos/`)
 * et sont automatiquement supprimées lors de la désinstallation.
 *
 * @see copyPhotoToInternalStorage
 * @see deletePhoto
 */
object PhotoManager {

    private const val PHOTOS_DIR = "mineral_photos"

    /**
     * Copie une photo depuis un URI (galerie) vers le stockage interne de l'application.
     *
     * Génère un nom de fichier unique basé sur le timestamp et l'extension de la photo source.
     * Le fichier est copié dans le répertoire `files/mineral_photos/`.
     *
     * @param context Contexte Android pour accéder au stockage
     * @param sourceUri URI source de la photo (typiquement content://)
     * @return Chemin absolu de la photo copiée, ou null en cas d'erreur
     *
     * @throws IOException Si la copie échoue (loggée, ne remonte pas)
     *
     * @sample
     * ```
     * val photoUri = photoPickerResult // content://...
     * val internalPath = PhotoManager.copyPhotoToInternalStorage(context, photoUri)
     * if (internalPath != null) {
     *     // Sauvegarder internalPath dans la DB
     * }
     * ```
     */
    fun copyPhotoToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val photosDir = File(context.filesDir, PHOTOS_DIR).apply {
                if (!exists()) mkdirs()
            }

            // Générer un nom unique pour la photo
            val timestamp = System.currentTimeMillis()
            val extension = getExtensionFromUri(context, sourceUri) ?: "jpg"
            val fileName = "mineral_${timestamp}.${extension}"
            val destinationFile = File(photosDir, fileName)

            // Copier le contenu
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destinationFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            // Retourner le chemin absolu
            destinationFile.absolutePath
        } catch (e: IOException) {
            Log.e("PhotoManager", "Erreur lors de la copie de la photo", e)
            null
        }
    }

    /**
     * Supprime une photo du stockage interne de l'application.
     *
     * Effectue des vérifications de sécurité pour ne supprimer que les photos
     * dans le répertoire `mineral_photos/`.
     *
     * @param photoPath Chemin absolu de la photo à supprimer
     * @return `true` si la photo a été supprimée avec succès, `false` sinon
     *
     * @sample
     * ```
     * val success = PhotoManager.deletePhoto("/data/data/.../mineral_photos/mineral_123.jpg")
     * ```
     */
    fun deletePhoto(photoPath: String?): Boolean {
        if (photoPath.isNullOrBlank()) return false

        return try {
            val file = File(photoPath)
            if (file.exists() && file.absolutePath.contains(PHOTOS_DIR)) {
                file.delete()
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("PhotoManager", "Erreur lors de la suppression de la photo", e)
            false
        }
    }

    /**
     * Détermine l'extension du fichier depuis un URI en analysant le type MIME.
     *
     * @param context Contexte Android pour accéder au ContentResolver
     * @param uri URI de la photo
     * @return Extension du fichier (jpg, png, webp), ou "jpg" par défaut
     */
    private fun getExtensionFromUri(context: Context, uri: Uri): String? {
        return context.contentResolver.getType(uri)?.let { mimeType ->
            when {
                mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }
        }
    }

    /**
     * Crée un répertoire temporaire pour les opérations de backup.
     *
     * @param context Context
     * @return Le répertoire temporaire créé
     */
    fun createBackupTempDirectory(context: Context): File {
        val tempDir = File(context.cacheDir, "backup_${System.currentTimeMillis()}")
        tempDir.mkdirs()
        return tempDir
    }

    /**
     * Supprime récursivement un répertoire.
     *
     * @param dir Répertoire à supprimer
     * @return true si succès, false sinon
     */
    fun deleteDirectoryRecursively(dir: File): Boolean {
        return try {
            if (!dir.exists()) return true
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { child ->
                    deleteDirectoryRecursively(child)
                }
            }
            dir.delete()
        } catch (e: Exception) {
            Log.e("PhotoManager", "Erreur lors de la suppression du répertoire", e)
            false
        }
    }

    /**
     * Copie une photo depuis un File source vers le stockage interne.
     *
     * Utile lors de la restauration depuis une archive.
     *
     * @param context Context
     * @param sourceFile File source
     * @param suggestedFileName Nom suggéré pour le fichier (sinon généré automatiquement)
     * @return Chemin absolu du fichier copié, ou null si l'opération échoue
     */
    fun copyPhotoFromFile(
        context: Context,
        sourceFile: File,
        suggestedFileName: String? = null
    ): String? {
        return try {
            val photosDir = File(context.filesDir, PHOTOS_DIR).apply {
                if (!exists()) mkdirs()
            }
            val fileName = suggestedFileName ?: "mineral_${System.currentTimeMillis()}.jpg"
            val destFile = File(photosDir, fileName)

            // Éviter les collisions de noms
            var uniqueFile = destFile
            var counter = 1
            while (uniqueFile.exists()) {
                val nameWithoutExt = fileName.substringBeforeLast(".")
                val ext = fileName.substringAfterLast(".")
                uniqueFile = File(photosDir, "$nameWithoutExt-$counter.$ext")
                counter++
            }

            sourceFile.copyTo(uniqueFile, overwrite = true)
            uniqueFile.absolutePath
        } catch (e: Exception) {
            Log.e("PhotoManager", "Erreur lors de la copie de photo depuis fichier", e)
            null
        }
    }

    /**
     * Retourne le répertoire interne où sont stockées les photos.
     *
     * @param context Context
     * @return Le répertoire des photos
     */
    fun getPhotosDirectory(context: Context): File {
        return File(context.filesDir, PHOTOS_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    /**
     * Liste tous les fichiers photos du stockage interne.
     *
     * @param context Context
     * @return Liste des fichiers (noms uniquement)
     */
    fun listPhotoFiles(context: Context): List<String> {
        val photosDir = getPhotosDirectory(context)
        return photosDir.listFiles()?.map { it.name } ?: emptyList()
    }
}
