package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryDao
import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyDao
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.FirstPhotoCreatedAtRow
import fr.eraglyn.kayoudex.data.local.MineralDao
import fr.eraglyn.kayoudex.data.local.MineralEntity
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
import java.util.Locale

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * KayouRepositoryImpl - Implémentation du Repository (Couche Data)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Implémenter l'interface KayouRepository définie dans la couche Domain
 * - Orchestrer les appels aux DAOs (FamilyDao, MineralDao, EntryDao)
 * - Convertir les Entities en Domain Models via Mappers
 * - Appliquer les règles métier (validation, normalisation)
 * - Gérer les opérations complexes (création famille automatique, suppression cascade photos)
 *
 * ARCHITECTURE :
 * Fait partie de la couche DATA (Clean Architecture)
 * - Dépend de : Room DAOs, Entities, Mappers, PhotoManager
 * - Implémente : KayouRepository (interface Domain)
 * - Utilisé par : ViewModels via ServiceLocator
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PIPELINE GÉNÉRAL :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * LECTURE :
 * ViewModel → Repository → DAO → Room DB
 *                ↓
 *           [Mapper]
 *                ↓
 *         Domain Model
 *                ↓
 *           ViewModel
 *
 * ÉCRITURE :
 * ViewModel → Repository → [Validation] → [Mapper] → DAO → Room DB
 *                              ↓
 *                      [Règles métier]
 *                      [Normalisation]
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * MÉTHODES IMPLÉMENTÉES ET LEUR PIPELINE :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ OBSERVATIONS RÉACTIVES (Flow)                               │
 * └─────────────────────────────────────────────────────────────┘
 *
 * 1. observeFamilies()
 *    familyDao.observeFamilies() → map(toDomain) → Flow<List<Family>>
 *
 * 2. observeMinerals()
 *    combine(mineralDao, familyDao) → jointure familyName → Flow<List<Mineral>>
 *
 * 3. observeMineralsByFamily(familyId)
 *    combine(mineralDao.byFamily, familyDao) → Flow<List<Mineral>>
 *
 * 4. observeEntriesByMineral(mineralId)
 *    entryDao.observeEntriesByMineral() → map(toDomain) → Flow<List<CollectionEntry>>
 *
 * 5. observeCollectedMineralCount()
 *    entryDao.observeCollectedMineralCount() → Flow<Int>
 *
 * 6. observeCollectedMineralIds()
 *    entryDao.observeCollectedMineralIds() → map(toSet) → Flow<Set<Long>>
 *
 * 7. observeFirstPhotoUriByMineralId() [OPTIMISÉ]
 *    entryDao.observeFirstPhotoCreatedAtByMineral()
 *    → resolveFirstPhotoUris() [batch loading]
 *    → Flow<Map<Long, String?>>
 *
 * 8. observeEntryCountByMineralId() [OPTIMISÉ]
 *    entryDao.observeEntryCountByMineral()
 *    → map(toMap) → distinctUntilChanged
 *    → Flow<Map<Long, Int>>
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ LECTURES PONCTUELLES (suspend)                              │
 * └─────────────────────────────────────────────────────────────┘
 *
 * 9. getMineralById(id)
 *    mineralDao.getById() + familyDao join → toDomain → Mineral?
 *
 * 10. getEntryById(id)
 *     entryDao.getById() → toDomain → CollectionEntry?
 *
 * 11. countEntriesForMineral(mineralId)
 *     entryDao.countByMineral() → Int
 *
 * 12. getFirstPhotoUriForMineral(mineralId)
 *     entryDao.getFirstNonNullPhotoUriByMineral() → String?
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ ÉCRITURES (suspend) - AVEC RÈGLES MÉTIER                    │
 * └─────────────────────────────────────────────────────────────┘
 *
 * 13. addMineral(create: MineralCreate) → Long
 *     Pipeline :
 *     a) normalizeName() : "QUARTZ" → "Quartz"
 *     b) Validation : nom et famille non vides
 *     c) familyDao.getByName() : cherche famille existante
 *     d) Si absente : familyDao.insert(nouvelle famille)
 *     e) mineralDao.insert() : crée le minéral
 *     f) Retourne mineralId
 *
 * 14. deleteMineral(id)
 *     mineralDao.deleteById() → CASCADE supprime les entrées automatiquement
 *
 * 15. deleteAllMinerals()
 *     mineralDao.deleteAll()
 *
 * 16. addEntry(create: CollectionEntryCreate) → Long
 *     Pipeline :
 *     a) validateEntry() : si CUT, cutShape obligatoire
 *     b) Trim et normalisation des champs
 *     c) entryDao.insert()
 *     d) Retourne entryId
 *
 * 17. updateEntry(entry: CollectionEntry)
 *     Pipeline :
 *     a) validateEntry()
 *     b) toEntity()
 *     c) entryDao.update()
 *
 * 18. deleteEntry(id)
 *     Pipeline :
 *     a) entryDao.getById() : récupère l'entrée
 *     b) entryDao.deleteById()
 *     c) PhotoManager.deletePhoto() : supprime la photo du stockage interne
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ RÈGLES MÉTIER IMPLÉMENTÉES                                  │
 * └─────────────────────────────────────────────────────────────┘
 *
 * - validateEntry() : Si cutState = CUT, cutShape obligatoire
 * - normalizeName() : Normalise les noms (première lettre majuscule, espaces uniques)
 * - Famille auto-créée : Si famille inexistante lors de addMineral(), elle est créée
 * - Photo cascade delete : Suppression de la photo sur deleteEntry()
 * - Trim automatique : Tous les champs String sont trim() avant insertion
 * - Champs vides → null : Les champs vides sont convertis en null pour économiser l'espace
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * OPTIMISATIONS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. BATCH PHOTO LOADING (resolveFirstPhotoUris)
 *    Au lieu de N requêtes :
 *    for (mineral in minerals) { getFirstPhoto(mineral.id) }
 *
 *    On fait 2 requêtes :
 *    - 1 requête GROUP BY pour récupérer (mineralId, firstCreatedAt)
 *    - N requêtes ciblées avec WHERE mineral_id AND created_at (optimisé par index)
 *
 * 2. ENTRY COUNT GROUPING
 *    1 seule requête SQL avec GROUP BY au lieu de N requêtes COUNT
 *
 * 3. DISTINCT UNTIL CHANGED
 *    Évite les réémissions inutiles si les données n'ont pas changé
 *
 * 4. ON START EMPTY MAP
 *    Émet immédiatement une valeur vide pour éviter le lag UI
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * DÉPENDANCES :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - FamilyDao, MineralDao, EntryDao : Accès base de données
 * - Mappers.kt : Conversions Entity ↔ Domain
 * - PhotoManager : Gestion des fichiers photos
 * - Coroutines Flow : Programmation réactive
 *
 * UTILISÉ PAR :
 * - HomeViewModel
 * - MineralDetailViewModel
 * (via ServiceLocator.provideRepository)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 */
