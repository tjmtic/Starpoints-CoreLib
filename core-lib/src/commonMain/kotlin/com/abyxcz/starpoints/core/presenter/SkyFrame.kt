package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.math.Equatorial
import com.abyxcz.starpoints.core.math.Horizontal
import com.abyxcz.starpoints.core.math.Precession
import com.abyxcz.starpoints.core.math.equatorialToHorizontal
import com.abyxcz.starpoints.core.math.horizontalToEquatorial
import com.abyxcz.starpoints.core.math.julianDate
import com.abyxcz.starpoints.core.math.localSiderealTimeDegrees

/**
 * One observer's sky at one instant: the one door between catalog positions and the sky.
 *
 * Catalog positions (stars, constellation lines and labels, deep-sky objects, saved points) are
 * J2000.0. The sky turns about the pole of the date, which precession has moved since: about 0.36°
 * for a star near the equinox by 2026, growing every year. Everything drawn goes through here, so
 * the stars, the lines between them and the labels all move together.
 *
 * @param observer the observer's position.
 * @param epochMillis the instant in epoch milliseconds.
 */
class SkyFrame(private val observer: Observer, epochMillis: Long) {
    private val julianDate = julianDate(epochMillis)
    private val precession = Precession(julianDate)
    private val lst = localSiderealTimeDegrees(julianDate, observer.longitudeEastDegrees)

    /** Where the catalog (J2000.0) position is in this sky: geometric, before refraction. */
    fun horizontalOf(rightAscensionDegrees: Double, declinationDegrees: Double): Horizontal {
        val ofDate = precession.fromJ2000(Equatorial(rightAscensionDegrees, declinationDegrees))
        return equatorialToHorizontal(
            ofDate.rightAscensionDegrees,
            ofDate.declinationDegrees,
            observer.latitudeDegrees,
            lst,
        )
    }

    /** Where the catalog (J2000.0) [position] is in this sky: geometric, before refraction. */
    fun horizontalOf(position: Equatorial): Horizontal =
        horizontalOf(position.rightAscensionDegrees, position.declinationDegrees)

    /** The catalog (J2000.0) position of a direction in this sky: [horizontalOf] undone. */
    fun catalogPositionOf(horizontal: Horizontal): Equatorial =
        precession.toJ2000(
            horizontalToEquatorial(
                horizontal.altitudeDegrees,
                horizontal.azimuthDegrees,
                observer.latitudeDegrees,
                lst,
            )
        )
}
