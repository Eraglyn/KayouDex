package fr.eraglyn.kayoudex.data.backup

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Utilitaire centralisé pour la sérialisation/désérialisation JSON des backups.
 */
object BackupJsonSerializer {

    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    /**
     * Sérialise un bundle d'export en JSON string.
     */
    fun serializeBundle(bundle: ExportBundleDto): String =
        gson.toJson(bundle)

    /**
     * Désérialise un JSON string en bundle d'export.
     *
     * @throws com.google.gson.JsonSyntaxException si le JSON est invalide
     */
    fun deserializeBundle(jsonText: String): ExportBundleDto =
        gson.fromJson(jsonText, ExportBundleDto::class.java)

    /**
     * Sérialise le manifest en JSON string.
     */
    fun serializeManifest(manifest: ExportManifestDto): String =
        gson.toJson(manifest)

    /**
     * Désérialise un JSON string en manifest.
     */
    fun deserializeManifest(jsonText: String): ExportManifestDto =
        gson.fromJson(jsonText, ExportManifestDto::class.java)

    /**
     * Désérialise une liste de familles.
     */
    fun deserializeFamilies(jsonText: String): List<ExportFamilyDto> {
        val array = gson.fromJson(jsonText, Array<ExportFamilyDto>::class.java)
        return array?.toList() ?: emptyList()
    }

    /**
     * Sérialise une liste de familles.
     */
    fun serializeFamilies(families: List<ExportFamilyDto>): String =
        gson.toJson(families)

    /**
     * Désérialise une liste de minéraux.
     */
    fun deserializeMinerals(jsonText: String): List<ExportMineralDto> {
        val array = gson.fromJson(jsonText, Array<ExportMineralDto>::class.java)
        return array?.toList() ?: emptyList()
    }

    /**
     * Sérialise une liste de minéraux.
     */
    fun serializeMinerals(minerals: List<ExportMineralDto>): String =
        gson.toJson(minerals)

    /**
     * Désérialise une liste d'entrées.
     */
    fun deserializeEntries(jsonText: String): List<ExportEntryDto> {
        val array = gson.fromJson(jsonText, Array<ExportEntryDto>::class.java)
        return array?.toList() ?: emptyList()
    }

    /**
     * Sérialise une liste d'entrées.
     */
    fun serializeEntries(entries: List<ExportEntryDto>): String =
        gson.toJson(entries)

    /**
     * Sérialise les paramètres utilisateur.
     */
    fun serializeSettings(settings: ExportSettingsDto): String =
        gson.toJson(settings)

    /**
     * Désérialise les paramètres utilisateur.
     */
    fun deserializeSettings(jsonText: String): ExportSettingsDto =
        gson.fromJson(jsonText, ExportSettingsDto::class.java)

    /**
     * Génère un nom de fichier pour l'export avec timestamp.
     *
     * Format : kayoudex-backup-YYYY-MM-DD.kdx.zip
     */
    fun generateExportFileName(): String {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            .withZone(ZoneId.systemDefault())
        val dateStr = formatter.format(Instant.now())
        return "kayoudex-backup-$dateStr.kdx.zip"
    }

    /**
     * Génère un ISO-8601 timestamp pour le manifest.
     */
    fun getCurrentTimestamp(): String =
        Instant.now().toString()
}
