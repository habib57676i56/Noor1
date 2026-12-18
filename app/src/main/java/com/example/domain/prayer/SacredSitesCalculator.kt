package com.example.domain.prayer

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class SacredSite(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val shortAr: String,
    val shortEn: String,
    val latitude: Double,
    val longitude: Double
) {
    KAABA(
        key = "kaaba",
        nameAr = "الكعبة المشرفة (مكة)",
        nameEn = "Holy Kaaba (Makkah)",
        shortAr = "الكعبة",
        shortEn = "Kaaba",
        latitude = QiblaCalculator.KAABA_LAT,
        longitude = QiblaCalculator.KAABA_LON
    ),
    NABAWI(
        key = "nabawi",
        nameAr = "المسجد النبوي (المدينة)",
        nameEn = "Prophet's Mosque (Madinah)",
        shortAr = "النبوي",
        shortEn = "Nabawi",
        latitude = 24.467213,
        longitude = 39.611131
    ),
    AQSA(
        key = "aqsa",
        nameAr = "المسجد الأقصى (القدس)",
        nameEn = "Al-Aqsa Mosque (Jerusalem)",
        shortAr = "الأقصى",
        shortEn = "Al-Aqsa",
        latitude = 31.7767,
        longitude = 35.2345
    )
}

data class SacredSiteVector(
    val site: SacredSite,
    val bearingDeg: Double,
    val distanceKm: Double
)

object SacredSitesCalculator {
    private const val EARTH_RADIUS_KM = 6371.0088

    fun bearingTo(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Double {
        val phi1 = Math.toRadians(fromLat)
        val phi2 = Math.toRadians(toLat)
        val deltaLambda = Math.toRadians(toLon - fromLon)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = atan2(y, x) * 180.0 / PI
        return (theta + 360.0) % 360.0
    }

    fun distanceKm(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Double {
        val phi1 = Math.toRadians(fromLat)
        val phi2 = Math.toRadians(toLat)
        val dPhi = Math.toRadians(toLat - fromLat)
        val dLambda = Math.toRadians(toLon - fromLon)
        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLambda / 2.0) * sin(dLambda / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun vectorsFrom(latitude: Double, longitude: Double): List<SacredSiteVector> =
        SacredSite.entries.map { site ->
            SacredSiteVector(
                site = site,
                bearingDeg = bearingTo(latitude, longitude, site.latitude, site.longitude),
                distanceKm = distanceKm(latitude, longitude, site.latitude, site.longitude)
            )
        }
}
