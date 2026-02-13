package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.Mineral

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * Mappers.kt - Conversions entre Entities (DB) et Domain Models
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Convertir les entités Room (couche DATA) en modèles métier (couche DOMAIN)
 * - Convertir les modèles métier en entités Room pour l'écriture en DB
 * - Isoler les dépendances Room de la couche Domain
 *
 * ARCHITECTURE :
 * Pont entre la couche DATA et la couche DOMAIN (Clean Architecture)
 * - Utilisé par KayouRepositoryImpl lors de chaque lecture/écriture
 * - Permet de changer la DB sans impacter le Domain
 * - Permet de changer les Domain Models sans impacter la DB
 *
 * MAPPERS IMPLÉMENTÉS :
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ Entity → Domain (Lecture depuis DB)                         │
 * └─────────────────────────────────────────────────────────────┘
 * 1. FamilyEntity.toDomain() → Family
 *    - Conversion directe (même structure)
 *
 * 2. MineralEntity.toDomain(familyName) → Mineral
 *    - Ajoute le familyName (dénormalisation pour simplifier l'UI)
 *    - Le Repository fait une jointure Family pour récupérer le nom
 *
 * 3. EntryEntity.toDomain() → CollectionEntry
 *    - Convertit cutState String → CutState enum
 *    - "CUT" → CutState.CUT, sinon → CutState.RAW
 *
 * ┌─────────────────────────────────────────────────────────────┐
 * │ Domain → Entity (Écriture vers DB)                          │
 * └─────────────────────────────────────────────────────────────┘
 * 4. Mineral.toEntity() → MineralEntity
 *    - Enlève le familyName (non stocké en DB, relation FK suffit)
 *
 * 5. CollectionEntry.toEntity() → EntryEntity
 *    - Convertit CutState enum → String pour stockage
 *    - CutState.CUT → "CUT", CutState.RAW → "RAW"
 *
 * PIPELINE D'UTILISATION :
 *
 * LECTURE :
 * Room DB → EntryEntity → [toDomain()] → CollectionEntry → ViewModel → UI
 *
 * ÉCRITURE :
 * UI → ViewModel → CollectionEntry → [toEntity()] → EntryEntity → Room DB
 *
 * AVANTAGES :
 * - Séparation des préoccupations (DB ≠ Business Logic)
 * - Facilite les tests (Domain Models simples, pas de dépendance Room)
 * - Permet d'ajouter des transformations métier (validation, formatage)
 * - Migration DB simplifiée (seuls les mappers changent)
 *
 * UTILISÉ PAR :
 * - KayouRepositoryImpl (toutes les méthodes de lecture/écriture)
 *
 * NOTE :
 * - Family n'a pas de mapper Entity→Domain car pas d'écriture utilisateur
 *   (les familles sont créées automatiquement via addMineral)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 */

// ─────────────────────────────────────────────────────────────────────────────────────
// MAPPERS : ENTITY → DOMAIN (Lecture depuis DB)
// ─────────────────────────────────────────────────────────────────────────────────────

fun FamilyEntity.toDomain(): Family = Family(
    id = id,
    name = name
)

fun MineralEntity.toDomain(familyName: String): Mineral = Mineral(
    id = id,
    name = name,
    familyId = familyId,
    familyName = familyName,
    crystalSystem = crystalSystem,
    hardness = hardness,
    opticalIndex1 = opticalIndex1,
    opticalIndex2 = opticalIndex2
)

// ─────────────────────────────────────────────────────────────────────────────────────
// MAPPERS : DOMAIN → ENTITY (Écriture vers DB)
// ─────────────────────────────────────────────────────────────────────────────────────

fun Mineral.toEntity(): MineralEntity = MineralEntity(
    id = id,
    name = name,
    familyId = familyId,
    crystalSystem = crystalSystem,
    hardness = hardness,
    opticalIndex1 = opticalIndex1,
    opticalIndex2 = opticalIndex2
)

fun EntryEntity.toDomain(): CollectionEntry = CollectionEntry(
    id = id,
    mineralId = mineralId,
    photoUri = photoUri,
    color = color,
    cutState = if (cutState == "CUT") CutState.CUT else CutState.RAW,
    cutShape = cutShape,
    provenance = provenance,
    createdAt = createdAt
)

fun CollectionEntry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    mineralId = mineralId,
    photoUri = photoUri,
    color = color,
    cutState = cutState.name, // RAW / CUT
    cutShape = cutShape,
    provenance = provenance,
    createdAt = createdAt
)
