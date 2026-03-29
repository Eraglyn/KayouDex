package fr.eraglyn.kayoudex.data

import android.content.Context
import fr.eraglyn.kayoudex.data.local.EntryDao
import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyDao
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.FirstPhotoCreatedAtRow
import fr.eraglyn.kayoudex.data.local.KayouDexDatabase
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
 * Implémentation du Repository pour la gestion des données de l'application.
 *
 * Cette classe orchestre les appels aux DAOs Room, applique les règles métier,
 * et convertit les entités de base de données en modèles métier.
 *
 * ## Responsabilités
 * - Implémenter l'interface [KayouRepository] définie dans la couche Domain
 * - Orchestrer les appels aux DAOs (FamilyDao, MineralDao, EntryDao)
 * - Convertir les Entities en Domain Models via Mappers
 * - Appliquer les règles métier (validation, normalisation)
 * - Gérer les opérations complexes (création famille automatique, suppression cascade photos)
 *
 * ## Architecture
 * Fait partie de la couche DATA (Clean Architecture)
 * - Dépend de : Room DAOs, Entities, Mappers, [PhotoManager]
 * - Implémente : [KayouRepository] (interface Domain)
 * - Utilisé par : ViewModels via [ServiceLocator]
 *
 * ## Pipeline général
 *
 * ### Lecture
 * ViewModel → Repository → DAO → Room DB → [Mapper] → Domain Model → ViewModel
 *
 * ### Écriture
 * ViewModel → Repository → [Validation] → [Règles métier] → [Normalisation] → [Mapper] → DAO → Room DB
 *
 * ## Méthodes principales
 *
 * ### Observations réactives (Flow)
 * - `observeFamilies()` : Observe toutes les familles
 * - `observeMinerals()` : Observe tous les minéraux avec jointure des noms de famille
 * - `observeMineralsByFamily(familyId)` : Observe les minéraux d'une famille
 * - `observeEntriesByMineral(mineralId)` : Observe les spécimens d'un minéral
 * - `observeCollectedMineralCount()` : Compte les minéraux ayant au moins un spécimen
 * - `observeCollectedMineralIds()` : Liste des IDs des minéraux collectés
 * - `observeFirstPhotoUriByMineralId()` : Map optimisée (mineralId → première photo)
 * - `observeEntryCountByMineralId()` : Map optimisée (mineralId → nombre de spécimens)
 *
 * ### Lectures ponctuelles (suspend)
 * - `getMineralById(id)` : Récupère un minéral par son ID
 * - `getEntryById(id)` : Récupère une entrée par son ID
 * - `countEntriesForMineral(mineralId)` : Compte les spécimens d'un minéral
 * - `getFirstPhotoUriForMineral(mineralId)` : Première photo d'un minéral
 *
 * ### Écritures (suspend)
 * - `addMineral(create)` : Crée un minéral (et sa famille si nécessaire)
 * - `deleteMineral(id)` : Supprime un minéral (CASCADE supprime les spécimens)
 * - `deleteAllMinerals()` : Supprime tous les minéraux
 * - `addEntry(create)` : Ajoute un spécimen avec validation
 * - `updateEntry(entry)` : Met à jour un spécimen avec validation
 * - `deleteEntry(id)` : Supprime un spécimen (+ photo associée)
 *
 * ## Règles métier implémentées
 *
 * ### Validation des entrées
 * - `validateEntry()` : Vérifie que si cutState = CUT, alors cutShape est obligatoire
 * - Lance une exception si validation échoue
 *
 * ### Normalisation des noms
 * - `normalizeName()` : Première lettre majuscule, espaces uniques, trim
 * - Utilisé avant toute comparaison ou recherche de nom
 *
 * ### Création automatique de famille
 * - `addMineral()` : Si la famille n'existe pas, elle est créée automatiquement
 * - Évite les erreurs de FK et simplifie l'UI
 *
 * ### Suppression en cascade des photos
 * - `deleteEntry()` : Supprime la photo du système de fichiers via [PhotoManager]
 * - Évite les fichiers orphelins
 *
 * ### Nettoyage des champs
 * - Tous les champs String sont trim() avant insertion
 * - Les champs vides sont convertis en null pour économiser l'espace
 *
 * ## Optimisations
 *
 * ### Batch photo loading
 * - `resolveFirstPhotoUris()` : Charge toutes les premières photos en 2 requêtes au lieu de N
 * - Utilise `observeFirstPhotoCreatedAtByMineral()` pour grouper les requêtes
 * - Au lieu de N requêtes : 1 GROUP BY + N requêtes ciblées (optimisées par index)
 *
 * ### Entry count grouping
 * - 1 seule requête SQL avec GROUP BY au lieu de N requêtes COUNT
 *
 * ### Jointures optimisées
 * - Les observations de minéraux font une jointure avec les familles côté Repository
 * - Évite N+1 requêtes pour récupérer les noms de famille
 *
 * ### Flow distinctUntilChanged
 * - Évite les recompositions UI inutiles si les données n'ont pas changé
 *
 * ### onStart avec valeur vide
 * - Émet immédiatement une valeur vide pour éviter le lag UI
 *
 * @param familyDao DAO pour les opérations sur les familles
 * @param mineralDao DAO pour les opérations sur les minéraux
 * @param entryDao DAO pour les opérations sur les spécimens
 *
 * @see KayouRepository
 * @see FamilyDao
 * @see MineralDao
 * @see EntryDao
 * @see PhotoManager
 * @see HomeViewModel
 * @see MineralDetailViewModel
 */
