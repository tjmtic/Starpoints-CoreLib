package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.math.Horizontal
import com.abyxcz.starpoints.core.ports.DeviceAttitude
import com.abyxcz.starpoints.core.ports.HeadingAccuracy
import com.abyxcz.starpoints.core.projection.LookDirection
import com.abyxcz.starpoints.core.projection.cameraBasis
import com.abyxcz.starpoints.core.projection.project
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val ANGLE_TOLERANCE = 1e-6
private const val PIXEL_TOLERANCE = 0.01

class ArOrientationTest {
    private fun attitude(r: List<Double>, declination: Double = 0.0) =
        DeviceAttitude(r, HeadingAccuracy.HIGH, declination, 0L)

    private val upright = listOf(1.0, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 1.0, 0.0)
    private val rolled =
        listOf(
            -0.639739,
            -0.295765,
            -0.709406,
            -0.71571,
            0.565691,
            0.409576,
            0.280166,
            0.769751,
            -0.573576,
        )

    @Test
    fun phoneUprightFacingNorth() {
        val look = lookDirectionFrom(attitude(upright))
        assertEquals(0.0, look.azimuthDegrees, 1e-9)
        assertEquals(0.0, look.altitudeDegrees, 1e-9)
        assertEquals(0.0, look.rollDegrees, 1e-9)
    }

    @Test
    fun declinationTurnsTheAzimuth() {
        assertEquals(10.0, lookDirectionFrom(attitude(upright, 10.0)).azimuthDegrees, 1e-9)
    }

    @Test
    fun facingAzimuth120Altitude35Rolled20() {
        val look = lookDirectionFrom(attitude(rolled))
        assertEquals(120.0, look.azimuthDegrees, 1e-3)
        assertEquals(35.0, look.altitudeDegrees, 1e-3)
        val a = assertNotNull(project(Horizontal(38.0, 125.0), look, 60.0, 1000.0, 500.0))
        assertEquals(572.179, a.x, 0.01)
        assertEquals(226.261, a.y, 0.01)
        val b = assertNotNull(project(Horizontal(30.0, 110.0), look, 60.0, 1000.0, 500.0))
        assertEquals(351.878, b.x, 0.01)
        assertEquals(270.542, b.y, 0.01)
    }

    /*
     * Near and at vertical. The device's axes are the very basis [project] builds for [device], so
     * projecting with [device] is where the device's own camera puts a star; the look read back from
     * its attitude must put every star there too, whatever the roll.
     */
    private fun attitudeOf(device: LookDirection): DeviceAttitude {
        val b = cameraBasis(device)
        val back = -b.forward
        return attitude(
            listOf(b.right.x, b.up.x, back.x, b.right.y, b.up.y, back.y, b.right.z, b.up.z, back.z)
        )
    }

    private fun assertSeesWhatTheDeviceSees(device: LookDirection) {
        val look = lookDirectionFrom(attitudeOf(device))
        val side = if (device.altitudeDegrees > 0.0) 1.0 else -1.0
        for ((altitude, azimuth) in listOf(85.0 to 0.0, 84.0 to 100.0, 86.5 to 250.0)) {
            val star = Horizontal(side * altitude, azimuth)
            val expected = assertNotNull(project(star, device, 60.0, 1000.0, 500.0))
            val actual = assertNotNull(project(star, look, 60.0, 1000.0, 500.0), "$device")
            assertEquals(expected.x, actual.x, PIXEL_TOLERANCE, "x of $star from $device")
            assertEquals(expected.y, actual.y, PIXEL_TOLERANCE, "y of $star from $device")
        }
    }

    @Test
    fun aPhoneTiltedUpJustShortOfTheZenithFacesWhereItFaces() {
        val look = lookDirectionFrom(attitudeOf(LookDirection(30.0, 89.7, 0.0)))
        assertEquals(30.0, look.azimuthDegrees, ANGLE_TOLERANCE)
        assertEquals(89.7, look.altitudeDegrees, ANGLE_TOLERANCE)
        assertEquals(0.0, look.rollDegrees, ANGLE_TOLERANCE)
    }

    @Test
    fun justShortOfStraightUpOrDownTheSkyIsWhereTheCameraSeesIt() {
        for (roll in listOf(0.0, 90.0, 180.0, -45.0)) {
            assertSeesWhatTheDeviceSees(LookDirection(30.0, 89.7, roll))
            assertSeesWhatTheDeviceSees(LookDirection(210.0, -89.7, roll))
            assertSeesWhatTheDeviceSees(LookDirection(300.0, 89.99, roll))
        }
    }

    @Test
    fun straightUpOrDownTheSkyIsWhereTheCameraSeesIt() {
        for (roll in listOf(0.0, 90.0, 180.0)) {
            assertSeesWhatTheDeviceSees(LookDirection(30.0, 90.0, roll))
            assertSeesWhatTheDeviceSees(LookDirection(30.0, -90.0, roll))
        }
    }
}
