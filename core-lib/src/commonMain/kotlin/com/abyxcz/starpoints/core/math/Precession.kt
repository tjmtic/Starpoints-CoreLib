package com.abyxcz.starpoints.core.math

import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Equatorial coordinates in degrees. */
data class Equatorial(val rightAscensionDegrees: Double, val declinationDegrees: Double)

/**
 * Precession between the J2000.0 epoch and one date (Meeus ch. 21, rigorous method): three
 * rotations, ζ about the pole, θ about the equinox's axis, z about the new pole. The angles are
 * computed once, so a whole catalog can be moved with one instance, in either direction.
 *
 * @param julianDate the date of the equator and equinox to precess to or from.
 */
class Precession(julianDate: Double) {
    private val cosZeta: Double
    private val sinZeta: Double
    private val cosZ: Double
    private val sinZ: Double
    private val cosTheta: Double
    private val sinTheta: Double

    init {
        val t = julianCenturiesSinceJ2000(julianDate)
        val zeta = (2306.2181 * t + 0.30188 * t * t + 0.017998 * t * t * t) / 3600.0
        val z = (2306.2181 * t + 1.09468 * t * t + 0.018203 * t * t * t) / 3600.0
        val theta = (2004.3109 * t - 0.42665 * t * t - 0.041833 * t * t * t) / 3600.0
        cosZeta = cos(zeta.toRadians())
        sinZeta = sin(zeta.toRadians())
        cosZ = cos(z.toRadians())
        sinZ = sin(z.toRadians())
        cosTheta = cos(theta.toRadians())
        sinTheta = sin(theta.toRadians())
    }

    /** [position] at J2000.0, on the equator and equinox of the date. */
    fun fromJ2000(position: Equatorial): Equatorial {
        val (x, y, z) = position.unit()
        // α + ζ, then tilt by θ, then α + z.
        val x1 = x * cosZeta - y * sinZeta
        val y1 = x * sinZeta + y * cosZeta
        val x2 = cosTheta * x1 - sinTheta * z
        val z2 = sinTheta * x1 + cosTheta * z
        return equatorial(x2 * cosZ - y1 * sinZ, x2 * sinZ + y1 * cosZ, z2)
    }

    /** [position] on the equator and equinox of the date, at J2000.0: [fromJ2000] undone. */
    fun toJ2000(position: Equatorial): Equatorial {
        val (x, y, z) = position.unit()
        val x2 = x * cosZ + y * sinZ
        val y1 = -x * sinZ + y * cosZ
        val x1 = cosTheta * x2 + sinTheta * z
        val z1 = -sinTheta * x2 + cosTheta * z
        return equatorial(x1 * cosZeta + y1 * sinZeta, -x1 * sinZeta + y1 * cosZeta, z1)
    }
}

/**
 * Precesses an equatorial position from the J2000.0 epoch to the given Julian date (Meeus ch. 21,
 * rigorous method). To move many positions to one date, build one [Precession] instead.
 *
 * @param position equatorial coordinates at J2000.0 in degrees.
 * @param julianDate target Julian date.
 * @return precessed [Equatorial] coordinates in degrees.
 */
fun precessFromJ2000(position: Equatorial, julianDate: Double): Equatorial =
    Precession(julianDate).fromJ2000(position)

private fun Equatorial.unit(): Triple<Double, Double, Double> {
    val alpha = rightAscensionDegrees.toRadians()
    val delta = declinationDegrees.toRadians()
    return Triple(cos(delta) * cos(alpha), cos(delta) * sin(alpha), sin(delta))
}

private fun equatorial(x: Double, y: Double, z: Double): Equatorial =
    Equatorial(atan2(y, x).toDegrees().normalizeDegrees(), asin(z.coerceIn(-1.0, 1.0)).toDegrees())
