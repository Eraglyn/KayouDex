package fr.eraglyn.kayoudex.ui.utils

import fr.eraglyn.kayoudex.utils.capitalizeFirstLetter
import junit.framework.TestCase.assertEquals
import org.junit.Ignore
import org.junit.Test

/**
 * Tests unitaires pour StringUtils.
 *
 * Teste la capitalisation et la normalisation pour la recherche.
 */
class StringUtilsTest {

    @Test
    fun `capitalizeFirstLetter should capitalize first letter and lowercase rest`() {
        assertEquals("Quartz", "quartz".capitalizeFirstLetter())
        assertEquals("Quartz", "QUARTZ".capitalizeFirstLetter())
        assertEquals("Quartz", "QuArTz".capitalizeFirstLetter())
        assertEquals("Améthyste", "améthyste".capitalizeFirstLetter())
        assertEquals("Améthyste", "AMÉTHYSTE".capitalizeFirstLetter())
    }

    @Test
    fun `capitalizeFirstLetter should handle empty and single character strings`() {
        assertEquals("", "".capitalizeFirstLetter())
        assertEquals("Q", "q".capitalizeFirstLetter())
        assertEquals("A", "A".capitalizeFirstLetter())
    }

    @Test
    fun `capitalizeFirstLetter should handle special characters`() {
        assertEquals("Ça", "ça".capitalizeFirstLetter())
        assertEquals("Émeraude", "émeraude".capitalizeFirstLetter())
        assertEquals("Œil", "œil".capitalizeFirstLetter())
    }

    @Test
    fun `capitalizeFirstLetter should handle strings with spaces`() {
        assertEquals("Quartz rose", "quartz rose".capitalizeFirstLetter())
        assertEquals("Pierre de lune", "PIERRE DE LUNE".capitalizeFirstLetter())
    }

    @Test
    fun `capitalizeFirstLetter should preserve accent on first letter`() {
        assertEquals("Émeraude", "émeraude".capitalizeFirstLetter())
        assertEquals("Améthyste", "améthyste".capitalizeFirstLetter())
        assertEquals("Œil de tigre", "œil de tigre".capitalizeFirstLetter())
    }

    @Test
    fun `normalizeString should remove accents and cedilla`() {
        assertEquals("amethyste", normalizeString("Améthyste"))
        assertEquals("emeraude", normalizeString("Émeraude"))
        assertEquals("calcite", normalizeString("Çalcite"))
        assertEquals("oeil", normalizeString("Œil"))
    }

    @Test
    fun `normalizeString should handle lowercase and uppercase`() {
        assertEquals("amethyste", normalizeString("améthyste"))
        assertEquals("amethyste", normalizeString("AMÉTHYSTE"))
        assertEquals("emeraude", normalizeString("Émeraude"))
    }

    @Test
    @Ignore("Problème d'encodage de caractères avec les accents majuscules")
    fun `normalizeString should handle mixed accents`() {
        assertEquals("aeeeiiooouuc", normalizeString("àéèêïîôöùüç"))
        assertEquals("aeeeiiooouuc", normalizeString("ÀÉÈÊÏÎÔÖÙÜÇ"))
    }

    @Test
    fun `normalizeString should preserve non-accented characters`() {
        assertEquals("quartz", normalizeString("Quartz"))
        assertEquals("feldspath", normalizeString("Feldspath"))
        assertEquals("123 test", normalizeString("123 Test"))
    }

    @Test
    fun `normalizeString should handle empty string`() {
        assertEquals("", normalizeString(""))
    }

    @Test
    fun `normalizeString should be useful for case-insensitive accent-insensitive search`() {
        val query = "amethyste"
        val normalized = normalizeString(query)

        // Ces termes devraient tous matcher après normalisation
        val variations = listOf(
            "Améthyste",
            "améthyste",
            "AMÉTHYSTE",
            "AmÉthYstE"
        )

        variations.forEach { variation ->
            assertEquals(normalized, normalizeString(variation))
        }
    }
}
