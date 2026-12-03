package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.catalog.ConstellationFigure
import com.abyxcz.starpoints.core.math.Equatorial
import com.abyxcz.starpoints.core.math.horizontalToEquatorial
import com.abyxcz.starpoints.core.math.julianDate
import com.abyxcz.starpoints.core.math.localSiderealTimeDegrees
import com.abyxcz.starpoints.core.projection.LookDirection
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TOLERANCE = 0.5
private const val EPOCH_MILLIS = 1_790_542_800_000L
private const val WIDTH_PX = 1000.0
private const val HEIGHT_PX = 500.0

class VisibleLinesTest {
    private val observer = Observer(51.4769, 0.0)
    private val screen = ScreenSize(WIDTH_PX, HEIGHT_PX)
    // Vega as seen at EPOCH_MILLIS from Greenwich: its J2000 position precessed to the date, then
    // refracted (an independent Meeus ch. 12/13/21 computation; the J2000 sky was
    // 263.4886/58.0508).
    private val vegaLook =
        LookDirection(azimuthDegrees = 263.3234, altitudeDegrees = 58.2044, rollDegrees = 0.0)
    private val view = SkyView(look = vegaLook, fieldOfViewDegrees = 60.0)

    private fun figure(vararg points: Equatorial): List<ConstellationFigure> =
        listOf(ConstellationFigure("test", listOf(points.toList())))

    @Test
    fun vegaSheliakGivesOneSegment() {
        val vega = Equatorial(279.23473, 38.78369)
        val sheliak = Equatorial(282.51998, 33.36267)
        val segments = visibleLines(figure(vega, sheliak), view, observer, EPOCH_MILLIS, screen)
        assertEquals(1, segments.size)
        assertEquals(500.0, segments[0].x1, TOLERANCE)
        assertEquals(250.0, segments[0].y1, TOLERANCE)
        assertEquals(409.96, segments[0].x2, TOLERANCE)
        assertEquals(266.48, segments[0].y2, TOLERANCE)
    }

    @Test
    fun belowHorizonFigureGivesNothing() {
        val betelgeuse = Equatorial(88.79294, 7.40706)
        val rigel = Equatorial(78.63447, -8.20164)
        val segments = visibleLines(figure(betelgeuse, rigel), view, observer, EPOCH_MILLIS, screen)
        assertTrue(segments.isEmpty(), "Betelgeuse-Rigel should be below the horizon")
    }

    @Test
    fun vegaPolarisGivesOneSegment() {
        val vega = Equatorial(279.23473, 38.78369)
        val polaris = Equatorial(37.95456, 89.26411)
        val segments = visibleLines(figure(vega, polaris), view, observer, EPOCH_MILLIS, screen)
        assertEquals(1, segments.size)
        assertEquals(500.0, segments[0].x1, TOLERANCE)
        assertEquals(250.0, segments[0].y1, TOLERANCE)
    }

    /* A point placed by its horizontal position in this scene (true altitude; refraction is 0
    below -1°). Only the pairing is under test here, not the coordinates. */
    private fun at(azimuthDegrees: Double, altitudeDegrees: Double): Equatorial {
        val lst = localSiderealTimeDegrees(julianDate(EPOCH_MILLIS), observer.longitudeEastDegrees)
        return horizontalToEquatorial(
            altitudeDegrees,
            azimuthDegrees,
            observer.latitudeDegrees,
            lst,
        )
    }

    private val vega = Equatorial(279.23473, 38.78369)
    private val sheliak = Equatorial(282.51998, 33.36267)

    // Up, but opposite the look (az 263.5, alt 58): forward · v < 0, so project gives null.
    private val behindTheCamera by lazy { at(azimuthDegrees = 83.4886, altitudeDegrees = 20.0) }

    // In the look's direction, 10° below the horizon: it projects, far below the screen.
    private val belowTheHorizon by lazy { at(azimuthDegrees = 263.4886, altitudeDegrees = -10.0) }

    private fun ScreenSegment.joinsVegaToSheliak(): Boolean =
        abs(x1 - 500.0) < TOLERANCE &&
            abs(y1 - 250.0) < TOLERANCE &&
            abs(x2 - 409.96) < TOLERANCE &&
            abs(y2 - 266.48) < TOLERANCE

    @Test
    fun aMiddlePointBehindTheCameraBreaksTheLine() {
        val segments =
            visibleLines(
                figure(vega, behindTheCamera, sheliak),
                view,
                observer,
                EPOCH_MILLIS,
                screen,
            )
        assertTrue(segments.isEmpty(), "no segment may skip the hidden point: $segments")
    }

    @Test
    fun aMiddlePointBelowTheHorizonNeverJoinsItsNeighbours() {
        val segments =
            visibleLines(
                figure(vega, belowTheHorizon, sheliak),
                view,
                observer,
                EPOCH_MILLIS,
                screen,
            )
        assertEquals(2, segments.size, "Vega–below and below–Sheliak, each with one end up")
        assertFalse(
            segments.any { it.joinsVegaToSheliak() },
            "a false Vega–Sheliak line: $segments",
        )
        assertEquals(500.0, segments[0].x1, TOLERANCE)
        assertEquals(250.0, segments[0].y1, TOLERANCE)
        assertEquals(segments[0].x2, segments[1].x1, TOLERANCE)
        assertEquals(segments[0].y2, segments[1].y1, TOLERANCE)
        assertEquals(409.96, segments[1].x2, TOLERANCE)
        assertEquals(266.48, segments[1].y2, TOLERANCE)
    }

    @Test
    fun aSegmentWithOneEndBelowTheHorizonIsKept() {
        val segments =
            visibleLines(figure(vega, belowTheHorizon), view, observer, EPOCH_MILLIS, screen)
        assertEquals(1, segments.size, "one end is up and on screen; the canvas clips the rest")
        assertEquals(500.0, segments[0].x1, TOLERANCE)
        assertEquals(250.0, segments[0].y1, TOLERANCE)
        assertTrue(segments[0].y2 > HEIGHT_PX, "the end below the horizon is below the screen")
    }

    @Test
    fun threePointFigureGivesTwoSegments() {
        val vega = Equatorial(279.23473, 38.78369)
        val sheliak = Equatorial(282.51998, 33.36267)
        val alkaid = Equatorial(286.65374, 49.31329)
        val segments =
            visibleLines(figure(vega, sheliak, alkaid), view, observer, EPOCH_MILLIS, screen)
        assertEquals(2, segments.size)
    }
}
