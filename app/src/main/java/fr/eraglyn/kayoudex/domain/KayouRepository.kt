package fr.eraglyn.kayoudex.domain

import kotlinx.coroutines.flow.Flow

/**
 * Interface définissant le contrat d'accès aux données de l'application.
 *
 * Cette interface abstrait la source de données (Room DB) et fournit des méthodes
 * réactives (Flow) et synchrones (suspend) pour manipuler les minéraux et les spécimens.
 *
 * Fait partie de la couche Domain (Clean Architecture).
 * Implémentée par [KayouRepositoryImpl] dans la couche Data.
 *
 * @see KayouRepositoryImpl
 */
interface KayouRepository {

    // ========== OBSERVATIONS RÉACTIVES (Flow) ==========

    /**
     * Observe la liste de toutes les familles de minéraux.
     *
     * @return Flow émettant la liste des familles, triée par nom
     */
    fun observeFamilies(): Flow<List<Family>>

    /**
     * Observe la liste de tous les minéraux avec le nom de leur famille.
     *
     * @return Flow émettant la liste complète des minéraux
     */
    fun observeMinerals(): Flow<List<Mineral>>

    /**
     * Observe la liste des minéraux d'une famille spécifique.
     *
     * @param familyId Identifiant de la famille
     * @return Flow émettant la liste des minéraux de cette famille
     */
    fun observeMineralsByFamily(familyId: Long): Flow<List<Mineral>>

    /**
     * Observe la liste des spécimens d'un minéral spécifique.
     *
     * @param mineralId Identifiant du minéral
     * @return Flow émettant la liste des spécimens, triée par date (plus récent en premier)
     */
    fun observeEntriesByMineral(mineralId: Long): Flow<List<CollectionEntry>>

    /**
     * Observe le nombre de minéraux ayant au moins un spécimen dans la collection.
     *
     * @return Flow émettant le nombre de minéraux collectés
     */
    fun observeCollectedMineralCount(): Flow<Int>

    /**
     * Observe l'ensemble des IDs des minéraux collectés.
     *
     * Un minéral est considéré "collecté" s'il possède au moins un spécimen.
     *
     * @return Flow émettant le Set des IDs de minéraux collectés
     */
    fun observeCollectedMineralIds(): Flow<Set<Long>>

    /**
     * Observe le nombre de spécimens par minéral.
     *
     * Optimisé avec une requête SQL GROUP BY au lieu de N requêtes.
     *
     * @return Flow émettant une Map (mineralId → nombre de spécimens)
     */
    fun observeEntryCountByMineralId(): Flow<Map<Long, Int>>

    /**
     * Observe l'URI de la première photo de chaque minéral.
     *
     * Optimisé avec batch loading (2 requêtes au lieu de N).
     *
     * @return Flow émettant une Map (mineralId → URI de la première photo ou null)
     */
    fun observeFirstPhotoUriByMineralId(): Flow<Map<Long, String?>>

    // ========== LECTURES PONCTUELLES (suspend) ==========

    /**
     * Récupère un minéral par son identifiant.
     *
     * @param id Identifiant du minéral
     * @return Le minéral correspondant, ou null s'il n'existe pas
     */
    suspend fun getMineralById(id: Long): Mineral?

    /**
     * Récupère un spécimen par son identifiant.
     *
     * @param id Identifiant du spécimen
     * @return Le spécimen correspondant, ou null s'il n'existe pas
     */
    suspend fun getEntryById(id: Long): CollectionEntry?

    /**
     * Compte le nombre de spécimens d'un minéral donné.
     *
     * @param mineralId Identifiant du minéral
     * @return Nombre de spécimens
     */
    suspend fun countEntriesForMineral(mineralId: Long): Int

    /**
     * Récupère l'URI de la première photo d'un minéral.
     *
     * @param mineralId Identifiant du minéral
     * @return URI de la première photo, ou null si aucune photo
     */
    suspend fun getFirstPhotoUriForMineral(mineralId: Long): String?

    // ========== ÉCRITURES (suspend) ==========

    /**
     * Ajoute un nouveau minéral dans le référentiel.
     *
     * Si la famille spécifiée n'existe pas, elle est créée automatiquement.
     * Les noms sont normalisés (première lettre majuscule).
     *
     * @param create DTO contenant les informations du minéral à créer
     * @return ID du minéral créé
     * @throws IllegalArgumentException si le nom ou la famille est vide
     */
    suspend fun addMineral(create: MineralCreate): Long

