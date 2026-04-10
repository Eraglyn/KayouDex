package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.Mineral

/**
 * Fonctions de conversion entre les entités Room (couche DATA) et les modèles métier (couche DOMAIN).
 *
 * Ces mappers constituent un pont entre la base de données et la logique métier,
 * permettant de maintenir une séparation claire entre les préoccupations.
 *
 * ## Responsabilités
 * - Convertir les entités Room (couche DATA) en modèles métier (couche DOMAIN)
 * - Convertir les modèles métier en entités Room pour l'écriture en DB
 * - Isoler les dépendances Room de la couche Domain
 *
 * ## Architecture
 * Pont entre la couche DATA et la couche DOMAIN (Clean Architecture)
 * - Utilisé par [KayouRepositoryImpl] lors de chaque lecture/écriture
 * - Permet de changer la DB sans impacter le Domain
 * - Permet de changer les Domain Models sans impacter la DB
 *
 * ## Mappers implémentés
 *
 * ### Entity → Domain (Lecture depuis DB)
 * - `FamilyEntity.toDomain()` → [Family] : Conversion directe
 * - `MineralEntity.toDomain(familyName)` → [Mineral] : Ajoute le familyName (dénormalisation pour l'UI)
 * - `EntryEntity.toDomain()` → [CollectionEntry] : Convertit cutState String → CutState enum
 *
 * ### Domain → Entity (Écriture vers DB)
 * - `Mineral.toEntity()` → [MineralEntity] : Enlève le familyName (relation FK suffit)
 * - `CollectionEntry.toEntity()` → [EntryEntity] : Convertit CutState enum → String
 *
 * ## Pipeline d'utilisation
 * - **Lecture** : Room DB → Entity → `toDomain()` → Domain Model → ViewModel → UI
 * - **Écriture** : UI → ViewModel → Domain Model → `toEntity()` → Entity → Room DB
 *
 * ## Avantages
 * - Séparation des préoccupations (DB ≠ Business Logic)
 * - Facilite les tests (Domain Models simples, pas de dépendance Room)
 * - Permet d'ajouter des transformations métier (validation, formatage)
 * - Migration DB simplifiée (seuls les mappers changent)
 *
 * @see KayouRepositoryImpl
 * @see FamilyEntity
 * @see MineralEntity
 * @see EntryEntity
 * @see Family
 * @see Mineral
 * @see CollectionEntry
 */

/**
 * Convertit une entité Family de la base de données en modèle métier.
 *
 * @return Instance de [Family] correspondante
 */
fun FamilyEntity.toDomain(): Family = Family(
    id = id,
    exportId = exportId,
    name = name
)

/**
 * Convertit une entité Mineral de la base de données en modèle métier.
 *
 * Ajoute le nom de la famille en paramètre pour dénormaliser les données
 * et simplifier l'affichage dans l'UI (évite une jointure dans la couche UI).
 *
 * @param familyName Nom de la famille du minéral
 * @return Instance de [Mineral] correspondante avec le nom de famille
 */
fun MineralEntity.toDomain(familyName: String): Mineral = Mineral(
    id = id,
    exportId = exportId,
    name = name,
    familyId = familyId,
    familyName = familyName,
    crystalSystem = crystalSystem,
    hardness = hardness,
    opticalIndex1 = opticalIndex1,
    opticalIndex2 = opticalIndex2,
    birefringence = birefringence
)

/**
 * Convertit un modèle métier Mineral en entité de base de données.
 *
 * Le nom de famille n'est pas stocké car la relation est gérée par clé étrangère.
 *
 * @return Instance de [MineralEntity] correspondante
 */
fun Mineral.toEntity(): MineralEntity = MineralEntity(
    id = id,
    exportId = exportId,
    name = name,
    familyId = familyId,
    crystalSystem = crystalSystem,
    hardness = hardness,
    opticalIndex1 = opticalIndex1,
    opticalIndex2 = opticalIndex2,
    birefringence = birefringence
)

/**
 * Convertit une entité CollectionEntry de la base de données en modèle métier.
 *
 * Convertit le champ cutState de String vers l'enum [CutState].
 *
 * @return Instance de [CollectionEntry] correspondante
 */
fun EntryEntity.toDomain(): CollectionEntry = CollectionEntry(
    id = id,
    exportId = exportId,
    mineralId = mineralId,
    photoUri = photoUri,
    color = color,
    cutState = if (cutState == "CUT") CutState.CUT else CutState.RAW,
    cutShape = cutShape,
    provenance = provenance,
    description = description,
    createdAt = createdAt
)

/**
 * Convertit un modèle métier CollectionEntry en entité de base de données.
 *
 * Convertit l'enum [CutState] en String pour le stockage en base de données.
 *
 * @return Instance de [EntryEntity] correspondante
 */
fun CollectionEntry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    exportId = exportId,
    mineralId = mineralId,
    photoUri = photoUri,
    color = color,
    cutState = cutState.name, // RAW / CUT
    cutShape = cutShape,
    provenance = provenance,
    description = description,
    createdAt = createdAt
)
