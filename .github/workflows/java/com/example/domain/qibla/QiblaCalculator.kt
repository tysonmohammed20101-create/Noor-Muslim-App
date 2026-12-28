package com.example.domain.qibla

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    const val KAABA_LAT = 21.4225
    const val KAABA_LON = 39.8262
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Great-circle initial bearing from (lat, lon) to the Kaaba in degrees [0, 360).
     */
    fun calculateBearingDegrees(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lon2 = Math.toRadians(KAABA_LON)
        val dLon = lon2 - lon1

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearing = Math.toDegrees(atan2(y, x))
        return (bearing + 360.0) % 360.0
    }

    /**
     * Great-circle Haversine distance from (lat, lon) to the Kaaba in kilometers.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LON - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Signed shortest turn angle from current heading to target bearing in [-180, +180].
     * Positive means turn right (clockwise), negative means turn left.
     */
    fun signedTurnDelta(currentHeadingDeg: Double, qiblaBearingDeg: Double): Double {
        var delta = (qiblaBearingDeg - currentHeadingDeg) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }

    /**
     * Smooths circular angle measurements to avoid jitter near 0/360 wrap-around.
     */
    fun smoothAngle(previousDeg: Float, newDeg: Float, alpha: Float = 0.18f): Float {
        val delta = signedTurnDelta(previousDeg.toDouble(), newDeg.toDouble()).toFloat()
        return ((previousDeg + alpha * delta) % 360f + 360f) % 360f
    }
}
