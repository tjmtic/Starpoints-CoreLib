package com.abyxcz.starpoints.core.math

import kotlin.test.Test
import kotlin.test.assertEquals

class PrecessionTest {
    @Test
    fun meeusExample21bThetaPersei() {
        val result = precessFromJ2000(Equatorial(41.054063, 49.227750), 2462088.69)
        assertEquals(41.547214, result.rightAscensionDegrees, 1e-4)
        assertEquals(49.348483, result.declinationDegrees, 1e-4)
    }

    @Test
    fun j2000EpochIsUnchanged() {
        val result = precessFromJ2000(Equatorial(41.054063, 49.227750), 2451545.0)
        assertEquals(41.054063, result.rightAscensionDegrees, 1e-12)
        assertEquals(49.227750, result.declinationDegrees, 1e-12)
    }

    @Test
    fun toJ2000UndoesFromJ2000() {
        val precession = Precession(2462088.69)
        val back = precession.toJ2000(Equatorial(41.547214, 49.348483))
        assertEquals(41.054063, back.rightAscensionDegrees, 1e-4)
        assertEquals(49.227750, back.declinationDegrees, 1e-4)
        for (position in
            listOf(Equatorial(0.0, 89.9), Equatorial(359.99, -45.0), Equatorial(180.0, 0.0))) {
            val round = precession.toJ2000(precession.fromJ2000(position))
            assertEquals(
                0.0,
                angleBetween(position.rightAscensionDegrees, round.rightAscensionDegrees),
                1e-9,
            )
            assertEquals(position.declinationDegrees, round.declinationDegrees, 1e-9)
        }
    }

    private fun angleBetween(a: Double, b: Double): Double = ((a - b + 540.0) % 360.0) - 180.0
}
