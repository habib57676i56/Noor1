package com.example.data.local.catalog

import com.example.domain.model.AppLanguage
import java.util.Calendar

data class DailyCalligraphyWisdom(
    val id: String,
    val typeAr: String,
    val typeEn: String,
    val typeUz: String,
    val typeRu: String,
    val arabicText: String,
    val englishText: String,
    val uzbekText: String,
    val russianText: String,
    val sourceAr: String,
    val sourceEn: String,
    val sourceUz: String,
    val sourceRu: String
) {
    fun typeFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> typeAr
        AppLanguage.ENGLISH -> typeEn
        AppLanguage.UZBEK -> typeUz
        AppLanguage.RUSSIAN -> typeRu
    }

    fun textFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> arabicText
        AppLanguage.ENGLISH -> englishText
        AppLanguage.UZBEK -> uzbekText
        AppLanguage.RUSSIAN -> russianText
    }

    fun sourceFor(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> sourceAr
        AppLanguage.ENGLISH -> sourceEn
        AppLanguage.UZBEK -> sourceUz
        AppLanguage.RUSSIAN -> sourceRu
    }
}

/**
 * Curated, verified 4-language (Arabic, English, Uzbek, Russian) collection of
 * Quranic Ayat, Sahih al-Bukhari & Muslim Hadiths, and Prophetic Adhkar used by:
 * - Home Screen Widget (Daily Ayah & Hadith + Quick Tasbih)
 * - Lock-Screen & Always-On Calligraphy Sanctuary
 */
object DailyNoorCalligraphyCatalog {

