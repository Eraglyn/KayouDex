package fr.eraglyn.kayoudex.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyDao {
    @Query("SELECT * FROM families ORDER BY name ASC")
    fun observeFamilies(): Flow<List<FamilyEntity>>

    @Query("SELECT * FROM families WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): FamilyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(family: FamilyEntity): Long

    // Ajout: insertion idempotente pour import JSON
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(family: FamilyEntity): Long
}

@Dao
interface MineralDao {

    @Query("SELECT * FROM minerals ORDER BY name ASC")
    fun observeMinerals(): Flow<List<MineralEntity>>

    @Query("SELECT * FROM minerals WHERE family_id = :familyId ORDER BY name ASC")
    fun observeMineralsByFamily(familyId: Long): Flow<List<MineralEntity>>

    @Query("SELECT * FROM minerals WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MineralEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(mineral: MineralEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(minerals: List<MineralEntity>)

    // Ajout: utile si insertion unitaire pendant import
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(mineral: MineralEntity): Long

    @Query("DELETE FROM minerals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM minerals")
    suspend fun deleteAll()
}

@Dao
interface EntryDao {

    @Query("""
        SELECT * FROM collection_entries
        WHERE mineral_id = :mineralId
        ORDER BY created_at DESC
    """)
    fun observeEntriesByMineral(mineralId: Long): Flow<List<EntryEntity>>

    @Query("""
        SELECT * FROM collection_entries
        WHERE mineral_id = :mineralId
        ORDER BY created_at DESC
    """)
    suspend fun getEntriesByMineral(mineralId: Long): List<EntryEntity>

    @Query("SELECT * FROM collection_entries WHERE id = :entryId LIMIT 1")
    suspend fun getById(entryId: Long): EntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: EntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(entries: List<EntryEntity>)

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM collection_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    @Query("DELETE FROM collection_entries WHERE mineral_id = :mineralId")
    suspend fun deleteByMineral(mineralId: Long)

    @Query("DELETE FROM collection_entries")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM collection_entries WHERE mineral_id = :mineralId")
    suspend fun countByMineral(mineralId: Long): Int

    @Query("SELECT COUNT(DISTINCT mineral_id) FROM collection_entries")
    fun observeCollectedMineralCount(): Flow<Int>

    @Query("SELECT DISTINCT mineral_id FROM collection_entries")
    fun observeCollectedMineralIds(): Flow<List<Long>>

}
