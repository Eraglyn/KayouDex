package fr.eraglyn.kayoudex.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Tests instrumentés pour [FamilyDao] et [MineralDao].
 *
 * ## Ce qu'on teste
 * - Insertion de familles
 * - Insertion de minéraux avec clé étrangère
 * - Requêtes de lecture
 * - Contraintes d'unicité
 * - Suppression en cascade
 *
 * ## Outils utilisés
 * - **AndroidJUnit4** : Runner pour tests instrumentés
 * - **Room InMemory Database** : Base de données temporaire en mémoire
 * - **Coroutines** : Pour les appels suspend
 *
 * Ces tests s'exécutent sur un émulateur ou device Android.
 */
@RunWith(AndroidJUnit4::class)
class MineralDaoTest {

    private lateinit var database: KayouDexDatabase
    private lateinit var familyDao: FamilyDao
    private lateinit var mineralDao: MineralDao

    @Before
    fun setup() {
        // Créer une base de données en mémoire pour les tests
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            KayouDexDatabase::class.java
        )
            .allowMainThreadQueries() // Autoriser les requêtes sur le thread principal pour les tests
            .build()

        familyDao = database.familyDao()
        mineralDao = database.mineralDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    /**
     * Test : Insertion d'une famille et lecture
     */
    @Test
    fun insertFamily_and_getByName_returnsFamily() = runBlocking {
        // Given
        val family = FamilyEntity(name = "Quartz")

        // When
        val familyId = familyDao.insert(family)
        val retrieved = familyDao.getByName("Quartz")

        // Then
        assertNotNull(retrieved)
        assertEquals(familyId, retrieved?.id)
        assertEquals("Quartz", retrieved?.name)
    }

    /**
     * Test : Insertion d'un minéral avec sa famille
     */
    @Test
    fun insertMineral_with_validFamily_succeeds() = runBlocking {
        // Given - Créer d'abord la famille
        val family = FamilyEntity(name = "Béryl")
        val familyId = familyDao.insert(family)

        val mineral = MineralEntity(
            name = "Émeraude",
            familyId = familyId,
            crystalSystem = "Hexagonal",
            hardness = 7.5,
            opticalIndex1 = 1.577,
            opticalIndex2 = 1.583,
            birefringence = "Anisotrope"
        )

        // When
        val mineralId = mineralDao.insert(mineral)
        val retrieved = mineralDao.getById(mineralId)

        // Then
        assertNotNull(retrieved)
        assertEquals("Émeraude", retrieved?.name)
        assertEquals(familyId, retrieved?.familyId)
        assertEquals("Hexagonal", retrieved?.crystalSystem)
        assertEquals(7.5, retrieved?.hardness, 0.01)
    }

    /**
     * Test : Observer les minéraux réagit aux changements
     */
    @Test
    fun observeMinerals_reactsTo_insertions() = runBlocking {
        // Given
        val family = FamilyEntity(name = "Feldspaths")
        val familyId = familyDao.insert(family)

        // When - Observer avant insertion
        val emptyList = mineralDao.observeMinerals().first()

        // Then
        assertEquals(0, emptyList.size)

        // When - Insérer un minéral
        mineralDao.insert(
            MineralEntity(
                name = "Labradorite",
                familyId = familyId,
                crystalSystem = "Triclinique",
                hardness = 6.5,
                opticalIndex1 = 1.559,
                opticalIndex2 = 1.573,
                birefringence = "Anisotrope"
            )
        )

        val listWithOne = mineralDao.observeMinerals().first()

        // Then
        assertEquals(1, listWithOne.size)
        assertEquals("Labradorite", listWithOne[0].name)
    }

    /**
     * Test : Contrainte d'unicité sur le nom de famille
     */
    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun insertFamily_withDuplicateName_throwsException() = runBlocking {
        // Given
        val family1 = FamilyEntity(name = "Opales")
        familyDao.insert(family1)

        // When - Tenter d'insérer une famille avec le même nom
        val family2 = FamilyEntity(name = "Opales")

        // Then - Devrait lancer une exception
        familyDao.insert(family2)
    }

    /**
     * Test : InsertIgnore ne lance pas d'exception sur doublon
     */
    @Test
    fun insertIgnore_withDuplicateName_doesNotThrow() = runBlocking {
        // Given
        val family1 = FamilyEntity(name = "Jaspes")
        familyDao.insertIgnore(family1)

        // When
        val family2 = FamilyEntity(name = "Jaspes")
        val result = familyDao.insertIgnore(family2)

        // Then - Retourne -1 si l'insertion est ignorée
        assertEquals(-1L, result)

        // Vérifier qu'il n'y a toujours qu'une seule famille
        val count = familyDao.countAll()
        assertEquals(1, count)
    }

    /**
     * Test : Suppression d'un minéral
     */
    @Test
    fun deleteMineral_removesMineral() = runBlocking {
        // Given
        val family = FamilyEntity(name = "Test Family")
        val familyId = familyDao.insert(family)

        val mineral = MineralEntity(
            name = "Test Mineral",
            familyId = familyId,
            crystalSystem = "Test",
            hardness = 5.0,
            opticalIndex1 = null,
            opticalIndex2 = null,
            birefringence = "Inconnu"
        )
        val mineralId = mineralDao.insert(mineral)

        // When
        mineralDao.deleteById(mineralId)
        val retrieved = mineralDao.getById(mineralId)

        // Then
        assertNull(retrieved)
    }

    /**
     * Test : Compter tous les minéraux
     */
    @Test
    fun countAll_returnsCorrectCount() = runBlocking {
        // Given
        val family = FamilyEntity(name = "Count Test")
        val familyId = familyDao.insert(family)

        // When - Aucun minéral
        val countBefore = mineralDao.countAll()

        // Then
        assertEquals(0, countBefore)

        // When - Ajouter 3 minéraux
        repeat(3) { index ->
            mineralDao.insert(
                MineralEntity(
                    name = "Mineral $index",
                    familyId = familyId,
                    crystalSystem = "Test",
                    hardness = 5.0,
                    opticalIndex1 = null,
                    opticalIndex2 = null,
                    birefringence = "Inconnu"
                )
            )
        }

        val countAfter = mineralDao.countAll()

        // Then
        assertEquals(3, countAfter)
    }

    /**
     * Test : DeleteAll supprime tous les minéraux
     */
    @Test
    fun deleteAll_removesAllMinerals() = runBlocking {
        // Given - Créer plusieurs minéraux
        val family = FamilyEntity(name = "Delete All Test")
        val familyId = familyDao.insert(family)

        repeat(5) { index ->
            mineralDao.insert(
                MineralEntity(
                    name = "Mineral $index",
                    familyId = familyId,
                    crystalSystem = "Test",
                    hardness = 5.0,
                    opticalIndex1 = null,
                    opticalIndex2 = null,
                    birefringence = "Inconnu"
                )
            )
        }

        // When
        mineralDao.deleteAll()
        val count = mineralDao.countAll()

        // Then
        assertEquals(0, count)
    }
}