    val items: List<DailyCalligraphyWisdom> = listOf(
        DailyCalligraphyWisdom(
            id = "ayah_dhikr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾",
            englishText = "Unquestionably, by the remembrance of Allah hearts are assured.",
            uzbekText = "Ogoh bo'lingizkim, Allohni zikr qilish bilan qalblar orom olur!",
            russianText = "Разве не поминанием Аллаха утешаются сердца?",
            sourceAr = "سورة الرعد · آية ٢٨",
            sourceEn = "Surah Ar-Ra'd · 13:28",
            sourceUz = "Ra'd surasi · 13:28",
            sourceRu = "Сура ар-Ра'д · 13:28"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_yusr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ﴾",
            englishText = "For indeed, with hardship will be ease. Indeed, with hardship will be ease.",
            uzbekText = "Bas, albatta, qiyinchilik bilan birga yengillik bordir. Albatta, qiyinchilik bilan birga yengillik bordir.",
            russianText = "Воистину, за каждой тягостью наступает облегчение. За каждой тягостью наступает облегчение.",
            sourceAr = "سورة الشرح · آية ٥–٦",
            sourceEn = "Surah Ash-Sharh · 94:5–6",
            sourceUz = "Sharh surasi · 94:5–6",
            sourceRu = "Сура аш-Шарх · 94:5–6"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_taqwa",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا ۝ وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ ﴾",
            englishText = "Whoever fears Allah, He will make for him a way out and provide from where he does not expect.",
            uzbekText = "Kim Allohga taqvo qilsa, U unga chiqish yo'lini ochib berur va unga o'ylamagan tarafidan rizq berur.",
            russianText = "Тому, кто боится Аллаха, Он создаёт выход из положения и наделяет его уделом оттуда, откуда он даже не предполагает.",
            sourceAr = "سورة الطلاق · آية ٢–٣",
            sourceEn = "Surah At-Talaq · 65:2–3",
            sourceUz = "Taloq surasi · 65:2–3",
            sourceRu = "Сура ат-Таляк · 65:2–3"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_tawakkul",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ ﴾",
            englishText = "And whoever relies upon Allah — then He is sufficient for him.",
            uzbekText = "Kim Allohga tavakkul qilsa, bas, Uning O'zi unga kifoyadir.",
            russianText = "Тому, кто уповает на Аллаха, достаточно Его.",
            sourceAr = "سورة الطلاق · آية ٣",
            sourceEn = "Surah At-Talaq · 65:3",
            sourceUz = "Taloq surasi · 65:3",
            sourceRu = "Сура ат-Таляк · 65:3"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_qarib",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ أُجِيبُ دَعْوَةَ الدَّاعِ إِذَا دَعَانِ ﴾",
            englishText = "When My servants ask you concerning Me — indeed I am near. I respond to the caller when he calls upon Me.",
            uzbekText = "Agar bandalarim sendan Men haqimda so'rasalar, albatta Men yaqinman. Duo qilguvchi Menga duo qilsa, duosini ijobat qilurman.",
            russianText = "Если Мои рабы спросят тебя обо Мне, то ведь Я близок и отвечаю на зов молящегося, когда он взывает ко Мне.",
            sourceAr = "سورة البقرة · آية ١٨٦",
            sourceEn = "Surah Al-Baqarah · 2:186",
            sourceUz = "Baqara surasi · 2:186",
            sourceRu = "Сура аль-Бакара · 2:186"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_rahmah",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ ﴾",
            englishText = "Our Lord, give us in this world good and in the Hereafter good and protect us from the Fire.",
            uzbekText = "Robbimiz, bizga bu dunyoda ham yaxshilikni, oxiratda ham yaxshilikni bergin va bizni do'zax azobidan saqlagin.",
            russianText = "Господь наш! Даруй нам добро в этом мире и добро в Последней жизни и защити нас от мучений в Огне.",
            sourceAr = "سورة البقرة · آية ٢٠١",
            sourceEn = "Surah Al-Baqarah · 2:201",
            sourceUz = "Baqara surasi · 2:201",
            sourceRu = "Сура аль-Бакара · 2:201"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_shukr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ ﴾",
            englishText = "If you are grateful, I will surely increase you in favor.",
            uzbekText = "Agar shukr qilsangiz, albatta sizlarga ziyoda qilurman.",
            russianText = "Если вы будете благодарны, то Я одарю вас ещё большим.",
            sourceAr = "سورة إبراهيم · آية ٧",
            sourceEn = "Surah Ibrahim · 14:7",
            sourceUz = "Ibrohim surasi · 14:7",
            sourceRu = "Сура Ибрахим · 14:7"
        ),
        DailyCalligraphyWisdom(
            id = "ayah_sabr",
            typeAr = "آية اليوم",
            typeEn = "Ayah of the Day",
            typeUz = "Kun oyati",
            typeRu = "Аят дня",
            arabicText = "﴿ وَاصْبِرْ وَمَا صَبْرُكَ إِلَّا بِاللَّهِ ﴾",
            englishText = "And be patient, and your patience is not but through Allah.",
            uzbekText = "Sabr qilgin! Sening sabring faqat Alloh bilandir.",
            russianText = "Терпи же, ведь твоё терпение — только от Аллаха.",
            sourceAr = "سورة النحل · آية ١٢٧",
            sourceEn = "Surah An-Nahl · 16:127",
            sourceUz = "Nahl surasi · 16:127",
            sourceRu = "Сура ан-Нахль · 16:127"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_kalimat",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَٰنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ»",
            englishText = "Two words are light on the tongue, heavy on the scale, beloved to the Most Merciful: SubhanAllahi wa bihamdihi, SubhanAllahil-Azim.",
            uzbekText = "Tilga yengil, mezonda og'ir va Rahmonga suyukli ikki kalima bor: Subhanallohi va bihamdihi, Subhanallohil-Aziym.",
            russianText = "Есть два слова, лёгкие для языка, тяжёлые на Весах и любимые Милостивым: «Субханаллахи ва бихамдихи, Субханаллахиль-Азым».",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim",
            sourceUz = "Muttafaqun alayh · Buxoriy va Muslim",
            sourceRu = "Согласованный хадис · аль-Бухари и Муслим"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_quran",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ»",
            englishText = "The best among you are those who learn the Quran and teach it.",
            uzbekText = "Sizlarning eng yaxshingiz — Qur'onni o'rganib, uni boshqalarga o'rgatganingizdir.",
            russianText = "Лучший из вас тот, кто изучил Коран и обучил ему других.",
            sourceAr = "صحيح البخاري (٥٠٢٧)",
            sourceEn = "Sahih al-Bukhari (#5027)",
            sourceUz = "Sahih al-Buxoriy (#5027)",
            sourceRu = "Сахих аль-Бухари (№5027)"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_consistency",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ»",
            englishText = "The most beloved deeds to Allah are the most consistent, even if small.",
            uzbekText = "Alloh taologa eng suyukli amal — oz bo'lsa ham davomli qilinadigan amaldir.",
            russianText = "Самые любимые для Аллаха дела — те, которые совершаются постоянно, даже если они малы.",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim",
            sourceUz = "Muttafaqun alayh · Buxoriy va Muslim",
            sourceRu = "Согласованный хадис · аль-Бухари и Муслим"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_khayr",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«مَنْ دَلَّ عَلَى خَيْرٍ فَلَهُ مِثْلُ أَجْرِ فَاعِلِهِ»",
            englishText = "Whoever guides someone to goodness will have a reward like the one who did it.",
            uzbekText = "Kim bir yaxshilikka dalolat qilsa, unga o'sha yaxshilikni qilgan kishining ajrichalik ajr beriladi.",
            russianText = "Указавшему на благое полагается такая же награда, как и совершившему его.",
            sourceAr = "صحيح مسلم (١٨٩٣)",
            sourceEn = "Sahih Muslim (#1893)",
            sourceUz = "Sahih Muslim (#1893)",
            sourceRu = "Сахих Муслим (№1893)"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_niyyah",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى»",
            englishText = "Actions are judged only by intentions, and every person gets what they intended.",
            uzbekText = "Albatta, amallar niyatlarga bog'liqdir va har bir kishiga niyat qilgan narsasi beriladi.",
            russianText = "Поистине, дела оцениваются по намерениям, и каждому человеку достанется лишь то, что он намеревался обрести.",
            sourceAr = "متفق عليه · صحيح البخاري ومسلم",
            sourceEn = "Agreed Upon · Bukhari & Muslim",
            sourceUz = "Muttafaqun alayh · Buxoriy va Muslim",
            sourceRu = "Согласованный хадис · аль-Бухари и Муслим"
        ),
        DailyCalligraphyWisdom(
            id = "hadith_salawat",
            typeAr = "حديث صحيح",
            typeEn = "Sahih Hadith",
            typeUz = "Sahih hadis",
            typeRu = "Достоверный хадис",
            arabicText = "«مَنْ صَلَّى عَلَيَّ وَاحِدَةً صَلَّى اللَّهُ عَلَيْهِ عَشْرًا»",
            englishText = "Whoever sends blessings upon me once, Allah sends blessings upon him tenfold.",
            uzbekText = "Kim menga bir marta salavot aytsa, Alloh unga o'n marta salavot (rahmat) yo'llaydi.",
            russianText = "Кто благословит меня один раз, того Аллах благословит десять раз.",
            sourceAr = "صحيح مسلم (٤٠٨)",
            sourceEn = "Sahih Muslim (#408)",
            sourceUz = "Sahih Muslim (#408)",
            sourceRu = "Сахих Муслим (№408)"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_tahlil",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            typeUz = "Muborak zikr",
            typeRu = "Благословенный зикр",
            arabicText = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
            englishText = "None has the right to be worshipped except Allah alone without partner; to Him belongs all sovereignty and praise.",
            uzbekText = "Yolg'iz Allohdan o'zga iloh yo'q, Uning sherigi yo'q, mulk ham, hamd ham Unikidir va U har bir narsaga qodirdir.",
            russianText = "Нет божества, достойного поклонения, кроме одного лишь Аллаха, у Которого нет сотоварища; Ему принадлежит власть, Ему хвала, и Он над всякой вещью мощен.",
            sourceAr = "متفق عليه · أذكار اليوم والليلة",
            sourceEn = "Agreed Upon · Daily Adhkar",
            sourceUz = "Muttafaqun alayh · Kunlik zikrlar",
            sourceRu = "Согласованный хадис · Ежедневные азкары"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_hawqalah",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            typeUz = "Muborak zikr",
            typeRu = "Благословенный зикр",
            arabicText = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ العَلِيِّ العَظِيمِ",
            englishText = "There is no might nor power except through Allah, the Most High, the Most Great.",
            uzbekText = "Oliy va Buyuk Allohning madadisiz hech qanday kuch ham, quvvat ham yo'qdir.",
            russianText = "Нет мощи и силы ни у кого, кроме Аллаха Всевышнего, Великого.",
            sourceAr = "كنز من كنوز الجنة · متفق عليه",
            sourceEn = "A Treasure of Paradise · Agreed Upon",
            sourceUz = "Jannat xazinalaridan · Muttafaqun alayh",
            sourceRu = "Сокровище из сокровищ Рая · Бухари и Муслим"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_istighfar",
            typeAr = "ذكر مبارك",
            typeEn = "Blessed Dhikr",
            typeUz = "Muborak zikr",
            typeRu = "Благословенный зикр",
            arabicText = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
            englishText = "I seek forgiveness of Allah the Almighty, besides whom there is no deity, the Ever-Living, the Sustainer, and I repent to Him.",
            uzbekText = "O'zidan boshqa iloh bo'lmagan, Tirik va Qayyum bo'lgan Buyuk Allohga istig'for aytaman va Unga tavba qilaman.",
            russianText = "Прошу прощения у Аллаха Великого, кроме Которого нет иного божества, Живого, Вседержителя, и приношу Ему покаяние.",
            sourceAr = "الاستغفار والتوبة",
            sourceEn = "Prophetic Istighfar",
            sourceUz = "Nabaviy istig'for va tavba",
            sourceRu = "Пророческий истигфар и покаяние"
        ),
        DailyCalligraphyWisdom(
            id = "dhikr_salawat_ibrahim",
            typeAr = "الصلاة على النبي ﷺ",
            typeEn = "Salawat",
            typeUz = "Salavot",
            typeRu = "Салават",
            arabicText = "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ وَعَلَىٰ آلِهِ وَصَحْبِهِ أَجْمَعِينَ",
            englishText = "O Allah, send peace, blessings, and grace upon our Prophet Muhammad, his family, and all his companions.",
            uzbekText = "Allohim, Payg'ambarimiz Muhammadga, u zotning oilalari va barcha sahobalariga salavot, salom va barakot yog'dirgin.",
            russianText = "О Аллах, благослови, приветствуй и ниспошли благодать нашему Пророку Мухаммаду, его семье и всем его сподвижникам.",
            sourceAr = "الصلاة على رسول الله ﷺ",
            sourceEn = "Blessings upon the Prophet ﷺ",
            sourceUz = "Rasulullohga ﷺ salavot",
            sourceRu = "Благословение Пророку ﷺ"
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
