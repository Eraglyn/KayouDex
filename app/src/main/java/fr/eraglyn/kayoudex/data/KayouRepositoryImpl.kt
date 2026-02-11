package fr.eraglyn.kayoudex.data

import kotlinx.coroutines.flow.first
import fr.eraglyn.kayoudex.data.local.EntryDao
import fr.eraglyn.kayoudex.data.local.FamilyDao
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.MineralDao
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CollectionEntryCreate
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.KayouRepository
import fr.eraglyn.kayoudex.domain.Mineral
import fr.eraglyn.kayoudex.domain.MineralCreate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Locale

class KayouRepositoryImpl(
    private val familyDao: FamilyDao,
    private val mineralDao: MineralDao,
    private val entryDao: EntryDao
) : KayouRepository {

    // ---------------------------
    // Observations
    // ---------------------------

    override fun observeFamilies(): Flow<List<Family>> {
        return familyDao.observeFamilies().map { list -> list.map { it.toDomain() } }
    }

    override fun observeMinerals(): Flow<List<Mineral>> {
        return combine(
            mineralDao.observeMinerals(),
            familyDao.observeFamilies()
        ) { minerals, families ->
            val familyMap = families.associateBy { it.id }
            minerals.map { mineral ->
                val familyName = familyMap[mineral.familyId]?.name ?: "Inconnue"
                mineral.toDomain(familyName)
            }
        }
    }

    override fun observeMineralsByFamily(familyId: Long): Flow<List<Mineral>> {
        return combine(
            mineralDao.observeMineralsByFamily(familyId),
            familyDao.observeFamilies()
        ) { minerals, families ->
            val familyMap = families.associateBy { it.id }
            minerals.map { mineral ->
                val familyName = familyMap[mineral.familyId]?.name ?: "Inconnue"
                mineral.toDomain(familyName)
            }
        }
    }

    override fun observeEntriesByMineral(mineralId: Long): Flow<List<CollectionEntry>> {
        return entryDao.observeEntriesByMineral(mineralId).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeCollectedMineralCount(): Flow<Int> {
        return entryDao.observeCollectedMineralCount()
    }

    override fun observeCollectedMineralIds(): Flow<Set<Long>> =
        entryDao.observeCollectedMineralIds().map { it.toSet() }


    // ---------------------------
    // Reads
    // ---------------------------

    override suspend fun getMineralById(id: Long): Mineral? {
        val mineral = mineralDao.getById(id) ?: return null
        // On récupère le nom de famille correspondant
        val familyName = familyDao.observeFamilies()
            .map { families -> families.firstOrNull { it.id == mineral.familyId }?.name ?: "Inconnue" }
            .firstValue()

        return mineral.toDomain(familyName)
    }

    override suspend fun getEntryById(id: Long): CollectionEntry? {
        return entryDao.getById(id)?.toDomain()
    }

    // ---------------------------
    // Mutations minerals
    // ---------------------------

    override suspend fun addMineral(create: MineralCreate): Long {
        val normalizedMineralName = normalizeName(create.name)
        val normalizedFamilyName = normalizeName(create.familyName)

        require(normalizedMineralName.isNotBlank()) { "Le nom du minéral est obligatoire." }
        require(normalizedFamilyName.isNotBlank()) { "Le nom de la famille est obligatoire." }

        // 1) Récupérer ou créer la famille
        val existingFamily = familyDao.getByName(normalizedFamilyName)
        val familyId = if (existingFamily != null) {
            existingFamily.id
        } else {
            familyDao.insert(FamilyEntity(name = normalizedFamilyName))
        }

        // 2) Inserer le minéral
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

    // ---------------------------
    // Mutations entries
    // ---------------------------

    override suspend fun addEntry(create: CollectionEntryCreate): Long {
        validateEntry(create.cutState, create.cutShape)

        val entity = fr.eraglyn.kayoudex.data.local.EntryEntity(
            mineralId = create.mineralId,
            photoUri = create.photoUri?.trim().takeUnless { it.isNullOrBlank() },
            color = create.color?.trim().takeUnless { it.isNullOrBlank() },
            cutState = create.cutState.name, // RAW / CUT
            cutShape = create.cutShape?.trim().takeUnless { it.isNullOrBlank() },
            fantasyNotch = create.fantasyNotch,
            createdAt = System.currentTimeMillis()
        )
        return entryDao.insert(entity)
    }

    override suspend fun updateEntry(entry: CollectionEntry) {
        validateEntry(entry.cutState, entry.cutShape)

        entryDao.update(entry.toEntity())
    }

    override suspend fun deleteEntry(id: Long) {
        entryDao.deleteById(id)
    }

    override suspend fun countEntriesForMineral(mineralId: Long): Int {
        return entryDao.countByMineral(mineralId)
    }

    // ---------------------------
    // Helpers
    // ---------------------------

    private fun validateEntry(cutState: CutState, cutShape: String?) {
        if (cutState == CutState.CUT && cutShape.isNullOrBlank()) {
            throw IllegalArgumentException("La forme est obligatoire pour une pierre taillée.")
        }
    }

    private fun normalizeName(input: String): String {
        // Normalisation simple et stable pour l'unicité logique
        return input
            .trim()
            .replace("\\s+".toRegex(), " ")
            .lowercase(Locale.ROOT)
            .replaceFirstChar { c -> c.titlecase(Locale.ROOT) }
    }
}
/**
 * Petite extension locale pour récupérer une première valeur d'un Flow en suspend
 * sans ajouter d'import explicite de `first` dans chaque méthode.
 */
private suspend fun <T> Flow<T>.firstValue(): T = first()
