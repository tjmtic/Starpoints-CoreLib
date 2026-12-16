package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.math.normalizeDegrees
import com.abyxcz.starpoints.core.math.toDegrees
import com.abyxcz.starpoints.core.ports.DeviceAttitude
import com.abyxcz.starpoints.core.projection.LookDirection
import com.abyxcz.starpoints.core.projection.Vec3
import com.abyxcz.starpoints.core.projection.cameraBasis
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.hypot

private const val ROW_SIZE = 3

/**
 * Below this, the forward vector has no horizontal direction: the camera looks straight up or down.
 */
private const val LEVEL_LENGTH = 1e-9

fun lookDirectionFrom(attitude: DeviceAttitude): LookDirection {
    val (row0, row1, row2) = attitude.rotationMatrix.chunked(ROW_SIZE)
    val look =
        lookFrom(
            right = Vec3(row0[0], row1[0], row2[0]),
            up = Vec3(row0[1], row1[1], row2[1]),
            forward = -Vec3(row0[2], row1[2], row2[2]),
        )
    // In R's own frame first: the declination turns only the returned azimuth.
    return look.copy(
        azimuthDegrees =
            (look.azimuthDegrees + attitude.magneticDeclinationDegrees).normalizeDegrees()
    )
}

/**
 * The look direction of a camera whose axes are [right], [up] and [forward] (unit vectors in ENU).
 * The roll is measured against the basis [project] builds for the same look, so [project]
 * reproduces that camera. Shared by [lookDirectionFrom] and [smooth].
 */
internal fun lookFrom(right: Vec3, up: Vec3, forward: Vec3): LookDirection {
    val altitude = asin(forward.z.coerceIn(-1.0, 1.0)).toDegrees()
    val heading = heading(up, forward)
    val azimuth = atan2(heading.x, heading.y).toDegrees().normalizeDegrees()
    val basis = cameraBasis(LookDirection(azimuth, altitude, 0.0))
    val roll = atan2(right dot basis.up, right dot basis.right).toDegrees()
    return LookDirection(azimuthDegrees = azimuth, altitudeDegrees = altitude, rollDegrees = roll)
}

/**
 * The horizontal direction the camera faces. It is the forward vector's however close to vertical:
 * [project] rebuilds the look from the azimuth and altitude, so any other azimuth puts the view
 * somewhere else (a 0.5° band that took it from the device's up vector mirrored the look across the
 * zenith, up to 1° off). Near vertical that azimuth swings with every tremor, but the roll swings
 * with it, so the drawn sky holds still. Only straight up or down, where forward has no horizontal
 * part, does the device's up vector stand in: the top of a phone held up at the sky points away
 * from where it faces, and the top of one held down at the ground points toward it.
 */
private fun heading(up: Vec3, forward: Vec3): Vec3 =
    when {
        hypot(forward.x, forward.y) >= LEVEL_LENGTH -> forward
        forward.z > 0.0 -> -up
        else -> up
    }
