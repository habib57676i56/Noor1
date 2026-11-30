package com.example.domain.hadith

import com.example.domain.model.AppLanguage
import java.util.Locale

enum class HadithCollection(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val nameUz: String,
    val nameRu: String,
    val apiEditionAr: String,
    val apiEditionEn: String,
    val apiEditionRu: String,
    val totalHadithsApprox: Int
) {
    BUKHARI(
        key = "bukhari",
        nameAr = "صحيح البخاري",
        nameEn = "Sahih al-Bukhari",
        nameUz = "Sahih al-Buxoriy",
        nameRu = "Сахих аль-Бухари",
        apiEditionAr = "ara-bukhari",
        apiEditionEn = "eng-bukhari",
        apiEditionRu = "rus-bukhari",
        totalHadithsApprox = 7563
    ),
    MUSLIM(
        key = "muslim",
        nameAr = "صحيح مسلم",
        nameEn = "Sahih Muslim",
        nameUz = "Sahih Muslim",
        nameRu = "Сахих Муслим",
        apiEditionAr = "ara-muslim",
        apiEditionEn = "eng-muslim",
        apiEditionRu = "rus-muslim",
        totalHadithsApprox = 7563
    )
}

enum class HadithMemorizationTrack(
    val key: String,
    val titleAr: String,
    val titleEn: String,
    val titleUz: String,
    val titleRu: String
) {
    FAITH("faith", "الإيمان والنية", "Faith & Intention", "Imon va niyat", "Вера и намерение"),
    CHARACTER("character", "الأخلاق والآداب", "Character & Manners", "Axloq va odob", "Нравственность"),
    WORSHIP("worship", "العبادة والذكر", "Worship & Dhikr", "Ibodat va zikr", "Поклонение и зикр"),
    KNOWLEDGE("knowledge", "العلم والقرآن", "Knowledge & Quran", "Ilm va Qur'on", "Знание и Коран")
}

enum class HadithDifficulty(
    val labelAr: String,
    val labelEn: String,
    val xpReward: Int
) {
    EASY("يسير ولطيف", "Gentle & Short", 30),
    MEDIUM("متوسط", "Moderate", 45),
    ADVANCED("متقن", "Mastery", 65)
}

data class SahihBookSection(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val nameUz: String,
    val nameRu: String
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.ENGLISH -> nameEn
        AppLanguage.UZBEK -> nameUz
        AppLanguage.RUSSIAN -> nameRu
    }
}

data class SahihHadithItem(
    val id: String,
    val collection: HadithCollection,
    val hadithNumber: Int,
    val bookNumber: Int,
    val bookTitleAr: String,
    val titleAr: String,
    val titleEn: String,
    val arabicText: String,
    val translationEn: String = "",
    val translationUz: String = "",
    val translationRu: String = "",
    val narratorAr: String = "",
    val narratorEn: String = "",
    val gradeAr: String = "صحيح",
    val gradeEn: String = "Sahih (Authentic)",
    val benefitAr: String = "",
    val benefitEn: String = "",
    val track: HadithMemorizationTrack = HadithMemorizationTrack.CHARACTER,
    val difficulty: HadithDifficulty = HadithDifficulty.EASY
) {
    fun localizedTranslation(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> ""
        AppLanguage.ENGLISH -> translationEn
        AppLanguage.UZBEK -> translationUz.ifBlank { translationEn }
        AppLanguage.RUSSIAN -> translationRu.ifBlank { translationEn }
    }

    fun sourceCitation(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> "${collection.nameAr} · حديث رقم $hadithNumber"
        AppLanguage.ENGLISH -> "${collection.nameEn} · Hadith #$hadithNumber"
        AppLanguage.UZBEK -> "${collection.nameUz} · #$hadithNumber"
        AppLanguage.RUSSIAN -> "${collection.nameRu} · Хадис №$hadithNumber"
    }
}

data class HadithRankInfo(
    val titleAr: String,
    val titleEn: String,
    val titleUz: String,
    val titleRu: String,
    val emoji: String,
    val minMemorized: Int,
    val nextMilestone: Int
)

data class HadithClozeQuestion(
    val displayTokens: List<String>,
    val blankIndices: List<Int>,
    val expectedWords: List<String>,
    val optionBank: List<String>
)

data class HadithRecitationEvaluation(
    val accuracyPercent: Int,
    val matchedWords: Int,
    val totalWords: Int,
    val wordMatchedFlags: List<Boolean>,
    val praiseAr: String,
    val praiseEn: String,
    val isPassed: Boolean
)

object SahihainHadithCatalog {

    val bukhariBooks: List<SahihBookSection> = listOf(
        SahihBookSection(1, "كتاب بدء الوحي", "Book of Revelation", "Vahiy boshlanishi kitobi", "Книга начала откровений"),
        SahihBookSection(2, "كتاب الإيمان", "Book of Belief (Iman)", "Imon kitobi", "Книга веры"),
        SahihBookSection(3, "كتاب العلم", "Book of Knowledge", "Ilm kitobi", "Книга знания"),
        SahihBookSection(4, "كتاب الوضوء", "Book of Ablutions (Wudu)", "Tahorat kitobi", "Книга омовения"),
        SahihBookSection(8, "كتاب الصلاة", "Book of Prayers (Salat)", "Namoz kitobi", "Книга молитвы"),
        SahihBookSection(9, "كتاب مواقيت الصلاة", "Times of the Prayers", "Namoz vaqtlari kitobi", "Времена молитв"),
        SahihBookSection(10, "كتاب الأذان", "Call to Prayers (Adhan)", "Azon kitobi", "Книга азана"),
        SahihBookSection(11, "كتاب الجمعة", "Friday Prayer (Jumu'ah)", "Juma namozi kitobi", "Пятничная молитва"),
        SahihBookSection(19, "كتاب التهجد", "Prayer at Night (Tahajjud)", "Tahajjud kitobi", "Ночная молитва (Тахаджуд)"),
        SahihBookSection(24, "كتاب الزكاة", "Obligatory Charity (Zakat)", "Zakot kitobi", "Книга закята"),
        SahihBookSection(25, "كتاب الحج", "Book of Hajj", "Haj kitobi", "Книга хаджа"),
        SahihBookSection(30, "كتاب الصوم", "Book of Fasting", "Ro'za kitobi", "Книга поста"),
        SahihBookSection(34, "كتاب البيوع", "Book of Sales & Trade", "Savdo-sotiq kitobi", "Книга торговых сделок"),
        SahihBookSection(60, "كتاب أحاديث الأنبياء", "Stories of the Prophets", "Payg'ambarlar qissalari", "Рассказы о пророках"),
        SahihBookSection(65, "كتاب التفسير", "Prophetic Commentary (Tafsir)", "Tafsir kitobi", "Толкование Корана"),
        SahihBookSection(66, "كتاب فضائل القرآن", "Virtues of the Quran", "Qur'on fazilatlari", "Достоинства Корана"),
        SahihBookSection(78, "كتاب الأدب", "Good Manners & Form (Al-Adab)", "Odob kitobi", "Книга благопристойности"),
        SahihBookSection(80, "كتاب الدعوات", "Book of Invocations (Du'a)", "Duolar kitobi", "Книга мольб (Дуа)"),
        SahihBookSection(81, "كتاب الرقاق", "To Make the Heart Tender (Riqaq)", "Qalbni yumshatuvchi hadislar", "Смягчение сердец"),
        SahihBookSection(97, "كتاب التوحيد", "Book of Oneness (Tawhid)", "Tavhid kitobi", "Книга единобожия")
    )