    /**
     * Supprime un minéral du référentiel.
     *
     * Les spécimens associés sont supprimés en cascade (FK CASCADE).
     *
     * @param id Identifiant du minéral à supprimer
     */
    suspend fun deleteMineral(id: Long)

    /**
     * Supprime tous les minéraux du référentiel.
     *
     * Les spécimens associés sont supprimés en cascade.
     */
    suspend fun deleteAllMinerals()

    /**
     * Ajoute un nouveau spécimen à la collection.
     *
     * Valide que si [CollectionEntryCreate.cutState] = [CutState.CUT],
     * alors [CollectionEntryCreate.cutShape] est obligatoire.
     *
     * @param create DTO contenant les informations du spécimen à créer
     * @return ID du spécimen créé
     * @throws IllegalArgumentException si la validation échoue
     */
    suspend fun addEntry(create: CollectionEntryCreate): Long

    /**
     * Modifie un spécimen existant.
     *
     * Valide que si [CollectionEntry.cutState] = [CutState.CUT],
     * alors [CollectionEntry.cutShape] est obligatoire.
     *
     * @param entry Spécimen modifié
     * @throws IllegalArgumentException si la validation échoue
     */
    suspend fun updateEntry(entry: CollectionEntry)

    /**
     * Supprime un spécimen de la collection.
     *
     * La photo associée est automatiquement supprimée du stockage interne.
     *
     * @param id Identifiant du spécimen à supprimer
     */
    suspend fun deleteEntry(id: Long)

    // ========== STATISTIQUES ET MAINTENANCE ==========

    /**
     * Compte le nombre total de familles dans le référentiel.
     *
     * @return Nombre total de familles
     */
    suspend fun countFamilies(): Int

    /**
     * Compte le nombre total de minéraux dans le référentiel.
     *
     * @return Nombre total de minéraux
     */
    suspend fun countMinerals(): Int

    /**
     * Compte le nombre total d'entrées dans toutes les collections.
     */
    suspend fun countEntries(): Int

    /**
     * Vide complètement la base de données.
     *
     * Supprime toutes les familles, minéraux et spécimens.
     * Les photos associées sont également supprimées du stockage interne.
     *
     * ATTENTION : Cette action est irréversible !
     */
    suspend fun clearDatabase()

    /**
     * Réinitialise la base de données avec les données par défaut.
     *
     * Vide d'abord complètement la base, puis la repeuple avec les données
     * du fichier minerals.json (comme au premier lancement de l'application).
     *
     * ATTENTION : Cette action est irréversible et supprime toutes les données personnelles !
     */
    suspend fun resetDatabaseWithDefaults()

    /**
     * Exporte toutes les données de l'application dans une archive ZIP.
     *
     * Workflow :
     * 1. Récupère toutes les données métier
     * 2. Sérialise en JSON
     * 3. Copie les photos
     * 4. Crée une archive ZIP à l'Uri spécifié
     *
     * ATTENTION : Cette opération est asynchrone et peut être longue.
     *
     * @param uri Uri de destination du fichier ZIP (obtenu via ACTION_CREATE_DOCUMENT)
     * @return BackupResult avec détails de l'export
     */
    suspend fun exportBackupToUri(uri: android.net.Uri): fr.eraglyn.kayoudex.data.backup.BackupResult

    /**
     * Restaure les données depuis une archive ZIP.
     *
     * Workflow sécurisé :
     * 1. Valide complètement l'archive avant toute modification
     * 2. Crée un répertoire temporaire pour les opérations
     * 3. Extrait et valide les données
     * 4. Restaure en transaction Room (tout ou rien)
     * 5. Nettoie les fichiers temporaires
     *
     * ATTENTION : Cette opération remplace toutes les données locales !
     *
     * @param uri Uri du fichier ZIP à restaurer (obtenu via ACTION_OPEN_DOCUMENT)
     * @return BackupResult avec détails de la restauration
     */
    suspend fun restoreBackupFromUri(uri: android.net.Uri): fr.eraglyn.kayoudex.data.backup.BackupResult

    /**
     * Valide une archive de sauvegarde sans la restaurer.
     *
     * Vérifie :
     * - la structure du ZIP
     * - le format du manifest
     * - la cohérence des données
     *
     * @param uri Uri du fichier ZIP à valider
     * @return BackupValidationResult
     */
    suspend fun validateBackupUri(uri: android.net.Uri): fr.eraglyn.kayoudex.data.backup.BackupValidationResult
}
