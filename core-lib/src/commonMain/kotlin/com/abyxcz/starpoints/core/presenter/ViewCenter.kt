package com.abyxcz.starpoints.core.presenter

import com.abyxcz.starpoints.core.math.Equatorial
import com.abyxcz.starpoints.core.math.Horizontal

/**
 * Converts the view's look direction to an equatorial sky position.
 *
 * @param view the current sky view.
 * @param observer the observer's geographic position.
 * @param epochMillis the UTC instant in epoch milliseconds.
 * @return the view centre's catalog (J2000.0) position, comparable with every catalog entry.
 */
fun viewCenter(view: SkyView, observer: Observer, epochMillis: Long): Equatorial =
    SkyFrame(observer, epochMillis)
        .catalogPositionOf(Horizontal(view.look.altitudeDegrees, view.look.azimuthDegrees))