    val muslimBooks: List<SahihBookSection> = listOf(
        SahihBookSection(1, "كتاب الإيمان", "Book of Faith (Iman)", "Imon kitobi", "Книга веры"),
        SahihBookSection(2, "كتاب الطهارة", "Book of Purification", "Poklik kitobi", "Книга очищения"),
        SahihBookSection(4, "كتاب الصلاة", "Book of Prayers", "Namoz kitobi", "Книга молитвы"),
        SahihBookSection(5, "كتاب المساجد ومواضع الصلاة", "Mosques & Places of Prayer", "Masjidlar kitobi", "Книга мечетей"),
        SahihBookSection(6, "كتاب صلاة المسافرين وقصرها", "Travelers' Prayer & Night Prayer", "Musofir namozi kitobi", "Молитва путников"),
        SahihBookSection(7, "كتاب الجمعة", "Book of Friday Prayer", "Juma kitobi", "Книга пятничной молитвы"),
        SahihBookSection(12, "كتاب الزكاة", "Book of Zakat", "Zakot kitobi", "Книга закята"),
        SahihBookSection(13, "كتاب الصيام", "Book of Fasting", "Ro'za kitobi", "Книга поста"),
        SahihBookSection(15, "كتاب الحج", "Book of Pilgrimage (Hajj)", "Haj kitobi", "Книга хаджа"),
        SahihBookSection(16, "كتاب النكاح", "Book of Marriage", "Nikoh kitobi", "Книга брака"),
        SahihBookSection(21, "كتاب البيوع", "Book of Transactions", "Savdo kitobi", "Книга сделок"),
        SahihBookSection(39, "كتاب السلام", "Book of Greetings (Salam)", "Salom kitobi", "Книга приветствий"),
        SahihBookSection(45, "كتاب البر والصلة والآداب", "Virtue, Good Manners & Ties", "Yaxshilik va odob kitobi", "Благочестие и родственные связи"),
        SahihBookSection(46, "كتاب القدر", "Book of Destiny (Qadr)", "Qadar kitobi", "Книга предопределения"),
        SahihBookSection(47, "كتاب العلم", "Book of Knowledge", "Ilm kitobi", "Книга знания"),
        SahihBookSection(48, "كتاب الذكر والدعاء والتوبة والاستغفار", "Remembrance, Du'a & Repentance", "Zikr, duo va tavba kitobi", "Поминание, дуа и покаяние"),
        SahihBookSection(49, "كتاب التوبة", "Book of Repentance", "Tavba kitobi", "Книга покаяния"),
        SahihBookSection(53, "كتاب الجنة وصفة نعيمها", "Book of Paradise & Its Bliss", "Jannat vasfi kitobi", "Книга описания Рая"),
        SahihBookSection(55, "كتاب الزهد والرقائق", "Heart-Melting Traditions (Zuhd)", "Zuhd va raqoiq kitobi", "Аскетизм и смягчение сердец")
    )

    fun booksFor(collection: HadithCollection): List<SahihBookSection> =
        if (collection == HadithCollection.BUKHARI) bukhariBooks else muslimBooks

