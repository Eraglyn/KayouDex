package fr.eraglyn.kayoudex.data.local

import android.content.Context
import android.util.Log
import androidx.annotation.RawRes
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import fr.eraglyn.kayoudex.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Database(
    entities = [FamilyEntity::class, MineralEntity::class, EntryEntity::class],
    version = 3,
    exportSchema = false
)
abstract class KayouDexDatabase : RoomDatabase() {
    abstract fun familyDao(): FamilyDao
    abstract fun mineralDao(): MineralDao
    abstract fun entryDao(): EntryDao

    companion object {
        @Volatile
        private var INSTANCE: KayouDexDatabase? = null

        // Compat avec ton ServiceLocator actuel
        fun getInstance(context: Context): KayouDexDatabase = getDatabase(context)

        fun getDatabase(context: Context): KayouDexDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KayouDexDatabase::class.java,
                    "kayoudex.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(PrepopulateCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Charge les données par défaut depuis le fichier JSON.
         * Peut être appelée manuellement pour réinitialiser la base avec les données par défaut.
         */
        suspend fun loadDefaultData(context: Context) {
            prepopulateFromJson(context, R.raw.minerals)
        }
    }
}

/** DTO JSON */
private data class MineralJsonDto(
    @SerializedName("nom") val nom: String,
    @SerializedName("famille") val famille: String,
    @SerializedName("durete") val durete: Double? = null,
    @SerializedName("indiceOptiqueMin") val indiceOptiqueMin: Double? = null,
    @SerializedName("indiceOptiqueMax") val indiceOptiqueMax: Double? = null,
    @SerializedName("birefringence") val birefringence: String? = null,
    @SerializedName("systemeCristallin") val systemeCristallin: String? = null
)

private class PrepopulateCallback(
    private val appContext: Context
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        // Import au 1er lancement de la DB (bloquant pour garantir l'import)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                Log.d("KayouDexDB", "Début du chargement des données depuis minerals.json")
                prepopulateFromJson(appContext, R.raw.minerals)
                Log.d("KayouDexDB", "Chargement terminé avec succès")
            }.onFailure { e ->
                Log.e("KayouDexDB", "Erreur lors du chargement des données: ${e.message}", e)
            }
        }
    }
}

private suspend fun prepopulateFromJson(context: Context, @RawRes rawResId: Int) {
    Log.d("KayouDexDB", "=== Début prepopulateFromJson ===")
    val database = KayouDexDatabase.getDatabase(context)
    val familyDao = database.familyDao()
    val mineralDao = database.mineralDao()

    val jsonText = withContext(Dispatchers.IO) {
        context.resources.openRawResource(rawResId)
            .bufferedReader()
            .use { it.readText() }
    }
    Log.d("KayouDexDB", "JSON lu, longueur: ${jsonText.length}")

    val dtoArray = Gson().fromJson(jsonText, Array<MineralJsonDto>::class.java) ?: emptyArray()
    Log.d("KayouDexDB", "Nombre de minéraux à importer: ${dtoArray.size}")
    if (dtoArray.isEmpty()) {
        Log.w("KayouDexDB", "Le tableau de minéraux est vide!")
        return
    }

    database.withTransaction {
        var familyCount = 0
        var mineralCount = 0
        dtoArray.forEach { dto ->
            val familyName = dto.famille.trim()
            val mineralName = dto.nom.trim()

            if (familyName.isBlank() || mineralName.isBlank()) return@forEach

            // 1) upsert famille
            familyDao.insertIgnore(FamilyEntity(name = familyName))
            familyCount++

            // 2) récupérer familyId
            val family = familyDao.getByName(familyName) ?: return@forEach

            // 3) upsert minéral (name est unique côté table minerals)
            mineralDao.insertIgnore(
                MineralEntity(
                    name = mineralName,
                    familyId = family.id,
                    crystalSystem = dto.systemeCristallin?.trim().takeUnless { it.isNullOrBlank() } ?: "Autres systèmes cristallins",
                    hardness = dto.durete,
                    opticalIndex1 = dto.indiceOptiqueMin,
                    opticalIndex2 = dto.indiceOptiqueMax,
                    birefringence = dto.birefringence?.trim().takeUnless { it.isNullOrBlank() } ?: "Inconnu"
                )
            )
            mineralCount++
        }
        Log.d("KayouDexDB", "Import terminé: $familyCount familles tentées, $mineralCount minéraux tentés")
    }

    // Vérification finale
    val finalFamilyCount = familyDao.countAll()
    val finalMineralCount = mineralDao.countAll()
    Log.d("KayouDexDB", "=== Fin prepopulateFromJson === Familles: $finalFamilyCount, Minéraux: $finalMineralCount")
}
