package com.example.domain.quran

data class QuranTopicCategory(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val verses: List<QuranTopicVerse>
)

data class QuranTopicVerse(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameAr: String,
    val surahNameEn: String,
    val textAr: String,
    val textEn: String
)

object QuranTopicsCatalog {
    val topics: List<QuranTopicCategory> = listOf(
        QuranTopicCategory(
            id = "peace",
            titleAr = "الطمأنينة والسكينة",
            titleEn = "Peace & Tranquility",
            subtitleAr = "آيات تبث السكون واليقين في القلب",
            subtitleEn = "Verses bringing calm and reassurance to the heart",
            verses = listOf(
                QuranTopicVerse(
                    13, 28, "الرعد", "Ar-Ra'd",
                    "الَّذِينَ آمَنُوا وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ اللَّهِ ۗ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
                    "Those who believe and whose hearts find rest in the remembrance of Allah. Surely in the remembrance of Allah do hearts find rest."
                ),
                QuranTopicVerse(
                    94, 6, "الشرح", "Ash-Sharh",
                    "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
                    "Indeed, with hardship comes ease."
                ),
                QuranTopicVerse(
                    48, 4, "الفتح", "Al-Fath",
                    "هُوَ الَّذِي أَنزَلَ السَّكِينَةَ فِي قُلُوبِ الْمُؤْمِنِينَ لِيَزْدَادُوا إِيمَانًا مَّعَ إِيمَانِهِمْ",
                    "It is He who sent down tranquility into the hearts of the believers that they would increase in faith."
                ),
                QuranTopicVerse(
                    9, 40, "التوبة", "At-Tawbah",
                    "لَا تَحْزَنْ إِنَّ اللَّهَ مَعَنَا",
                    "Do not grieve; indeed Allah is with us."
                )
            )
        ),
        QuranTopicCategory(
            id = "rizq",
            titleAr = "الرزق والبركة",
            titleEn = "Provision & Blessing",
            subtitleAr = "آيات التوكل وتيسير الرزق الحلال",
            subtitleEn = "Verses of reliance on Allah and blessed sustenance",
            verses = listOf(
                QuranTopicVerse(
                    65, 3, "الطلاق", "At-Talaq",
                    "وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ۚ إِنَّ اللَّهَ بَالِغُ أَمْرِهِ",
                    "And whoever relies upon Allah — then He is sufficient for him."
                ),
                QuranTopicVerse(
                    51, 22, "الذاريات", "Adh-Dhariyat",
                    "وَفِي السَّمَاءِ رِزْقُكُمْ وَمَا تُوعَدُونَ",
                    "And in the heaven is your provision and whatever you are promised."
                ),
                QuranTopicVerse(
                    11, 6, "هود", "Hud",
                    "وَمَا مِن دَابَّةٍ فِي الْأَرْضِ إِلَّا عَلَى اللَّهِ رِزْقُهَا",
                    "And there is no creature on earth but that upon Allah is its provision."
                ),
                QuranTopicVerse(
                    14, 7, "إبراهيم", "Ibrahim",
                    "لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ",
                    "If you are grateful, I will surely increase you in favor."
                )
            )
        ),
        QuranTopicCategory(
            id = "patience",
            titleAr = "الصبر والفرج",
            titleEn = "Patience & Relief",
            subtitleAr = "آيات الثبات والبشارة للصابرين",
            subtitleEn = "Verses of steadfastness and glad tidings for the patient",
            verses = listOf(
                QuranTopicVerse(
                    2, 153, "البقرة", "Al-Baqarah",
                    "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
                    "O you who believe, seek help through patience and prayer. Indeed, Allah is with the patient."
                ),
                QuranTopicVerse(
                    39, 10, "الزمر", "Az-Zumar",
                    "إِنَّمَا يُوَفَّى الصَّابِرُونَ أَجْرَهُم بِغَيْرِ حِسَابٍ",
                    "Indeed, the patient will be given their reward without account."
                ),
                QuranTopicVerse(
                    2, 286, "البقرة", "Al-Baqarah",
                    "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
                    "Allah does not charge a soul except with that within its capacity."
                ),
                QuranTopicVerse(
                    12, 87, "يوسف", "Yusuf",
                    "وَلَا تَيْأَسُوا مِن رَّوْحِ اللَّهِ ۖ إِنَّهُ لَا يَيْأَسُ مِن رَّوْحِ اللَّهِ إِلَّا الْقَوْمُ الْكَافِرُونَ",
                    "And despair not of relief from Allah."
                )
            )
        ),
        QuranTopicCategory(
            id = "dua",
            titleAr = "الدعاء والمناجاة",
            titleEn = "Supplication",
            subtitleAr = "أجمل أدعية القرآن الكريم المستجابة",
            subtitleEn = "Timeless prophetic supplications from the Holy Quran",
            verses = listOf(
                QuranTopicVerse(
                    2, 186, "البقرة", "Al-Baqarah",
                    "وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ ۖ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ",
                    "And when My servants ask you concerning Me — indeed I am near. I respond to the call of the supplicant."
                ),
                QuranTopicVerse(
                    2, 201, "البقرة", "Al-Baqarah",
                    "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                    "Our Lord, give us in this world that which is good and in the Hereafter that which is good, and protect us from the Fire."
                ),
                QuranTopicVerse(
                    20, 114, "طه", "Ta-Ha",
                    "رَّبِّ زِدْنِي عِلْمًا",
                    "My Lord, increase me in knowledge."
                ),
                QuranTopicVerse(
                    21, 87, "الأنبياء", "Al-Anbiya",
                    "لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
                    "There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers."
                )
            )
        ),
        QuranTopicCategory(
            id = "healing",
            titleAr = "الشفاء والرحمة",
            titleEn = "Healing & Mercy",
            subtitleAr = "آيات الشفاء والرحمة للقلوب والأبدان",
            subtitleEn = "Verses of divine healing and boundless mercy",
            verses = listOf(
                QuranTopicVerse(
                    17, 82, "الإسراء", "Al-Isra",
                    "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
                    "And We send down of the Quran that which is healing and mercy for the believers."
                ),
                QuranTopicVerse(
                    26, 80, "الشعراء", "Ash-Shu'ara",
                    "وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ",
                    "And when I am ill, it is He who cures me."
                ),
                QuranTopicVerse(
                    10, 57, "يونس", "Yunus",
                    "قَدْ جَاءَتْكُم مَّوْعِظَةٌ مِّن رَّبِّكُمْ وَشِفَاءٌ لِّمَا فِي الصُّدُورِ",
                    "There has come to you instruction from your Lord and healing for what is in the breasts."
                )
            )
        ),
        QuranTopicCategory(
            id = "forgiveness",
            titleAr = "التوبة والاستغفار",
            titleEn = "Repentance & Forgiveness",
            subtitleAr = "آيات الرجاء وسعة مغفرة الله",
            subtitleEn = "Verses of hope and Allah's all-encompassing forgiveness",
            verses = listOf(
                QuranTopicVerse(
                    39, 53, "الزمر", "Az-Zumar",
                    "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا",
                    "Do not despair of the mercy of Allah. Indeed, Allah forgives all sins."
                ),
                QuranTopicVerse(
                    71, 10, "نوح", "Nuh",
                    "فَقُلْتُ اسْتَغْفِرُوا رَبَّكُمْ إِنَّهُ كَانَ غَفَّارًا",
                    "Ask forgiveness of your Lord. Indeed, He is ever a Perpetual Forgiver."
                ),
                QuranTopicVerse(
                    3, 135, "آل عمران", "Ali 'Imran",
                    "وَمَن يَغْفِرُ الذُّنُوبَ إِلَّا اللَّهُ",
                    "And who can forgive sins except Allah?"
                )
            )
        ),
        QuranTopicCategory(
            id = "parents",
            titleAr = "بر الوالدين",
            titleEn = "Honoring Parents",
            subtitleAr = "آيات الوصية والإحسان والدعاء للوالدين",
            subtitleEn = "Verses of kindness, humility, and prayer for parents",
            verses = listOf(
                QuranTopicVerse(
                    17, 23, "الإسراء", "Al-Isra",
                    "وَقَضَىٰ رَبُّكَ أَلَّا تَعْبُدُوا إِلَّا إِيَّاهُ وَبِالْوَالِدَيْنِ إِحْسَانًا",
                    "And your Lord has decreed that you not worship except Him, and to parents, good treatment."
                ),
                QuranTopicVerse(
                    17, 24, "الإسراء", "Al-Isra",
                    "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
                    "My Lord, have mercy upon them as they brought me up when I was small."
                ),
                QuranTopicVerse(
                    14, 41, "إبراهيم", "Ibrahim",
                    "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
                    "Our Lord, forgive me and my parents and the believers the Day the account is established."
                )
            )
        )
    )
}
