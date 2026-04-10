package fr.eraglyn.kayoudex.data

import fr.eraglyn.kayoudex.data.local.EntryEntity
import fr.eraglyn.kayoudex.data.local.FamilyEntity
import fr.eraglyn.kayoudex.data.local.MineralEntity
import fr.eraglyn.kayoudex.domain.CollectionEntry
import fr.eraglyn.kayoudex.domain.CutState
import fr.eraglyn.kayoudex.domain.Family
import fr.eraglyn.kayoudex.domain.Mineral
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertNull
import org.junit.Test

/**
 * Tests unitaires pour les Mappers.
 *
 * Teste les conversions bidirectionnelles entre Entities et Domain Models.
 */
class MappersTest {

    @Test
    fun `FamilyEntity to Domain should map correctly`() {
        val entity = FamilyEntity(id = 1, exportId = "uuid-family-1", name = "Silicates")
        val domain = entity.toDomain()

        assertEquals(1, domain.id)
        assertEquals("Silicates", domain.name)
    }

    @Test
    fun `MineralEntity to Domain should map correctly`() {
        val entity = MineralEntity(
            id = 1,
            exportId = "uuid-mineral-1",
            name = "Quartz",
            familyId = 1,
            crystalSystem = "Trigonal",
            hardness = 7.0,
            opticalIndex1 = 1.54,
            opticalIndex2 = 1.55,
            birefringence = "Non"
        )
        val domain = entity.toDomain(familyName = "Silicates")

        assertEquals(1, domain.id)
        assertEquals("Quartz", domain.name)
        assertEquals(1, domain.familyId)
        assertEquals("Silicates", domain.familyName)
        assertEquals("Trigonal", domain.crystalSystem)
        assertEquals(7.0, domain.hardness)
        assertEquals(1.54, domain.opticalIndex1)
        assertEquals(1.55, domain.opticalIndex2)
        assertEquals("Non", domain.birefringence)
    }

    @Test
    fun `MineralEntity to Domain should handle null values`() {
        val entity = MineralEntity(
            id = 1,
            exportId = "uuid-mineral-1",
            name = "Quartz",
            familyId = 1,
            crystalSystem = "Trigonal",
            hardness = null,
            opticalIndex1 = null,
            opticalIndex2 = null,
            birefringence = "Non"
        )
        val domain = entity.toDomain(familyName = "Silicates")

        assertEquals(1, domain.id)
        assertNull(domain.hardness)
        assertNull(domain.opticalIndex1)
        assertNull(domain.opticalIndex2)
    }

    @Test
    fun `Mineral to Entity should map correctly`() {
        val domain = Mineral(
            id = 1,
            exportId = "uuid-test-min",
            name = "Quartz",
            familyId = 1,
            familyName = "Silicates",
            crystalSystem = "Trigonal",
            hardness = 7.0,
            opticalIndex1 = 1.54,
            opticalIndex2 = 1.55,
            birefringence = "Non"
        )
        val entity = domain.toEntity()

        assertEquals(1, entity.id)
        assertEquals("Quartz", entity.name)
        assertEquals(1, entity.familyId)
        assertEquals("Trigonal", entity.crystalSystem)
        assertEquals(7.0, entity.hardness)
        assertEquals(1.54, entity.opticalIndex1)
        assertEquals(1.55, entity.opticalIndex2)
        assertEquals("Non", entity.birefringence)
    }

    @Test
    fun `EntryEntity to Domain should map correctly for RAW state`() {
        val entity = EntryEntity(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = "photo.jpg",
            color = "Transparent",
            cutState = "RAW",
            cutShape = null,
            provenance = "Brésil",
            description = "Cristal limpide",
            createdAt = 1000L
        )
        val domain = entity.toDomain()

        assertEquals(1, domain.id)
        assertEquals(10, domain.mineralId)
        assertEquals("photo.jpg", domain.photoUri)
        assertEquals("Transparent", domain.color)
        assertEquals(CutState.RAW, domain.cutState)
        assertNull(domain.cutShape)
        assertEquals("Brésil", domain.provenance)
        assertEquals("Cristal limpide", domain.description)
        assertEquals(1000L, domain.createdAt)
    }

    @Test
    fun `EntryEntity to Domain should map correctly for CUT state`() {
        val entity = EntryEntity(
            id = 2,
            exportId = "uuid-entry-2",
            mineralId = 10,
            photoUri = "photo2.jpg",
            color = "Rose",
            cutState = "CUT",
            cutShape = "Cabochon",
            provenance = "Madagascar",
            description = "Taille régulière",
            createdAt = 2000L
        )
        val domain = entity.toDomain()

        assertEquals(2, domain.id)
        assertEquals(CutState.CUT, domain.cutState)
        assertEquals("Cabochon", domain.cutShape)
        assertEquals("Taille régulière", domain.description)
    }

