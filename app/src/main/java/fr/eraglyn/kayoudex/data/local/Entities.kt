package fr.eraglyn.kayoudex.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entités de base de données Room pour l'application KayouDex.
 *
 * Ce fichier définit le schéma de la base de données SQLite via Room,
 * en mappant les tables SQL en objets Kotlin avec leurs contraintes d'intégrité.
 *
 * ## Responsabilités
 * - Définir le schéma de la base de données SQLite via Room
 * - Mapper les tables SQL en objets Kotlin
 * - Gérer les contraintes d'intégrité (clés étrangères, unicité)
 *
 * ## Architecture
 * Fait partie de la couche DATA (Clean Architecture)
 * - Utilisé uniquement par Room et les DAOs
 * - Converti en Domain Models via [Mappers.kt]
 * - Jamais exposé directement à l'UI
 *
 * ## Schéma de base de données
 *
 * ### FamilyEntity (table: families)
 * Table des familles de minéraux (ex: Silicates, Oxydes)
 * - **id**: Long - Clé primaire auto-générée
 * - **name**: String - Nom de la famille (UNIQUE, NOCASE)
 * - **Contraintes**: Index unique sur name (insensible à la casse) pour éviter les doublons
 *
 * ### MineralEntity (table: minerals)
 * Table des types de minéraux (ex: Quartz, Améthyste)
 * - **id**: Long - Clé primaire auto-générée
 * - **name**: String - Nom du minéral (UNIQUE, NOCASE)
 * - **family_id**: Long - Clé étrangère vers FamilyEntity
 * - **crystal_system**: String - Système cristallin
 * - **hardness**: Double? - Dureté Mohs (optionnel)
 * - **optical_index_1**: Double? - Indice de réfraction min (optionnel)
 * - **optical_index_2**: Double? - Indice de réfraction max (optionnel)
 * - **Contraintes**: FK vers FamilyEntity (RESTRICT), index unique sur name, index sur family_id
 *
 * ### EntryEntity (table: collection_entries)
 * Table des spécimens de collection (entrées individuelles)
 * - **id**: Long - Clé primaire auto-générée
 * - **mineral_id**: Long - Clé étrangère vers MineralEntity
 * - **photo_uri**: String? - Chemin vers photo interne (optionnel)
 * - **color**: String? - Couleur du spécimen (optionnel)
 * - **cut_state**: String - État: "RAW" (brut) ou "CUT" (taillé)
 * - **cut_shape**: String? - Forme de taille si CUT (optionnel)
 * - **provenance**: String? - Pays/lieu d'origine (optionnel)
 * - **created_at**: Long - Timestamp de création en millisecondes
 * - **Contraintes**: FK vers MineralEntity (CASCADE), index sur mineral_id
 * - **Règle métier**: Si cut_state = "CUT", cut_shape doit être renseigné (validé dans Repository)
 *
 * ## Relations
 * - FamilyEntity 1:N MineralEntity (une famille a plusieurs minéraux)
 * - MineralEntity 1:N EntryEntity (un minéral a plusieurs spécimens)
 *
 * ## Pipeline de données
 * Entities (SQL) ←[Room DAOs]→ Mappers ←→ Domain Models → ViewModels → UI
 *
 * ## Collation NOCASE
 * Les champs name utilisent NOCASE pour des comparaisons insensibles à la casse,
 * évitant ainsi des doublons comme "Quartz" et "quartz".
 *
 * @see KayouDexDatabase
 * @see Dao
 * @see Mappers
 */

/**
 * Entité représentant une famille de minéraux.
 *
 * @property id Identifiant unique auto-généré
 * @property exportId Identifiant stable UUID pour sauvegarde/restauration
 * @property name Nom de la famille (unique, insensible à la casse)
 */
@Entity(
    tableName = "families",
    indices = [Index(value = ["name"], unique = true)]
)
data class FamilyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "export_id") val exportId: String = java.util.UUID.randomUUID().toString(),
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String
)

/**
 * Entité représentant un type de minéral.
 *
 * @property id Identifiant unique auto-généré
 * @property exportId Identifiant stable UUID pour sauvegarde/restauration
 * @property name Nom du minéral (unique, insensible à la casse)
 * @property familyId Clé étrangère vers la famille du minéral
 * @property crystalSystem Système cristallin (ex: "Hexagonal", "Cubique")
 * @property hardness Dureté sur l'échelle de Mohs (optionnel)
 * @property opticalIndex1 Indice de réfraction minimum (optionnel)
 * @property opticalIndex2 Indice de réfraction maximum (optionnel)
 * @property birefringence Biréfringence (ex: "Isotrope", "Anisotrope", "Opaque")
 */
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
    @ColumnInfo(name = "export_id") val exportId: String = java.util.UUID.randomUUID().toString(),
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE) val name: String,
    @ColumnInfo(name = "family_id") val familyId: Long,
    @ColumnInfo(name = "crystal_system") val crystalSystem: String,
    val hardness: Double?,
    @ColumnInfo(name = "optical_index_1") val opticalIndex1: Double?,
    @ColumnInfo(name = "optical_index_2") val opticalIndex2: Double?,
    val birefringence: String
)

/**
 * Entité représentant un spécimen de collection.
 *
 * Chaque entrée correspond à un exemplaire physique d'un minéral dans la collection.
 *
 * @property id Identifiant unique auto-généré
 * @property exportId Identifiant stable UUID pour sauvegarde/restauration
 * @property mineralId Clé étrangère vers le type de minéral
 * @property photoUri Chemin URI vers la photo du spécimen (optionnel)
 * @property color Couleur du spécimen (optionnel)
 * @property cutState État du spécimen: "RAW" (brut) ou "CUT" (taillé)
 * @property cutShape Forme de taille si CUT (optionnel mais obligatoire si cutState = "CUT")
 * @property provenance Lieu ou pays d'origine du spécimen (optionnel)
 * @property createdAt Timestamp de création en millisecondes
 */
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
    @ColumnInfo(name = "export_id") val exportId: String = java.util.UUID.randomUUID().toString(),
    @ColumnInfo(name = "mineral_id") val mineralId: Long,
    @ColumnInfo(name = "photo_uri") val photoUri: String? = null,
    val color: String? = null,
    @ColumnInfo(name = "cut_state") val cutState: String = "RAW", // RAW / CUT
    @ColumnInfo(name = "cut_shape") val cutShape: String? = null, // obligatoire si CUT (règle métier côté repo)
    @ColumnInfo(name = "provenance") val provenance: String? = null,
    val description: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
