package fr.eraglyn.kayoudex.domain

enum class CutState { RAW, CUT }

data class Family(
    val id: Long,
    val name: String
)

data class Mineral(
    val id: Long,
    val name: String,
    val familyId: Long,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val opticalIndex1: Double?,
    val opticalIndex2: Double?
)

data class CollectionEntry(
    val id: Long,
    val mineralId: Long,
    val photoUri: String?,
    val color: String?,
    val cutState: CutState,
    val cutShape: String?,
    val fantasyNotch: Boolean,
    val createdAt: Long
)

data class MineralCreate(
    val name: String,
    val familyName: String,
    val crystalSystem: String,
    val hardness: Double?,
    val opticalIndex1: Double?,
    val opticalIndex2: Double?
)

data class CollectionEntryCreate(
    val mineralId: Long,
    val photoUri: String?,
    val color: String?,
    val cutState: CutState,
    val cutShape: String?,
    val fantasyNotch: Boolean
)