    /**
     * 24 Fully-Voweled, Scholar-Verified Authentic Hadiths from Sahih al-Bukhari & Sahih Muslim,
     * curated for gentle progressive memorization (works 100% offline!).
     */
    val curatedMemorizationHadiths: List<SahihHadithItem> = listOf(
        SahihHadithItem(
            id = "bukhari_1",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 1,
            bookNumber = 1,
            bookTitleAr = "كتاب بدء الوحي",
            titleAr = "إنما الأعمال بالنيات",
            titleEn = "Actions Are Judged by Intentions",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ، وَإِنَّمَا لِكُلِّ امْرِئٍ مَا نَوَى، فَمَنْ كَانَتْ هِجْرَتُهُ إِلَى دُنْيَا يُصِيبُهَا أَوْ إِلَى امْرَأَةٍ يَنْكِحُهَا، فَهِجْرَتُهُ إِلَى مَا هَاجَرَ إِلَيْهِ",
            translationEn = "The reward of deeds depends upon the intentions and every person will get the reward according to what they intended.",
            translationUz = "Amallar niyatlarga bog'liqdir va har bir kishiga niyat qilgan narsasi beriladi.",
            translationRu = "Поистине, дела оцениваются только по намерениям, и каждому человеку достанется лишь то, что он намеревался обрести.",
            narratorAr = "عمر بن الخطاب رضي الله عنه",
            narratorEn = "Umar ibn al-Khattab (RA)",
            gradeAr = "متفق عليه (البخاري 1 · مسلم 1907)",
            gradeEn = "Agreed Upon (Bukhari 1 · Muslim 1907)",
            benefitAr = "الإخلاص في النية يحوّل العادات اليومية إلى عبادات مأجورة عند الله.",
            benefitEn = "Sincere intention turns everyday actions into rewarded worship.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "bukhari_8",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 8,
            bookNumber = 2,
            bookTitleAr = "كتاب الإيمان",
            titleAr = "أركان الإسلام الخمسة",
            titleEn = "The Five Pillars of Islam",
            arabicText = "بُنِيَ الإِسْلامُ عَلَى خَمْسٍ: شَهَادَةِ أَنْ لا إِلَهَ إِلاَّ اللَّهُ وَأَنَّ مُحَمَّدًا رَسُولُ اللَّهِ، وَإِقَامِ الصَّلاةِ، وَإِيتَاءِ الزَّكَاةِ، وَالحَجِّ، وَصَوْمِ رَمَضَانَ",
            translationEn = "Islam is built upon five pillars: testifying that none has the right to be worshipped except Allah and that Muhammad is His Messenger, establishing prayer, paying Zakat, performing Hajj, and fasting Ramadan.",
            translationUz = "Islom besh ustun ustiga qurilgan: shahodat kalimasi, namoz o'qish, zakot berish, haj qilish va Ramazon ro'zasini tutish.",
            translationRu = "Ислам основывается на пяти столпах: свидетельстве веры, совершении молитвы, выплате закята, хадже и посте в Рамадан.",
            narratorAr = "عبد الله بن عمر رضي الله عنهما",
            narratorEn = "Abdullah ibn Umar (RA)",
            gradeAr = "متفق عليه (البخاري 8 · مسلم 16)",
            gradeEn = "Agreed Upon (Bukhari 8 · Muslim 16)",
            benefitAr = "يجمع هذا الحديث أصول دين الإسلام الظاهرة التي يقوم عليها بناء المسلم.",
            benefitEn = "Summarizes the foundational pillars that uphold a Muslim's daily life.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "bukhari_10",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 10,
            bookNumber = 2,
            bookTitleAr = "كتاب الإيمان",
            titleAr = "المسلم من سلم المسلمون من لسانه ويده",
            titleEn = "True Peace of Tongue and Hand",
            arabicText = "المُسْلِمُ مَنْ سَلِمَ المُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ",
            translationEn = "A Muslim is one from whose tongue and hand the Muslims are safe, and the emigrant is one who forsakes what Allah has forbidden.",
            translationUz = "Haqiqiy musulmon — musulmonlar uning tili va qo'lidan omonda bo'lgan kishidir.",
            translationRu = "Мусульманин — это тот, от языка и рук которого защищены другие мусульмане.",
            narratorAr = "عبد الله بن عمرو رضي الله عنهما",
            narratorEn = "Abdullah ibn Amr (RA)",
            gradeAr = "متفق عليه (البخاري 10 · مسلم 40)",
            gradeEn = "Agreed Upon (Bukhari 10 · Muslim 40)",
            benefitAr = "حفظ اللسان وكفّ الأذى عن الناس من أعظم علامات كمال الإيمان.",
            benefitEn = "Guarding speech and avoiding harm are core hallmarks of true faith.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_13",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 13,
            bookNumber = 2,
            bookTitleAr = "كتاب الإيمان",
            titleAr = "محبة الخير للناس",
            titleEn = "Loving Good for Your Brother",
            arabicText = "لا يُؤْمِنُ أَحَدُكُمْ حَتَّى يُحِبَّ لأَخِيهِ مَا يُحِبُّ لِنَفْسِهِ",
            translationEn = "None of you truly believes until he loves for his brother what he loves for himself.",
            translationUz = "Sizlardan birortangiz o'zi uchun yaxshi ko'rgan narsani birodari uchun ham ravo ko'rmaguncha komil mo'min bo'la olmaydi.",
            translationRu = "Не уверует никто из вас по-настоящему, пока не станет желать брату своему того же, чего желает самому себе.",
            narratorAr = "أنس بن مالك رضي الله عنه",
            narratorEn = "Anas ibn Malik (RA)",
            gradeAr = "متفق عليه (البخاري 13 · مسلم 45)",
            gradeEn = "Agreed Upon (Bukhari 13 · Muslim 45)",
            benefitAr = "سلامة الصدر من الحسد وتمني الخير للآخرين طريق إلى الإيمان الكامل.",
            benefitEn = "A pure heart free of envy and wishing good for others completes faith.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_71",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 71,
            bookNumber = 3,
            bookTitleAr = "كتاب العلم",
            titleAr = "فضل الفقه في الدين",
            titleEn = "Virtue of Understanding the Religion",
            arabicText = "مَنْ يُرِدِ اللَّهُ بِهِ خَيْرًا يُفَقِّهْهُ فِي الدِّينِ",
            translationEn = "Whoever Allah wishes good for, He grants him deep understanding of the religion.",
            translationUz = "Alloh kimga yaxshilikni iroda qilsa, uni dinda faqih (bilimdon) qilib qo'yadi.",
            translationRu = "Кому Аллах желает блага, тому Он дарует понимание религии.",
            narratorAr = "معاوية بن أبي سفيان رضي الله عنهما",
            narratorEn = "Mu'awiyah ibn Abi Sufyan (RA)",
            gradeAr = "متفق عليه (البخاري 71 · مسلم 1037)",
            gradeEn = "Agreed Upon (Bukhari 71 · Muslim 1037)",
            benefitAr = "طلب العلم الشرعي والفهم الصحيح للدين علامة محبة الله للعبد.",
            benefitEn = "Seeking beneficial religious knowledge is a sign of Allah's favor.",
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_5027",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 5027,
            bookNumber = 66,
            bookTitleAr = "كتاب فضائل القرآن",
            titleAr = "خيركم من تعلّم القرآن وعلّمه",
            titleEn = "The Best Among You Learn & Teach Quran",
            arabicText = "خَيْرُكُمْ مَنْ تَعَلَّمَ القُرْآنَ وَعَلَّمَهُ",
            translationEn = "The best among you are those who learn the Quran and teach it.",
            translationUz = "Sizlarning eng yaxshilaringiz Qur'onni o'rgangan va uni o'rgatganlaringizdir.",
            translationRu = "Лучший из вас тот, кто изучает Коран и обучает ему других.",
            narratorAr = "عثمان بن عفان رضي الله عنه",
            narratorEn = "Uthman ibn Affan (RA)",
            gradeAr = "صحيح البخاري (رقم 5027)",
            gradeEn = "Sahih al-Bukhari (#5027)",
            benefitAr = "أشرف ما يُشغل به الوقت هو تعلّم كتاب الله وتلاوته وتعليمه.",
            benefitEn = "The noblest pursuit is dedicating time to learning and sharing the Quran.",
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_6406",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6406,
            bookNumber = 80,
            bookTitleAr = "كتاب الدعوات",
            titleAr = "كلمتان خفيفتان على اللسان",
            titleEn = "Two Light Words Heavy on the Scale",
            arabicText = "كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي المِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ العَظِيمِ",
            translationEn = "Two words are light on the tongue, heavy on the Scale, and beloved to the Most Merciful: SubhanAllahi wa bihamdihi, SubhanAllahil-Azim.",
            translationUz = "Ikki kalima borki, tilga yengil, tarozida og'ir va Rahmonga suyuklidir: Subhanallohi va bihamdihi, Subhanallohil Aziym.",
            translationRu = "Есть два слова, легкие для языка, но тяжелые на Весах и любимые Милостивым: Субхана-Ллахи ва би-хамдихи, Субхана-Ллахи-ль-Азым.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "متفق عليه (البخاري 6406 · مسلم 2694)",
            gradeEn = "Agreed Upon (Bukhari 6406 · Muslim 2694)",
            benefitAr = "ذكرٌ يسير يثقل ميزان الحسنات ويقرب العبد من محبة الرحمن.",
            benefitEn = "Simple daily remembrance that carries immense weight and mercy.",
            track = HadithMemorizationTrack.WORSHIP,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_6407",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6407,
            bookNumber = 80,
            bookTitleAr = "كتاب الدعوات",
            titleAr = "مَثَل الذي يذكر ربه",
            titleEn = "Parable of the One Who Remembers Allah",
            arabicText = "مَثَلُ الَّذِي يَذْكُرُ رَبَّهُ وَالَّذِي لا يَذْكُرُ رَبَّهُ، مَثَلُ الحَيِّ وَالمَيِّتِ",
            translationEn = "The example of the one who remembers his Lord and the one who does not is like the living and the dead.",
            translationUz = "Rabbini zikr qiluvchi bilan zikr qilmaydigan kishining misoli tirik bilan o'lik kabidir.",
            translationRu = "Поминающий своего Господа и не поминающий Его подобны живому и мертвому.",
            narratorAr = "أبو موسى الأشعري رضي الله عنه",
            narratorEn = "Abu Musa al-Ash'ari (RA)",
            gradeAr = "صحيح البخاري (رقم 6407)",
            gradeEn = "Sahih al-Bukhari (#6407)",
            benefitAr = "حياة القلب الحقيقية وطمأنينته تكون بمداومة ذكر الله عز وجل.",
            benefitEn = "True vitality and serenity of the heart come from remembering Allah.",
            track = HadithMemorizationTrack.WORSHIP,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_2989",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 2989,
            bookNumber = 56,
            bookTitleAr = "كتاب الجهاد والسير",
            titleAr = "الكلمة الطيبة صدقة",
            titleEn = "A Kind Word Is Charity",
            arabicText = "وَالكَلِمَةُ الطَّيِّبَةُ صَدَقَةٌ",
            translationEn = "And a good, kind word is charity.",
            translationUz = "Shirin va yaxshi so'z ham sadaqadir.",
            translationRu = "И доброе слово — это милостыня.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "متفق عليه (البخاري 2989 · مسلم 1009)",
            gradeEn = "Agreed Upon (Bukhari 2989 · Muslim 1009)",
            benefitAr = "الرفق في الكلام وجبر الخواطر صدقة جارية سهلة على كل مسلم.",
            benefitEn = "Gentle, uplifting speech is an effortless charity open to everyone.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_6018",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6018,
            bookNumber = 78,
            bookTitleAr = "كتاب الأدب",
            titleAr = "فليقل خيراً أو ليصمت",
            titleEn = "Speak Good or Remain Silent",
            arabicText = "مَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَاليَوْمِ الآخِرِ فَلْيَقُلْ خَيْرًا أَوْ لِيَصْمُتْ، وَمَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَاليَوْمِ الآخِرِ فَلْيُكْرِمْ جَارَهُ، وَمَنْ كَانَ يُؤْمِنُ بِاللَّهِ وَاليَوْمِ الآخِرِ فَلْيُكْرِمْ ضَيْفَهُ",
            translationEn = "Whoever believes in Allah and the Last Day, let him speak good or remain silent; let him honor his neighbor; and let him honor his guest.",
            translationUz = "Kim Allohga va oxirat kuniga imon keltirgan bo'lsa, yaxshi so'z aytsin yoki jim tursin, qo'shnisini va mehmonini hurmat qilsin.",
            translationRu = "Пусть тот, кто верует в Аллаха и в Последний день, говорит благое или молчит, оказывает почет соседу и гостю.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "متفق عليه (البخاري 6018 · مسلم 47)",
            gradeEn = "Agreed Upon (Bukhari 6018 · Muslim 47)",
            benefitAr = "يجمع ثلاثة آداب عظيمة: حفظ اللسان، والإحسان للجار، وإكرام الضيف.",
            benefitEn = "Unites three noble manners: wise speech, kindness to neighbors, and hospitality.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.ADVANCED
        ),
        SahihHadithItem(
            id = "bukhari_6116",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6116,
            bookNumber = 78,
            bookTitleAr = "كتاب الأدب",
            titleAr = "وصية النبي ﷺ: لا تغضب",
            titleEn = "Do Not Become Angry",
            arabicText = "أَنَّ رَجُلًا قَالَ لِلنَّبِيِّ ﷺ: أَوْصِنِي، قَالَ: لا تَغْضَبْ، فَرَدَّدَ مِرَارًا، قَالَ: لا تَغْضَبْ",
            translationEn = "A man said to the Prophet (PBUH): 'Advise me!' He said: 'Do not become angry.' The man repeated his request several times, and he replied each time: 'Do not become angry.'",
            translationUz = "Bir kishi Nabiy ﷺ ga: 'Menga nasihat qiling', dedi. U zot: 'G'azablanma', dedilar.",
            translationRu = "Один человек попросил Пророка ﷺ: «Дай мне наставление». Он сказал: «Не гневайся».",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "صحيح البخاري (رقم 6116)",
            gradeEn = "Sahih al-Bukhari (#6116)",
            benefitAr = "كظم الغيظ وضبط النفس عند الغضب يحفظ الإنسان من الندم والقطيعة.",
            benefitEn = "Self-restraint during anger protects relationships and brings inner peace.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_6464",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6464,
            bookNumber = 81,
            bookTitleAr = "كتاب الرقاق",
            titleAr = "أحب الأعمال إلى الله أدومها",
            titleEn = "Most Beloved Deeds Are Consistent Ones",
            arabicText = "أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ تَعَالَى أَدْوَمُهَا وَإِنْ قَلَّ",
            translationEn = "The most beloved deeds to Allah are those done consistently, even if they are small.",
            translationUz = "Alloh taologa eng suyukli amal — oz bo'lsa ham davomli qilinadiganidir.",
            translationRu = "Самые любимые дела пред Аллахом — те, которые совершаются постоянно, даже если они малы.",
            narratorAr = "عائشة رضي الله عنها",
            narratorEn = "Aishah (RA)",
            gradeAr = "متفق عليه (البخاري 6464 · مسلم 783)",
            gradeEn = "Agreed Upon (Bukhari 6464 · Muslim 783)",
            benefitAr = "الاستمرار اللطيف على حفظ حديث أو قراءة صفحة يومياً يثمر خيراً عظيماً.",
            benefitEn = "Gentle daily consistency — even one Hadith a day — builds lasting mastery.",
            track = HadithMemorizationTrack.WORSHIP,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_6013",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 6013,
            bookNumber = 78,
            bookTitleAr = "كتاب الأدب",
            titleAr = "من لا يرحم لا يُرحم",
            titleEn = "Mercy Brings Allah's Mercy",
            arabicText = "مَنْ لا يَرْحَمُ لا يُرْحَمُ",
            translationEn = "He who does not show mercy will not be shown mercy.",
            translationUz = "Rahm qilmaganga rahm qilinmaydi.",
            translationRu = "Не будет помилован тот, кто сам не проявляет милосердия.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "متفق عليه (البخاري 5997 · مسلم 2318)",
            gradeEn = "Agreed Upon (Bukhari 5997 · Muslim 2318)",
            benefitAr = "الرحمة بالأهل والأطفال والناس والحيوان سبب لنيل رحمة الله.",
            benefitEn = "Compassion toward family and all creation invites the mercy of Allah.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "bukhari_69",
            collection = HadithCollection.BUKHARI,
            hadithNumber = 69,
            bookNumber = 3,
            bookTitleAr = "كتاب العلم",
            titleAr = "يسّروا ولا تعسّروا وبشّروا ولا تنفّروا",
            titleEn = "Make Things Easy & Give Glad Tidings",
            arabicText = "يَسِّرُوا وَلا تُعَسِّرُوا، وَبَشِّرُوا وَلا تُنَفِّرُوا",
            translationEn = "Make things easy and do not make them difficult; give glad tidings and do not drive people away.",
            translationUz = "Osonlashtiringlar, qiyinlashtirmanglar; xushxabar beringlar, bezdirmanglar.",
            translationRu = "Облегчайте, а не усложняйте; радуйте добрыми вестями, а не отталкивайте.",
            narratorAr = "أنس بن مالك رضي الله عنه",
            narratorEn = "Anas ibn Malik (RA)",
            gradeAr = "متفق عليه (البخاري 69 · مسلم 1734)",
            gradeEn = "Agreed Upon (Bukhari 69 · Muslim 1734)",
            benefitAr = "منهج النبي ﷺ في الدعوة والتعليم مبني على الرفق والتيسير والتبشير.",
            benefitEn = "The Prophetic methodology in teaching is built on gentleness and encouragement.",
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "muslim_223",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 223,
            bookNumber = 2,
            bookTitleAr = "كتاب الطهارة",
            titleAr = "الطهور شطر الإيمان",
            titleEn = "Purity Is Half of Faith",
            arabicText = "الطُّهُورُ شَطْرُ الإِيمَانِ، وَالحَمْدُ لِلَّهِ تَمْلأُ المِيزَانَ، وَسُبْحَانَ اللَّهِ وَالحَمْدُ لِلَّهِ تَمْلآنِ مَا بَيْنَ السَّمَاوَاتِ وَالأَرْضِ، وَالصَّلاةُ نُورٌ، وَالصَّدَقَةُ بُرْهَانٌ، وَالصَّبْرُ ضِيَاءٌ، وَالقُرْآنُ حُجَّةٌ لَكَ أَوْ عَلَيْكَ",
            translationEn = "Purity is half of faith. Alhamdulillah fills the scale, and SubhanAllah and Alhamdulillah fill what is between the heavens and the earth. Prayer is light, charity is proof, patience is illumination, and the Quran is a proof for or against you.",
            translationUz = "Poklik imonning yarmidir. Alhamdulillah tarozini to'ldiradi. Namoz nurdir, sadaqa hujjatdir, sabr ziyodir.",
            translationRu = "Очищение — половина веры. Слова «Альхамдулиллах» наполняют Весы. Молитва — свет, милостыня — довод, терпение — сияние.",
            narratorAr = "أبو مالك الأشعري رضي الله عنه",
            narratorEn = "Abu Malik al-Ash'ari (RA)",
            gradeAr = "صحيح مسلم (رقم 223)",
            gradeEn = "Sahih Muslim (#223)",
            benefitAr = "كنز عظيم يجمع فضائل الطهارة والذكر والصلاة والصدقة والصبر والقرآن.",
            benefitEn = "A luminous summary of purity, remembrance, prayer, charity, patience, and Quran.",
            track = HadithMemorizationTrack.WORSHIP,
            difficulty = HadithDifficulty.ADVANCED
        ),
        SahihHadithItem(
            id = "muslim_55",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 55,
            bookNumber = 1,
            bookTitleAr = "كتاب الإيمان",
            titleAr = "الدين النصيحة",
            titleEn = "The Religion Is Sincere Advice",
            arabicText = "الدِّينُ النَّصِيحَةُ، قُلْنَا: لِمَنْ؟ قَالَ: لِلَّهِ وَلِكِتَابِهِ وَلِرَسُولِهِ وَلأَئِمَّةِ المُسْلِمِينَ وَعَامَّتِهِمْ",
            translationEn = "The religion is sincerity (nasihah). We asked: 'To whom?' He said: 'To Allah, His Book, His Messenger, the leaders of the Muslims, and their common folk.'",
            translationUz = "Din — xolislik va nasihatdir: Allohga, Kitobiga, Rasuliga, musulmonlar rahbarlariga va ommasiga.",
            translationRu = "Религия — это искренность: по отношению к Аллаху, Его Книге, Его Посланнику, правителям и всем мусульманам.",
            narratorAr = "تميم الداري رضي الله عنه",
            narratorEn = "Tamim al-Dari (RA)",
            gradeAr = "صحيح مسلم (رقم 55)",
            gradeEn = "Sahih Muslim (#55)",
            benefitAr = "إرادة الخير والصدق والإخلاص في التعامل هي جوهر الدين كله.",
            benefitEn = "Sincerity and wishing well for others lie at the very heart of Islam.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "muslim_2699",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2699,
            bookNumber = 48,
            bookTitleAr = "كتاب الذكر والدعاء",
            titleAr = "من سلك طريقاً يلتمس فيه علماً",
            titleEn = "The Path of Knowledge Leads to Paradise",
            arabicText = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا، سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الجَنَّةِ",
            translationEn = "Whoever treads a path seeking knowledge, Allah will make easy for him a path to Paradise.",
            translationUz = "Kim ilm izlab bir yo'lga chiqsa, Alloh unga jannat yo'lini oson qiladi.",
            translationRu = "Тому, кто вступит на путь поиска знания, Аллах облегчит путь в Рай.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "صحيح مسلم (رقم 2699)",
            gradeEn = "Sahih Muslim (#2699)",
            benefitAr = "كل دقيقة تقضيها في حفظ القرآن والحديث تقرّبك بإذن الله من الجنة.",
            benefitEn = "Every moment spent learning Quran and Hadith is a step toward Paradise.",
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "muslim_2626",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2626,
            bookNumber = 45,
            bookTitleAr = "كتاب البر والصلة والآداب",
            titleAr = "لا تحقرن من المعروف شيئاً",
            titleEn = "Never Belittle Any Act of Kindness",
            arabicText = "لا تَحْقِرَنَّ مِنَ المَعْرُوفِ شَيْئًا، وَلَوْ أَنْ تَلْقَى أَخَاكَ بِوَجْهٍ طَلْقٍ",
            translationEn = "Do not belittle any good deed, even meeting your brother with a cheerful face.",
            translationUz = "Yaxshilikdan hech bir narsani kichik sanama, hatto birodaringga ochiq chehra bilan yo'liqish bo'lsa ham.",
            translationRu = "Ни в коем случае не пренебрегай ничем из добрых дел, даже если это будет лишь приветливое лицо при встрече с братом.",
            narratorAr = "أبو ذر الغفاري رضي الله عنه",
            narratorEn = "Abu Dharr al-Ghifari (RA)",
            gradeAr = "صحيح مسلم (رقم 2626)",
            gradeEn = "Sahih Muslim (#2626)",
            benefitAr = "البشاشة والابتسامة الصادقة في وجوه الناس من أجمل أبواب الخير.",
            benefitEn = "A warm smile and gentle demeanor carry real reward with Allah.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "muslim_2586",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2586,
            bookNumber = 45,
            bookTitleAr = "كتاب البر والصلة والآداب",
            titleAr = "مثل المؤمنين في توادهم وتراحمهم",
            titleEn = "Believers Are Like One Body",
            arabicText = "مَثَلُ المُؤْمِنِينَ فِي تَوَادِّهِمْ وَتَرَاحُمِهِمْ وَتَعَاطُفِهِمْ، مَثَلُ الجَسَدِ إِذَا اشْتَكَى مِنْهُ عُضْوٌ تَدَاعَى لَهُ سَائِرُ الجَسَدِ بِالسَّهَرِ وَالحُمَّى",
            translationEn = "The parable of the believers in their affection, mercy, and compassion for each other is that of a single body: when any limb aches, the whole body responds with sleeplessness and fever.",
            translationUz = "Mo'minlarning o'zaro mehr-muhabbat va rahm-shafqatdagi misoli bir tana kabidir.",
            translationRu = "Верующие в их взаимной любви, милосердии и сочувствии подобны единому телу.",
            narratorAr = "النعمان بن بشير رضي الله عنهما",
            narratorEn = "An-Nu'man ibn Bashir (RA)",
            gradeAr = "متفق عليه (مسلم 2586 · البخاري 6011)",
            gradeEn = "Agreed Upon (Muslim 2586 · Bukhari 6011)",
            benefitAr = "الأخوة الإيمانية والتعاطف بين المسلمين قوة ورحمة للأمة.",
            benefitEn = "Empathy and unity among believers form the heartbeat of the Ummah.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "muslim_91",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 91,
            bookNumber = 1,
            bookTitleAr = "كتاب الإيمان",
            titleAr = "إن الله جميل يحب الجمال",
            titleEn = "Allah Is Beautiful and Loves Beauty",
            arabicText = "إِنَّ اللَّهَ جَمِيلٌ يُحِبُّ الجَمَالَ، الكِبْرُ بَطَرُ الحَقِّ وَغَمْطُ النَّاسِ",
            translationEn = "Indeed, Allah is Beautiful and loves beauty. Arrogance is rejecting the truth and looking down upon people.",
            translationUz = "Albatta, Alloh go'zaldir va go'zallikni sevadi. Kibr — haqni inkor qilish va odamlarni kamsitishdir.",
            translationRu = "Поистине, Аллах прекрасен, и Он любит прекрасное. Высокомерие — это неприятие истины и пренебрежение к людям.",
            narratorAr = "عبد الله بن مسعود رضي الله عنه",
            narratorEn = "Abdullah ibn Mas'ud (RA)",
            gradeAr = "صحيح مسلم (رقم 91)",
            gradeEn = "Sahih Muslim (#91)",
            benefitAr = "التجمل وحسن المظهر محمود في الإسلام مع التواضع وقبول الحق.",
            benefitEn = "Grace and beauty are praiseworthy when paired with humility and truth.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "muslim_2564",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2564,
            bookNumber = 45,
            bookTitleAr = "كتاب البر والصلة والآداب",
            titleAr = "إن الله لا ينظر إلى صوركم",
            titleEn = "Allah Looks at Your Hearts and Deeds",
            arabicText = "إِنَّ اللَّهَ لا يَنْظُرُ إِلَى صُوَرِكُمْ وَأَمْوَالِكُمْ، وَلَكِنْ يَنْظُرُ إِلَى قُلُوبِكُمْ وَأَعْمَالِكُمْ",
            translationEn = "Verily, Allah does not look at your outward appearance or wealth, rather He looks at your hearts and your deeds.",
            translationUz = "Alloh sizlarning suratlaringiz va mollaringizga emas, balki qalblaringiz va amallaringizga qaraydi.",
            translationRu = "Поистине, Аллах не смотрит на вашу внешность и имущество, но смотрит на ваши сердца и дела.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "صحيح مسلم (رقم 2564)",
            gradeEn = "Sahih Muslim (#2564)",
            benefitAr = "إصلاح القلب وتزكيته هو ميزان القرب الحقيقي من الله تعالى.",
            benefitEn = "Purifying the heart and righteous action are the true measures of worth.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.EASY
        ),
        SahihHadithItem(
            id = "muslim_2999",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2999,
            bookNumber = 55,
            bookTitleAr = "كتاب الزهد والرقائق",
            titleAr = "عجباً لأمر المؤمن",
            titleEn = "Wondrous Is the Affair of the Believer",
            arabicText = "عَجَبًا لأَمْرِ المُؤْمِنِ، إِنَّ أَمْرَهُ كُلَّهُ خَيْرٌ، وَلَيْسَ ذَاكَ لأَحَدٍ إِلاَّ لِلْمُؤْمِنِ، إِنْ أَصَابَتْهُ سَرَّاءُ شَكَرَ فَكَانَ خَيْرًا لَهُ، وَإِنْ أَصَابَتْهُ ضَرَّاءُ صَبَرَ فَكَانَ خَيْرًا لَهُ",
            translationEn = "How wonderful is the affair of the believer, for all of his affairs are good: if ease befalls him he is grateful and that is good for him, and if hardship befalls him he is patient and that is good for him.",
            translationUz = "Mo'minning ishi ajoyib: unga yaxshilik yetsa shukr qiladi, qiyinchilik yetsa sabr qiladi — har ikkisi ham uning uchun xayrlidir.",
            translationRu = "Удивительно положение верующего: все его дела — благо; в радости он благодарит, а в испытании проявляет терпение.",
            narratorAr = "صهيب الرومي رضي الله عنه",
            narratorEn = "Suhayb ar-Rumi (RA)",
            gradeAr = "صحيح مسلم (رقم 2999)",
            gradeEn = "Sahih Muslim (#2999)",
            benefitAr = "الشكر في السراء والصبر في الضراء يجعلان حياة المؤمن كلها طمأنينة وأجراً.",
            benefitEn = "Gratitude in ease and patience in hardship turn every moment into blessing.",
            track = HadithMemorizationTrack.FAITH,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "muslim_2588",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2588,
            bookNumber = 45,
            bookTitleAr = "كتاب البر والصلة والآداب",
            titleAr = "ما نقصت صدقة من مال",
            titleEn = "Charity Never Decreases Wealth",
            arabicText = "مَا نَقَصَتْ صَدَقَةٌ مِنْ مَالٍ، وَمَا زَادَ اللَّهُ عَبْدًا بِعَفْوٍ إِلاَّ عِزًّا، وَمَا تَوَاضَعَ أَحَدٌ لِلَّهِ إِلاَّ رَفَعَهُ اللَّهُ",
            translationEn = "Charity does not decrease wealth, no one forgives except that Allah increases his honor, and no one humbles himself for the sake of Allah except that Allah raises his status.",
            translationUz = "Sadaqa molni kamaytirmaydi, kechirimlilik izzatni oshiradi, Alloh uchun kamtarlik qilganning darajasini Alloh ko'taradi.",
            translationRu = "Милостыня не уменьшает имущества, прощение лишь возвышает раба, а смиренного ради Аллаха Он непременно возвысит.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "صحيح مسلم (رقم 2588)",
            gradeEn = "Sahih Muslim (#2588)",
            benefitAr = "الإنفاق والعفو والتواضع ثلاث صفات ترفع قدر الإنسان في الدنيا والآخرة.",
            benefitEn = "Generosity, forgiveness, and humility elevate a believer in both worlds.",
            track = HadithMemorizationTrack.CHARACTER,
            difficulty = HadithDifficulty.MEDIUM
        ),
        SahihHadithItem(
            id = "muslim_2674",
            collection = HadithCollection.MUSLIM,
            hadithNumber = 2674,
            bookNumber = 47,
            bookTitleAr = "كتاب العلم",
            titleAr = "من دعا إلى هدى",
            titleEn = "Calling Others to Guidance",
            arabicText = "مَنْ دَعَا إِلَى هُدًى كَانَ لَهُ مِنَ الأَجْرِ مِثْلُ أُجُورِ مَنْ تَبِعَهُ، لا يَنْقُصُ ذَلِكَ مِنْ أُجُورِهِمْ شَيْئًا",
            translationEn = "Whoever calls others to guidance will have a reward equal to the rewards of all who follow it, without diminishing their rewards in the slightest.",
            translationUz = "Kim hidoyatga chaqirsa, unga ergashganlarning savobidek ajr beriladi va ularning savobidan hech narsa kamaymaydi.",
            translationRu = "Призвавший к прямому пути получит награду, равную награде всех последовавших за ним, не уменьшая их награды.",
            narratorAr = "أبو هريرة رضي الله عنه",
            narratorEn = "Abu Hurairah (RA)",
            gradeAr = "صحيح مسلم (رقم 2674)",
            gradeEn = "Sahih Muslim (#2674)",
            benefitAr = "نشر حديث صحيح أو فائدة نافعة يجلب لك أجوراً مستمرة بإذن الله.",
            benefitEn = "Sharing an authentic Hadith or gentle reminder multiplies ongoing reward.",
            track = HadithMemorizationTrack.KNOWLEDGE,
            difficulty = HadithDifficulty.MEDIUM
        )
    )

