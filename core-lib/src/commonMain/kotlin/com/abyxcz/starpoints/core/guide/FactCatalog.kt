package com.abyxcz.starpoints.core.guide

import com.abyxcz.starpoints.core.catalog.Constellation
import com.abyxcz.starpoints.core.catalog.ConstellationFigure
import com.abyxcz.starpoints.core.catalog.DeepSkyObject
import com.abyxcz.starpoints.core.catalog.StarRecord
import com.abyxcz.starpoints.core.catalog.parseConstellationLines
import com.abyxcz.starpoints.core.catalog.parseConstellations
import com.abyxcz.starpoints.core.catalog.parseDeepSky
import com.abyxcz.starpoints.core.catalog.parseStarNames
import com.abyxcz.starpoints.core.catalog.readCatalog

/**
 * The catalog facts are made from: the shipped catalog files, parsed here in the core.
 *
 * Facts and fiction never share a type only if a [FactSheet] cannot be built from arbitrary text.
 * The records ([StarRecord], [DeepSkyObject], [Constellation]) and the star names are plain display
 * data that anyone can construct, so fact sheets are no longer built from them directly: a sheet
 * comes only from [factSheet], and only [factCatalog] builds a catalog, from the files' own bytes
 * and JSON. Text a model writes cannot become a fact without first being written into a catalog
 * file.
 *
 * Its lists are the parsed files, for drawing and search to share, so they are parsed once.
 */
class FactCatalog
internal constructor(
    val stars: List<StarRecord>,
    val names: Map<Int, String>,
    val constellations: List<Constellation>,
    val figures: List<ConstellationFigure>,
    val deepSky: List<DeepSkyObject>,
) {
    /**
     * The fact sheet for [anchor] (a star, a constellation or a deep-sky object), or null when this
     * catalog has no such object, or [anchor] is a topic with no real object behind it.
     */
    fun factSheet(anchor: GuideAnchor): FactSheet? =
        when (anchor) {
            is GuideAnchor.Star ->
                stars.firstOrNull { it.id == anchor.hipId }?.let { starFactSheet(it, stars, names) }
            is GuideAnchor.Constellation ->
                constellations
                    .filter { it.id == anchor.id }
                    .takeIf { it.isNotEmpty() }
                    ?.let { parts ->
                        constellationFactSheet(
                            anchor.id,
                            parts,
                            figures.firstOrNull { it.id == anchor.id },
                        )
                    }
            is GuideAnchor.DeepSky ->
                deepSky.firstOrNull { it.id == anchor.id }?.let(::deepSkyFactSheet)
            is GuideAnchor.Topic -> null
        }

    companion object {
        /** No catalog loaded yet: no sheets. */
        val EMPTY = FactCatalog(emptyList(), emptyMap(), emptyList(), emptyList(), emptyList())
    }
}

/**
 * Parses the shipped catalog files into a [FactCatalog]: [stars] in the binary star format
 * ([readCatalog]), the others as their JSON files ([parseStarNames], [parseConstellations],
 * [parseConstellationLines], [parseDeepSky]). A file not given leaves its part empty. Throws as
 * those parsers do on a malformed file.
 */
fun factCatalog(
    stars: ByteArray? = null,
    starNames: String? = null,
    constellations: String? = null,
    constellationLines: String? = null,
    deepSky: String? = null,
): FactCatalog =
    FactCatalog(
        stars = stars?.let(::readCatalog).orEmpty(),
        names = starNames?.let(::parseStarNames).orEmpty(),
        constellations = constellations?.let(::parseConstellations).orEmpty(),
        figures = constellationLines?.let(::parseConstellationLines).orEmpty(),
        deepSky = deepSky?.let(::parseDeepSky).orEmpty(),
    )
