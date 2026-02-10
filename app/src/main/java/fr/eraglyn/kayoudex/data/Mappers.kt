package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.Mineral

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
    fantasyNotch = fantasyNotch,
    createdAt = createdAt
)

fun CollectionEntry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    mineralId = mineralId,
    photoUri = photoUri,
    color = color,
    cutState = cutState.name, // RAW / CUT
    cutShape = cutShape,
    fantasyNotch = fantasyNotch,
    createdAt = createdAt
)
