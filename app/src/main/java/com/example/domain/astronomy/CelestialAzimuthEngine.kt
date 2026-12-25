package com.example.domain.astronomy

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

data class CelestialHorizontalPos(
    val azimuthDeg: Double,    // 0 = North, 90 = East, 180 = South, 270 = West
    val elevationDeg: Double   // -90 .. +90 (positive = above horizon)
) {
    val isAboveHorizon: Boolean get() = elevationDeg >= -0.5
}

/**
 * Pure, dependency-free astronomical calculator providing live Sun azimuth/elevation,
 * Moon azimuth/elevation approximation, and great-circle Qibla bearing.
 * Powers both the Hero Card horizon Qibla indicator and the Qibla Compass celestial overlay.
 */
object CelestialAzimuthEngine {
    private const val KAABA_LAT_DEG = 21.422487
    private const val KAABA_LON_DEG = 39.826206

    fun qiblaBearingDeg(latitudeDeg: Double, longitudeDeg: Double): Double {
        if (latitudeDeg == 0.0 && longitudeDeg == 0.0) return 180.0
        val lat1 = Math.toRadians(latitudeDeg)
        val lon1 = Math.toRadians(longitudeDeg)
        val lat2 = Math.toRadians(KAABA_LAT_DEG)
        val lon2 = Math.toRadians(KAABA_LON_DEG)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0)
    }

    /**
     * Maps any azimuth bearing (0=N, 90=E, 180=S, 270=W) into the Hero Card's horizontal
     * horizon strip [0..1], where 0.12 = East (rising left), 0.50 = South/North zenith, 0.88 = West.
     */
    fun azimuthToHeroHorizonFraction(azimuthDeg: Double): Float {
        val norm = ((azimuthDeg % 360.0) + 360.0) % 360.0
        // Smooth circular projection using sin(az): E (90°) -> 0.12, S (180°)/N (0°) -> 0.50, W (270°) -> 0.88
        val eastWest = sin(Math.toRadians(norm))
        return (0.50 - eastWest * 0.38).toFloat().coerceIn(0.08f, 0.92f)
    }

    fun computeSolarPosition(
        latitudeDeg: Double,
        longitudeDeg: Double,
        epochMillis: Long = System.currentTimeMillis()
    ): CelestialHorizontalPos {
        val d = julianDayFromEpoch(epochMillis) - 2451545.0
        val g = Math.toRadians(normalizeDeg(357.529 + 0.98560028 * d))
        val q = normalizeDeg(280.459 + 0.98564736 * d)
        val l = Math.toRadians(normalizeDeg(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val eps = Math.toRadians(23.439 - 0.00000036 * d)

        val ra = atan2(cos(eps) * sin(l), cos(l))
        val dec = asin((sin(eps) * sin(l)).coerceIn(-1.0, 1.0))

        return equatorialToHorizontal(ra, dec, latitudeDeg, longitudeDeg, d)
    }

    fun computeLunarPosition(
        latitudeDeg: Double,
        longitudeDeg: Double,
        epochMillis: Long = System.currentTimeMillis()
    ): CelestialHorizontalPos {
        // Low-precision Meeus/USNO lunar ephemeris accurate to ~1-2° (ideal for sky compass visualization)
        val d = julianDayFromEpoch(epochMillis) - 2451545.0
        val l0 = normalizeDeg(218.316 + 13.176396 * d)
        val m = Math.toRadians(normalizeDeg(134.963 + 13.064993 * d))
        val f = Math.toRadians(normalizeDeg(93.272 + 13.229350 * d))

        val lon = Math.toRadians(normalizeDeg(l0 + 6.289 * sin(m)))
        val lat = Math.toRadians(5.128 * sin(f))
        val eps = Math.toRadians(23.439 - 0.00000036 * d)

        val xEcl = cos(lat) * cos(lon)
        val yEcl = cos(lat) * sin(lon)
        val zEcl = sin(lat)

        val xEq = xEcl
        val yEq = yEcl * cos(eps) - zEcl * sin(eps)
        val zEq = yEcl * sin(eps) + zEcl * cos(eps)

        val ra = atan2(yEq, xEq)
        val dec = asin((zEq / sqrt(xEq * xEq + yEq * yEq + zEq * zEq)).coerceIn(-1.0, 1.0))

        return equatorialToHorizontal(ra, dec, latitudeDeg, longitudeDeg, d)
    }

    private fun equatorialToHorizontal(
        raRad: Double,
        decRad: Double,
        latitudeDeg: Double,
        longitudeDeg: Double,
        daysSinceJ2000: Double
    ): CelestialHorizontalPos {
        val gmstDeg = normalizeDeg(280.46061837 + 360.98564736629 * daysSinceJ2000)
        val lstRad = Math.toRadians(normalizeDeg(gmstDeg + longitudeDeg))
        val ha = lstRad - raRad
        val latRad = Math.toRadians(latitudeDeg)

        val sinAlt = (sin(latRad) * sin(decRad) + cos(latRad) * cos(decRad) * cos(ha)).coerceIn(-1.0, 1.0)
        val altRad = asin(sinAlt)

        val y = -sin(ha) * cos(decRad)
        val x = sin(decRad) * cos(latRad) - cos(decRad) * sin(latRad) * cos(ha)
        val azDeg = normalizeDeg(Math.toDegrees(atan2(y, x)))
        val elDeg = Math.toDegrees(altRad)

        return CelestialHorizontalPos(azimuthDeg = azDeg, elevationDeg = elDeg)
    }

    private fun julianDayFromEpoch(epochMillis: Long): Double =
        (epochMillis / 86_400_000.0) + 2440587.5

    private fun normalizeDeg(deg: Double): Double = deg - 360.0 * floor(deg / 360.0)
}
