package fr.eraglyn.kayoudex.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * ═══════════════════════════════════════════════════════════════════════════════════════
 * Entities.kt - Entités de base de données Room
 * ═══════════════════════════════════════════════════════════════════════════════════════
 *
 * RESPONSABILITÉ :
 * - Définir le schéma de la base de données SQLite via Room
 * - Mapper les tables SQL en objets Kotlin
 * - Gérer les contraintes d'intégrité (clés étrangères, unicité)
 *
 * ARCHITECTURE :
 * Fait partie de la couche DATA (Clean Architecture)
 * - Utilisé uniquement par Room et les DAOs
 * - Converti en Domain Models via Mappers.kt
 * - Jamais exposé directement à l'UI
 *
 * SCHÉMA DE BASE DE DONNÉES :
 *
 * ┌──────────────────────────────────────────────────────────────┐
 * │ FamilyEntity (families)                                      │
 * ├──────────────────────────────────────────────────────────────┤
 * │ - id: Long (PK, auto-généré)                                 │
 * │ - name: String (UNIQUE, NOCASE)                              │
 * │                                                              │
 * │ CONTRAINTES:                                                 │
 * │ - Index unique sur name (insensible à la casse)             │
 * │ - Empêche les doublons de familles (ex: "Quartz" = "quartz")│
 * └──────────────────────────────────────────────────────────────┘
 *                         │
 *                         │ 1:N
 *                         ↓
 * ┌──────────────────────────────────────────────────────────────┐
 * │ MineralEntity (minerals)                                     │
 * ├──────────────────────────────────────────────────────────────┤
 * │ - id: Long (PK, auto-généré)                                 │
 * │ - name: String (UNIQUE, NOCASE)                              │
 * │ - family_id: Long (FK → families.id)                         │
 * │ - crystal_system: String                                     │
 * │ - hardness: Double? (échelle de Mohs)                        │
 * │ - optical_index_1: Double? (indice de réfraction min)       │
 * │ - optical_index_2: Double? (indice de réfraction max)       │
 * │                                                              │
 * │ CONTRAINTES:                                                 │
 * │ - FK vers FamilyEntity (RESTRICT: impossible de supprimer   │
 * │   une famille si elle a des minéraux)                       │
 * │ - Index unique sur name                                      │
 * │ - Index sur family_id (optimise les jointures)             │
 * └──────────────────────────────────────────────────────────────┘
 *                         │
 *                         │ 1:N
 *                         ↓
 * ┌──────────────────────────────────────────────────────────────┐
 * │ EntryEntity (collection_entries)                             │
 * ├──────────────────────────────────────────────────────────────┤
 * │ - id: Long (PK, auto-généré)                                 │
 * │ - mineral_id: Long (FK → minerals.id)                        │
 * │ - photo_uri: String? (chemin vers photo interne)            │
 * │ - color: String? (couleur du spécimen)                      │
 * │ - cut_state: String (RAW | CUT)                             │
 * │ - cut_shape: String? (forme de taille si CUT)               │
 * │ - provenance: String? (pays/lieu d'origine)                 │
 * │ - created_at: Long (timestamp millis)                       │
 * │                                                              │
 * │ CONTRAINTES:                                                 │
 * │ - FK vers MineralEntity (CASCADE: supprime les entrées      │
 * │   automatiquement quand le minéral est supprimé)            │
 * │ - Index sur mineral_id (optimise les requêtes par minéral)  │
 * │                                                              │
 * │ RÈGLES MÉTIER (validées dans Repository):                   │
 * │ - Si cut_state = "CUT", cut_shape est obligatoire           │
 * └──────────────────────────────────────────────────────────────┘
 *
 * PIPELINE DE DONNÉES :
 * Entities (SQL) ←─[Room DAOs]─→ Mappers ←─→ Domain Models ─→ ViewModels ─→ UI
 *
 * COLLATION NOCASE :
 * - Les champs name utilisent NOCASE pour comparaisons insensibles à la casse
 * - Permet d'éviter "Quartz" et "quartz" comme entrées séparées
 *
 * UTILISÉ PAR :
 * - KayouDexDatabase.kt (définition des tables)
 * - Dao.kt (requêtes SQL typées)
 * - Mappers.kt (conversion vers Domain Models)
 * ═══════════════════════════════════════════════════════════════════════════════════════
 */

@Entity(
    tableName = "families",
    indices = [Index(value = ["name"], unique = true)]
)
data class FamilyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String
)

@Entity(
    tableName = "minerals",
    foreignKeys = [
        ForeignKey(
            entity = FamilyEntity::class,
            parentColumns = ["id"],
            childColumns = ["family_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["family_id"])
    ]
)
data class MineralEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String,
    @ColumnInfo(name = "family_id") val familyId: Long,
    @ColumnInfo(name = "crystal_system") val crystalSystem: String,
    val hardness: Double?,
    @ColumnInfo(name = "optical_index_1") val opticalIndex1: Double?,
    @ColumnInfo(name = "optical_index_2") val opticalIndex2: Double?
)

@Entity(
    tableName = "collection_entries",
    foreignKeys = [
        ForeignKey(
            entity = MineralEntity::class,
            parentColumns = ["id"],
            childColumns = ["mineral_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["mineral_id"])]
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "mineral_id") val mineralId: Long,
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    val color: String? = null,
    @ColumnInfo(name = "cut_state") val cutState: String = "RAW", // RAW / CUT
    @ColumnInfo(name = "cut_shape") val cutShape: String? = null, // obligatoire si CUT (règle métier côté repo)
    @ColumnInfo(name = "provenance") val provenance: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
