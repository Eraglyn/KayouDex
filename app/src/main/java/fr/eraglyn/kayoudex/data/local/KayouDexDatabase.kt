package fr.eraglyn.kayoudex.data.local

import android.content.Context
import android.util.Log
import androidx.annotation.RawRes
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import fr.eraglyn.kayoudex.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Database(
    entities = [FamilyEntity::class, MineralEntity::class, EntryEntity::class],
    version = 5,
    exportSchema = false
)
abstract class KayouDexDatabase : RoomDatabase() {

    abstract fun familyDao(): FamilyDao
    abstract fun mineralDao(): MineralDao
    abstract fun entryDao(): EntryDao

    companion object {
        private const val TAG = "KayouDexDatabase"
        private const val DATABASE_NAME = "kayoudex.db"

        @Volatile
        private var INSTANCE: KayouDexDatabase? = null

        /**
         * Empêche deux initialisations JSON de tourner en parallèle.
         */
        private val initializationMutex = Mutex()

        /**
         * Compatibilité avec le ServiceLocator existant.
         */
        fun getInstance(context: Context): KayouDexDatabase = getDatabase(context)

        fun getDatabase(context: Context): KayouDexDatabase {
            val appContext = context.applicationContext

            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appContext,
                    KayouDexDatabase::class.java,
                    DATABASE_NAME
                )
                    // Important :
                    // on retire fallbackToDestructiveMigration() pour éviter
                    // toute recréation silencieuse qui effacerait les données.
                    .build()
                    .also { INSTANCE = it }
            }
        }

        /**
         * Initialise les données par défaut uniquement si la base est vide.
         * À utiliser au démarrage de l'application.
         */
        suspend fun ensureDefaultDataLoaded(context: Context) {
            seedFromJson(
                context = context.applicationContext,
                rawResId = R.raw.minerals,
                onlyIfDatabaseIsEmpty = true
            )
        }

        /**
         * Recharge explicitement les données par défaut.
         * À utiliser après une remise à zéro volontaire de la base.
         */
        suspend fun loadDefaultData(context: Context) {
            seedFromJson(
                context = context.applicationContext,
                rawResId = R.raw.minerals,
                onlyIfDatabaseIsEmpty = false
            )
        }

        private suspend fun seedFromJson(
            context: Context,
            @RawRes rawResId: Int,
            onlyIfDatabaseIsEmpty: Boolean
        ) {
            initializationMutex.withLock {
                val database = getDatabase(context)
                val familyDao = database.familyDao()
                val mineralDao = database.mineralDao()

                val initialFamilyCount = familyDao.countAll()
                val initialMineralCount = mineralDao.countAll()

                if (onlyIfDatabaseIsEmpty && (initialFamilyCount > 0 || initialMineralCount > 0)) {
                    Log.d(
                        TAG,
                        "Initialisation ignorée : base déjà non vide " +
                                "(families=$initialFamilyCount, minerals=$initialMineralCount)"
                    )
                    return
                }

                val jsonText = withContext(Dispatchers.IO) {
                    context.resources
                        .openRawResource(rawResId)
                        .bufferedReader()
                        .use { it.readText() }
                }

                val dtoArray: Array<MineralJsonDto> =
                    Gson().fromJson(jsonText, Array<MineralJsonDto>::class.java)
                        ?: emptyArray<MineralJsonDto>()

                if (dtoArray.isEmpty()) {
                    Log.w(TAG, "Aucune donnée par défaut à importer.")
                    return
                }

                var insertedFamilies = 0
                var insertedMinerals = 0

                database.withTransaction {
                    dtoArray.forEach { dto ->
                        val familyName = dto.famille.cleanText()
                        val mineralName = dto.nom.cleanText()

                        if (familyName.isNullOrBlank() || mineralName.isNullOrBlank()) {
                            return@forEach
                        }

                        val familyInsertResult = familyDao.insertIgnore(
                            FamilyEntity(name = familyName)
                        )
                        if (familyInsertResult != -1L) {
                            insertedFamilies++
                        }

                        val familyId = familyDao.getByName(familyName)?.id ?: return@forEach

                        val mineralInsertResult = mineralDao.insertIgnore(
                            MineralEntity(
                                name = mineralName,
                                familyId = familyId,
                                crystalSystem = dto.systemeCristallin.cleanText()
                                    ?: DEFAULT_CRYSTAL_SYSTEM,
                                hardness = dto.durete,
                                opticalIndex1 = dto.indiceOptiqueMin,
                                opticalIndex2 = dto.indiceOptiqueMax,
                                birefringence = dto.birefringence.cleanText()
                                    ?: DEFAULT_BIREFRINGENCE
                            )
                        )
                        if (mineralInsertResult != -1L) {
                            insertedMinerals++
                        }
                    }
                }

                val finalFamilyCount = familyDao.countAll()
                val finalMineralCount = mineralDao.countAll()

                Log.d(
                    TAG,
                    "Import JSON terminé : " +
                            "familles ajoutées=$insertedFamilies, " +
                            "minéraux ajoutés=$insertedMinerals, " +
                            "totaux finaux families=$finalFamilyCount, minerals=$finalMineralCount"
                )
            }
        }

        private const val DEFAULT_CRYSTAL_SYSTEM = "Autres systèmes cristallins"
        private const val DEFAULT_BIREFRINGENCE = "Inconnu"
    }
}

/**
 * DTO utilisé pour parser minerals.json.
 */
private data class MineralJsonDto(
    @SerializedName("nom") val nom: String,
    @SerializedName("famille") val famille: String,
    @SerializedName("durete") val durete: Double? = null,
    @SerializedName("indiceOptiqueMin") val indiceOptiqueMin: Double? = null,
    @SerializedName("indiceOptiqueMax") val indiceOptiqueMax: Double? = null,
    @SerializedName("birefringence") val birefringence: String? = null,
    @SerializedName("systemeCristallin") val systemeCristallin: String? = null
)

private fun String?.cleanText(): String? =
    this?.trim()?.takeIf { it.isNotEmpty() }