class KayouRepositoryImpl(
    private val familyDao: FamilyDao,
    private val mineralDao: MineralDao,
    private val entryDao: EntryDao
) : KayouRepository {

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
        combine(mineralDao.observeMineralsByFamily(familyId), familyDao.observeFamilies()) { minerals, families ->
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

        require(normalizedMineralName.isNotBlank()) { "Le nom du minéral est obligatoire." }
        require(normalizedFamilyName.isNotBlank()) { "Le nom de la famille est obligatoire." }

        val existingFamily = familyDao.getByName(normalizedFamilyName)
        val familyId = existingFamily?.id ?: familyDao.insert(FamilyEntity(name = normalizedFamilyName))

        val entity = MineralEntity(
            name = normalizedMineralName,
            familyId = familyId,
            crystalSystem = create.crystalSystem.trim(),
            hardness = create.hardness,
            opticalIndex1 = create.opticalIndex1,
            opticalIndex2 = create.opticalIndex2
        )
        return mineralDao.insert(entity)
    }

    override suspend fun deleteMineral(id: Long) {
        mineralDao.deleteById(id)
    }

    override suspend fun deleteAllMinerals() {
        mineralDao.deleteAll()
    }

    override suspend fun addEntry(create: CollectionEntryCreate): Long {
        validateEntry(create.cutState, create.cutShape)

        val entity = EntryEntity(
            mineralId = create.mineralId,
            photoUri = create.photoUri?.trim().takeUnless { it.isNullOrBlank() },
            color = create.color?.trim().takeUnless { it.isNullOrBlank() },
            cutState = create.cutState.name,
            cutShape = create.cutShape?.trim().takeUnless { it.isNullOrBlank() },
            provenance = create.provenance?.trim().takeUnless { it.isNullOrBlank() },
            createdAt = System.currentTimeMillis()
        )
        return entryDao.insert(entity)
    }

    override suspend fun updateEntry(entry: CollectionEntry) {
        validateEntry(entry.cutState, entry.cutShape)
        entryDao.update(entry.toEntity())
    }

    override suspend fun deleteEntry(id: Long) {
        // Récupérer l'entrée avant suppression pour supprimer sa photo
        val entry = entryDao.getById(id)
        entryDao.deleteById(id)

        // Supprimer la photo si elle existe
        entry?.photoUri?.let { photoUri ->
            PhotoManager.deletePhoto(photoUri)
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
}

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
