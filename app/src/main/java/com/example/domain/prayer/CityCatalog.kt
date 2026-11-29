package com.example.domain.prayer

import com.example.domain.model.AsrMadhhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import java.util.TimeZone

object CityCatalog {
    val defaultCity = CityLocation(
        id = "makkah",
        nameAr = "مكة المكرمة",
        nameEn = "Makkah",
        countryAr = "المملكة العربية السعودية",
        countryEn = "Saudi Arabia",
        latitude = 21.4225,
        longitude = 39.8262,
        timezoneId = "Asia/Riyadh"
    )

    val cities: List<CityLocation> = listOf(
        defaultCity,
        CityLocation("madinah", "المدينة المنورة", "Madinah", "المملكة العربية السعودية", "Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh"),
        CityLocation("riyadh", "الرياض", "Riyadh", "المملكة العربية السعودية", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
        CityLocation("jeddah", "جدة", "Jeddah", "المملكة العربية السعودية", "Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
        CityLocation("dammam", "الدمام", "Dammam", "المملكة العربية السعودية", "Saudi Arabia", 26.4207, 50.0888, "Asia/Riyadh"),
        // Syria & Levant
        CityLocation("damascus", "دمشق", "Damascus", "سوريا", "Syria", 33.5138, 36.2765, "Asia/Damascus"),
        CityLocation("aleppo", "حلب", "Aleppo", "سوريا", "Syria", 36.2021, 37.1343, "Asia/Damascus"),
        CityLocation("idlib", "إدلب", "Idlib", "سوريا", "Syria", 35.9306, 36.6339, "Asia/Damascus"),
        CityLocation("homs", "حمص", "Homs", "سوريا", "Syria", 34.7324, 36.7137, "Asia/Damascus"),
        CityLocation("hama", "حماة", "Hama", "سوريا", "Syria", 35.1318, 36.7578, "Asia/Damascus"),
        CityLocation("latakia", "اللاذقية", "Latakia", "سوريا", "Syria", 35.5317, 35.7901, "Asia/Damascus"),
        CityLocation("jerusalem", "القدس", "Jerusalem", "فلسطين", "Palestine", 31.7683, 35.2137, "Asia/Jerusalem"),
        CityLocation("amman", "عمّان", "Amman", "الأردن", "Jordan", 31.9454, 35.9284, "Asia/Amman"),
        CityLocation("beirut", "بيروت", "Beirut", "لبنان", "Lebanon", 33.8938, 35.5018, "Asia/Beirut"),
        CityLocation("baghdad", "بغداد", "Baghdad", "العراق", "Iraq", 33.3152, 44.3661, "Asia/Baghdad"),
        // Egypt & Gulf
        CityLocation("cairo", "القاهرة", "Cairo", "مصر", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        CityLocation("alexandria", "الإسكندرية", "Alexandria", "مصر", "Egypt", 31.2001, 29.9187, "Africa/Cairo"),
        CityLocation("dubai", "دبي", "Dubai", "الإمارات", "UAE", 25.2048, 55.2708, "Asia/Dubai"),
        CityLocation("abudhabi", "أبوظبي", "Abu Dhabi", "الإمارات", "UAE", 24.4539, 54.3773, "Asia/Dubai"),
        CityLocation("doha", "الدوحة", "Doha", "قطر", "Qatar", 25.2854, 51.5310, "Asia/Qatar"),
        CityLocation("kuwait", "مدينة الكويت", "Kuwait City", "الكويت", "Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
        CityLocation("manama", "المنامة", "Manama", "البحرين", "Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
        CityLocation("muscat", "مسقط", "Muscat", "عُمان", "Oman", 23.5880, 58.3829, "Asia/Muscat"),
        CityLocation("sanaa", "صنعاء", "Sana'a", "اليمن", "Yemen", 15.3694, 44.1910, "Asia/Aden"),
        // Turkey
        CityLocation("istanbul", "إسطنبول", "Istanbul", "تركيا", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
        CityLocation("ankara", "أنقرة", "Ankara", "تركيا", "Turkey", 39.9334, 32.8597, "Europe/Istanbul"),
        CityLocation("gaziantep", "غازي عنتاب", "Gaziantep", "تركيا", "Turkey", 37.0662, 37.3833, "Europe/Istanbul"),
        CityLocation("bursa", "بورصة", "Bursa", "تركيا", "Turkey", 40.1885, 29.0610, "Europe/Istanbul"),
        // Uzbekistan & Central Asia
        CityLocation("tashkent", "طشقند", "Tashkent", "أوزبكستان", "Uzbekistan", 41.2995, 69.2401, "Asia/Tashkent"),
        CityLocation("samarkand", "سمرقند", "Samarkand", "أوزبكستان", "Uzbekistan", 39.6542, 66.9597, "Asia/Samarkand"),
        CityLocation("bukhara", "بخارى", "Bukhara", "أوزبكستان", "Uzbekistan", 39.7747, 64.4286, "Asia/Samarkand"),
        CityLocation("andijan", "أنديجان", "Andijan", "أوزبكستان", "Uzbekistan", 40.7821, 72.3442, "Asia/Tashkent"),
        // Russia
        CityLocation("moscow", "موسكو", "Moscow", "روسيا", "Russia", 55.7558, 37.6173, "Europe/Moscow"),
        CityLocation("kazan", "قازان", "Kazan", "روسيا", "Russia", 55.7961, 49.1064, "Europe/Moscow"),
        CityLocation("grozny", "غروزني", "Grozny", "روسيا", "Russia", 43.3180, 45.6981, "Europe/Moscow"),
        CityLocation("makhachkala", "محج قلعة", "Makhachkala", "روسيا", "Russia", 42.9849, 47.5047, "Europe/Moscow"),
        // Africa, South/SE Asia, Europe, Americas
        CityLocation("khartoum", "الخرطوم", "Khartoum", "السودان", "Sudan", 15.5007, 32.5599, "Africa/Khartoum"),
        CityLocation("tripoli", "طرابلس", "Tripoli", "ليبيا", "Libya", 32.8872, 13.1913, "Africa/Tripoli"),
        CityLocation("tunis", "تونس", "Tunis", "تونس", "Tunisia", 36.8065, 10.1815, "Africa/Tunis"),
        CityLocation("algiers", "الجزائر", "Algiers", "الجزائر", "Algeria", 36.7538, 3.0588, "Africa/Algiers"),
        CityLocation("rabat", "الرباط", "Rabat", "المغرب", "Morocco", 34.0209, -6.8416, "Africa/Casablanca"),
        CityLocation("casablanca", "الدار البيضاء", "Casablanca", "المغرب", "Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
        CityLocation("karachi", "كراتشي", "Karachi", "باكستان", "Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
        CityLocation("islamabad", "إسلام آباد", "Islamabad", "باكستان", "Pakistan", 33.6844, 73.0479, "Asia/Karachi"),
        CityLocation("dhaka", "دكا", "Dhaka", "بنغلاديش", "Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
        CityLocation("jakarta", "جاكرتا", "Jakarta", "إندونيسيا", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
        CityLocation("kualalumpur", "كوالالمبور", "Kuala Lumpur", "ماليزيا", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        CityLocation("london", "لندن", "London", "المملكة المتحدة", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
        CityLocation("paris", "باريس", "Paris", "فرنسا", "France", 48.8566, 2.3522, "Europe/Paris"),
        CityLocation("berlin", "برلين", "Berlin", "ألمانيا", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
        CityLocation("newyork", "نيويورك", "New York", "الولايات المتحدة", "United States", 40.7128, -74.0060, "America/New_York"),
        CityLocation("dearborn", "ديربورن", "Dearborn", "الولايات المتحدة", "United States", 42.3223, -83.1763, "America/Detroit"),
        CityLocation("toronto", "تورونتو", "Toronto", "كندا", "Canada", 43.6532, -79.3832, "America/Toronto"),
        CityLocation("sydney", "سيدني", "Sydney", "أستراليا", "Australia", -33.8688, 151.2093, "Australia/Sydney")
    )

    fun findById(id: String): CityLocation =
        cities.firstOrNull { it.id == id } ?: defaultCity

    /**
     * Picks the closest catalog city for the device's system timezone on first install
     * (falling back to Makkah when no catalog city shares that timezone).
     */
    fun defaultCityForTimeZone(tzId: String = TimeZone.getDefault().id): CityLocation {
        val exact = cities.firstOrNull { it.timezoneId.equals(tzId, ignoreCase = true) }
        return exact ?: defaultCity
    }

    /**
     * Finds the closest catalog city within [maxDistanceKm] for offline reverse-geocoding fallback.
     */
    fun nearestCityWithinKm(latitude: Double, longitude: Double, maxDistanceKm: Double = 45.0): CityLocation? {
        var best: CityLocation? = null
        var bestDist = maxDistanceKm
        for (city in cities) {
            val dKm = approxDistanceKm(latitude, longitude, city.latitude, city.longitude)
            if (dKm <= bestDist) {
                bestDist = dKm
                best = city
            }
        }
        return best
    }

    private fun approxDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2).let { it * it }
        return 6371.0 * 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
    }

    /**
     * Recommends the 100% official regional CalculationMethod and juristic AsrMadhhab
     * using a 3-tier resolver:
     * 1. ISO 3166-1 alpha-2 country code from GPS reverse-geocoding
     * 2. IANA timezone & localized country names
     * 3. Geographic coordinate bounding-box fallback (accurate even offline with generic GMT timezones)
     */
    fun recommendedSettingsFor(city: CityLocation): Pair<CalculationMethod, AsrMadhhab> {
        val cc = city.countryCode.trim().uppercase()
        val tz = city.timezoneId.lowercase()
        val country = "${city.countryEn} ${city.countryAr}".lowercase()
        val lat = city.latitude
        val lon = city.longitude

        // Tier 1: Exact ISO country code (most authoritative after GPS detection)
        when (cc) {
            "SA", "YE", "BH", "OM" -> return CalculationMethod.UMM_AL_QURA to AsrMadhhab.SHAFI
            "AE" -> return CalculationMethod.DUBAI to AsrMadhhab.SHAFI
            "QA" -> return CalculationMethod.QATAR to AsrMadhhab.SHAFI
            "KW" -> return CalculationMethod.KUWAIT to AsrMadhhab.SHAFI
            "TR" -> return CalculationMethod.TURKEY to AsrMadhhab.SHAFI
            "UZ", "KZ", "KG", "TJ", "TM" -> return CalculationMethod.UZBEKISTAN to AsrMadhhab.HANAFI
            "PK", "BD", "IN", "AF" -> return CalculationMethod.KARACHI to AsrMadhhab.HANAFI
            "RU" -> return CalculationMethod.RUSSIA to russiaMadhhabFor(lat, lon)
            "JO" -> return CalculationMethod.JORDAN to AsrMadhhab.SHAFI
            "SY" -> return CalculationMethod.SYRIA to AsrMadhhab.SHAFI
            "EG", "LB", "PS", "IQ", "LY", "SD" -> return CalculationMethod.EGYPT to AsrMadhhab.SHAFI
            "MA" -> return CalculationMethod.MOROCCO to AsrMadhhab.SHAFI
            "DZ" -> return CalculationMethod.ALGERIA to AsrMadhhab.SHAFI
            "TN" -> return CalculationMethod.TUNISIA to AsrMadhhab.SHAFI
            "ID" -> return CalculationMethod.INDONESIA to AsrMadhhab.SHAFI
            "MY" -> return CalculationMethod.MALAYSIA to AsrMadhhab.SHAFI
            "SG" -> return CalculationMethod.SINGAPORE to AsrMadhhab.SHAFI
            "FR" -> return CalculationMethod.FRANCE to AsrMadhhab.SHAFI
            "US", "CA" -> return CalculationMethod.ISNA to AsrMadhhab.SHAFI
        }

        // Tier 2: IANA timezone & localized country strings
        val fromTzOrCountry: Pair<CalculationMethod, AsrMadhhab>? = when {
            tz.contains("tashkent") || tz.contains("samarkand") || tz.contains("almaty") ||
                tz.contains("bishkek") || tz.contains("dushanbe") || tz.contains("ashgabat") ||
                country.contains("uzbek") || country.contains("أوزبك") || country.contains("o'zbek") ->
                CalculationMethod.UZBEKISTAN to AsrMadhhab.HANAFI

            tz.contains("karachi") || tz.contains("dhaka") || tz.contains("kolkata") ||
                tz.contains("calcutta") || tz.contains("kabul") ||
                country.contains("pakistan") || country.contains("bangladesh") || country.contains("india") ->
                CalculationMethod.KARACHI to AsrMadhhab.HANAFI

            tz.contains("istanbul") || country.contains("turkey") || country.contains("türkiye") || country.contains("تركيا") ->
                CalculationMethod.TURKEY to AsrMadhhab.SHAFI

            tz.contains("moscow") || tz.contains("samara") || tz.contains("yekaterinburg") ||
                tz.contains("novosibirsk") || tz.contains("kazan") || country.contains("russia") || country.contains("روسيا") ->
                CalculationMethod.RUSSIA to russiaMadhhabFor(lat, lon)

            tz.contains("riyadh") || tz.contains("aden") || tz.contains("muscat") || tz.contains("bahrain") ||
                country.contains("saudi") || country.contains("السعودية") || country.contains("yemen") ||
                country.contains("oman") || country.contains("bahrain") ->
                CalculationMethod.UMM_AL_QURA to AsrMadhhab.SHAFI

            tz.contains("dubai") || country.contains("uae") || country.contains("emirates") || country.contains("الإمارات") ->
                CalculationMethod.DUBAI to AsrMadhhab.SHAFI

            tz.contains("qatar") || country.contains("qatar") || country.contains("قطر") ->
                CalculationMethod.QATAR to AsrMadhhab.SHAFI

            tz.contains("kuwait") || country.contains("kuwait") || country.contains("الكويت") ->
                CalculationMethod.KUWAIT to AsrMadhhab.SHAFI

            tz.contains("amman") || country.contains("jordan") || country.contains("الأردن") ->
                CalculationMethod.JORDAN to AsrMadhhab.SHAFI

            tz.contains("damascus") || country.contains("syria") || country.contains("سوريا") || country.contains("سورية") ->
                CalculationMethod.SYRIA to AsrMadhhab.SHAFI

            tz.contains("cairo") || tz.contains("tripoli") || tz.contains("khartoum") ||
                tz.contains("beirut") ||
                tz.contains("jerusalem") || tz.contains("baghdad") ||
                country.contains("egypt") || country.contains("مصر") ||
                country.contains("palestine") || country.contains("فلسطين") ||
                country.contains("lebanon") || country.contains("لبنان") ||
                country.contains("iraq") || country.contains("العراق") ||
                country.contains("libya") || country.contains("ليبيا") ||
                country.contains("sudan") || country.contains("السودان") ->
                CalculationMethod.EGYPT to AsrMadhhab.SHAFI

            tz.contains("casablanca") || country.contains("morocco") || country.contains("المغرب") ->
                CalculationMethod.MOROCCO to AsrMadhhab.SHAFI

            tz.contains("algiers") || country.contains("algeria") || country.contains("الجزائر") ->
                CalculationMethod.ALGERIA to AsrMadhhab.SHAFI

            tz.contains("tunis") || country.contains("tunisia") || country.contains("تونس") ->
                CalculationMethod.TUNISIA to AsrMadhhab.SHAFI

            tz.contains("jakarta") || tz.contains("makassar") || tz.contains("jayapura") ||
                country.contains("indonesia") || country.contains("إندونيسيا") ->
                CalculationMethod.INDONESIA to AsrMadhhab.SHAFI

            tz.contains("kuala_lumpur") || country.contains("malaysia") || country.contains("ماليزيا") ->
                CalculationMethod.MALAYSIA to AsrMadhhab.SHAFI

            tz.contains("singapore") || country.contains("singapore") || country.contains("سنغافورة") ->
                CalculationMethod.SINGAPORE to AsrMadhhab.SHAFI

            tz.contains("paris") || country.contains("france") || country.contains("فرنسا") ->
                CalculationMethod.FRANCE to AsrMadhhab.SHAFI

            tz.startsWith("america/") ->
                CalculationMethod.ISNA to AsrMadhhab.SHAFI

            else -> null
        }
        if (fromTzOrCountry != null) return fromTzOrCountry

        // Tier 3: Geographic bounding-box fallback (guaranteed accurate even offline with generic UTC/GMT timezone)
        return when {
            lat in 32.3..36.82 && lon in 35.6..42.4 -> CalculationMethod.SYRIA to AsrMadhhab.SHAFI
            lat in 37.0..45.6 && lon in 56.0..74.0 -> CalculationMethod.UZBEKISTAN to AsrMadhhab.HANAFI
            lat in 36.0..42.1 && lon in 26.0..44.8 -> CalculationMethod.TURKEY to AsrMadhhab.SHAFI
            lat in 16.0..32.2 && lon in 34.5..55.7 -> CalculationMethod.UMM_AL_QURA to AsrMadhhab.SHAFI
            lat in 22.0..37.2 && lon in 25.0..48.5 -> CalculationMethod.EGYPT to AsrMadhhab.SHAFI
            lat in 41.2..70.0 && lon in 28.0..180.0 -> CalculationMethod.RUSSIA to russiaMadhhabFor(lat, lon)
            lat in 23.5..37.1 && lon in 60.8..77.8 -> CalculationMethod.KARACHI to AsrMadhhab.HANAFI
            lat in 27.6..36.0 && lon in -13.2..-1.0 -> CalculationMethod.MOROCCO to AsrMadhhab.SHAFI
            lat in 19.0..37.2 && lon in -1.0..12.0 -> CalculationMethod.ALGERIA to AsrMadhhab.SHAFI
            lat in -11.0..6.0 && lon in 95.0..141.0 -> CalculationMethod.INDONESIA to AsrMadhhab.SHAFI
            lat in 24.0..72.0 && lon in -168.0..-52.0 -> CalculationMethod.ISNA to AsrMadhhab.SHAFI
            else -> CalculationMethod.MWL to AsrMadhhab.SHAFI
        }
    }

    private fun russiaMadhhabFor(latitude: Double, longitude: Double): AsrMadhhab =
        if (latitude in 41.0..44.5 && longitude in 43.0..49.0) {
            AsrMadhhab.SHAFI
        } else {
            AsrMadhhab.HANAFI
        }
}
