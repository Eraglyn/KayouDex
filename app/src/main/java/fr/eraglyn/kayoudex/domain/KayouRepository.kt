package fr.eraglyn.kayoudex.domain

import kotlinx.coroutines.flow.Flow

interface KayouRepository {
    fun observeFamilies(): Flow<List<Family>>
    fun observeMinerals(): Flow<List<Mineral>>
    fun observeMineralsByFamily(familyId: Long): Flow<List<Mineral>>
    fun observeEntriesByMineral(mineralId: Long): Flow<List<CollectionEntry>>
    fun observeCollectedMineralCount(): Flow<Int>
    fun observeCollectedMineralIds(): Flow<Set<Long>>

    suspend fun getMineralById(id: Long): Mineral?
    suspend fun getEntryById(id: Long): CollectionEntry?

    suspend fun addMineral(create: MineralCreate): Long
    suspend fun deleteMineral(id: Long)
    suspend fun deleteAllMinerals()

    suspend fun addEntry(create: CollectionEntryCreate): Long
    suspend fun updateEntry(entry: CollectionEntry)
    suspend fun deleteEntry(id: Long)

    suspend fun countEntriesForMineral(mineralId: Long): Int

    fun observeEntryCountByMineralId(): Flow<Map<Long, Int>>

    suspend fun getFirstPhotoUriForMineral(mineralId: Long): String?
    fun observeFirstPhotoUriByMineralId(): Flow<Map<Long, String?>>
}
