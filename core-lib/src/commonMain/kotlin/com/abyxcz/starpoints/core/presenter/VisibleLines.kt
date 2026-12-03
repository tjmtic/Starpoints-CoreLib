package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.catalog.ConstellationFigure
import com.abyxcz.starpoints.core.math.Equatorial
import com.abyxcz.starpoints.core.math.Horizontal
import com.abyxcz.starpoints.core.math.apparentAltitudeDegrees
import com.abyxcz.starpoints.core.math.equatorialToHorizontal
import com.abyxcz.starpoints.core.math.julianDate
import com.abyxcz.starpoints.core.math.localSiderealTimeDegrees
import com.abyxcz.starpoints.core.projection.ScreenPoint
import com.abyxcz.starpoints.core.projection.project

private const val OFFSCREEN_MARGIN_PX = 20.0

/**
 * A line segment on the screen in pixels.
 *
 * @property x1 start x in pixels.
 * @property y1 start y in pixels.
 * @property x2 end x in pixels.
 * @property y2 end y in pixels.
 */
data class ScreenSegment(val x1: Double, val y1: Double, val x2: Double, val y2: Double)

private fun ScreenSize.shows(p: ScreenPoint): Boolean =
    p.x in -OFFSCREEN_MARGIN_PX..(widthPx + OFFSCREEN_MARGIN_PX) &&
        p.y in -OFFSCREEN_MARGIN_PX..(heightPx + OFFSCREEN_MARGIN_PX)

/**
 * Projects the visible constellation lines to screen segments.
 *
 * @param figures the constellation figures.
 * @param view the sky view state.
 * @param observer the observer's position.
 * @param epochMillis the observation instant in epoch milliseconds.
 * @param screen the screen dimensions.
 * @return the visible line segments.
 */
fun visibleLines(
    figures: List<ConstellationFigure>,
    view: SkyView,
    observer: Observer,
    epochMillis: Long,
    screen: ScreenSize,
): List<ScreenSegment> {
    val jd = julianDate(epochMillis)
    val lst = localSiderealTimeDegrees(jd, observer.longitudeEastDegrees)
    return figures
        .asSequence()
        .flatMap { figure -> figure.polylines.asSequence() }
        .flatMap { line -> segmentsFor(line, view, observer.latitudeDegrees, lst, screen) }
        .toList()
}

/**
 * One polyline vertex: where it lands on screen (null when behind the camera), and whether it is
 * up.
 */
private class Vertex(val point: ScreenPoint?, val aboveHorizon: Boolean)

/*
 * Pair consecutive vertices FIRST, then judge each pair: a vertex that is dropped must break the
 * line, never join its neighbours (dropping it before pairing drew A–C for a figure A–B–C).
 */
private fun segmentsFor(
    line: List<Equatorial>,
    view: SkyView,
    latitudeDegrees: Double,
    lst: Double,
    screen: ScreenSize,
): Sequence<ScreenSegment> =
    line
        .map { vertexFor(it, view, latitudeDegrees, lst, screen) }
        .zipWithNext()
        .asSequence()
        .mapNotNull { (a, b) -> segmentOf(a, b, screen) }

private fun segmentOf(a: Vertex, b: Vertex, screen: ScreenSize): ScreenSegment? {
    val start = a.point
    val end = b.point
    if (start == null || end == null) return null // either end behind the camera
    val up = a.aboveHorizon || b.aboveHorizon // both below: drop; one below: the canvas clips
    val seen = screen.shows(start) || screen.shows(end)
    return if (up && seen) ScreenSegment(start.x, start.y, end.x, end.y) else null
}

private fun vertexFor(
    point: Equatorial,
    view: SkyView,
    latitudeDegrees: Double,
    lst: Double,
    screen: ScreenSize,
): Vertex {
    val horizontal =
        equatorialToHorizontal(
            point.rightAscensionDegrees,
            point.declinationDegrees,
            latitudeDegrees,
            lst,
        )
    val altitude = apparentAltitudeDegrees(horizontal.altitudeDegrees)
    val projected =
        project(
            Horizontal(altitude, horizontal.azimuthDegrees),
            view.look,
            view.fieldOfViewDegrees,
            screen.widthPx,
            screen.heightPx,
        )
    return Vertex(projected, altitude >= 0.0)
}
