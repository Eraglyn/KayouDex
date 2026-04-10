package fr.eraglyn.kayoudex.domain

/**
 * État de taille d'un spécimen de minéral.
 *
 * @property RAW Pierre brute non taillée
 * @property CUT Pierre taillée (nécessite [CollectionEntry.cutShape])
 */
enum class CutState { RAW, CUT }

/**
 * Famille de minéraux (ex: Silicates, Carbonates).
 *
 * Représente un groupe taxonomique de minéraux partageant des caractéristiques communes.
 *
 * @property id Identifiant unique de la famille (auto-généré par Room)
 * @property exportId Identifiant stable pour la sauvegarde/restauration (UUID)
 * @property name Nom de la famille (ex: "Silicates")
 */
data class Family(
    val id: Long,
    val exportId: String,
    val name: String
)

/**
 * Minéral avec ses caractéristiques minéralogiques.
 *
 * Représente une fiche de référence d'un minéral avec toutes ses propriétés.
 *
 * @property id Identifiant unique du minéral (auto-généré par Room)
 * @property exportId Identifiant stable pour la sauvegarde/restauration (UUID)
 * @property name Nom du minéral (ex: "Quartz")
 * @property familyId Identifiant de la famille à laquelle appartient le minéral
 * @property familyName Nom de la famille (dénormalisé pour faciliter l'affichage)
 * @property crystalSystem Système cristallin (ex: "Hexagonal", "Cubique")
 * @property hardness Dureté sur l'échelle de Mohs (1-10), null si inconnue
 * @property opticalIndex1 Indice de réfraction minimum, null si inconnu
 * @property opticalIndex2 Indice de réfraction maximum, null si inconnu
 * @property birefringence Biréfringence (ex: "Isotrope", "Anisotrope", "Opaque")
 */
data class Mineral(
    val id: Long,
    val exportId: String,
    val name: String,
    val familyId: Long,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val opticalIndex1: Double?,
    val opticalIndex2: Double?,
    val birefringence: String
)

/**
 * Spécimen physique d'un minéral dans la collection.
 *
 * Représente une pierre réelle possédée, avec ses caractéristiques individuelles.
 * Un même minéral peut avoir plusieurs spécimens dans la collection.
 *
 * @property id Identifiant unique du spécimen (auto-généré par Room)
 * @property exportId Identifiant stable pour la sauvegarde/restauration (UUID)
 * @property mineralId Identifiant du minéral de référence
 * @property photoUri URI de la photo du spécimen (stockage interne), null si pas de photo
 * @property color Couleur du spécimen (ex: "Rose", "Transparent"), null si non spécifiée
 * @property cutState État de taille ([CutState.RAW] ou [CutState.CUT])
 * @property cutShape Forme de taille si [cutState] = [CutState.CUT] (ex: "Rond", "Ovale"), null sinon
 * @property provenance Provenance géographique (pays, région), null si inconnue
 * @property createdAt Timestamp de création (milliseconds)
 */
data class CollectionEntry(
    val id: Long,
    val exportId: String,
    val mineralId: Long,
    val photoUri: String?,
    val color: String?,
    val cutState: CutState,
    val cutShape: String?,
    val provenance: String?,
    val description: String?,
    val createdAt: Long
)

/**
 * DTO pour créer un nouveau minéral.
 *
 * Utilisé lors de l'ajout d'un minéral via l'interface utilisateur.
 * L'ID est généré automatiquement par la base de données.
 *
 * @property name Nom du minéral
 * @property familyName Nom de la famille (création automatique si inexistante)
 * @property crystalSystem Système cristallin
 * @property hardness Dureté Mohs, null si inconnue
 * @property opticalIndex1 Indice de réfraction min, null si inconnu
 * @property opticalIndex2 Indice de réfraction max, null si inconnu
 * @property birefringence Biréfringence (ex: "Isotrope", "Anisotrope", "Opaque")
 */
data class MineralCreate(
    val name: String,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val opticalIndex1: Double?,
    val opticalIndex2: Double?,
    val birefringence: String
)

/**
 * DTO pour ajouter un spécimen à la collection.
 *
 * Utilisé lors de l'ajout d'un spécimen via l'interface utilisateur.
 * L'ID et le timestamp sont générés automatiquement.
 *
 * @property mineralId Identifiant du minéral de référence
 * @property photoUri URI de la photo, null si pas de photo
 * @property color Couleur du spécimen, null si non spécifiée
 * @property cutState État de taille
 * @property cutShape Forme de taille (obligatoire si [cutState] = [CutState.CUT])
 * @property provenance Provenance géographique, null si inconnue
 */
data class CollectionEntryCreate(
    val mineralId: Long,
    val photoUri: String?,
    val color: String?,
    val cutState: CutState,
    val cutShape: String?,
    val provenance: String?,
    val description: String?
)
