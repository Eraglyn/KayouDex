package fr.eraglyn.kayoudex.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * Dao.kt - Data Access Objects (Accès à la base de données Room)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Définir les requêtes SQL typées pour interagir avec la base de données
 * - Fournir des méthodes synchrones (suspend) et réactives (Flow)
 * - Abstraire le SQL brut en méthodes Kotlin
 *
 * ARCHITECTURE :
 * Fait partie de la couche DATA (Clean Architecture)
 * - Utilisé par KayouRepositoryImpl
 * - Manipule les Entities (FamilyEntity, MineralEntity, EntryEntity)
 * - Jamais appelé directement par l'UI ou les ViewModels
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * DAOS IMPLÉMENTÉS :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ 1. FamilyDao - Gestion des familles de minéraux            │
 * └─────────────────────────────────────────────────────────────┘
 * LECTURES :
 * - observeFamilies() : Flow<List> de toutes les familles (triées par nom)
 * - getByName() : Recherche une famille par nom (NOCASE)
 *
 * ÉCRITURES :
 * - insert() : Ajoute une famille (ABORT si nom existe)
 * - insertIgnore() : Insertion idempotente pour import JSON
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ 2. MineralDao - Gestion des minéraux                       │
 * └─────────────────────────────────────────────────────────────┘
 * LECTURES :
 * - observeMinerals() : Flow<List> de tous les minéraux (triés)
 * - observeMineralsByFamily() : Flow<List> filtrés par familyId
 * - getById() : Récupère un minéral par son ID
 *
 * ÉCRITURES :
 * - insert() : Ajoute un minéral (ABORT si nom existe)
 * - insertAll() : Insertion batch (IGNORE si conflit)
 * - insertIgnore() : Insertion unitaire idempotente
 * - deleteById() : Supprime un minéral
 * - deleteAll() : Supprime tous les minéraux
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ 3. EntryDao - Gestion des spécimens de collection          │
 * └─────────────────────────────────────────────────────────────┘
 * LECTURES RÉACTIVES :
 * - observeEntriesByMineral() : Flow<List> des entrées d'un minéral
 * - observeCollectedMineralCount() : Flow<Int> nombre de minéraux collectés
 * - observeCollectedMineralIds() : Flow<List<Long>> IDs des minéraux collectés
 * - observeFirstPhotoCreatedAtByMineral() : Flow batch pour optimiser photos
 * - observeEntryCountByMineral() : Flow comptage groupé par minéral
 *
 * LECTURES PONCTUELLES :
 * - getEntriesByMineral() : Récupère les entrées (suspend, non Flow)
 * - getById() : Récupère une entrée par ID
 * - countByMineral() : Compte les spécimens d'un minéral
 * - getFirstNonNullPhotoUriByMineral() : Première photo d'un minéral
 * - getPhotoUriByMineralAndCreatedAt() : Photo à un timestamp précis
 *
 * ÉCRITURES :
 * - insert() : Ajoute un spécimen (ABORT si conflit)
 * - insertAll() : Insertion batch
 * - update() : Modifie un spécimen existant
 * - deleteById() : Supprime un spécimen
 * - deleteByMineral() : Supprime tous les spécimens d'un minéral
 * - deleteAll() : Supprime tous les spécimens
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * OPTIMISATIONS IMPLÉMENTÉES :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * 1. BATCH PHOTO LOADING :
 *    - observeFirstPhotoCreatedAtByMineral() retourne (mineralId, firstCreatedAt)
 *    - Permet de charger toutes les premières photos en 2 requêtes au lieu de N
 *    - Utilisé dans KayouRepositoryImpl.resolveFirstPhotoUris()
 *
 * 2. ENTRY COUNT GROUPING :
 *    - observeEntryCountByMineral() fait un GROUP BY en SQL
 *    - Évite N requêtes COUNT pour N minéraux
 *
 * 3. FLOW POUR RÉACTIVITÉ :
 *    - Les observe*() retournent des Flow qui se mettent à jour automatiquement
 *    - L'UI réagit instantanément aux changements DB
 *
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * PROJECTIONS (Data Classes) :
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * - FirstPhotoCreatedAtRow : (mineralId, firstCreatedAt) pour batch photo
 * - EntryCountRow : (mineralId, entryCount) pour comptage groupé
 *
 * PIPELINE :
 * UI/ViewModel → Repository → DAO → Room SQLite
 *      ↑                        │
 *      └────[Flow observe]──────┘
 *
 * UTILISÉ PAR :
 * - KayouRepositoryImpl (seul utilisateur direct)
 * ═══════════════════════════════════════════════════════════════════════════════════════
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

    // utile si insertion unitaire pendant import
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(mineral: MineralEntity): Long

    @Query("DELETE FROM minerals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM minerals")
    suspend fun deleteAll()
}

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

    @Query("SELECT COUNT(*) FROM collection_entries WHERE mineral_id = :mineralId")
    suspend fun countByMineral(mineralId: Long): Int

    @Query("SELECT COUNT(DISTINCT mineral_id) FROM collection_entries")
    fun observeCollectedMineralCount(): Flow<Int>

    @Query("SELECT DISTINCT mineral_id FROM collection_entries")
    fun observeCollectedMineralIds(): Flow<List<Long>>

    // Ancienne version unitaire (tu peux la garder pour debug ponctuel)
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

