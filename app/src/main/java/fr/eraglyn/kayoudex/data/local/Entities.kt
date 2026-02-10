package fr.eraglyn.kayoudex.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
    @ColumnInfo(name = "fantasy_notch") val fantasyNotch: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
