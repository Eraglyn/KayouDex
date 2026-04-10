package fr.eraglyn.kayoudex.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import fr.eraglyn.kayoudex.data.backup.toExportDto
import fr.eraglyn.kayoudex.data.local.EntryDao
import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyDao
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.FirstPhotoCreatedAtRow
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
import fr.eraglyn.kayoudex.data.local.MineralDao
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.data.preferences.SettingsDataStore
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.domain.MineralCreate
import fr.eraglyn.kayoudex.utils.PhotoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.File
import java.util.Locale

/**
 * Implémentation du Repository pour la gestion des données de l'application.
 *
 * Cette classe orchestre les appels aux DAOs Room, applique les règles métier,
 * et convertit les entités de base de données en modèles métier.
 */
class KayouRepositoryImpl(
    private val context: Context,
    private val familyDao: FamilyDao,
    private val mineralDao: MineralDao,
    private val entryDao: EntryDao,
    private val photoManager: PhotoManager = PhotoManager
) : KayouRepository {

    private val appContext = context.applicationContext
    private val settingsDataStore = SettingsDataStore(appContext)

    override fun observeFamilies(): Flow<List<Family>> =
        familyDao.observeFamilies().map { list -> list.map { it.toDomain() } }

    override fun observeMinerals(): Flow<List<Mineral>> =
        combine(mineralDao.observeMinerals(), familyDao.observeFamilies()) { minerals, families ->
            val familyMap = families.associateBy { it.id }
            minerals.map { mineral ->
                val familyName = familyMap[mineral.familyId]?.name ?: "Inconnue"
                mineral.toDomain(familyName)
            }
        }

    override fun observeMineralsByFamily(familyId: Long): Flow<List<Mineral>> =
        combine(
            mineralDao.observeMineralsByFamily(familyId),
            familyDao.observeFamilies()
        ) { minerals, families ->
            val familyMap = families.associateBy { it.id }
            minerals.map { mineral ->
                val familyName = familyMap[mineral.familyId]?.name ?: "Inconnue"
                mineral.toDomain(familyName)
            }
        }

    override fun observeEntriesByMineral(mineralId: Long): Flow<List<CollectionEntry>> =
        entryDao.observeEntriesByMineral(mineralId).map { list -> list.map { it.toDomain() } }

    override fun observeCollectedMineralCount(): Flow<Int> =
        entryDao.observeCollectedMineralCount()

    override fun observeCollectedMineralIds(): Flow<Set<Long>> =
        entryDao.observeCollectedMineralIds().map { it.toSet() }

    override fun observeFirstPhotoUriByMineralId(): Flow<Map<Long, String?>> =
        entryDao.observeFirstPhotoCreatedAtByMineral().resolveFirstPhotoUris(entryDao)

    override suspend fun getFirstPhotoUriForMineral(mineralId: Long): String? =
        entryDao.getFirstNonNullPhotoUriByMineral(mineralId)

    override suspend fun getMineralById(id: Long): Mineral? {
        val mineral = mineralDao.getById(id) ?: return null
        val familyName = familyDao.observeFamilies()
            .map { families -> families.firstOrNull { it.id == mineral.familyId }?.name ?: "Inconnue" }
            .firstValue()
        return mineral.toDomain(familyName)
    }

    override suspend fun getEntryById(id: Long): CollectionEntry? =
        entryDao.getById(id)?.toDomain()

    override suspend fun addMineral(create: MineralCreate): Long {
        val normalizedMineralName = normalizeName(create.name)
        val normalizedFamilyName = normalizeName(create.familyName)

        require(normalizedMineralName.isNotBlank()) {
            "Le nom du minéral est obligatoire."
        }
        require(normalizedFamilyName.isNotBlank()) {
            "Le nom de la famille est obligatoire."
        }

        val existingFamily = familyDao.getByName(normalizedFamilyName)
        val familyId = existingFamily?.id
            ?: familyDao.insert(FamilyEntity(name = normalizedFamilyName))

        val entity = MineralEntity(
            name = normalizedMineralName,
            familyId = familyId,
            crystalSystem = create.crystalSystem.trim(),
            hardness = create.hardness,
            opticalIndex1 = create.opticalIndex1,
            opticalIndex2 = create.opticalIndex2,
            birefringence = create.birefringence.trim()
        )
        return mineralDao.insert(entity)
    }

    override suspend fun deleteMineral(id: Long) {
        val photoUrisToDelete = entryDao.getEntriesByMineral(id)
            .mapNotNull { it.photoUri }
            .filter { it.isNotBlank() }

        val db = KayouDexDatabase.getDatabase(appContext)
        db.withTransaction {
            entryDao.deleteByMineral(id)
            mineralDao.deleteById(id)
        }

        deletePhotosSafely(photoUrisToDelete)
    }

    override suspend fun deleteAllMinerals() {
        val photoUrisToDelete = entryDao.getAllEntries()
            .mapNotNull { it.photoUri }
            .filter { it.isNotBlank() }

        val db = KayouDexDatabase.getDatabase(appContext)
        db.withTransaction {
            entryDao.deleteAll()
            mineralDao.deleteAll()
        }

        deletePhotosSafely(photoUrisToDelete)
    }

    override suspend fun addEntry(create: CollectionEntryCreate): Long {
        validateEntry(create.cutState, create.cutShape)

        val entity = EntryEntity(
            mineralId = create.mineralId,
            photoUri = create.photoUri.cleanOptionalText(),
            color = create.color.cleanOptionalText(),
            cutState = create.cutState.name,
            cutShape = create.cutShape.cleanOptionalText(),
            provenance = create.provenance.cleanOptionalText(),
            description = create.description.cleanOptionalText(),
            createdAt = System.currentTimeMillis()
        )
        return entryDao.insert(entity)
    }

    override suspend fun updateEntry(entry: CollectionEntry) {
        validateEntry(entry.cutState, entry.cutShape)
        entryDao.update(entry.toEntity())
    }

    override suspend fun deleteEntry(id: Long) {
        val entry = entryDao.getById(id)
        entryDao.deleteById(id)

        entry?.photoUri?.takeIf { it.isNotBlank() }?.let { photoUri ->
            photoManager.deletePhoto(photoUri)
        }
    }

    override suspend fun countEntriesForMineral(mineralId: Long): Int =
        entryDao.countByMineral(mineralId)

    override fun observeEntryCountByMineralId(): Flow<Map<Long, Int>> =
        entryDao.observeEntryCountByMineral()
            .map { rows -> rows.associate { it.mineralId to it.entryCount } }
            .distinctUntilChanged()
            .onStart { emit(emptyMap()) }

    private fun validateEntry(cutState: CutState, cutShape: String?) {
        if (cutState == CutState.CUT && cutShape.isNullOrBlank()) {
            throw IllegalArgumentException("La forme est obligatoire pour une pierre taillée.")
        }
    }

    private fun normalizeName(input: String): String =
        input.trim()
            .replace("\\s+".toRegex(), " ")
            .lowercase(Locale.ROOT)
            .replaceFirstChar { c -> c.titlecase(Locale.ROOT) }

    override suspend fun countFamilies(): Int = familyDao.countAll()

    override suspend fun countMinerals(): Int = mineralDao.countAll()

    override suspend fun countEntries(): Int = entryDao.countAll()

    override suspend fun clearDatabase() {
        val photoUrisToDelete = entryDao.getAllEntries()
            .mapNotNull { it.photoUri }
            .filter { it.isNotBlank() }

        val db = KayouDexDatabase.getDatabase(appContext)
        db.withTransaction {
            entryDao.deleteAll()
            mineralDao.deleteAll()
            familyDao.deleteAll()
        }

        deletePhotosSafely(photoUrisToDelete)
        settingsDataStore.clearDatabaseInitializationFlag()
    }

    override suspend fun resetDatabaseWithDefaults() {
        clearDatabase()
        KayouDexDatabase.loadDefaultData(appContext)
        settingsDataStore.markDatabaseDefaultsInitialized()
    }

    override suspend fun exportBackupToUri(uri: Uri): fr.eraglyn.kayoudex.data.backup.BackupResult {
        return try {
            // Récupérer toutes les données
            val familyEntities = familyDao.observeFamilies().first()
            val mineralEntities = mineralDao.observeMinerals().first()
            val entryEntities = entryDao.getAllEntries()

            // Convertir les familles
            val families = familyEntities.map { it.toDomain() }
            val familyMap = familyEntities.associateBy { it.id }

            // Construire une map des photos par entryId
            val photoUrisByEntryId = entryEntities.associate { entry ->
                entry.id to entry.photoUri
            }

            // Convertir en DTOs d'export
            val familyDtos = families.map { it.toExportDto() }

            val mineralDtos = mineralEntities.map { mineralEntity ->
                val familyExportId = familyMap[mineralEntity.familyId]?.exportId
                    ?: throw IllegalStateException("Famille introuvable pour minéral ${mineralEntity.name}")
                val familyName = familyMap[mineralEntity.familyId]?.name ?: "Inconnue"
                mineralEntity.toDomain(familyName).toExportDto(familyExportId)
            }

            val entryDtos = entryEntities.map { entryEntity ->
                val mineralEntity = mineralEntities.find { it.id == entryEntity.mineralId }
                    ?: throw IllegalStateException("Minéral introuvable pour entrée ${entryEntity.exportId}")
                val mineralExportId = mineralEntity.exportId
                entryEntity.toDomain().toExportDto(
                    mineralExportId,
                    photoFileName = entryEntity.photoUri?.let { File(it).name }
                )
            }

            val settings = fr.eraglyn.kayoudex.data.backup.ExportSettingsDto(
                photoQuality = settingsDataStore.photoQuality.first()
            )

            // Exporter
            val exporter = fr.eraglyn.kayoudex.data.backup.BackupExporter(appContext)
            exporter.exportToZip(uri, familyDtos, mineralDtos, entryDtos, settings, photoUrisByEntryId)
        } catch (e: Exception) {
            fr.eraglyn.kayoudex.data.backup.BackupResult.Failure(
                error = "Erreur lors de l'export : ${e.message}",
                cause = e
            )
        }
    }

    override suspend fun restoreBackupFromUri(uri: Uri): fr.eraglyn.kayoudex.data.backup.BackupResult {
        val importer = fr.eraglyn.kayoudex.data.backup.BackupImporter(appContext)
        return importer.restoreFromZip(uri)
    }

    override suspend fun validateBackupUri(uri: Uri): fr.eraglyn.kayoudex.data.backup.BackupValidationResult {
        return try {
            val tempDir = PhotoManager.createBackupTempDirectory(appContext)
            try {
                val inputStream = appContext.contentResolver.openInputStream(uri)
                    ?: return fr.eraglyn.kayoudex.data.backup.BackupValidationResult.Invalid(
                        listOf("Impossible d'ouvrir le fichier")
                    )

                val entryNames = mutableSetOf<String>()
                inputStream.use { ins ->
                    java.util.zip.ZipInputStream(java.io.BufferedInputStream(ins)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            entryNames.add(entry.name)
                            entry = zis.nextEntry
                        }
                    }
                }

                fr.eraglyn.kayoudex.data.backup.BackupValidator.validateZipStructure(entryNames)
            } finally {
                PhotoManager.deleteDirectoryRecursively(tempDir)
            }
        } catch (e: Exception) {
            fr.eraglyn.kayoudex.data.backup.BackupValidationResult.Invalid(
                listOf("Erreur lors de la validation : ${e.message}")
            )
        }
    }

    /**
     * Supprime une liste de photos de manière sûre.
     * Continue même si une photo ne peut pas être supprimée.
     *
     * @param photoUris Liste des chemins de photos à supprimer
     */
    private fun deletePhotosSafely(photoUris: List<String>) {
        photoUris.distinct().forEach { photoUri ->
            runCatching {
                photoManager.deletePhoto(photoUri)
            }
        }
    }
}

/**
 * Fonction d'extension pour résoudre les URIs des premières photos en batch.
 */
private fun Flow<List<FirstPhotoCreatedAtRow>>.resolveFirstPhotoUris(
    entryDao: EntryDao
): Flow<Map<Long, String?>> = flow {
    collect { rows ->
        val out = LinkedHashMap<Long, String?>(rows.size)
        for (row in rows) {
            out[row.mineralId] =
                entryDao.getPhotoUriByMineralAndCreatedAt(row.mineralId, row.firstCreatedAt)
        }
        emit(out)
    }
}

private suspend fun <T> Flow<T>.firstValue(): T = first()

private fun String?.cleanOptionalText(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }