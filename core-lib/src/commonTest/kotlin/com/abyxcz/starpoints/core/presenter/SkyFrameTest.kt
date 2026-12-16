package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.math.Equatorial
import com.abyxcz.starpoints.core.projection.LookDirection
import kotlin.test.Test
import kotlin.test.assertEquals

private const val EPOCH_MILLIS = 1_790_542_800_000L
private const val TOLERANCE = 1e-4
private const val ROUND_TRIP_TOLERANCE = 1e-9

class SkyFrameTest {
    private val greenwich = Observer(51.4769, 0.0)
    private val sky = SkyFrame(greenwich, EPOCH_MILLIS)

    @Test
    fun aCatalogPositionIsPrecessedToTheDateBeforeItIsPlacedInTheSky() {
        // Vega (J2000 279.23473, +38.78369) from Greenwich on 2026-09-27 21:00 UTC: an independent
        // Meeus ch. 12/13/21 computation puts it at RA 279.45926, Dec +38.80787 of date, geometric
        // altitude 58.19393 and azimuth 263.32342. Without precession it was 58.04030 / 263.48857.
        val vega = sky.horizontalOf(279.23473, 38.78369)
        assertEquals(58.19393, vega.altitudeDegrees, TOLERANCE)
        assertEquals(263.32342, vega.azimuthDegrees, TOLERANCE)
    }

    @Test
    fun bothFormsAgree() {
        assertEquals(
            sky.horizontalOf(279.23473, 38.78369),
            sky.horizontalOf(Equatorial(279.23473, 38.78369)),
        )
    }

    @Test
    fun aDirectionInTheSkyGoesBackToItsCatalogPosition() {
        for (position in
            listOf(
                Equatorial(279.23473, 38.78369),
                Equatorial(5.0, -60.0),
                Equatorial(181.0, 0.5),
            )) {
            val back = sky.catalogPositionOf(sky.horizontalOf(position))
            assertEquals(
                position.rightAscensionDegrees,
                back.rightAscensionDegrees,
                ROUND_TRIP_TOLERANCE,
            )
            assertEquals(position.declinationDegrees, back.declinationDegrees, ROUND_TRIP_TOLERANCE)
        }
    }

    @Test
    fun theViewCentreIsACatalogPosition() {
        val look = sky.horizontalOf(279.23473, 38.78369)
        val view = SkyView(look = LookDirection(look.azimuthDegrees, look.altitudeDegrees, 0.0))
        val centre = viewCenter(view, greenwich, EPOCH_MILLIS)
        assertEquals(279.23473, centre.rightAscensionDegrees, ROUND_TRIP_TOLERANCE)
        assertEquals(38.78369, centre.declinationDegrees, ROUND_TRIP_TOLERANCE)
    }
}
