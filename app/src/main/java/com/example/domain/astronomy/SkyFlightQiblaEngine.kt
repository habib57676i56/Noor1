package com.example.domain.astronomy

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class SkyAirportHub(
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val latitude: Double,
    val longitude: Double
)

data class FlightQiblaSnapshot(
    val currentLat: Double,
    val currentLon: Double,
    val totalFlightKm: Double,
    val remainingFlightKm: Double,
    val estimatedFlightHours: Double,
    val distanceToKaabaKm: Double,
    val flightHeadingDeg: Double,       // 0..360 true heading of airplane nose
    val kaabaBearingFromPlaneDeg: Double, // 0..360 true great-circle bearing to Kaaba
    val relativeAngleToNoseDeg: Double, // -180..+180 (positive = RIGHT wing, negative = LEFT wing)
    val sunAltitudeDeg: Double,
    val sunAzimuthDeg: Double,
    val guidanceAr: String,
    val guidanceEn: String,
    val seatHintAr: String,
    val seatHintEn: String,
    val solarTrendAr: String,
    val solarTrendEn: String,
    val routeArcPoints: List<Pair<Double, Double>>, // sampled lat/lon along geodesic
    val kaabaArcPoints: List<Pair<Double, Double>>  // sampled lat/lon from plane to Kaaba
)

data class StarQiblaGuideMatch(
    val labelAr: String,
    val labelEn: String,
    val isSun: Boolean,
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val offsetFromQiblaDeg: Double, // positive = turn RIGHT from star to face Qibla
    val instructionAr: String,
    val instructionEn: String
)

/**
 * Pure spherical geodesy & celestial Qibla engine for two ultra-rare use cases:
 * 1) In-flight airplane seat Qibla at 35,000 ft along true Great-Circle flight arcs (Slerp)
 * 2) Live Star-to-Qibla & Sun-to-Qibla angular guidance using IslamicAstrolabeEngine
 */
object SkyFlightQiblaEngine {

    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088
    private const val CRUISE_SPEED_KMH = 860.0