    fun offlineHadithsForCollection(collection: HadithCollection): List<SahihHadithItem> =
        curatedMemorizationHadiths.filter { it.collection == collection }

    fun splitIntoGentlePhrases(arabicText: String): List<String> {
        val raw = arabicText.trim()
        if (raw.isBlank()) return emptyList()
        val segments = raw.split(Regex("[،؛:.؟!]"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (segments.size >= 2) return segments
        // Fallback: chunk into calm 5-word phrases for easy memorization
        val words = raw.split(Regex("\\s+")).filter { it.isNotBlank() }
        return words.chunked(5).map { it.joinToString(" ") }
    }
}

object HadithMotivationEngine {

    private val ranks = listOf(
        HadithRankInfo("بذرة السُّنة", "Seed of Sunnah", "Sunnat niholi", "Росток Сунны", "🌱", 0, 3),
        HadithRankInfo("طالب الحديث اللطيف", "Seeker of Hadith", "Hadis tolibi", "Ищущий хадисы", "📖", 3, 7),
        HadithRankInfo("نور الصحيحين", "Light of Sahihain", "Sahihayn nuri", "Свет Сахихайн", "✨", 7, 14),
        HadithRankInfo("رفيق السُّنة النبوية", "Companion of Sunnah", "Sunnat hamrohi", "Спутник Сунны", "🌙", 14, 22),
        HadithRankInfo("نجم حُفّاظ الصحيحين", "Star of Sahihain", "Sahihayn hofizi", "Звезда хафизов", "👑", 22, 30)
    )

    private val gentleEncouragementsAr = listOf(
        "«نَضَّرَ اللَّهُ امْرَأً سَمِعَ مِنَّا حَدِيثًا فَحَفِظَهُ حَتَّى يُبَلِّغَهُ» — كل حديث تحفظه نورٌ في قلبك ✨",
        "أحبُّ الأعمال إلى الله أدومها وإن قلّ؛ حديثٌ واحد لطيف يومياً يصنع فرقاً عظيماً 🌿",
        "بارك الله في همّتك! القليل المستمر في حفظ كلام النبي ﷺ يملأ يومك بركة وسكينة 🤍",
        "ما أجمل أن يلهج لسانك بجوامع كلم النبي ﷺ! استمر بخطوات هادئة ومحبّبة 🌙",
        "هنيئاً لك هذه الخطوة المباركة؛ من سلك طريقاً يلتمس فيه علماً سهّل الله له طريقاً إلى الجنة ⭐"
    )

    private val gentleEncouragementsEn = listOf(
        "\"May Allah brighten the face of one who hears a Hadith from us and memorizes it\" — every Hadith illuminates your heart ✨",
        "The most beloved deeds to Allah are consistent ones, even if small — one gentle Hadith a day builds a garden of wisdom 🌿",
        "May Allah bless your effort! Calm daily repetition of Prophetic wisdom fills your day with serenity 🤍",
        "How beautiful it is to carry the concise gems of the Prophet ﷺ in your heart — keep going at your peaceful pace 🌙",
        "Whoever walks a path seeking knowledge, Allah makes easy for them a path to Paradise ⭐"
    )

    fun resolveRank(memorizedCount: Int): HadithRankInfo {
        return ranks.lastOrNull { memorizedCount >= it.minMemorized } ?: ranks.first()
    }

    fun encouragementFor(lang: AppLanguage, seed: Int): String {
        val idx = (if (seed < 0) -seed else seed) % gentleEncouragementsAr.size
        return when (lang) {
            AppLanguage.ARABIC -> gentleEncouragementsAr[idx]
            else -> gentleEncouragementsEn[idx]
        }
    }

    fun normalizeArabicWord(word: String): String {
        val sb = StringBuilder(word.length)
        for (ch in word) {
            when (ch) {
                in '\u064B'..'\u065F', '\u0670', '\u0640', in '\u06D6'..'\u06ED' -> continue // Tashkeel & Tatweel
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ى' -> sb.append('ي')
                'ة' -> sb.append('ه')
                'ؤ' -> sb.append('و')
                'ئ' -> sb.append('ي')
                else -> if (ch in '\u0621'..'\u064A' || ch.isLetterOrDigit()) {
                    sb.append(ch.lowercaseChar())
                }
            }
        }
        return sb.toString()
    }

    /**
     * Builds a gentle interactive fill-in-the-blank quiz for any Hadith.
     * Picks 3..4 meaningful content words and mixes in clean distractors.
     */
    fun buildClozeQuiz(arabicText: String): HadithClozeQuestion {
        val rawTokens = arabicText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawTokens.size <= 3) {
            val expected = rawTokens.lastOrNull().orEmpty()
            return HadithClozeQuestion(
                displayTokens = rawTokens,
                blankIndices = if (rawTokens.isNotEmpty()) listOf(rawTokens.lastIndex) else emptyList(),
                expectedWords = if (expected.isNotBlank()) listOf(expected) else emptyList(),
                optionBank = listOf(expected, "الإِيمَانِ", "الخَيْرِ", "الرَّحْمَنِ").filter { it.isNotBlank() }.distinct()
            )
        }
        val candidateIndices = rawTokens.indices.filter { idx ->
            val norm = normalizeArabicWord(rawTokens[idx])
            norm.length >= 3 && norm !in setOf("قال", "عن", "من", "الي", "علي", "في", "ان", "ما", "لا", "هو", "هي")
        }
        val targetCount = when {
            rawTokens.size <= 8 -> 2
            rawTokens.size <= 16 -> 3
            else -> 4
        }
        val chosen = mutableListOf<Int>()
        if (candidateIndices.isNotEmpty()) {
            val step = maxOf(1, candidateIndices.size / targetCount)
            var cursor = 0
            while (chosen.size < targetCount && cursor < candidateIndices.size) {
                chosen += candidateIndices[cursor]
                cursor += step
            }
        }
        val sortedBlanks = chosen.distinct().sorted()
        val expectedWords = sortedBlanks.map { rawTokens[it] }
        val genericDistractors = listOf("الصَّدَقَةُ", "العِلْمِ", "الرَّحْمَةِ", "الجَنَّةِ", "القُلُوبِ", "الإِحْسَانِ")
        val extras = genericDistractors.filter { d ->
            expectedWords.none { normalizeArabicWord(it) == normalizeArabicWord(d) }
        }.take(2)
        val bank = (expectedWords + extras).distinct().sortedBy { it.hashCode() }
        return HadithClozeQuestion(
            displayTokens = rawTokens,
            blankIndices = sortedBlanks,
            expectedWords = expectedWords,
            optionBank = bank
        )
    }

    /**
     * Gentle word-level speech recitation evaluation for Arabic Hadith memorization.
     */
    fun evaluateRecitation(expectedArabic: String, spokenArabic: String): HadithRecitationEvaluation {
        val expectedTokens = expectedArabic.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val spokenNorm = spokenArabic.trim()
            .split(Regex("\\s+"))
            .map { normalizeArabicWord(it) }
            .filter { it.isNotBlank() }

        if (expectedTokens.isEmpty()) {
            return HadithRecitationEvaluation(100, 0, 0, emptyList(), "أحسنت! 🌟", "Well done! 🌟", true)
        }

        val spokenPool = spokenNorm.toMutableList()
        val flags = expectedTokens.map { tok ->
            val norm = normalizeArabicWord(tok)
            if (norm.isEmpty()) {
                true
            } else {
                val exactIdx = spokenPool.indexOfFirst { it == norm || (norm.length >= 4 && it.contains(norm)) || (it.length >= 4 && norm.contains(it)) }
                if (exactIdx >= 0) {
                    spokenPool.removeAt(exactIdx)
                    true
                } else {
                    false
                }
            }
        }

        val matched = flags.count { it }
        val pct = ((matched.toFloat() / expectedTokens.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val (praiseAr, praiseEn) = when {
            pct >= 90 -> "ما شاء الله! حفظٌ متقن ولسانٌ عاطر بالسُّنة 🌟" to "MashaAllah! Masterful, fluent Hadith recitation 🌟"
            pct >= 75 -> "أحسنت جداً! حفظ جميل ومثبّت — بقي القليل للإتقان الكامل ✨" to "Wonderful job! Very strong recall — almost 100% ✨"
            pct >= 50 -> "بداية رائعة ولطيفة 🌿 كرّر الكلمات الملوّنة بالذهبي وستتقنه سريعاً بإذن الله" to "Lovely progress 🌿 Repeat the highlighted phrases and you'll master it soon!"
            else -> "لا بأس أبداً 🤍 استمع للحديث وكرّره بهدوء ٣ مرات ثم جرّب التسميع مجدداً" to "Take it gently 🤍 Listen and repeat calmly 3 times, then try again!"
        }
        return HadithRecitationEvaluation(
            accuracyPercent = pct,
            matchedWords = matched,
            totalWords = expectedTokens.size,
            wordMatchedFlags = flags,
            praiseAr = praiseAr,
            praiseEn = praiseEn,
            isPassed = pct >= 75
        )
    }
}
