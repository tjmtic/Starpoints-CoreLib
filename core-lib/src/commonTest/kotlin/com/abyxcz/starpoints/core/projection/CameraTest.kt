package com.abyxcz.starpoints.core.projection

import com.abyxcz.starpoints.core.math.Horizontal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WIDTH_PX = 1000.0
private const val HEIGHT_PX = 500.0
private const val HFOV_DEGREES = 60.0
private const val TOLERANCE = 1e-6
private const val PIXEL_TOLERANCE = 0.01

class CameraTest {
    @Test
    fun lookDirectionProjectsToCenter() {
        val look = LookDirection(azimuthDegrees = 0.0, altitudeDegrees = 0.0, rollDegrees = 0.0)
        val target = Horizontal(altitudeDegrees = 0.0, azimuthDegrees = 0.0)
        val point = project(target, look, HFOV_DEGREES, WIDTH_PX, HEIGHT_PX)
        assertEquals(500.0, point?.x ?: 0.0, TOLERANCE)
        assertEquals(250.0, point?.y ?: 0.0, TOLERANCE)
    }

    @Test
    fun azimuthThirtyProjectsToRightEdge() {
        val look = LookDirection(azimuthDegrees = 0.0, altitudeDegrees = 0.0, rollDegrees = 0.0)
        val target = Horizontal(altitudeDegrees = 0.0, azimuthDegrees = 30.0)
        val point = project(target, look, HFOV_DEGREES, WIDTH_PX, HEIGHT_PX)
        assertEquals(1000.0, point?.x ?: 0.0, TOLERANCE)
        assertEquals(250.0, point?.y ?: 0.0, TOLERANCE)
    }

    @Test
    fun altitudeTenProjectsAboveCenter() {
        val look = LookDirection(azimuthDegrees = 0.0, altitudeDegrees = 0.0, rollDegrees = 0.0)
        val target = Horizontal(altitudeDegrees = 10.0, azimuthDegrees = 0.0)
        val point = project(target, look, HFOV_DEGREES, WIDTH_PX, HEIGHT_PX)
        assertTrue((point?.y ?: 0.0) < 250.0, "expected y < 250, got ${point?.y}")
    }

    @Test
    fun rollOneEightyFlipsAltitude() {
        val look = LookDirection(azimuthDegrees = 0.0, altitudeDegrees = 0.0, rollDegrees = 180.0)
        val target = Horizontal(altitudeDegrees = 10.0, azimuthDegrees = 0.0)
        val point = project(target, look, HFOV_DEGREES, WIDTH_PX, HEIGHT_PX)
        assertTrue((point?.y ?: 0.0) > 250.0, "expected y > 250, got ${point?.y}")
    }

    /*
     * Straight up and straight down. Expected values are pinhole geometry, not this code: with a
     * 60° field over 1000 px, f = 500 / tan 30° = 866.025 px, so a star 10° from the centre lands
     * f · tan 10° = 152.704 px from it. Looking up at azimuth A, the top of the screen faces away
     * from A, so a star 10° from the zenith toward A sits below the centre, and one toward A + 90°
     * (east of the look, turned by A) sits right of it. Looking down, toward A is above the centre.
     */
    private fun at(azimuth: Double, altitude: Double, look: Double, lookAltitude: Double) =
        project(
            Horizontal(altitudeDegrees = altitude, azimuthDegrees = azimuth),
            LookDirection(azimuthDegrees = look, altitudeDegrees = lookAltitude, rollDegrees = 0.0),
            HFOV_DEGREES,
            WIDTH_PX,
            HEIGHT_PX,
        )

    private fun assertPoint(x: Double, y: Double, point: ScreenPoint?) {
        assertEquals(x, point?.x ?: Double.NaN, PIXEL_TOLERANCE)
        assertEquals(y, point?.y ?: Double.NaN, PIXEL_TOLERANCE)
    }

    @Test
    fun lookingStraightUpKeepsTheSkyTheWayItWasJustBelowTheZenith() {
        for (look in listOf(0.0, 120.0, 300.0)) {
            for (altitude in listOf(89.9999, 90.0)) {
                assertPoint(500.0, 402.704, at(look, 80.0, look, altitude))
                assertPoint(652.704, 250.0, at(look + 90.0, 80.0, look, altitude))
            }
        }
    }

    @Test
    fun lookingStraightDownKeepsTheGroundTheWayItWasJustAboveTheNadir() {
        for (look in listOf(0.0, 120.0)) {
            for (altitude in listOf(-89.9999, -90.0)) {
                assertPoint(500.0, 97.296, at(look, -80.0, look, altitude))
                assertPoint(652.704, 250.0, at(look + 90.0, -80.0, look, altitude))
            }
        }
    }

    @Test
    fun azimuthOneEightyIsBehind() {
        val look = LookDirection(azimuthDegrees = 0.0, altitudeDegrees = 0.0, rollDegrees = 0.0)
        val target = Horizontal(altitudeDegrees = 0.0, azimuthDegrees = 180.0)
        val point = project(target, look, HFOV_DEGREES, WIDTH_PX, HEIGHT_PX)
        assertNull(point)
    }
}
