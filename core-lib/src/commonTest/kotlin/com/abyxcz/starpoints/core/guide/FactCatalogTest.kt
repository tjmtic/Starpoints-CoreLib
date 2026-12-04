package com.abyxcz.starpoints.core.guide

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The catalog files as shipped: a binary star blob (SPC1, little-endian) and four JSON files. */
internal object CatalogFiles {
    fun stars(vararg records: List<Number>): ByteArray {
        val bytes = mutableListOf<Byte>()
        fun int32(v: Int) = repeat(4) { bytes += (v shr (8 * it)).toByte() }
        "SPC1".forEach { bytes += it.code.toByte() }
        int32(records.size)
        records.forEach { record ->
            int32(record.first().toInt())
            record.drop(1).forEach { int32(it.toFloat().toRawBits()) }
        }
        return bytes.toByteArray()
    }

    const val NAMES = """{"91262": "Vega"}"""
    const val CONSTELLATIONS =
        """[{"id": "Lyr", "name": "Lyra", "labelRa": 283.0, "labelDec": 36.0}]"""
    const val LINES = """{"Lyr": [[[279.2, 38.8], [281.2, 37.6]]]}"""
    const val DEEP_SKY =
        """[{"id": "M57", "kind": "pn", "ra": 283.3959, "dec": 33.0333, "mag": 9.0,""" +
            """ "name": "Ring Nebula"}]"""
}

class FactCatalogTest {
    private val catalog =
        factCatalog(
            stars =
                CatalogFiles.stars(
                    listOf(32349, 101.287201, -16.716101, -1.44, 0.009),
                    listOf(91262, 279.234711, 38.783699, 0.03, -0.001),
                ),
            starNames = CatalogFiles.NAMES,
            constellations = CatalogFiles.CONSTELLATIONS,
            constellationLines = CatalogFiles.LINES,
            deepSky = CatalogFiles.DEEP_SKY,
        )

    @Test
    fun aStarsSheetComesFromTheCatalogFiles() {
        val sheet = assertNotNull(catalog.factSheet(GuideAnchor.Star(91262)))
        assertEquals("Vega", sheet.title)
        assertEquals("2 of 2", sheet.facts.first { it.key == "brightness rank" }.value)
        // Sirius has no name in the names file, so its sheet names it by designation only.
        assertEquals("HIP 32349", catalog.factSheet(GuideAnchor.Star(32349))?.title)
    }

    @Test
    fun aConstellationsSheetHasItsFigure() {
        val sheet = assertNotNull(catalog.factSheet(GuideAnchor.Constellation("Lyr")))
        assertEquals("Lyra", sheet.title)
        assertEquals("1", sheet.facts.first { it.key == "figure lines" }.value)
    }

    @Test
    fun aDeepSkyObjectsSheetIsTitledByNameAndId() {
        val sheet = assertNotNull(catalog.factSheet(GuideAnchor.DeepSky("M57")))
        assertEquals("Ring Nebula (M57)", sheet.title)
        assertEquals("planetary nebula", sheet.facts.first { it.key == "type" }.value)
    }

    @Test
    fun whatTheFilesLackHasNoSheet() {
        assertNull(catalog.factSheet(GuideAnchor.Star(1)))
        assertNull(catalog.factSheet(GuideAnchor.Constellation("Ori")))
        assertNull(catalog.factSheet(GuideAnchor.DeepSky("M200")))
        assertNull(catalog.factSheet(GuideAnchor.Topic("the-tea-nebula")))
        assertNull(FactCatalog.EMPTY.factSheet(GuideAnchor.Star(91262)))
        assertNull(factCatalog(deepSky = CatalogFiles.DEEP_SKY).factSheet(GuideAnchor.Star(91262)))
    }

    @Test
    fun itsListsAreTheParsedFiles() {
        assertEquals(listOf(32349, 91262), catalog.stars.map { it.id })
        assertEquals(mapOf(91262 to "Vega"), catalog.names)
        assertEquals(listOf("Lyr"), catalog.figures.map { it.id })
        assertEquals(listOf("M57"), catalog.deepSky.map { it.id })
    }
}
