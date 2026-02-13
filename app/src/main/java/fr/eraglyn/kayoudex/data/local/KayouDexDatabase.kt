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
    version = 2,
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

/** DTO JSON legacy */
private data class MineralJsonDto(
    @SerializedName("nom") val nom: String,
    @SerializedName("famille") val famille: String,
    @SerializedName("durete") val durete: Double? = null,
    @SerializedName("indiceOptiqueN1") val indiceOptiqueN1: Double? = null,
    @SerializedName("indiceOptiqueN2") val indiceOptiqueN2: Double? = null,
    @SerializedName("systemeCristallin") val systemeCristallin: String? = null
)

private class PrepopulateCallback(
    private val appContext: Context
) : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        // Import au 1er lancement de la DB
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                prepopulateFromJson(appContext, R.raw.minerals)
            }.onFailure {
                // volontairement silencieux ici; en prod tu peux logger
            }
        }
    }

    // Si tu veux ré-import à CHAQUE ouverture, décommente:
//     override fun onOpen(db: SupportSQLiteDatabase) {
//         super.onOpen(db)
//         CoroutineScope(Dispatchers.IO).launch {
//             runCatching { prepopulateFromJson(appContext, R.raw.minerals) }.onFailure { Log.d("ImportJson","Erreur onOpenJson") }
//         }
//     }
}

private suspend fun prepopulateFromJson(context: Context, @RawRes rawResId: Int) {
    val database = KayouDexDatabase.getDatabase(context)
    val familyDao = database.familyDao()
    val mineralDao = database.mineralDao()

    val jsonText = withContext(Dispatchers.IO) {
        context.resources.openRawResource(rawResId)
            .bufferedReader()
            .use { it.readText() }
    }

    val dtoArray = Gson().fromJson(jsonText, Array<MineralJsonDto>::class.java) ?: emptyArray()
    if (dtoArray.isEmpty()) return

    database.withTransaction {
        dtoArray.forEach { dto ->
            val familyName = dto.famille.trim()
            val mineralName = dto.nom.trim()

            if (familyName.isBlank() || mineralName.isBlank()) return@forEach

            // 1) upsert famille
            familyDao.insertIgnore(FamilyEntity(name = familyName))

            // 2) récupérer familyId
            val family = familyDao.getByName(familyName) ?: return@forEach

            // 3) upsert minéral (name est unique côté table minerals)
            mineralDao.insertIgnore(
                MineralEntity(
                    name = mineralName,
                    familyId = family.id,
                    crystalSystem = dto.systemeCristallin?.trim().takeUnless { it.isNullOrBlank() } ?: "Inconnu",
                    hardness = dto.durete,
                    opticalIndex1 = dto.indiceOptiqueN1,
                    opticalIndex2 = dto.indiceOptiqueN2
                )
            )
        }
    }
}