    val airportHubs: List<SkyAirportHub> = listOf(
        SkyAirportHub("JED", "جدة (مكة المكرمة)", "Jeddah (Makkah)", 21.6796, 39.1565),
        SkyAirportHub("RUH", "الرياض", "Riyadh", 24.9576, 46.6988),
        SkyAirportHub("DXB", "دبي", "Dubai", 25.2532, 55.3657),
        SkyAirportHub("DOH", "الدوحة", "Doha", 25.2731, 51.6081),
        SkyAirportHub("KWI", "الكويت", "Kuwait", 29.2266, 47.9689),
        SkyAirportHub("MCT", "مسقط", "Muscat", 23.5933, 58.2844),
        SkyAirportHub("CAI", "القاهرة", "Cairo", 30.1219, 31.4056),
        SkyAirportHub("AMM", "عمّان", "Amman", 31.7226, 35.9932),
        SkyAirportHub("BEY", "بيروت", "Beirut", 33.8209, 35.4884),
        SkyAirportHub("DAM", "دمشق", "Damascus", 33.4115, 36.5156),
        SkyAirportHub("BGW", "بغداد", "Baghdad", 33.2625, 44.2346),
        SkyAirportHub("IST", "إسطنبول", "Istanbul", 41.2753, 28.7519),
        SkyAirportHub("CMN", "الدار البيضاء", "Casablanca", 33.3675, -7.58997),
        SkyAirportHub("ALG", "الجزائر", "Algiers", 36.6910, 3.2154),
        SkyAirportHub("LHR", "لندن", "London", 51.4700, -0.4543),
        SkyAirportHub("CDG", "باريس", "Paris", 49.0097, 2.5479),
        SkyAirportHub("BER", "برلين", "Berlin", 52.3667, 13.5033),
        SkyAirportHub("AMS", "أمستردام", "Amsterdam", 52.3105, 4.7683),
        SkyAirportHub("MAD", "مدريد", "Madrid", 40.4983, -3.5676),
        SkyAirportHub("JFK", "نيويورك", "New York", 40.6413, -73.7781),
        SkyAirportHub("YYZ", "تورنتو", "Toronto", 43.6777, -79.6248),
        SkyAirportHub("LAX", "لوس أنجلوس", "Los Angeles", 33.9416, -118.4085),
        SkyAirportHub("KUL", "كوالالمبور", "Kuala Lumpur", 2.7456, 101.7072),
        SkyAirportHub("CGK", "جاكرتا", "Jakarta", -6.1256, 106.6559),
        SkyAirportHub("HND", "طوكيو", "Tokyo", 35.5494, 139.7798),
        SkyAirportHub("SYD", "سيدني", "Sydney", -33.9399, 151.1753)
    )

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dPhi = Math.toRadians(lat2 - lat1)
        val dLam = Math.toRadians(lon2 - lon1)
        val a = sin(dPhi / 2.0) * sin(dPhi / 2.0) +
            cos(phi1) * cos(phi2) * sin(dLam / 2.0) * sin(dLam / 2.0)
        val c = 2.0 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    fun initialBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLam = Math.toRadians(lon2 - lon1)
        val y = sin(dLam) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLam)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun normalizeSignedDeg(angle: Double): Double {
        var a = angle % 360.0
        if (a > 180.0) a -= 360.0
        if (a <= -180.0) a += 360.0
        return a
    }

    fun slerpLatLon(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
        fraction: Double
    ): Pair<Double, Double> {
        val t = fraction.coerceIn(0.0, 1.0)
        val phi1 = Math.toRadians(lat1)
        val lam1 = Math.toRadians(lon1)
        val phi2 = Math.toRadians(lat2)
        val lam2 = Math.toRadians(lon2)

        val x1 = cos(phi1) * cos(lam1)
        val y1 = cos(phi1) * sin(lam1)
        val z1 = sin(phi1)

        val x2 = cos(phi2) * cos(lam2)
        val y2 = cos(phi2) * sin(lam2)
        val z2 = sin(phi2)

        val dot = (x1 * x2 + y1 * y2 + z1 * z2).coerceIn(-1.0, 1.0)
        val omega = acos(dot)
        if (omega < 1e-6) {
            return lat1 to lon1
        }
        val sinOmega = sin(omega)
        val w1 = sin((1.0 - t) * omega) / sinOmega
        val w2 = sin(t * omega) / sinOmega

        val x = w1 * x1 + w2 * x2
        val y = w1 * y1 + w2 * y2
        val z = w1 * z1 + w2 * z2

        val lat = Math.toDegrees(atan2(z, sqrt(x * x + y * y)))
        val lon = Math.toDegrees(atan2(y, x))
        return lat to lon
    }

    private fun sampleGeodesicArc(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
        steps: Int = 36
    ): List<Pair<Double, Double>> =
        (0..steps).map { idx ->
            slerpLatLon(lat1, lon1, lat2, lon2, idx.toDouble() / steps.toDouble())
        }

    fun computeFlightQibla(
        departure: SkyAirportHub,
        destination: SkyAirportHub,
        progress: Float,
        departureEpochMillis: Long = System.currentTimeMillis()
    ): FlightQiblaSnapshot {
        val f = progress.toDouble().coerceIn(0.0, 1.0)
        val totalKm = haversineKm(
            departure.latitude, departure.longitude,
            destination.latitude, destination.longitude
        ).coerceAtLeast(1.0)
        val estTotalHours = totalKm / CRUISE_SPEED_KMH
        val elapsedMillis = (estTotalHours * f * 3_600_000.0).toLong()
        val sampleEpoch = departureEpochMillis + elapsedMillis

        val (curLat, curLon) = slerpLatLon(
            departure.latitude, departure.longitude,
            destination.latitude, destination.longitude,
            f
        )
        val nextF = (f + 0.01).coerceAtMost(1.0)
        val prevF = (f - 0.01).coerceAtLeast(0.0)
        val (hLat1, hLon1) = if (f < 0.99) curLat to curLon else slerpLatLon(departure.latitude, departure.longitude, destination.latitude, destination.longitude, prevF)
        val (hLat2, hLon2) = if (f < 0.99) slerpLatLon(departure.latitude, departure.longitude, destination.latitude, destination.longitude, nextF) else curLat to curLon

        val flightHeading = initialBearingDeg(hLat1, hLon1, hLat2, hLon2)
        val kaabaBearing = initialBearingDeg(curLat, curLon, KAABA_LAT, KAABA_LON)
        val relAngle = normalizeSignedDeg(kaabaBearing - flightHeading)
        val distToKaaba = haversineKm(curLat, curLon, KAABA_LAT, KAABA_LON)

        val sky = IslamicAstrolabeEngine.computeSkySnapshot(sampleEpoch, curLat, curLon)
        val absRel = kotlin.math.abs(relAngle).toInt()
        val sideAr = if (relAngle >= 0) "يمين" else "يسار"
        val sideEn = if (relAngle >= 0) "right" else "left"

        val (guidanceAr, guidanceEn, seatAr, seatEn) = when {
            distToKaaba < 45.0 -> Quadruple(
                "أنت الآن فوق أجواء مكة المكرمة تقريباً!",
                "You are right over the Makkah airspace!",
                "الكعبة أسفل الطائرة مباشرة تقريباً",
                "Kaaba is nearly beneath the aircraft"
            )
            absRel <= 20 -> Quadruple(
                "الكعبة أمام مقدمة الطائرة مباشرة (انحراف $absRel° $sideAr).",
                "Kaaba is straight ahead of the nose ($absRel° $sideEn).",
                "وجّه صدرك نحو مقدمة الطائرة",
                "Face toward the front of the cabin"
            )
            absRel in 21..70 -> Quadruple(
                "الكعبة إلى الأمام على $sideAr الطائرة بزاوية $absRel°.",
                "Kaaba is forward to the $sideEn at $absRel°.",
                if (relAngle >= 0) "الأفضل: النافذة اليمنى نحو الأمام" else "الأفضل: النافذة اليسرى نحو الأمام",
                if (relAngle >= 0) "Best: Right window, angled forward" else "Best: Left window, angled forward"
            )
            absRel in 71..110 -> Quadruple(
                "الكعبة عمودية نحو $sideAr الطائرة بزاوية $absRel°.",
                "Kaaba is directly abeam to your $sideEn ($absRel°).",
                if (relAngle >= 0) "الأفضل: النافذة اليمنى (الجناح الأيمن)" else "الأفضل: النافذة اليسرى (الجناح الأيسر)",
                if (relAngle >= 0) "Best: Face straight out the right window" else "Best: Face straight out the left window"
            )
            absRel in 111..159 -> Quadruple(
                "الكعبة إلى الخلف نحو $sideAr الطائرة بزاوية $absRel°.",
                "Kaaba is aft to the $sideEn at $absRel°.",
                if (relAngle >= 0) "الأفضل: مائل للخلف نحو اليمين" else "الأفضل: مائل للخلف نحو اليسار",
                if (relAngle >= 0) "Best: Angle back toward the right" else "Best: Angle back toward the left"
            )
            else -> Quadruple(
                "الكعبة خلف مؤخرة الطائرة مباشرة ($absRel°).",
                "Kaaba is directly behind the tail ($absRel°).",
                "وجّه صدرك نحو مؤخرة الطائرة",
                "Face toward the rear of the cabin"
            )
        }

        val dLon = normalizeSignedDeg(destination.longitude - departure.longitude)
        val (trendAr, trendEn) = when {
            dLon > 18.0 ->
                "رحلتك نحو الشرق: تتقارب مواقيت الصلاة ويحلّ الغروب والفجر أسرع." to
                    "Eastbound flight: prayer times compress as sunset & Fajr arrive faster."
            dLon < -18.0 ->
                "رحلتك نحو الغرب: يمتد النهار أو الليل وتطول المسافة بين المواقيت." to
                    "Westbound flight: daylight or night stretches between prayer windows."
            else ->
                "رحلتك شبه طولية (شمال/جنوب): تتغير المواقيت حسب خط العرض والموسم." to
                    "Mostly North/South flight: prayer times shift mainly with latitude."
        }

        return FlightQiblaSnapshot(
            currentLat = curLat,
            currentLon = curLon,
            totalFlightKm = totalKm,
            remainingFlightKm = totalKm * (1.0 - f),
            estimatedFlightHours = estTotalHours,
            distanceToKaabaKm = distToKaaba,
            flightHeadingDeg = flightHeading,
            kaabaBearingFromPlaneDeg = kaabaBearing,
            relativeAngleToNoseDeg = relAngle,
            sunAltitudeDeg = sky.sunAltitudeDeg,
            sunAzimuthDeg = sky.sunAzimuthDeg,
            guidanceAr = guidanceAr,
            guidanceEn = guidanceEn,
            seatHintAr = seatAr,
            seatHintEn = seatEn,
            solarTrendAr = trendAr,
            solarTrendEn = trendEn,
            routeArcPoints = sampleGeodesicArc(departure.latitude, departure.longitude, destination.latitude, destination.longitude),
            kaabaArcPoints = sampleGeodesicArc(curLat, curLon, KAABA_LAT, KAABA_LON, steps = 20)
        )
    }

    fun computeBestCelestialQiblaGuides(
        epochMillis: Long,
        latitude: Double,
        longitude: Double
    ): Pair<Double, List<StarQiblaGuideMatch>> {
        val qiblaBearing = initialBearingDeg(latitude, longitude, KAABA_LAT, KAABA_LON)
        val snapshot = IslamicAstrolabeEngine.computeSkySnapshot(epochMillis, latitude, longitude)

        val candidates = mutableListOf<StarQiblaGuideMatch>()
        if (snapshot.sunAltitudeDeg > -6.0) {
            val diff = normalizeSignedDeg(qiblaBearing - snapshot.sunAzimuthDeg)
            candidates += makeGuide(
                labelAr = "الشمس (مرئية الآن)",
                labelEn = "The Sun (Visible Now)",
                isSun = true,
                altitude = snapshot.sunAltitudeDeg,
                azimuth = snapshot.sunAzimuthDeg,
                offset = diff
            )
        }
        snapshot.stars
            .filter { it.isVisibleNow && it.altitudeDeg >= 4.0 }
            .forEach { sp ->
                val diff = normalizeSignedDeg(qiblaBearing - sp.azimuthDeg)
                candidates += makeGuide(
                    labelAr = sp.star.nameAr,
                    labelEn = sp.star.nameEn,
                    isSun = false,
                    altitude = sp.altitudeDeg,
                    azimuth = sp.azimuthDeg,
                    offset = diff
                )
            }

        val sorted = candidates.sortedBy { kotlin.math.abs(it.offsetFromQiblaDeg) }
        return qiblaBearing to sorted
    }

    private fun makeGuide(
        labelAr: String,
        labelEn: String,
        isSun: Boolean,
        altitude: Double,
        azimuth: Double,
        offset: Double
    ): StarQiblaGuideMatch {
        val absDiff = kotlin.math.abs(offset).toInt()
        val instAr = when {
            absDiff <= 6 -> "استقبل $labelAr مباشرة — هذا هو اتجاه القبلة!"
            offset > 0 -> "انظر نحو $labelAr ثم انعطف يميناً بزاوية $absDiff°."
            else -> "انظر نحو $labelAr ثم انعطف يساراً بزاوية $absDiff°."
        }
        val instEn = when {
            absDiff <= 6 -> "Face $labelEn directly — it aligns with the Qibla!"
            offset > 0 -> "Look toward $labelEn, then turn right by $absDiff°."
            else -> "Look toward $labelEn, then turn left by $absDiff°."
        }
        return StarQiblaGuideMatch(
            labelAr = labelAr,
            labelEn = labelEn,
            isSun = isSun,
            altitudeDeg = altitude,
            azimuthDeg = azimuth,
            offsetFromQiblaDeg = offset,
            instructionAr = instAr,
            instructionEn = instEn
        )
    }

    fun formatDurationHours(hours: Double, isArabic: Boolean): String {
        val totalMin = (hours * 60.0).toInt().coerceAtLeast(1)
        val h = totalMin / 60
        val m = totalMin % 60
        return if (isArabic) {
            if (h > 0) "${h}س ${m}د" else "${m}د"
        } else {
            if (h > 0) "${h}h ${m}m" else "${m}m"
        }
    }

    fun formatUtcClock(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMillis
        }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return "%02d:%02d UTC".format(h, m)
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
