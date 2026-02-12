package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryCountRow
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.util.Locale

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
        entryDao.deleteById(id)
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
