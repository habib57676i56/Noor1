package com.example.data.local.catalog

import java.util.Calendar

data class DailyCalligraphyWisdom(
    val id: String,
    val typeAr: String,
    val typeEn: String,
    val arabicText: String,
    val englishText: String,
    val sourceAr: String,
    val sourceEn: String
)

/**
 * Curated, verified collection of Quranic Ayat, Sahih al-Bukhari & Muslim Hadiths,
 * and Prophetic Adhkar used by:
 * - Home Screen Widget (آية وحديث اليوم + التسبيح السريع)
 * - Lock-Screen & Always-On Calligraphy Sanctuary (الشاشة الدائمة وخلفيات شاشة القفل)
 */
object DailyNoorCalligraphyCatalog {

    val items: List<DailyCalligraphyWisdom> = listOf(
        DailyCalligraphyWisdom(
            id = "ayah_dhikr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
            englishText = "Unquestionably, by the remembrance of Allah hearts are assured.",
            sourceAr = "سورة الرعد · آية ٢٨",
            sourceEn = "Surah Ar-Ra'd · 13:28"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_yusr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾",
            englishText = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
            sourceAr = "سورة الشرح · آية ٥–٦",
            sourceEn = "Surah Ash-Sharh · 94:5–6"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_taqwa",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ﴾",
            englishText = "Whoever fears Allah, He will make for him a way out and provide from where he does not expect.",
            sourceAr = "سورة الطلاق · آية ٢–٣",
            sourceEn = "Surah At-Talaq · 65:2–3"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_tawakkul",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾",
            englishText = "And whoever relies upon Allah — then He is sufficient for him.",
            sourceAr = "سورة الطلاق · آية ٣",
            sourceEn = "Surah At-Talaq · 65:3"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_qarib",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ ﴾",
            englishText = "When My servants ask you concerning Me — indeed I am near. I respond to the caller when he calls upon Me.",
            sourceAr = "سورة البقرة · آية ١٨٦",
            sourceEn = "Surah Al-Baqarah · 2:186"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_rahmah",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾",
            englishText = "Our Lord, give us in this world good and in the Hereafter good and protect us from the Fire.",
            sourceAr = "سورة البقرة · آية ٢٠١",
            sourceEn = "Surah Al-Baqarah · 2:201"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_shukr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ﴾",
            englishText = "If you are grateful, I will surely increase you in favor.",
            sourceAr = "سورة إبراهيم · آية ٧",
            sourceEn = "Surah Ibrahim · 14:7"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_sabr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            arabicText = "﴿ وَاصْبِرْ وَمَا صَبْرُكَ إِلَّا بِاللَّهِ ﴾",
            englishText = "And be patient, and your patience is not but through Allah.",
            sourceAr = "سورة النحل · آية ١٢٧",
            sourceEn = "Surah An-Nahl · 16:127"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_kalimat",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَٰنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ»",
            englishText = "Two words are light on the tongue, heavy on the scale, beloved to the Most Merciful: SubhanAllahi wa bihamdihi, SubhanAllahil-Azim.",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_quran",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ»",
            englishText = "The best among you are those who learn the Quran and teach it.",
            sourceAr = "صحيح البخاري (٥٠٢٧)",
            sourceEn = "Sahih al-Bukhari (#5027)"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_consistency",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ»",
            englishText = "The most beloved deeds to Allah are the most consistent, even if small.",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_khayr",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«مَنْ دَلَّ عَلَى خَيْرٍ فَلَهُ مِثْلُ أَجْرِ فَاعِلِهِ»",
            englishText = "Whoever guides someone to goodness will have a reward like the one who did it.",
            sourceAr = "صحيح مسلم (١٨٩٣)",
            sourceEn = "Sahih Muslim (#1893)"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_niyyah",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى»",
            englishText = "Actions are judged only by intentions, and every person gets what they intended.",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_salawat",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            arabicText = "«مَنْ صَلَّى عَلَيَّ وَاحِدَةً صَلَّى اللَّهُ عَلَيْهِ عَشْرًا»",
            englishText = "Whoever sends blessings upon me once, Allah sends blessings upon him tenfold.",
            sourceAr = "صحيح مسلم (٤٠٨)",
            sourceEn = "Sahih Muslim (#408)"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_tahlil",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            englishText = "None has the right to be worshipped except Allah alone without partner; to Him belongs all sovereignty and praise.",
            sourceAr = "متفق عليه · أذكار اليوم والليلة",
            sourceEn = "Agreed Upon · Daily Adhkar"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_hawqalah",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            arabicText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ العَلِيِّ العَظِيمِ",
            englishText = "There is no might nor power except through Allah, the Most High, the Most Great.",
            sourceAr = "كنز من كنوز الجنة · متفق عليه",
            sourceEn = "A Treasure of Paradise · Agreed Upon"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_istighfar",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            arabicText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
            englishText = "I seek forgiveness of Allah the Almighty, besides whom there is no deity, the Ever-Living, the Sustainer, and I repent to Him.",
            sourceAr = "الاستغفار والتوبة",
            sourceEn = "Prophetic Istighfar"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_salawat_ibrahim",
            typeAr = "الصلاة على النبي ﷺ",
            typeEn = "Salawat",
            arabicText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ وَعَلَىٰ آلِهِ وَصَحْبِهِ أَجْمَعِينَ",
            englishText = "O Allah, send peace, blessings, and grace upon our Prophet Muhammad, his family, and all his companions.",
            sourceAr = "الصلاة على رسول الله ﷺ",
            sourceEn = "Blessings upon the Prophet ﷺ"
        )
    )

    fun wisdomForDay(dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)): DailyCalligraphyWisdom {
        val safeIdx = ((dayOfYear - 1).coerceAtLeast(0)) % items.size
        return items[safeIdx]
    }

    fun byIndex(index: Int): DailyCalligraphyWisdom {
        val safe = ((index % items.size) + items.size) % items.size
        return items[safe]
    }
}
