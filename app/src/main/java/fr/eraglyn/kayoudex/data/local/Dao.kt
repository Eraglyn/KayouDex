package fr.eraglyn.kayoudex.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Objects (DAOs) pour l'accès à la base de données Room.
 *
 * Ce fichier contient les trois DAOs principaux de l'application :
 * - [FamilyDao] : Gestion des familles de minéraux
 * - [MineralDao] : Gestion des minéraux
 * - [EntryDao] : Gestion des spécimens de collection
 *
 * ## Responsabilités
 * - Définir les requêtes SQL typées pour interagir avec la base de données
 * - Fournir des méthodes synchrones (suspend) et réactives (Flow)
 * - Abstraire le SQL brut en méthodes Kotlin
 *
 * ## Architecture
 * Fait partie de la couche DATA (Clean Architecture)
 * - Utilisé par [KayouRepositoryImpl]
 * - Manipule les Entities (FamilyEntity, MineralEntity, EntryEntity)
 * - Jamais appelé directement par l'UI ou les ViewModels
 *
 * ## Optimisations implémentées
 *
 * ### Batch Photo Loading
 * - `observeFirstPhotoCreatedAtByMineral()` retourne (mineralId, firstCreatedAt)
 * - Permet de charger toutes les premières photos en 2 requêtes au lieu de N
 * - Utilisé dans `KayouRepositoryImpl.resolveFirstPhotoUris()`
 *
 * ### Entry Count Grouping
 * - `observeEntryCountByMineral()` fait un GROUP BY en SQL
 * - Évite N requêtes COUNT pour N minéraux
 *
 * ### Flow pour réactivité
 * - Les `observe*()` retournent des Flow qui se mettent à jour automatiquement
 * - L'UI réagit instantanément aux changements DB
 *
 * @see KayouRepositoryImpl
 * @see FamilyEntity
 * @see MineralEntity
 * @see EntryEntity
 */

/**
 * DAO pour la gestion des familles de minéraux.
 *
 * Fournit les opérations CRUD pour les familles et leur observation réactive.
 */
@Dao
interface FamilyDao {
    @Query("SELECT * FROM families ORDER BY name ASC")
    fun observeFamilies(): Flow<List<FamilyEntity>>

    @Query("SELECT * FROM families WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): FamilyEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(family: FamilyEntity): Long

    // insertion idempotente pour import JSON
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(family: FamilyEntity): Long

    @Query("SELECT COUNT(*) FROM families")
    suspend fun countAll(): Int

    @Query("DELETE FROM families")
    suspend fun deleteAll()
}

/**
 * DAO pour la gestion des minéraux.
 *
 * Fournit les opérations CRUD pour les minéraux, leur observation réactive,
 * et des méthodes de filtrage par famille.
 */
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

    // utile si insertion unitaire pendant import
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(mineral: MineralEntity): Long

    @Query("DELETE FROM minerals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM minerals")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM minerals")
    suspend fun countAll(): Int
}

/**
 * DAO pour la gestion des spécimens de collection (entrées).
 *
 * Fournit les opérations CRUD pour les entrées de collection, ainsi que des méthodes
 * optimisées pour le comptage et la récupération des photos.
 */
@Dao
interface EntryDao {

    @Query(
        """
        SELECT * FROM collection_entries
        WHERE mineral_id = :mineralId
        ORDER BY created_at DESC
        """
    )
    fun observeEntriesByMineral(mineralId: Long): Flow<List<EntryEntity>>

    @Query(
        """
        SELECT * FROM collection_entries
        WHERE mineral_id = :mineralId
        ORDER BY created_at DESC
        """
    )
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

    @Query("SELECT COUNT(*) FROM collection_entries")
    suspend fun countAll(): Int

    @Query("SELECT * FROM collection_entries")
    suspend fun getAllEntries(): List<EntryEntity>

    @Query("SELECT COUNT(*) FROM collection_entries WHERE mineral_id = :mineralId")
    suspend fun countByMineral(mineralId: Long): Int

    @Query("SELECT COUNT(DISTINCT mineral_id) FROM collection_entries")
    fun observeCollectedMineralCount(): Flow<Int>

    @Query("SELECT DISTINCT mineral_id FROM collection_entries")
    fun observeCollectedMineralIds(): Flow<List<Long>>

    // Ancienne version unitaire
    @Query(
        """
        SELECT photo_uri
        FROM collection_entries
        WHERE mineral_id = :mineralId
          AND photo_uri IS NOT NULL
          AND TRIM(photo_uri) != ''
        ORDER BY created_at ASC
        LIMIT 1
        """
    )
    suspend fun getFirstNonNullPhotoUriByMineral(mineralId: Long): String?

    // -------------------------
    // Optimisation batch photos
    // -------------------------
    @Query(
        """
        SELECT
            mineral_id AS mineralId,
            MIN(created_at) AS firstCreatedAt
        FROM collection_entries
        WHERE photo_uri IS NOT NULL
          AND TRIM(photo_uri) != ''
        GROUP BY mineral_id
        """
    )
    fun observeFirstPhotoCreatedAtByMineral(): Flow<List<FirstPhotoCreatedAtRow>>

    @Query(
        """
        SELECT photo_uri
        FROM collection_entries
        WHERE mineral_id = :mineralId
          AND created_at = :createdAt
          AND photo_uri IS NOT NULL
          AND TRIM(photo_uri) != ''
        ORDER BY id ASC
        LIMIT 1
        """
    )
    suspend fun getPhotoUriByMineralAndCreatedAt(
        mineralId: Long,
        createdAt: Long
    ): String?

    // -------------------------
    // Comptage des entrées par minéral
    // -------------------------
    @Query(
        """
        SELECT
            mineral_id AS mineralId,
            COUNT(*) AS entryCount
        FROM collection_entries
        GROUP BY mineral_id
        """
    )
    fun observeEntryCountByMineral(): Flow<List<EntryCountRow>>
}

/**
 * Projection Room pour l'agrégation batch de la 1ère photo par minéral.
 */
data class FirstPhotoCreatedAtRow(
    val mineralId: Long,
    val firstCreatedAt: Long
)

/**
 * Projection Room pour le comptage d'entrées par minéral.
 */
data class EntryCountRow(
    val mineralId: Long,
    val entryCount: Int
)