class KayouRepositoryImpl(
    private val context: Context,
    private val familyDao: FamilyDao,
    private val mineralDao: MineralDao,
    private val entryDao: EntryDao,
    private val photoManager: PhotoManager = PhotoManager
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
            opticalIndex2 = create.opticalIndex2,
            birefringence = create.birefringence.trim()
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
            description = create.description?.trim().takeUnless { it.isNullOrBlank() },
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

    /**
     * Valide qu'une entrée de collection respecte les règles métier.
     *
     * Règle : Si cutState = CUT, alors cutShape doit être renseigné.
     *
     * @param cutState État du spécimen (RAW ou CUT)
     * @param cutShape Forme de taille (obligatoire si CUT)
     * @throws IllegalArgumentException Si la validation échoue
     */
    private fun validateEntry(cutState: CutState, cutShape: String?) {
        if (cutState == CutState.CUT && cutShape.isNullOrBlank()) {
            throw IllegalArgumentException("La forme est obligatoire pour une pierre taillée.")
        }
    }

    /**
     * Normalise un nom pour éviter les doublons.
     *
     * Transformations appliquées :
     * - Trim des espaces
     * - Remplacement des espaces multiples par un seul espace
     * - Conversion en minuscules
     * - Première lettre en majuscule
     *
     * Exemple : " QUARTZ  ROSE " → "Quartz rose"
     *
     * @param input Nom à normaliser
     * @return Nom normalisé
     */
    private fun normalizeName(input: String): String =
        input.trim()
            .replace("\\s+".toRegex(), " ")
            .lowercase(Locale.ROOT)
            .replaceFirstChar { c -> c.titlecase(Locale.ROOT) }

    // ========== STATISTIQUES ET MAINTENANCE ==========

    override suspend fun countFamilies(): Int = familyDao.countAll()

    override suspend fun countMinerals(): Int = mineralDao.countAll()

    override suspend fun countEntries(): Int = entryDao.countAll()

    override suspend fun clearDatabase() {
        // 1. Récupérer toutes les entrées pour supprimer leurs photos du stockage interne
        val allEntries = entryDao.getAllEntries()
        allEntries.forEach { entry ->
            entry.photoUri?.let { photoUri ->
                photoManager.deletePhoto(photoUri)
            }
        }

        // 2. Supprimer toutes les données dans l'ordre inverse des dépendances
        // IMPORTANT : Respecter les contraintes de clés étrangères :
        // - EntryEntity → MineralEntity (CASCADE) : les entrées se suppriment auto avec leurs minéraux
        // - MineralEntity → FamilyEntity (RESTRICT) : impossible de supprimer une famille avec des minéraux
        //
        // Ordre de suppression obligatoire : Entries → Minerals → Families
        entryDao.deleteAll()
        mineralDao.deleteAll()
        familyDao.deleteAll()
    }

    override suspend fun resetDatabaseWithDefaults() {
        // 1. Vider complètement la base de données
        clearDatabase()

        // 2. Recharger les données par défaut depuis le fichier JSON
        KayouDexDatabase.loadDefaultData(context)
    }
}

/**
 * Fonction d'extension pour résoudre les URIs des premières photos en batch.
 *
 * Optimisation : Au lieu de N requêtes SQL (une par minéral), cette fonction
 * effectue N requêtes ciblées sur la base des timestamps déjà groupés.
 *
 * @param entryDao DAO pour accéder aux entrées
 * @return Flow d'une Map associant chaque mineralId à son URI de première photo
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