    @Test
    fun `CollectionEntry to Entity should map correctly for RAW state`() {
        val domain = CollectionEntry(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = "photo.jpg",
            color = "Transparent",
            cutState = CutState.RAW,
            cutShape = null,
            provenance = "Brésil",
            description = "Cristal limpide",
            createdAt = 1000L
        )
        val entity = domain.toEntity()

        assertEquals(1, entity.id)
        assertEquals(10, entity.mineralId)
        assertEquals("photo.jpg", entity.photoUri)
        assertEquals("Transparent", entity.color)
        assertEquals("RAW", entity.cutState)
        assertNull(entity.cutShape)
        assertEquals("Brésil", entity.provenance)
        assertEquals("Cristal limpide", entity.description)
        assertEquals(1000L, entity.createdAt)
    }

    @Test
    fun `CollectionEntry to Entity should map correctly for CUT state`() {
        val domain = CollectionEntry(
            id = 2,
            exportId = "uuid-entry-2",
            mineralId = 10,
            photoUri = "photo2.jpg",
            color = "Rose",
            cutState = CutState.CUT,
            cutShape = "Cabochon",
            provenance = "Madagascar",
            description = "Taille régulière",
            createdAt = 2000L
        )
        val entity = domain.toEntity()

        assertEquals(2, entity.id)
        assertEquals("CUT", entity.cutState)
        assertEquals("Cabochon", entity.cutShape)
        assertEquals("Taille régulière", entity.description)
    }

    @Test
    fun `bidirectional conversion should preserve data for Family`() {
        val original = Family(id = 42, exportId = "uuid-test-fam", name = "Test Family")
        val entity = FamilyEntity(id = original.id, exportId = original.exportId, name = original.name)
        val converted = entity.toDomain()

        assertEquals(original, converted)
    }

    @Test
    fun `bidirectional conversion should preserve data for Mineral`() {
        val original = Mineral(
            id = 42,
            exportId = "uuid-test-mineral",
            name = "Test Mineral",
            familyId = 1,
            familyName = "Test Family",
            crystalSystem = "Test System",
            hardness = 5.5,
            opticalIndex1 = 1.5,
            opticalIndex2 = 1.6,
            birefringence = "Oui"
        )
        val entity = original.toEntity()
        val converted = entity.toDomain(familyName = "Test Family")

        assertEquals(original, converted)
    }

    @Test
    fun `bidirectional conversion should preserve data for CollectionEntry`() {
        val original = CollectionEntry(
            id = 42,
            exportId = "uuid-test-entry",
            mineralId = 10,
            photoUri = "test.jpg",
            color = "Test Color",
            cutState = CutState.CUT,
            cutShape = "Test Shape",
            provenance = "Test Place",
            description = "Test Description",
            createdAt = 123456L
        )
        val entity = original.toEntity()
        val converted = entity.toDomain()

        assertEquals(original, converted)
    }

    @Test
    fun `EntryEntity should handle null photo URI`() {
        val entity = EntryEntity(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = null,
            color = "Test",
            cutState = "RAW",
            cutShape = null,
            provenance = "Test",
            description = "Desc",
            createdAt = 1000L
        )
        val domain = entity.toDomain()

        assertNull(domain.photoUri)
    }

    @Test
    fun `EntryEntity should handle null color`() {
        val entity = EntryEntity(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = "test.jpg",
            color = null,
            cutState = "RAW",
            cutShape = null,
            provenance = "Test",
            description = "Desc",
            createdAt = 1000L
        )
        val domain = entity.toDomain()

        assertNull(domain.color)
    }

    @Test
    fun `EntryEntity should handle null provenance`() {
        val entity = EntryEntity(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = "test.jpg",
            color = "Test",
            cutState = "RAW",
            cutShape = null,
            provenance = null,
            description = "Desc",
            createdAt = 1000L
        )
        val domain = entity.toDomain()

        assertNull(domain.provenance)
    }

    @Test
    fun `EntryEntity should handle null description`() {
        val entity = EntryEntity(
            id = 1,
            exportId = "uuid-entry-1",
            mineralId = 10,
            photoUri = "test.jpg",
            color = "Test",
            cutState = "RAW",
            cutShape = null,
            provenance = "Test",
            description = null,
            createdAt = 1000L
        )
        val domain = entity.toDomain()

        assertNull(domain.description)
    }
}
