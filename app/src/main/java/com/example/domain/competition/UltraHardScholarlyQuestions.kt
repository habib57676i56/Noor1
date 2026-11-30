package com.example.domain.competition

/**
 * 50 Ultra-Hard Scholar-Level Questions (صعب جداً — مستوى كبار الحفاظ والعلماء):
 * - 32 Deep Sahih al-Bukhari & Sahih Muslim Hadith questions (exact narrators, Bukhari vs Muslim uniques,
 *   book structure, wording precision, subtle chains, and traps distinguishing Sahihain from Sunan).
 * - 18 Ultra-Hard Quran/Mutashabihat/Qira'at, Comparative Fiqh/Mirath, and Seerah/Sahabah questions.
 *
 * Note: Options are automatically shuffled with balanced slot distribution on every single attempt
 * by [GrandCompetitionEngine.buildQuestionSet], so correct answers NEVER stay locked in Row 1.
 */
object UltraHardScholarlyQuestions {

    val sahihainUltraHardQuestions: List<GrandCompetitionQuestion> = listOf(
        GrandCompetitionQuestion(
            id = "sh_u01",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «الدِّينُ النَّصِيحَةُ» قلنا: لمن؟ قال: «لله ولكتابه ولرسوله ولأئمة المسلمين وعامتهم» — من الصحابي راويه، وأين أُخرج في الصحيحين؟",
            questionEn = "Who narrated 'Religion is sincerity (An-Nasihah)' and where is it recorded in the Sahihain?",
            optionsAr = listOf(
                "أبو هريرة رضي الله عنه · متفق عليه (البخاري ومسلم)",
                "تميم بن أوس الداري رضي الله عنه · انفرد به الإمام مسلم دون البخاري",
                "عبد الله بن عمر رضي الله عنهما · انفرد به الإمام البخاري دون مسلم",
                "أنس بن مالك رضي الله عنه · متفق عليه (البخاري ومسلم)"
            ),
            optionsEn = listOf(
                "Abu Hurayrah (RA) · Agreed upon (Bukhari & Muslim)",
                "Tamim ad-Dari (RA) · Uniquely in Sahih Muslim (not in Bukhari)",
                "Ibn Umar (RA) · Uniquely in Sahih al-Bukhari",
                "Anas ibn Malik (RA) · Agreed upon"
            ),
            correctIndex = 1,
            explanationAr = "رواه تميم الداري رضي الله عنه وأخرجه الإمام مسلم في كتاب الإيمان (رقم ٥٥)، ولم يخرجه البخاري مسنداً بل علّقه في ترجمة باب بصيغة التمريض (ويُذكر عن تميم).",
            explanationEn = "Narrated by Tamim ad-Dari (RA) and uniquely recorded with a full chain in Sahih Muslim (#55); Al-Bukhari only mentioned it as a chapter note.",
            referenceAr = "صحيح مسلم (٥٥) · كتاب الإيمان"
        ),
        GrandCompetitionQuestion(
            id = "sh_u02",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "كم عدد الأحاديث المسندة في أول كتاب من صحيح البخاري (كتاب بدء الوحي) بالضبط؟",
            questionEn = "How many numbered Hadiths are contained in the opening book of Sahih al-Bukhari (Kitab Bad' al-Wahy)?",
            optionsAr = listOf("١٠ أحاديث", "١٢ حديثاً", "٧ أحاديث فقط", "٥ أحاديث فقط"),
            optionsEn = listOf("10 Hadiths", "12 Hadiths", "Exactly 7 Hadiths", "5 Hadiths"),
            correctIndex = 2,
            explanationAr = "يحتوي (كتاب بدء الوحي) في صحيح البخاري على ٧ أحاديث فقط (من رقم ١ «إنما الأعمال بالنيات» حتى رقم ٧ قصة أبي سفيان مع هرقل)، ويبدأ كتاب الإيمان بالحديث رقم ٨ «بني الإسلام على خمس».",
            explanationEn = "Kitab Bad' al-Wahy in Sahih al-Bukhari consists of exactly 7 Hadiths (#1 to #7, ending with Abu Sufyan's dialogue with Heraclius).",
            referenceAr = "صحيح البخاري · كتاب بدء الوحي (١–٧)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u03",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «عَجَباً لأمرِ المؤمنِ إنَّ أمرَهُ كُلَّهُ خَيْرٌ، وليسَ ذاكَ لأحدٍ إلا للمؤمنِ...» — من راويه من الصحابة وأين ورد في الصحيحين؟",
            questionEn = "Who narrated 'How wondrous is the affair of the believer, for all of his affairs are good' and where is it in the Sahihain?",
            optionsAr = listOf(
                "أبو هريرة رضي الله عنه · متفق عليه",
                "أبو سعيد الخدري رضي الله عنه · في صحيح البخاري فقط",
                "صهيب بن سنان الرومي رضي الله عنه · انفرد به مسلم دون البخاري",
                "جابر بن عبد الله رضي الله عنهما · متفق عليه"
            ),
            optionsEn = listOf(
                "Abu Hurayrah (RA) · Agreed upon",
                "Abu Sa'id al-Khudri (RA) · Bukhari only",
                "Suhayb ar-Rumi (RA) · Uniquely in Sahih Muslim",
                "Jabir ibn Abdullah (RA) · Agreed upon"
            ),
            correctIndex = 2,
            explanationAr = "رواه صهيب الرومي رضي الله عنه وأخرجه الإمام مسلم في كتاب الزهد والرقائق (رقم ٢٩٩٩)، وهو من أفراد مسلم لم يخرجه البخاري.",
            explanationEn = "Narrated by Suhayb ibn Sinan ar-Rumi (RA) and uniquely recorded in Sahih Muslim (#2999).",
            referenceAr = "صحيح مسلم (٢٩٩٩) · كتاب الزهد والرقائق"
        ),
        GrandCompetitionQuestion(
            id = "sh_u04",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث جبريل الطويل في تعريف الإسلام والإيمان والإحسان وعلامات الساعة: من الصحابي الذي أخرج الإمام مسلم الحديث من طريقه في أول كتاب الإيمان، ومن الذي أخرجه البخاري من طريقه؟",
            questionEn = "For the famous Hadith of Jibril, which Companion's narration did Muslim open Kitab al-Iman with vs Al-Bukhari's narration?",
            optionsAr = listOf(
                "مسلم من طريق أبي هريرة، والبخاري من طريق عمر بن الخطاب",
                "كلاهما أخرجه من طريق عمر بن الخطاب فقط",
                "كلاهما أخرجه من طريق عبد الله بن عباس فقط",
                "مسلم من طريق عمر بن الخطاب (برواية ابنه ابن عمر)، والبخاري من طريق أبي هريرة"
            ),
            optionsEn = listOf(
                "Muslim via Abu Hurayrah; Bukhari via Umar ibn al-Khattab",
                "Both via Umar ibn al-Khattab only",
                "Both via Ibn Abbas only",
                "Muslim via Umar ibn al-Khattab (from Ibn Umar); Bukhari via Abu Hurayrah"
            ),
            correctIndex = 3,
            explanationAr = "افتتح مسلم كتاب الإيمان بحديث عمر بن الخطاب (رقم ٨) برواية يحيى بن يعمر عن ابن عمر عن أبيه عمر، بينما أخرجه البخاري في كتاب الإيمان (رقم ٥٠) من طريق أبي هريرة رضي الله عنه.",
            explanationEn = "Muslim opened Kitab al-Iman with Umar's narration (#8), while Al-Bukhari recorded the Hadith of Jibril via Abu Hurayrah (#50).",
            referenceAr = "صحيح مسلم (٨) وصحيح البخاري (٥٠)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u05",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "أيّ من الأحاديث المشهورة الآتية (ليس) موجوداً في صحيح البخاري ولا في صحيح مسلم إطلاقاً؟",
            questionEn = "Which of the following famous Hadiths is NOT found in EITHER Sahih al-Bukhari OR Sahih Muslim?",
            optionsAr = listOf(
                "حديث «المؤمن القوي خير وأحب إلى الله من المؤمن الضعيف»",
                "حديث «لو أنكم تتوكلون على الله حق توكله لرزقكم كما يرزق الطير»",
                "حديث «إن الله كتب الإحسان على كل شيء»",
                "حديث «ثلاث من كن فيه وجد حلاوة الإيمان»"
            ),
            optionsEn = listOf(
                "'The strong believer is better and more beloved to Allah...'",
                "'If you truly relied upon Allah, He would provide for you like the birds'",
                "'Allah has prescribed excellence (Ihsan) in all things'",
                "'Whoever possesses three qualities will taste the sweetness of faith'"
            ),
            correctIndex = 1,
            explanationAr = "حديث التوكل «لو أنكم تتوكلون على الله حق توكله...» رواه عمر بن الخطاب وأخرجه الترمذي (٢٣٤٤) وابن ماجه وأحمد، وليس في الصحيحين؛ أما البقية ففي مسلم أو متفق عليها.",
            explanationEn = "The Hadith of Tawakkul (like birds) is in Tirmidhi (#2344), Ibn Majah, and Ahmad—not in Bukhari or Muslim.",
            referenceAr = "سنن الترمذي (٢٣٤٤) · المقارنة بالصحيحين"
        ),
        GrandCompetitionQuestion(
            id = "sh_u06",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «لا يَدْخُلُ الْجَنَّةَ مَنْ كَانَ فِي قَلْبِهِ مِثْقَالُ ذَرَّةٍ مِنْ كِبْرٍ» وقوله ﷺ: «الْكِبْرُ بَطَرُ الْحَقِّ وَغَمْطُ النَّاسِ» — من راويه وأين ورد؟",
            questionEn = "Who narrated 'None shall enter Paradise with an atom's weight of arrogance' and where is it recorded?",
            optionsAr = listOf(
                "عبد الله بن مسعود رضي الله عنه · في صحيح مسلم",
                "أبو هريرة رضي الله عنه · في صحيح البخاري فقط",
                "أنس بن مالك رضي الله عنه · متفق عليه",
                "معاذ بن جبل رضي الله عنه · في صحيح البخاري"
            ),
            optionsEn = listOf(
                "Abdullah ibn Mas'ud (RA) · Sahih Muslim",
                "Abu Hurayrah (RA) · Bukhari only",
                "Anas ibn Malik (RA) · Agreed upon",
                "Mu'adh ibn Jabal (RA) · Bukhari only"
            ),
            correctIndex = 0,
            explanationAr = "رواه عبد الله بن مسعود رضي الله عنه وأخرجه الإمام مسلم في كتاب الإيمان (رقم ٩١)، ولم يخرجه البخاري.",
            explanationEn = "Narrated by Abdullah ibn Mas'ud (RA) and recorded uniquely in Sahih Muslim (#91).",
            referenceAr = "صحيح مسلم (٩١) · كتاب الإيمان"
        ),
        GrandCompetitionQuestion(
            id = "sh_u07",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: من الصحابي الجليل راوي حديث «مَن يُرِدِ اللهُ به خيراً يُفَقِّهْهُ في الدِّينِ»؟",
            questionEn = "In the Sahihain, which Companion narrated 'Whomever Allah wills good for, He grants him deep understanding of the religion'?",
            optionsAr = listOf(
                "عبد الله بن عباس رضي الله عنهما",
                "أبو هريرة رضي الله عنه",
                "معاوية بن أبي سفيان رضي الله عنهما",
                "أبو موسى الأشعري رضي الله عنه"
            ),
            optionsEn = listOf(
                "Abdullah ibn Abbas (RA)",
                "Abu Hurayrah (RA)",
                "Mu'awiyah ibn Abi Sufyan (RA)",
                "Abu Musa al-Ash'ari (RA)"
            ),
            correctIndex = 2,
            explanationAr = "رواه معاوية بن أبي سفيان رضي الله عنهما خطيباً على المنبر، وأخرجه البخاري (٧١) ومسلم (١٠٣٧) متفقاً عليه.",
            explanationEn = "Narrated by Mu'awiyah ibn Abi Sufyan (RA) in a sermon; agreed upon in Bukhari (#71) and Muslim (#1037).",
            referenceAr = "صحيح البخاري (٧١) وصحيح مسلم (١٠٣٧)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u08",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «مَن غَشَّنَا فَلَيْسَ مِنَّا» (أو «من غش فليس مني») الذي قاله النبي ﷺ حين أدخل يده في صُبرة طعام فوجد بللاً — أين ورد في الصحيحين ومن راويه؟",
            questionEn = "Where is the Hadith 'Whoever cheats is not one of us' (the damp heap of grain) recorded in the Sahihain, and who narrated it?",
            optionsAr = listOf(
                "متفق عليه عن عبد الله بن عمر رضي الله عنهما",
                "انفرد به الإمام البخاري عن حكيم بن حزام رضي الله عنه",
                "ليس في الصحيحين بل في سنن أبي داود فقط",
                "انفرد به الإمام مسلم عن أبي هريرة رضي الله عنه"
            ),
            optionsEn = listOf(
                "Agreed upon via Ibn Umar (RA)",
                "Uniquely in Bukhari via Hakim ibn Hizam (RA)",
                "Not in the Sahihain (only Sunan Abi Dawud)",
                "Uniquely in Sahih Muslim via Abu Hurayrah (RA)"
            ),
            correctIndex = 3,
            explanationAr = "رواه أبو هريرة رضي الله عنه وأخرجه الإمام مسلم في كتاب الإيمان (رقم ١٠١ و١٠٢)، ولم يخرجه البخاري.",
            explanationEn = "Narrated by Abu Hurayrah (RA) and uniquely recorded in Sahih Muslim (#101–102).",
            referenceAr = "صحيح مسلم (١٠١–١٠٢) · كتاب الإيمان"
        ),
        GrandCompetitionQuestion(
            id = "sh_u09",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في حديث «الإيمانُ بضعٌ وسبعون — أو بضعٌ وستون — شعبةً...» في الصحيحين: كيف جاء اللفظ في صحيح البخاري مقارنة بصحيح مسلم؟",
            questionEn = "In the Hadith of the Branches of Faith, how does the wording differ between Sahih al-Bukhari and Sahih Muslim?",
            optionsAr = listOf(
                "البخاري ذكر «بضع وستون شعبة» فقط دون الشك، ومسلم ذكر الشك «بضع وسبعون أو بضع وستون» وذكر أعلاها وأدناها",
                "مسلم ذكر «بضع وستون» فقط، والبخاري ذكر «بضع وثمانون»",
                "كلاهما ذكر «سبعون شعبة بالضبط» بدون كلمة بضع",
                "البخاري ذكر أعلاها وأدناها، ومسلم اختصره في الحياء فقط"
            ),
            optionsEn = listOf(
                "Bukhari states 'sixty-odd' without doubt; Muslim mentions 'seventy-odd or sixty-odd' along with the highest and lowest branches",
                "Muslim states 'sixty-odd' only; Bukhari states 'eighty-odd'",
                "Both state 'exactly seventy' without 'odd'",
                "Bukhari lists the highest/lowest while Muslim shortens it"
            ),
            correctIndex = 0,
            explanationAr = "في صحيح البخاري (رقم ٩): «الإيمان بضع وستون شعبة، والحياء شعبة من الإيمان»، بينما في صحيح مسلم (رقم ٣٥): «الإيمان بضع وسبعون أو بضع وستون شعبة، فأفضلها قول لا إله إلا الله، وأدناها إماطة الأذى عن الطريق، والحياء شعبة من الإيمان».",
            explanationEn = "Bukhari (#9) narrates 'sixty-odd branches and modesty is a branch of faith'; Muslim (#35) records 'seventy-odd or sixty-odd' with the highest (La ilaha illa Allah) and lowest (removing harm).",
            referenceAr = "صحيح البخاري (٩) وصحيح مسلم (٣٥)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u10",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «لا تُطْرُونِي كَمَا أَطْرَتِ النَّصَارَى ابْنَ مَرْيَمَ، فَإِنَّمَا أَنَا عَبْدُهُ، فَقُولُوا: عَبْدُ اللَّهِ وَرَسُولُهُ» — من راويه وأين ورد في الصحيحين؟",
            questionEn = "Who narrated 'Do not exaggerate in praising me as the Christians praised the son of Mary' and where is it in the Sahihain?",
            optionsAr = listOf(
                "أبو بكر الصديق رضي الله عنه · متفق عليه",
                "عمر بن الخطاب رضي الله عنه · انفرد به الإمام البخاري دون مسلم",
                "علي بن أبي طالب رضي الله عنه · انفرد به مسلم دون البخاري",
                "عبد الله بن عباس رضي الله عنهما · متفق عليه"
            ),
            optionsEn = listOf(
                "Abu Bakr as-Siddiq (RA) · Agreed upon",
                "Umar ibn al-Khattab (RA) · Uniquely in Sahih al-Bukhari (not in Muslim)",
                "Ali ibn Abi Talib (RA) · Uniquely in Sahih Muslim",
                "Ibn Abbas (RA) · Agreed upon"
            ),
            correctIndex = 1,
            explanationAr = "رواه عمر بن الخطاب رضي الله عنه على المنبر، وانفرد به الإمام البخاري في كتاب أحاديث الأنبياء (رقم ٣٤٤٥) ولم يخرجه مسلم.",
            explanationEn = "Narrated by Umar ibn al-Khattab (RA) and uniquely recorded in Sahih al-Bukhari (#3445).",
            referenceAr = "صحيح البخاري (٣٤٤٥) · كتاب أحاديث الأنبياء"
        ),
        GrandCompetitionQuestion(
            id = "sh_u11",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين قصة الثلاثة الذين آواهم المبيت إلى غار فانطبقت عليهم صخرة فتوسلوا بصالح أعمالهم — من الصحابي راوي هذه القصة؟",
            questionEn = "Which Companion narrated the agreed-upon Hadith of the three men trapped in a cave by a boulder?",
            optionsAr = listOf(
                "أبو هريرة رضي الله عنه",
                "أبو سعيد الخدري رضي الله عنه",
                "عبد الله بن عمر رضي الله عنهما",
                "أنس بن مالك رضي الله عنه"
            ),
            optionsEn = listOf(
                "Abu Hurayrah (RA)",
                "Abu Sa'id al-Khudri (RA)",
                "Abdullah ibn Umar (RA)",
                "Anas ibn Malik (RA)"
            ),
            correctIndex = 2,
            explanationAr = "رواها عبد الله بن عمر بن الخطاب رضي الله عنهما وأخرجها البخاري (٢٢٧٢ و٣٤٦٥) ومسلم (٢٧٤٣) متفقاً عليها.",
            explanationEn = "Narrated by Abdullah ibn Umar (RA); agreed upon in Bukhari (#2272) and Muslim (#2743).",
            referenceAr = "صحيح البخاري (٢٢٧٢) وصحيح مسلم (٢٧٤٣)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u12",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين قصة الرجل الذي قتل تسعةً وتسعين نفساً ثم أكمل به المائة وتاب إلى الله — من الصحابي راوي هذا الحديث؟",
            questionEn = "Which Companion narrated the agreed-upon Hadith of the man who killed 99 souls and repented?",
            optionsAr = listOf(
                "أبو سعيد الخدري رضي الله عنه",
                "أبو هريرة رضي الله عنه",
                "عبد الله بن مسعود رضي الله عنه",
                "حذيفة بن اليمان رضي الله عنه"
            ),
            optionsEn = listOf(
                "Abu Sa'id al-Khudri (RA)",
                "Abu Hurayrah (RA)",
                "Abdullah ibn Mas'ud (RA)",
                "Hudhayfah ibn al-Yaman (RA)"
            ),
            correctIndex = 0,
            explanationAr = "رواه أبو سعيد الخدري (سعد بن مالك بن سنان) رضي الله عنه، وأخرجه البخاري (٣٤٧٠) ومسلم (٢٧٦٦) متفقاً عليه.",
            explanationEn = "Narrated by Abu Sa'id al-Khudri (RA); agreed upon in Bukhari (#3470) and Muslim (#2766).",
            referenceAr = "صحيح البخاري (٣٤٧٠) وصحيح مسلم (٢٧٦٦)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u13",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: من الصحابي الذي روى حديث «إِنَّ اللَّهَ لَا يَقْبِضُ الْعِلْمَ انْتِزَاعًا يَنْتَزِعُهُ مِنَ الْعِبَادِ، وَلَكِنْ يَقْبِضُ الْعِلْمَ بِقَبْضِ الْعُلَمَاءِ»؟",
            questionEn = "Which Companion narrated the agreed-upon Hadith 'Allah does not take away knowledge by snatching it from servants, but by taking the scholars'?",
            optionsAr = listOf(
                "أبو الدرداء رضي الله عنه",
                "عبد الله بن مسعود رضي الله عنه",
                "زيد بن ثابت رضي الله عنه",
                "عبد الله بن عمرو بن العاص رضي الله عنهما"
            ),
            optionsEn = listOf(
                "Abu ad-Darda (RA)",
                "Abdullah ibn Mas'ud (RA)",
                "Zayd ibn Thabit (RA)",
                "Abdullah ibn Amr ibn al-As (RA)"
            ),
            correctIndex = 3,
            explanationAr = "رواه عبد الله بن عمرو بن العاص رضي الله عنهما، وأخرجه البخاري في كتاب العلم (رقم ١٠٠) ومسلم في كتاب العلم (رقم ٢٦٧٣).",
            explanationEn = "Narrated by Abdullah ibn Amr ibn al-As (RA); agreed upon in Bukhari (#100) and Muslim (#2673).",
            referenceAr = "صحيح البخاري (١٠٠) وصحيح مسلم (٢٦٧٣)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u14",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما الفرق الدقيق بين شرط الإمام البخاري وشرط الإمام مسلم في قبول (الحديث المُعنعَن) من غير المدلِّس؟",
            questionEn = "What is the exact methodological difference between Imam al-Bukhari and Imam Muslim regarding 'Mu'an'an' narrations (from non-Mudallis narrators)?",
            optionsAr = listOf(
                "البخاري يشترط ثبوت اللُّقيا (اللقاء) ولو مرة بين الراوي وشيخه، بينما يكتفي مسلم بإمكانية اللقاء مع المعاصرة",
                "مسلم يشترط طول الصحبة (٥ سنوات)، بينما يكتفي البخاري بالمعاصرة",
                "البخاري يرفض المعنعن مطلقاً، ومسلم يقبله حتى من المدلِّس",
                "لا يوجد أي فرق بين شرطيهما في المعنعن إطلاقاً"
            ),
            optionsEn = listOf(
                "Al-Bukhari requires proven meeting (Thubut al-Luqya) at least once; Muslim suffices with contemporaneity and possibility of meeting",
                "Muslim requires 5 years of companionship; Bukhari suffices with contemporaneity",
                "Al-Bukhari rejects all Mu'an'an chains; Muslim accepts even Mudallis chains",
                "There is no methodological difference between them"
            ),
            correctIndex = 0,
            explanationAr = "من أعظم أسباب تقديم صحيح البخاري على صحيح مسلم تشدُّد البخاري (وشيخه علي بن المديني) في اشتراط ثبوت اللقيا بين الراويين في الإسناد المعنعن ولو مرة واحدة، بينما اكتفى مسلم بالمعاصرة وإمكان اللقاء مع السلامة من التدليس.",
            explanationEn = "Al-Bukhari (following Ali ibn al-Madini) required proven meeting between narrator and teacher, whereas Muslim defended contemporaneity with possibility of meeting in his famous Muqaddimah.",
            referenceAr = "مقدمة صحيح مسلم ومقدمة فتح الباري (هدي الساري)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u15",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في صحيح البخاري (٣٤٦٤) وصحيح مسلم (٢٩٦٤) قصة الثلاثة من بني إسرائيل (الأبرص والأقرع والأعمى) الذين ابتلاهم الله بملَك — من راوي هذا الحديث؟",
            questionEn = "Who narrated the agreed-upon Hadith of the three men from Bani Isra'il (the leper, the bald man, and the blind man)?",
            optionsAr = listOf(
                "عبد الله بن عباس رضي الله عنهما",
                "أبو هريرة رضي الله عنه",
                "أبو سعيد الخدري رضي الله عنه",
                "عمران بن حصين رضي الله عنه"
            ),
            optionsEn = listOf(
                "Ibn Abbas (RA)",
                "Abu Hurayrah (RA)",
                "Abu Sa'id al-Khudri (RA)",
                "Imran ibn Husayn (RA)"
            ),
            correctIndex = 1,
            explanationAr = "رواه أبو هريرة رضي الله عنه، وأخرجه البخاري (٣٤٦٤) ومسلم (٢٩٦٤) متفقاً عليه.",
            explanationEn = "Narrated by Abu Hurayrah (RA); agreed upon in Bukhari (#3464) and Muslim (#2964).",
            referenceAr = "صحيح البخاري (٣٤٦٤) وصحيح مسلم (٢٩٦٤)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u16",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «إنَّ اللهَ كَتَبَ الإحسانَ على كُلِّ شَيءٍ، فإذا قَتَلْتُمْ فأحْسِنُوا القِتْلَةَ، وإذا ذَبَحْتُمْ فأحْسِنُوا الذَّبْحَ» — من الصحابي راويه وأين ورد؟",
            questionEn = "Who narrated 'Allah has prescribed excellence (Ihsan) in everything' and where is it recorded?",
            optionsAr = listOf(
                "أبو هريرة رضي الله عنه · متفق عليه",
                "عبد الله بن عمر رضي الله عنهما · في صحيح البخاري فقط",
                "شداد بن أوس رضي الله عنه · في صحيح مسلم دون البخاري",
                "أبو ذر الغفاري رضي الله عنه · متفق عليه"
            ),
            optionsEn = listOf(
                "Abu Hurayrah (RA) · Agreed upon",
                "Ibn Umar (RA) · Bukhari only",
                "Shaddad ibn Aws (RA) · Uniquely in Sahih Muslim",
                "Abu Dharr al-Ghifari (RA) · Agreed upon"
            ),
            correctIndex = 2,
            explanationAr = "رواه الصحابي الجليل شداد بن أوس رضي الله عنه، وأخرجه الإمام مسلم في كتاب الصيد والذبائح (رقم ١٩٥٥) ولم يخرجه البخاري.",
            explanationEn = "Narrated by Shaddad ibn Aws (RA) and uniquely recorded in Sahih Muslim (#1955).",
            referenceAr = "صحيح مسلم (١٩٥٥) · كتاب الصيد والذبائح"
        ),
        GrandCompetitionQuestion(
            id = "sh_u17",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما أول حديث مرفوع افتتح به الإمام مسلم كتاب الإيمان (بعد المقدمة) في صحيحه، وما آخر حديث ختم به صحيح مسلم كله؟",
            questionEn = "Which Hadith opens Kitab al-Iman in Sahih Muslim, and which Hadith concludes the entire Sahih Muslim?",
            optionsAr = listOf(
                "أوله: «إنما الأعمال بالنيات»، وآخره: «كلمتان خفيفتان على اللسان»",
                "أوله: «بني الإسلام على خمس»، وآخره: «الدين النصيحة»",
                "أوله: «الوضوء شطر الإيمان»، وآخره: «سبعة يظلهم الله في ظله»",
                "أوله: حديث جبريل (عن عمر بن الخطاب)، وآخره: حديث في كتاب التفسير (تفسير قوله تعالى: هذان خصمان اختصموا في ربهم)"
            ),
            optionsEn = listOf(
                "First: 'Actions are by intentions'; Last: 'Two words light on the tongue'",
                "First: 'Islam is built on five'; Last: 'Religion is sincerity'",
                "First: 'Purity is half of faith'; Last: 'The Seven shaded by Allah'",
                "First: Hadith of Jibril (via Umar); Last: Kitab at-Tafsir (explaining Al-Hajj 22:19)"
            ),
            correctIndex = 3,
            explanationAr = "افتتح مسلم كتاب الإيمان بحديث عمر بن الخطاب (حديث جبريل رقم ٨)، وختم كتابه الصحيح بكتاب التفسير وآخره حديث أبي ذر في تفسير ﴿هَٰذَانِ خَصْمَانِ اخْتَصَمُوا فِي رَبِّهِمْ﴾ (رقم ٣٠٣٣).",
            explanationEn = "Muslim opened Kitab al-Iman with the Hadith of Jibril (#8) and concluded Sahih Muslim with Kitab at-Tafsir (#3033).",
            referenceAr = "صحيح مسلم (٨) و(٣٠٣٣)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u18",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين حديث «إنما أهلك الذين قبلكم أنهم كانوا إذا سرق فيهم الشريف تركوه وإذا سرق فيهم الضعيف أقاموا عليه الحد» — من الصحابي الذي تشفّع للمرأة المخزومية، ومن راوية الحديث؟",
            questionEn = "In the agreed-upon Hadith of the Makhzumi woman who stole, who interceded for her and who narrated the Hadith?",
            optionsAr = listOf(
                "تشفع لها أسامة بن زيد رضي الله عنهما، وروت الحديث عائشة رضي الله عنها",
                "تشفع لها خالد بن الوليد، ورواه أبو هريرة رضي الله عنه",
                "تشفع لها العباس بن عبد المطلب، ورواه ابن عباس رضي الله عنهما",
                "تشفع لها بلال بن رباح، ورواه عمر بن الخطاب رضي الله عنه"
            ),
            optionsEn = listOf(
                "Usamah ibn Zayd (RA) interceded; Aishah (RA) narrated it",
                "Khalid ibn al-Walid interceded; Abu Hurayrah narrated it",
                "Al-Abbas interceded; Ibn Abbas narrated it",
                "Bilal interceded; Umar ibn al-Khattab narrated it"
            ),
            correctIndex = 0,
            explanationAr = "كلّمت قريش أسامة بن زيد حبّ رسول الله ﷺ فشفع فيها فغضب النبي ﷺ وقال: «أتشفع في حدّ من حدود الله؟»، وروت القصة أم المؤمنين عائشة رضي الله عنها في البخاري (٣٤٧٥) ومسلم (١٦٨٨).",
            explanationEn = "Quraysh asked Usamah ibn Zayd (RA) to intercede, and Aishah (RA) narrated the event in Bukhari (#3475) and Muslim (#1688).",
            referenceAr = "صحيح البخاري (٣٤٧٥) وصحيح مسلم (١٦٨٨)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u19",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "أيّ حديث من الأحاديث القدسية التالية انفرد به الإمام مسلم في صحيحه ولم يخرجه الإمام البخاري؟",
            questionEn = "Which of the following famous Hadith Qudsi narrations is UNIQUELY in Sahih Muslim and NOT in Sahih al-Bukhari?",
            optionsAr = listOf(
                "حديث «من عادى لي ولياً فقد آذنته بالحرب»",
                "حديث «يا عبادي إني حرمت الظلم على نفسي وجعلته بينكم محرماً فلا تظالموا»",
                "حديث «أنا عند ظن عبدي بي وأنا معه إذا ذكرني»",
                "حديث «كل عمل ابن آدم له إلا الصوم فإنه لي وأنا أجزي به»"
            ),
            optionsEn = listOf(
                "'Whoever shows enmity to a Wali of Mine, I declare war against him'",
                "'O My servants, I have forbidden oppression for Myself and made it forbidden among you'",
                "'I am as My servant thinks of Me'",
                "'Every deed of the son of Adam is for him except fasting'"
            ),
            correctIndex = 1,
            explanationAr = "الحديث القدسي العظيم «يا عبادي إني حرمت الظلم على نفسي...» رواه أبو ذر الغفاري وأخرجه مسلم (٢٥٧٧) دون البخاري؛ بينما حديث الولي انفرد به البخاري (٦٥٠٢)، والآخران متفق عليهما.",
            explanationEn = "Abu Dharr's Hadith Qudsi on oppression (#2577) is uniquely in Sahih Muslim, whereas the Hadith of the Wali (#6502) is uniquely in Bukhari.",
            referenceAr = "صحيح مسلم (٢٥٧٧) · كتاب البر والصلة والآداب"
        ),
        GrandCompetitionQuestion(
            id = "sh_u20",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "الحديث القدسي الشهير «مَن عادَى لي وَلِيّاً فقد آذنتُه بالحَرب، وما تقرَّبَ إليَّ عبدي بشيء أحبَّ إليَّ مما افترضتُ عليه...» — أين أُخرج في الصحيحين؟",
            questionEn = "Where is the famous Hadith Qudsi of the Awliya ('Whoever shows enmity to a friend of Mine...') recorded in the Sahihain?",
            optionsAr = listOf(
                "متفق عليه (البخاري ومسلم)",
                "انفرد به الإمام مسلم دون البخاري",
                "انفرد به الإمام البخاري في كتاب الرقاق ولم يخرجه مسلم",
                "ليس في الصحيحين بل في مسند أحمد"
            ),
            optionsEn = listOf(
                "Agreed upon (Bukhari & Muslim)",
                "Uniquely in Sahih Muslim",
                "Uniquely in Sahih al-Bukhari (Kitab ar-Riqaq), not in Muslim",
                "Not in the Sahihain (only Musnad Ahmad)"
            ),
            correctIndex = 2,
            explanationAr = "رواه أبو هريرة رضي الله عنه وانفرد بإخراجه الإمام البخاري في كتاب الرقاق — باب التواضع (رقم ٦٥٠٢)، ولم يخرجه الإمام مسلم.",
            explanationEn = "Narrated by Abu Hurayrah (RA) and uniquely recorded in Sahih al-Bukhari (#6502, Kitab ar-Riqaq).",
            referenceAr = "صحيح البخاري (٦٥٠٢) · كتاب الرقاق"
        ),
        GrandCompetitionQuestion(
            id = "sh_u21",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين حديث «مَن سَلَكَ طريقاً يَلتمسُ فيه علماً سهَّلَ اللهُ له به طريقاً إلى الجنَّة» (الحديث الجامع في قضاء حوائج المسلمين والستر وتلاوة القرآن في المساجد) — أين أُخرج في الصحيحين؟",
            questionEn = "Where is the comprehensive Hadith 'Whoever relieves a believer's distress... whoever treads a path seeking knowledge...' recorded in the Sahihain?",
            optionsAr = listOf(
                "انفرد به الإمام البخاري في كتاب العلم",
                "متفق عليه بتمامه عند البخاري ومسلم",
                "ليس في الصحيحين بل في سنن ابن ماجه فقط",
                "انفرد به الإمام مسلم بتمامه في كتاب الذكر والدعاء عن أبي هريرة"
            ),
            optionsEn = listOf(
                "Uniquely in Sahih al-Bukhari (Kitab al-Ilm)",
                "Agreed upon in full by both",
                "Only in Sunan Ibn Majah",
                "Uniquely recorded in full in Sahih Muslim (#2699) via Abu Hurayrah"
            ),
            correctIndex = 3,
            explanationAr = "هذا الحديث الجامع الطويل عن أبي هريرة رضي الله عنه أخرجه الإمام مسلم بتمامه (رقم ٢٦٩٩) ولم يخرجه البخاري (وإنما أخرج البخاري طرفه: من نفس عن مؤمن/المسلم أخو المسلم من حديث ابن عمر).",
            explanationEn = "The comprehensive narration via Abu Hurayrah is uniquely in Sahih Muslim (#2699).",
            referenceAr = "صحيح مسلم (٢٦٩٩) · كتاب الذكر والدعاء"
        ),
        GrandCompetitionQuestion(
            id = "sh_u22",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في صحيح البخاري (رقم ٦٠٣٦) وصحيح مسلم (رقم ٢٦٧٢): ما معنى كلمة (الهَرْج) في قوله ﷺ: «لا تقوم الساعة حتى يُقبض العلم وتكثر الزلازل ويتقارب الزمان وتظهر الفتن ويكثر الهَرْج»؟",
            questionEn = "In the agreed-upon Hadith of the signs of the Hour, what did the Prophet ﷺ explicitly explain 'Al-Harj' (الهرج) to mean?",
            optionsAr = listOf(
                "القتل، القتل",
                "كثرة الكذب والشائعات",
                "الغلاء الفاحش في الأسواق",
                "كثرة اللهو والغناء"
            ),
            optionsEn = listOf(
                "Killing, killing (Al-Qatl)",
                "Widespread lies and rumors",
                "Severe inflation in markets",
                "Excessive idle amusement"
            ),
            correctIndex = 0,
            explanationAr = "سُئل النبي ﷺ: وما الهرج يا رسول الله؟ فقال: «القتلُ القتلُ»، وهو متفق عليه من حديث أبي هريرة رضي الله عنه.",
            explanationEn = "The Prophet ﷺ explicitly defined Al-Harj as 'Al-Qatl, Al-Qatl' (widespread killing).",
            referenceAr = "صحيح البخاري (١٠٣٦ و٧١٢١) وصحيح مسلم (١٥٧)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u23",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: من الصحابي راوي حديث «المُسْلِمُ مَنْ سَلِمَ المُسْلِمُونَ مِنْ لِسَانِهِ وَيَدِهِ، وَالمُهَاجِرُ مَنْ هَجَرَ مَا نَهَى اللَّهُ عَنْهُ» في أول كتاب الإيمان بصحيح البخاري (رقم ١٠)؟",
            questionEn = "Who narrated Hadith #10 of Sahih al-Bukhari: 'The Muslim is the one from whose tongue and hand the Muslims are safe'?",
            optionsAr = listOf(
                "أبو هريرة رضي الله عنه",
                "عبد الله بن عمرو بن العاص رضي الله عنهما",
                "جابر بن عبد الله رضي الله عنهما",
                "عبد الله بن مسعود رضي الله عنه"
            ),
            optionsEn = listOf(
                "Abu Hurayrah (RA)",
                "Abdullah ibn Amr ibn al-As (RA)",
                "Jabir ibn Abdullah (RA)",
                "Abdullah ibn Mas'ud (RA)"
            ),
            correctIndex = 1,
            explanationAr = "رواه عبد الله بن عمرو بن العاص رضي الله عنهما وأخرجه البخاري في كتاب الإيمان (رقم ١٠) ومسلم (رقم ٤٠)، كما أخرجه مسلم أيضاً من حديث جابر وأبي موسى.",
            explanationEn = "Hadith #10 of Bukhari (and Muslim #40) is narrated by Abdullah ibn Amr ibn al-As (RA).",
            referenceAr = "صحيح البخاري (١٠) وصحيح مسلم (٤٠)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u24",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "أيّ من هذه الأحاديث المشهورة في كتب التراث (غير موجود) في صحيح البخاري ولا في صحيح مسلم؟",
            questionEn = "Which of these well-known Hadiths is NOT in Sahih al-Bukhari or Sahih Muslim?",
            optionsAr = listOf(
                "حديث «إن الله طيب لا يقبل إلا طيباً» (عن أبي هريرة)",
                "حديث «احفظ الله يحفظك» — هل هو في الصحيحين؟ لا، هذا في الترمذي، وأما حديث البطاقة (٩٩ سجلاً) ففي الترمذي وابن ماجه",
                "حديث «سبعة يظلهم الله في ظله يوم لا ظل إلا ظله»",
                "حديث «الطهور شطر الإيمان والحمد لله تملأ الميزان»"
            ),
            optionsEn = listOf(
                "'Allah is Pure and accepts only what is pure' (Abu Hurayrah)",
                "'Guard Allah and He will guard you' & the Hadith of the Card (Bitaqah) — in Tirmidhi, not in Sahihain",
                "'Seven whom Allah will shade in His shade'",
                "'Purity is half of faith, and Alhamdulillah fills the Scale'"
            ),
            correctIndex = 1,
            explanationAr = "حديث ابن عباس «احفظ الله يحفظك» (الترمذي ٢٥١٦) وحديث البطاقة (الترمذي ٢٦٣٩) كلاهما صحيحان لكنهما في السنن وليس في الصحيحين؛ بينما «إن الله طيب» (مسلم ١٠١٥) و«الطهور شطر الإيمان» (مسلم ٢٢٣) و«سبعة يظلهم الله» (متفق عليه) في الصحيحين.",
            explanationEn = "'Guard Allah' (Tirmidhi #2516) and the Hadith of the Card (Tirmidhi #2639) are authentic in the Sunan, not in Bukhari or Muslim.",
            referenceAr = "جامع الترمذي (٢٥١٦ و٢٦٣٩) وصحيح مسلم (٢٢٣ و١٠١٥)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u25",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: حديث «إن الله يرضى لكم ثلاثاً ويكره لكم ثلاثاً» — ما الثلاث التي يكرهها الله كما وردت نصاً في صحيح مسلم؟",
            questionEn = "In Sahih Muslim's Hadith 'Allah is pleased with three things for you and dislikes three things', what are the three disliked things?",
            optionsAr = listOf(
                "الكذب والغضب والبخل",
                "الغيبة والنميمة والحسد",
                "قيلَ وقالَ، وكثرةَ السؤال، وإضاعةَ المال",
                "عقوق الوالدين وشهادة الزور واليمين الغموس"
            ),
            optionsEn = listOf(
                "Lying, anger, and stinginess",
                "Backbiting, tale-bearing, and envy",
                "Gossip (Qil wa Qal), excessive questioning, and wasting wealth",
                "Disobeying parents, false testimony, and false oaths"
            ),
            correctIndex = 2,
            explanationAr = "في صحيح مسلم (١٧١٥) عن أبي هريرة: يرضى لكم أن تعبدوه ولا تشركوا به شيئاً وأن تعتصموا بحبل الله جميعاً ولا تفرقوا (وأن تناصحوا من ولاه الله أمركم)، ويكره لكم: قيل وقال، وكثرة السؤال، وإضاعة المال.",
            explanationEn = "Muslim (#1715) explicitly lists: Qil wa Qal (rumor/gossip), excessive questioning, and wasting wealth.",
            referenceAr = "صحيح مسلم (١٧١٥) · كتاب الأقضية"
        ),
        GrandCompetitionQuestion(
            id = "sh_u26",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في صحيح البخاري (رقم ٥٠٢٧): حديث «خَيْرُكُمْ مَنْ تَعَلَّمَ الْقُرْآنَ وَعَلَّمَهُ» — من الصحابي الجليل راويه، وهل أخرجه الإمام مسلم؟",
            questionEn = "Who narrated 'The best of you are those who learn the Quran and teach it', and did Imam Muslim record it?",
            optionsAr = listOf(
                "أُبيّ بن كعب رضي الله عنه · متفق عليه",
                "عبد الله بن مسعود رضي الله عنه · في صحيح مسلم فقط",
                "أبو موسى الأشعري رضي الله عنه · متفق عليه",
                "عثمان بن عفان رضي الله عنه · انفرد به الإمام البخاري دون مسلم"
            ),
            optionsEn = listOf(
                "Ubayy ibn Ka'b (RA) · Agreed upon",
                "Ibn Mas'ud (RA) · Muslim only",
                "Abu Musa al-Ash'ari (RA) · Agreed upon",
                "Uthman ibn Affan (RA) · Uniquely in Sahih al-Bukhari (not in Muslim)"
            ),
            correctIndex = 3,
            explanationAr = "رواه الخليفة الراشد عثمان بن عفان رضي الله عنه، وانفرد بإخراجه الإمام البخاري في كتاب فضائل القرآن (رقم ٥٠٢٧) ولم يخرجه مسلم.",
            explanationEn = "Narrated by Uthman ibn Affan (RA) and uniquely recorded in Sahih al-Bukhari (#5027), not in Sahih Muslim.",
            referenceAr = "صحيح البخاري (٥٠٢٧) · كتاب فضائل القرآن"
        ),
        GrandCompetitionQuestion(
            id = "sh_u27",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "كم عدد (رباعيات) الإمام مسلم (أعلى أسانيد صحيح مسلم علوّاً؛ بينه وبين النبي ﷺ ٤ رواة فقط)، وهل في صحيح مسلم أي ثلاثيات؟",
            questionEn = "Does Sahih Muslim contain any Thulathiyyat (3-link chains), and what is the shortest chain length in Sahih Muslim?",
            optionsAr = listOf(
                "ليس في صحيح مسلم أي ثلاثيات إطلاقاً؛ أعلى أسانيده الرباعيات فقط",
                "في صحيح مسلم ٢٢ ثلاثية مثل صحيح البخاري تماماً",
                "في صحيح مسلم ثنائيات بينه وبين النبي ﷺ راويان فقط",
                "في صحيح مسلم ٥ ثلاثيات فقط في كتاب الإيمان"
            ),
            optionsEn = listOf(
                "Sahih Muslim has ZERO Thulathiyyat; its highest chains are Ruba'iyyat (4 narrators)",
                "Sahih Muslim has 22 Thulathiyyat just like Bukhari",
                "Sahih Muslim has 2-link chains",
                "Sahih Muslim has 5 Thulathiyyat in Kitab al-Iman"
            ),
            correctIndex = 0,
            explanationAr = "من خصائص صحيح البخاري انفراده بـ٢٢ ثلاثية؛ أما تلميذه الإمام مسلم فليس في صحيحه ولا ثلاثية واحدة، وأعلى أسانيده علوّاً هي الرباعيات (أربعة رواة بينه وبين النبي ﷺ).",
            explanationEn = "Unlike Bukhari (which has 22 Thulathiyyat), Sahih Muslim has zero Thulathiyyat; its highest chains are 4-link Ruba'iyyat.",
            referenceAr = "تدريب الراوي للسيوطي · العالي والنازل"
        ),
        GrandCompetitionQuestion(
            id = "sh_u28",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "حديث «لا يَزَالُ طَائِفَةٌ مِنْ أُمَّتِي ظَاهِرِينَ عَلَى الْحَقِّ لا يَضُرُّهُمْ مَنْ خَذَلَهُمْ حَتَّى يَأْتِيَ أَمْرُ اللَّهِ» — من أبرز الصحابة الذين رووه في الصحيحين؟",
            questionEn = "Which Companions prominently narrated the Hadith of the Victorious Group (At-Ta'ifah al-Mansurah) in the Sahihain?",
            optionsAr = listOf(
                "أبو بكر الصديق وعثمان بن عفان فقط",
                "المغيرة بن شعبة ومعاوية بن أبي سفيان وثوبان رضي الله عنهم",
                "سلمان الفارسي وبلال بن رباح فقط",
                "لم يصح الحديث في الصحيحين إطلاقاً"
            ),
            optionsEn = listOf(
                "Abu Bakr and Uthman only",
                "Al-Mughirah ibn Shu'bah, Mu'awiyah ibn Abi Sufyan, and Thawban (RA)",
                "Salman al-Farsi and Bilal only",
                "It is not in the Sahihain at all"
            ),
            correctIndex = 1,
            explanationAr = "أخرجه البخاري (٣٦٤٠ و٣٦٤١) ومسلم (١٩٢٠ و١٩٢١) من حديث المغيرة بن شعبة ومعاوية، وزاد مسلم حديث ثوبان وجابر وعقبة بن عامر وسعد بن أبي وقاص رضي الله عنهم.",
            explanationEn = "Recorded in Bukhari & Muslim via Al-Mughirah ibn Shu'bah and Mu'awiyah, and in Muslim via Thawban, Jabir, and others.",
            referenceAr = "صحيح البخاري (٣٦٤١) وصحيح مسلم (١٩٢٠–١٩٢١)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u29",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين حديث «لا حَسَدَ إِلَّا فِي اثْنَتَيْنِ: رَجُلٌ آتَاهُ اللَّهُ القُرْآنَ فَهُوَ يَقُومُ بِهِ آنَاءَ اللَّيْلِ وَآنَاءَ النَّهَارِ، وَرَجُلٌ آتَاهُ اللَّهُ مَالاً فَهُوَ يُنْفِقُهُ...» — ما المقصود بـ (الحسد) هنا عند الشُرّاح، وما اللفظ البديل في رواية ابن مسعود بالصحيحين؟",
            questionEn = "What does 'Hasad' mean in 'No envy except in two', and what replaces 'Quran' in Ibn Mas'ud's version in the Sahihain?",
            optionsAr = listOf(
                "المقصود الحسد المذموم، واللفظ البديل هو الشجاعة في الجهاد",
                "المقصود الغبطة المحمودة، واللفظ البديل هو كثرة الأولاد",
                "المقصود الغبطة المحمودة (تمني مثل النعمة دون زوالها)، وفي رواية ابن مسعود: «رجل آتاه الله الحكمة فهو يقضي بها ويعلمها»",
                "المقصود المنافسة الدنيوية، واللفظ البديل هو الحج المبرور"
            ),
            optionsEn = listOf(
                "Blameworthy envy; replaced by courage in battle",
                "Praiseworthy emulation (Ghibtah); replaced by having many children",
                "Praiseworthy emulation (Ghibtah); in Ibn Mas'ud's narration: 'a man granted wisdom (Hikmah) who judges by it and teaches it'",
                "Worldly competition; replaced by Hajj"
            ),
            correctIndex = 2,
            explanationAr = "أجمع شرّاح الصحيحين (ابن حجر والنووي) أن المراد هنا الغبطة المحمودة، وقد جاءت رواية ابن عمر (البخاري ٥٠٢٥ ومسلم ٨١٥) بالقرآن، ورواية ابن مسعود (البخاري ٧٣ ومسلم ٨١٦) بـ(الحكمة يقضي بها ويعلمها).",
            explanationEn = "Scholars explain it as Ghibtah (wishing for the same blessing without wishing it gone); Ibn Mas'ud's version (Bukhari #73, Muslim #816) mentions wisdom (Hikmah).",
            referenceAr = "صحيح البخاري (٧٣ و٥٠٢٥) وصحيح مسلم (٨١٥ و٨١٦)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u30",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: ما الكلمة التي قالها أبو بكر الصديق للنبي ﷺ في الغار، وما كان جواب النبي ﷺ في حديث أنس عن أبي بكر بالبخاري ومسلم؟",
            questionEn = "In the agreed-upon Hadith of the Cave (Thawr), what did Abu Bakr say and how did the Prophet ﷺ reply?",
            optionsAr = listOf(
                "قال: يا رسول الله لقد أحاطوا بالجبل؛ فقال: لا تحزن فإن النصر قريب",
                "قال: يا رسول الله إنهم يسمعون أنفاسنا؛ فقال: اصبر واحتسب",
                "قال: يا رسول الله إني أخشى على نفسي؛ فقال: الله خير حافظاً",
                "قال: لو أن أحدهم نظر تحت قدميه لأبصرنا؛ فقال ﷺ: «ما ظنك يا أبا بكر باثنين الله ثالثهما»"
            ),
            optionsEn = listOf(
                "He said they surrounded the mountain; the Prophet replied victory is near",
                "He said they hear our breathing; the Prophet replied be patient",
                "He said I fear for myself; the Prophet replied Allah is the best Protector",
                "He said: 'If one of them looks under his feet, he will see us'; the Prophet ﷺ replied: 'What do you think of two when Allah is their third?'"
            ),
            correctIndex = 3,
            explanationAr = "روى أنس عن أبي بكر الصديق رضي الله عنهما: قلت للنبي ﷺ وأنا في الغار: لو أن أحدهم نظر تحت قدميه لأبصرنا، فقال: «ما ظنك يا أبا بكر باثنين الله ثالثهما» (البخاري ٣٦٥٣ ومسلم ٢٣٨١).",
            explanationEn = "Bukhari (#3653) and Muslim (#2381): 'What do you think, O Abu Bakr, of two when Allah is the third with them?'",
            referenceAr = "صحيح البخاري (٣٦٥٣) وصحيح مسلم (٢٣٨١)"
        ),
        GrandCompetitionQuestion(
            id = "sh_u31",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "كم عدد الأحاديث في صحيح البخاري (بدون المكرر) تقريباً وفق تحقيق الحافظ ابن حجر في مقدمة فتح الباري، وكم عدده بالمكرر (مع الموصول)؟",
            questionEn = "According to Ibn Hajar's count in Hady as-Sari, approximately how many Hadiths are in Sahih al-Bukhari without repetitions vs with repetitions?",
            optionsAr = listOf(
                "نحو ٢٦٠٢ حديثاً بدون المكرر، ونحو ٧٣٩٧ (أو ٧٥٦٣ بالترقيم المشهور) بالمكرر",
                "نحو ١٢٠٠ حديث بدون المكرر، و٣٠٠٠ بالمكرر",
                "نحو ٦٠٠٠ حديث بدون المكرر، و٢٠,٠٠٠ بالمكرر",
                "نحو ٤٠٠ حديث بدون المكرر، و١٥٠٠ بالمكرر"
            ),
            optionsEn = listOf(
                "~2,602 without repetitions, and ~7,397 (7,563 in standard numbering) with repetitions",
                "~1,200 without repetitions, and 3,000 with repetitions",
                "~6,000 without repetitions, and 20,000 with repetitions",
                "~400 without repetitions, and 1,500 with repetitions"
            ),
            correctIndex = 0,
            explanationAr = "حرّر الحافظ ابن حجر في (هدي الساري) أن الموصول بدون المكرر في البخاري ٢٦٠٢ حديثاً (وبإضافة المعلقات والمتابعات يصل قرابة ٩٠٨٢)، وبالمكرر الموصول ٧٣٩٧ (وترقيم محمد فؤاد عبد الباقي ٧٥٦٣).",
            explanationEn = "Ibn Hajar counted 2,602 unique connected Hadiths and 7,397 with repetitions (7,563 in the standard Abdul-Baqi numbering).",
            referenceAr = "هدي الساري مقدمة فتح الباري لابن حجر"
        ),
        GrandCompetitionQuestion(
            id = "sh_u32",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في الصحيحين: من الصحابي الذي روى حديث «تُنْكَحُ المَرْأَةُ لأَرْبَعٍ: لِمَالِهَا، وَلِحَسَبِهَا، وَلِجَمَالِهَا، وَلِدِينِهَا، فَاظْفَرْ بِذَاتِ الدِّينِ تَرِبَتْ يَدَاكَ»؟",
            questionEn = "Which Companion narrated the agreed-upon Hadith 'A woman is married for four things... so choose the one with religion'?",
            optionsAr = listOf(
                "أنس بن مالك رضي الله عنه",
                "أبو هريرة رضي الله عنه",
                "جابر بن عبد الله رضي الله عنهما",
                "عبد الله بن مسعود رضي الله عنه"
            ),
            optionsEn = listOf(
                "Anas ibn Malik (RA)",
                "Abu Hurayrah (RA)",
                "Jabir ibn Abdullah (RA)",
                "Abdullah ibn Mas'ud (RA)"
            ),
            correctIndex = 1,
            explanationAr = "رواه أبو هريرة رضي الله عنه، وأخرجه البخاري في كتاب النكاح (٥٠٩٠) ومسلم في كتاب الرضاع (١٤٦٦) متفقاً عليه.",
            explanationEn = "Narrated by Abu Hurayrah (RA); agreed upon in Bukhari (#5090) and Muslim (#1466).",
            referenceAr = "صحيح البخاري (٥٠٩٠) وصحيح مسلم (١٤٦٦)"
        )
    )

    val eliteMultiDomainUltraHardQuestions: List<GrandCompetitionQuestion> = listOf(
        // QURAN & QIRA'AT & MUTASHABIHAT (6 Ultra-Hard Questions)
        GrandCompetitionQuestion(
            id = "qu_u01",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في رواية حفص عن عاصم من طريق الشاطبية: ما الكلمة الوحيدة في القرآن الكريم التي فيها (إمالة كبرى) وجوباً؟",
            questionEn = "In Hafs 'an 'Asim via Ash-Shatibiyyah, which is the ONLY word in the Quran read with obligatory major Imalah?",
            optionsAr = listOf(
                "﴿أَأَعْجَمِيٌّ﴾ في فصلت",
                "﴿لَا تَأْمَنَّا﴾ في يوسف",
                "﴿مَجْرَاهَا﴾ في سورة هود (آية ٤١)",
                "﴿الضُّحَىٰ﴾ في سورة الضحى"
            ),
            optionsEn = listOf(
                "﴿أَأَعْجَمِيٌّ﴾ in Fussilat",
                "﴿لَا تَأْمَنَّا﴾ in Yusuf",
                "﴿مَجْرَاهَا﴾ in Surah Hud (11:41)",
                "﴿الضُّحَىٰ﴾ in Ad-Duha"
            ),
            correctIndex = 2,
            explanationAr = "لا توجد إمالة كبرى في رواية حفص عن عاصم إلا في كلمة واحدة فقط وهي ﴿مَجْر۪ىٰهَا﴾ في سورة هود آية ٤١.",
            explanationEn = "Majreha (Hud 11:41) is the sole word with major Imalah in Hafs 'an 'Asim.",
            referenceAr = "متن الشاطبية · باب الفتح والإمالة"
        ),
        GrandCompetitionQuestion(
            id = "qu_u02",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في متشابهات القرآن: كم مرة وردت جملة ﴿فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ﴾ في سورة الرحمن، وكم مرة وردت ﴿وَيْلٌ يَوْمَئِذٍ لِّلْمُكَذِّبِينَ﴾ في سورة المرسلات؟",
            questionEn = "Exactly how many times does 'Fabi-ayyi ala'i Rabbikuma tukadhdhiban' appear in Ar-Rahman vs 'Waylun yawma'idhin lil-mukadhdhibin' in Al-Mursalat?",
            optionsAr = listOf(
                "٣٠ مرة في الرحمن، و١٢ مرة في المرسلات",
                "٣١ مرة في الرحمن، و١٠ مرات في المرسلات",
                "٣٣ مرة في الرحمن، و١١ مرة في المرسلات",
                "٢٩ مرة في الرحمن، و٩ مرات في المرسلات"
            ),
            optionsEn = listOf(
                "30 times in Ar-Rahman, 12 times in Al-Mursalat",
                "31 times in Ar-Rahman, 10 times in Al-Mursalat",
                "33 times in Ar-Rahman, 11 times in Al-Mursalat",
                "29 times in Ar-Rahman, 9 times in Al-Mursalat"
            ),
            correctIndex = 1,
            explanationAr = "وردت ﴿فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ﴾ ٣١ مرة في سورة الرحمن، بينما وردت ﴿وَيْلٌ يَوْمَئِذٍ لِّلْمُكَذِّبِينَ﴾ ١٠ مرات في سورة المرسلات.",
            explanationEn = "Ar-Rahman repeats the refrain 31 times; Al-Mursalat repeats its refrain exactly 10 times.",
            referenceAr = "سورتا الرحمن والمرسلات · ضبط المتشابهات"
        ),
        GrandCompetitionQuestion(
            id = "qu_u03",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما الكلمات الثلاث التي رسمت بالصاد وتُقرأ بالسين أو بالوجهين في رواية حفص من طريق الشاطبية؟",
            questionEn = "Which Quranic words written with Sad (ص) have special Sin/Sad recitation rulings in Hafs via Ash-Shatibiyyah?",
            optionsAr = listOf(
                "﴿وَيَبْصُطُ﴾ و﴿بَصْطَةً﴾ (سين فقط)، و﴿المُصَيْطِرُونَ﴾ (وجهان)، و﴿بِمُصَيْطِرٍ﴾ (صاد فقط)",
                "جميعها تُقرأ بالصاد فقط وجوباً عند حفص",
                "جميعها تُقرأ بالسين فقط وجوباً عند حفص",
                "﴿الصِّرَاطَ﴾ و﴿المُصَيْطِرُونَ﴾ فقط هما الموضعان"
            ),
            optionsEn = listOf(
                "Yabsutu & Bastatan (Sin only), Al-Musaytirun (both), Bi-Musaytir (Sad only)",
                "All are obligatorily read with Sad only in Hafs",
                "All are obligatorily read with Sin only in Hafs",
                "Only As-Sirat and Al-Musaytirun have special rulings"
            ),
            correctIndex = 0,
            explanationAr = "عند حفص من الشاطبية: ﴿وَيَبْصُطُ﴾ (البقرة ٢٤٥) و﴿بَصْطَةً﴾ (الأعراف ٦٩) بالسين الخالصة، و﴿المُصَيْطِرُونَ﴾ (الطور ٣٧) بالصاد والسين (والصاد أشهر)، و﴿بِمُصَيْطِرٍ﴾ (الغاشية ٢٢) بالصاد الخالصة.",
            explanationEn = "In Hafs (Shatibiyyah): Yabsutu (2:245) & Bastatan (7:69) are read with Sin; Al-Musaytirun (52:37) permits both; Bi-Musaytir (88:22) is read with Sad only.",
            referenceAr = "الشاطبية · أحكام الصاد والسين لحفص"
        ),
        GrandCompetitionQuestion(
            id = "qu_u04",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في متشابهات خواتيم الآيات: أين وردت الآية ﴿لَعَلَّكُمْ تَتَّقُونَ﴾ بعد ذكر الصيام، وأين وردت ﴿وَأَن تَصُومُوا خَيْرٌ لَّكُمْ إِن كُنتُمْ تَعْلَمُونَ﴾؟",
            questionEn = "In Surah Al-Baqarah's fasting verses, which verse numbers contain 'La'allakum tattaqun' vs 'Wa an tasumu khayrun lakum'?",
            optionsAr = listOf(
                "آية ١٨٠ وآية ١٨٢ من سورة البقرة",
                "آية ١٨٥ وآية ١٨٧ من سورة البقرة",
                "آية ١٨٣ (لعلكم تتقون) وآية ١٨٤ (وأن تصوموا خير لكم) من سورة البقرة",
                "في سورة المائدة آية ٨٩ وسورة البقرة آية ١٨٥"
            ),
            optionsEn = listOf(
                "Al-Baqarah 2:180 and 2:182",
                "Al-Baqarah 2:185 and 2:187",
                "Al-Baqarah 2:183 (La'allakum tattaqun) and 2:184 (Wa an tasumu khayrun lakum)",
                "Al-Ma'idah 5:89 and Al-Baqarah 2:185"
            ),
            correctIndex = 2,
            explanationAr = "الآية ١٨٣ من البقرة تختم بـ﴿لَعَلَّكُمْ تَتَّقُونَ﴾، والآية ١٨٤ تليها مباشرةً وتختم بـ﴿وَأَن تَصُومُوا خَيْرٌ لَّكُمْ إِن كُنتُمْ تَعْلَمُونَ﴾، أما ١٨٥ فتختم بـ﴿وَلَعَلَّكُمْ تَشْكُرُونَ﴾.",
            explanationEn = "Al-Baqarah 2:183 ends with 'La'allakum tattaqun', 2:184 with 'Wa an tasumu khayrun lakum', and 2:185 with 'Wa la'allakum tashkurun'.",
            referenceAr = "سورة البقرة: ١٨٣–١٨٥"
        ),
        GrandCompetitionQuestion(
            id = "qu_u05",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "ما السورتان في القرآن الكريم اللتان لم يرد فيهما حرف (الميم) — هل يوجد ذلك؟ أم ما السورة التي لم يرد فيها حرف (الفاء)؟",
            questionEn = "Which Surah in the Holy Quran famously does NOT contain the Arabic letter Fa (ف)?",
            optionsAr = listOf(
                "سورة الإخلاص",
                "سورة الكوثر",
                "سورة العصر",
                "سورة الفاتحة (لا تحتوي على ٧ حروف منها الفاء والشين والثاء والخاء والزاي والظاء والجيم)"
            ),
            optionsEn = listOf(
                "Surah Al-Ikhlas",
                "Surah Al-Kawthar",
                "Surah Al-Asr",
                "Surah Al-Fatihah (omits 7 letters including Fa, Shin, Tha, Kha, Zay, Dha, and Jim)"
            ),
            correctIndex = 3,
            explanationAr = "تخلو سورة الفاتحة من سبعة أحرف من الهجاء يجمعها قولهم (فجثشخزظ): الفاء والجيم والثاء والشين والخاء والزاي والظاء؛ أما سورة الكوثر فتخلو من الميم أيضاً.",
            explanationEn = "Surah Al-Fatihah contains 21 of the 28 Arabic letters and omits 7 letters, including Fa (ف).",
            referenceAr = "لطائف القرآن · الإتقان في علوم القرآن"
        ),
        GrandCompetitionQuestion(
            id = "qu_u06",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في علم الوقف والابتداء: ما السورة التي تحتوي على كلمتين متتاليتين متعانقتين (علامة التعانق ۛ ۛ) في أول آية بعد الحروف المقطعة؟",
            questionEn = "Which verse right after opening Muqatta'ah letters features the famous paired Mu'anaqah (ۛ ۛ) pause marks?",
            optionsAr = listOf(
                "سورة البقرة آية ٢: ﴿ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ﴾",
                "سورة آل عمران آية ٢",
                "سورة الأعراف آية ٢",
                "سورة يوسف آية ٢"
            ),
            optionsEn = listOf(
                "Surah Al-Baqarah 2:2: ﴿ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ﴾",
                "Surah Al-Imran 3:2",
                "Surah Al-A'raf 7:2",
                "Surah Yusuf 12:2"
            ),
            correctIndex = 0,
            explanationAr = "أشهر مثال لوقف التعانق في المصحف هو البقرة (٢): إما الوقف على ﴿لَا رَيْبَ﴾ وابتداء ﴿فِيهِ هُدًى﴾، أو الوقف على ﴿لَا رَيْبَ فِيهِ﴾ وابتداء ﴿هُدًى لِّلْمُتَّقِينَ﴾، ولا يُوقف على الموضعين معاً.",
            explanationEn = "Al-Baqarah 2:2 is the classic Mu'anaqah example: pause at either mark, never both.",
            referenceAr = "علم الوقف والابتداء · سورة البقرة: ٢"
        ),

        // FIQH, MIRATH & USUL (6 Ultra-Hard Questions)
        GrandCompetitionQuestion(
            id = "fq_u01",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في علم الفرائض (المواريث): ماتت امرأة وتركت زوجاً وأماً وأخوين لأم وأخوين شقيقين (المسألة المُشَرَّكَة / الحِماريَّة) — بماذا قضى سيدنا عمر بن الخطاب رضي الله عنه فيها أخيراً وبماذا أخذ الشافعية والمالكية؟",
            questionEn = "In the classic Mirath case 'Al-Musharrakah' (husband, mother, two maternal brothers, two full brothers), what was Umar's final ruling adopted by Malikis and Shafi'is?",
            optionsAr = listOf(
                "إسقاط الإخوة الأشقاء مطلقاً لاستغراق الفروض للتركة",
                "تشريك الإخوة الأشقاء مع الإخوة لأم في الثلث بالسوية باعتبار أن أباهم حجر ملقى في اليم وأنهم جميعاً بنو أم واحدة",
                "إعطاء الإخوة الأشقاء النصف وإسقاط الإخوة لأم",
                "رد التركة كلها على الزوج والأم فقط"
            ),
            optionsEn = listOf(
                "Excluding full brothers completely",
                "Sharing the 1/3 equally between full brothers and maternal brothers as sons of the same mother",
                "Giving full brothers 1/2 and excluding maternal brothers",
                "Returning the entire estate to husband and mother"
            ),
            correctIndex = 1,
            explanationAr = "في المسألة المشتركة: للزوج النصف (٣/٦) وللأم السدس (١/٦) وللإخوة لأم الثلث (٢/٦) فلم يبقَ للعصبة الأشقاء شيء! فشرّكهم عمر مع الإخوة لأم في الثلث بالسوية (وبه أخذ مالك والشافعي)، بينما أبقى أبو حنيفة وأحمد على الأصل بإسقاط العصبة لاستغراق الفروض.",
            explanationEn = "Umar (RA), followed by Malik and Ash-Shafi'i, shared the 1/3 equally among both sets of brothers; Abu Hanifah and Ahmad excluded the full brothers as residuaries when fixed shares exhaust the estate.",
            referenceAr = "فقه المواريث · المسألة المشتركة (المغني والمهذب)"
        ),
        GrandCompetitionQuestion(
            id = "fq_u02",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في علم المواريث: ما (المسألتان العُمَريّتان / الغَرَّاوَان) وما نصيب الأم فيهما بإجماع الصحابة والفقهاء الأربعة؟",
            questionEn = "What are the 'Umariyyatan' (Gharrawan) inheritance cases and what is the mother's share according to the four Madhhabs?",
            optionsAr = listOf(
                "زوج أو زوجة مع أبوين فقط · وتأخذ الأم ثلث التركة كلها في الحالتين",
                "جد وإخوة وأم · وتأخذ الأم السدس",
                "زوج أو زوجة مع أب وأم فقط · وتأخذ الأم ثلث الباقي بعد نصيب أحد الزوجين (لا ثلث أصل التركة)",
                "ابنان وبنتان مع أم · وتأخذ الأم الربع"
            ),
            optionsEn = listOf(
                "Spouse + both parents; mother gets 1/3 of the entire estate",
                "Grandfather, brothers, and mother; mother gets 1/6",
                "Spouse + father + mother; mother gets 1/3 of the REMAINDER after the spouse's share",
                "Two sons, two daughters, and mother; mother gets 1/4"
            ),
            correctIndex = 2,
            explanationAr = "العمريتان هما: (زوج وأم وأب) و(زوجة وأم وأب). قضى فيهما عمر ووافقه عثمان وزيد وابن مسعود والأئمة الأربعة أن للأم ثلث الباقي بعد فرض الزوج أو الزوجة حتى لا تأخذ الأم ضعف نصيب الأب.",
            explanationEn = "In both Umariyyatan cases, the mother takes 1/3 of the remainder after the spouse so she does not receive double the father's share.",
            referenceAr = "الرحبية في الفرائض والمغني لابن قدامة"
        ),
        GrandCompetitionQuestion(
            id = "fq_u03",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في أصول الفقه: ما المقصود بـ (مفهوم المخالفة) وما المرتبة التي اتفق الجمهور على أنها (ليست) حجة عند أكثر الأصوليين؟",
            questionEn = "In Usul al-Fiqh, which subtype of Mafhum al-Mukhalafah (divergent implication) is rejected as valid proof by the overwhelming majority of scholars?",
            optionsAr = listOf(
                "مفهوم الشرط (مثل: وإن كن أولات حمل فأنفقوا عليهن)",
                "مفهوم الغاية (مثل: ثم أتموا الصيام إلى الليل)",
                "مفهوم العدد (مثل: فاجلدوهم ثمانين جلدة)",
                "مفهوم اللقب (مثل: تعليق الحكم باسم جامد كـ«في الغنم زكاة» فلا يعني نفي الزكاة عن الإبل)"
            ),
            optionsEn = listOf(
                "Mafhum ash-Shart (condition)",
                "Mafhum al-Ghayah (limit/end-point)",
                "Mafhum al-Adad (number)",
                "Mafhum al-Laqab (assigning a ruling to a noun/name does not negate it from other nouns)"
            ),
            correctIndex = 3,
            explanationAr = "اتفق جمهور الأصوليين (حتى القائلين بمفهوم المخالفة كالشافعية والمالكية والحنابلة) على بطلان (مفهوم اللقب)، لأنه يفضي إلى نفي الأحكام عن سائر الأسماء بلا دليل.",
            explanationEn = "Even scholars who accept Mafhum al-Mukhalafah overwhelmingly reject Mafhum al-Laqab.",
            referenceAr = "روضة الناظر لابن قدامة والمستصفى للغزالي"
        ),
        GrandCompetitionQuestion(
            id = "fq_u04",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في فقه الحج: ما المقصود بـ (التحلل الأصغر / الأول) يوم النحر، وماذا يبيح للحاج وما الذي يبقى محظوراً حتى التحلل الأكبر؟",
            questionEn = "In Hajj jurisprudence, how is the Minor Tahallul achieved on the Day of Sacrifice, and what single restriction remains until Major Tahallul?",
            optionsAr = listOf(
                "يحصل بفعل اثنين من ثلاثة (الرمي، الحلق/التقصير، طواف الإفاضة)، ويبيح كل محظورات الإحرام إلا النساء (الجماع ومقدماته)",
                "يحصل بالرمي وحده ويبيح كل شيء بما فيه النساء",
                "يحصل بالمبيت في مزدلفة ويبيح الطيب فقط",
                "لا يوجد تحلل أصغر وأكبر بل تحلل واحد يوم الثالث عشر"
            ),
            optionsEn = listOf(
                "Achieved by 2 of 3 rites (stoning Jamrat al-Aqabah, shaving/trimming, Tawaf al-Ifadah); lifts all restrictions EXCEPT marital relations",
                "Achieved by stoning alone and lifts everything including marital relations",
                "Achieved at Muzdalifah and allows perfume only",
                "There is only one Tahallul on the 13th"
            ),
            correctIndex = 0,
            explanationAr = "يتحقق التحلل الأول عند الجمهور بفعل اثنين من ثلاثة (رمي جمرة العقبة، الحلق أو التقصير، طواف الإفاضة مع السعي لمن عليه سعي)، فيحل له الطيب والمخيط وكل المحظورات إلا الجماع حتى يفرغ من الثلاثة.",
            explanationEn = "Doing 2 of the 3 rites of Yawm an-Nahr grants Minor Tahallul (lifting all Ihram prohibitions except marital intimacy).",
            referenceAr = "المجموع للنووي والمغني لابن قدامة · كتاب الحج"
        ),
        GrandCompetitionQuestion(
            id = "fq_u05",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في فقه الزكاة: ما النصاب الشرعي لزكاة الزروع والثمار بالكيل النبوي، وما مقدار الواجب فيما سُقي بماء السماء مقارنةً بما سُقي بالنضح (الآلات والمؤنة)؟",
            questionEn = "What is the Nisab of agricultural produce, and what are the Zakat rates for rain-fed vs artificially irrigated crops?",
            optionsAr = listOf(
                "٣ أوسق · ربع العشر (٢.٥٪) للجميع",
                "٥ أوسق (نحو ٦١٢–٦٥٣ كغم) · العُشر (١٠٪) لما سُقي بلا مؤنة، ونصف العُشر (٥٪) لما سُقي بالمؤنة والآلات",
                "١٠ أوسق · الخُمس (٢٠٪) لماء السماء والعشر للآلات",
                "لا نصاب في الزروع بل تجب الزكاة في القليل والكثير بالاتفاق"
            ),
            optionsEn = listOf(
                "3 Awsuq · 2.5% for all",
                "5 Awsuq (~612–653 kg) · 10% (Ushr) for rain-fed, 5% (half-Ushr) for irrigated crops",
                "10 Awsuq · 20% for rain-fed, 10% for irrigated",
                "There is no Nisab for crops by consensus"
            ),
            correctIndex = 1,
            explanationAr = "في الصحيحين: «ليس فيما دون خمسة أوسق صدقة»، وفي البخاري (١٤٨٣): «فيما سقت السماء والعيون أو كان عثرياً العشر، وما سقي بالنضح نصف العشر».",
            explanationEn = "Agreed-upon Hadith sets Nisab at 5 Awsuq; Bukhari (#1483) sets 10% for rain-fed and 5% for irrigated crops.",
            referenceAr = "صحيح البخاري (١٤٨٣ و١٤٨٤) وصحيح مسلم (٩٧٩)"
        ),
        GrandCompetitionQuestion(
            id = "fq_u06",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في العقيدة الإسلامية: ما الكتب السماوية الخمسة التي ورد ذكر أسمائها صراحةً في القرآن الكريم؟",
            questionEn = "Which five revealed scriptures are explicitly mentioned by name in the Holy Quran?",
            optionsAr = listOf(
                "القرآن، التوراة، الإنجيل، الزبور، التلمود",
                "القرآن، التوراة، الإنجيل، الزبور، صحف نوح",
                "القرآن، التوراة، الإنجيل، الزبور، صحف إبراهيم وموسى",
                "القرآن، التوراة، الإنجيل، صحف آدم، صحف إدريس"
            ),
            optionsEn = listOf(
                "Quran, Torah, Injil, Zabur, Talmud",
                "Quran, Torah, Injil, Zabur, Scrolls of Nuh",
                "Quran, Torah, Injil, Zabur, and the Scrolls (Suhuf) of Ibrahim and Musa",
                "Quran, Torah, Injil, Scrolls of Adam and Idris"
            ),
            correctIndex = 2,
            explanationAr = "الكتب والصحف المسمّاة صراحة في القرآن هي: القرآن الكريم، التوراة، الإنجيل، الزبور، وصحف إبراهيم وموسى ﴿صُحُفِ إِبْرَاهِيمَ وَمُوسَىٰ﴾ (الأعلى: ١٩).",
            explanationEn = "The Quran explicitly names the Quran, Tawrat, Injil, Zabur, and the Suhuf of Ibrahim and Musa (Al-A'la 87:19).",
            referenceAr = "سورة الأعلى: ١٩ وسورة النساء: ١٦٣"
        ),

        // SEERAH & SAHABAH HISTORY (6 Ultra-Hard Questions)
        GrandCompetitionQuestion(
            id = "sr_u01",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من الصحابة الثلاثة الذين خُلِّفوا عن غزوة تبوك فهجرهم المسلمون خمسين ليلة حتى نزلت توبتهم في سورة التوبة ﴿وَعَلَى الثَّلَاثَةِ الَّذِينَ خُلِّفُوا﴾؟",
            questionEn = "Who were the exact three Companions left behind from the Expedition of Tabuk whose repentance was revealed in Surah At-Tawbah (9:118)?",
            optionsAr = listOf(
                "كعب بن مالك، هلال بن أمية، مرارة بن الربيع رضي الله عنهم",
                "كعب بن مالك، أبو لبابة، حاطب بن أبي بلتعة",
                "هلال بن أمية، عبد الله بن رواحة، كعب بن زهير",
                "كعب بن مالك، معاذ بن جبل، أبو ذر الغفاري"
            ),
            optionsEn = listOf(
                "Ka'b ibn Malik, Hilal ibn Umayyah, and Murarah ibn ar-Rabi' (RA)",
                "Ka'b ibn Malik, Abu Lubabah, and Hatib ibn Abi Balta'ah",
                "Hilal ibn Umayyah, Abdullah ibn Rawahah, and Ka'b ibn Zuhayr",
                "Ka'b ibn Malik, Mu'adh ibn Jabal, and Abu Dharr"
            ),
            correctIndex = 0,
            explanationAr = "هم الثلاثة الصادقون: كعب بن مالك، ومرارة بن الربيع، وهلال بن أمية رضي الله عنهم؛ وقد وردت قصتهم العظيمة بطولها في صحيح البخاري (٤٤١٨) وصحيح مسلم (٢٧٦٩).",
            explanationEn = "Ka'b ibn Malik, Hilal ibn Umayyah, and Murarah ibn ar-Rabi' (RA), recorded in full in Bukhari (#4418) and Muslim (#2769).",
            referenceAr = "صحيح البخاري (٤٤١٨) وصحيح مسلم (٢٧٦٩)"
        ),
        GrandCompetitionQuestion(
            id = "sr_u02",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من هو الصحابي الذي عُرف بـ (أمين هذه الأمة)، ومن هو الصحابي الذي عُرف بـ (حبر الأمة وترجمان القرآن)، ومن عُرف بـ (صاحب سرّ رسول الله ﷺ) بالترتيب؟",
            questionEn = "In exact order, which Companions held the titles: 'Trustworthy of this Ummah', 'Scholar/Interpreter of the Quran', and 'Keeper of the Prophet's Secret'?",
            optionsAr = listOf(
                "أبو بكر، زيد بن ثابت، أنس بن مالك",
                "أبو عبيدة بن الجراح، عبد الله بن عباس، حذيفة بن اليمان رضي الله عنهم",
                "عمر بن الخطاب، عبد الله بن مسعود، أبو هريرة",
                "سعد بن أبي وقاص، أُبيّ بن كعب، معاذ بن جبل"
            ),
            optionsEn = listOf(
                "Abu Bakr, Zayd ibn Thabit, Anas ibn Malik",
                "Abu Ubaydah ibn al-Jarrah, Abdullah ibn Abbas, and Hudhayfah ibn al-Yaman (RA)",
                "Umar ibn al-Khattab, Ibn Mas'ud, Abu Hurayrah",
                "Sa'd ibn Abi Waqqas, Ubayy ibn Ka'b, Mu'adh ibn Jabal"
            ),
            correctIndex = 1,
            explanationAr = "أمين هذه الأمة: أبو عبيدة عامر بن الجراح (متفق عليه)، حبر الأمة وترجمان القرآن: عبد الله بن عباس، وصاحب سرّ رسول الله ﷺ في أسماء المنافقين والفتن: حذيفة بن اليمان رضي الله عنهم.",
            explanationEn = "Abu Ubaydah (Amin al-Ummah), Ibn Abbas (Habr al-Ummah), and Hudhayfah ibn al-Yaman (Sahib Sirr Rasulillah ﷺ).",
            referenceAr = "صحيح البخاري (٣٧٤٤ و٣٧٤٥) وسير أعلام النبلاء"
        ),
        GrandCompetitionQuestion(
            id = "sr_u03",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في غزوة مؤتة (السنة الثامنة للهجرة)، عيّن النبي ﷺ ثلاثة قادة على الترتيب قبل خروج الجيش ثم استُشهدوا جميعاً — من هم بالترتيب الصحيح، ومن أخذ الراية رابعاً وأنقذ الجيش؟",
            questionEn = "At the Battle of Mu'tah (8 AH), who were the three appointed commanders in exact order, and who took the banner fourth to save the army?",
            optionsAr = listOf(
                "جعفر بن أبي طالب، ثم زيد بن حارثة، ثم خالد بن الوليد، ثم عبد الله بن رواحة",
                "خالد بن الوليد، ثم زيد بن حارثة، ثم جعفر بن أبي طالب، ثم أبو عبيدة",
                "زيد بن حارثة، ثم جعفر بن أبي طالب، ثم عبد الله بن رواحة، ثم أخذ الراية خالد بن الوليد رضي الله عنهم",
                "زيد بن حارثة، ثم عبد الله بن رواحة، ثم جعفر بن أبي طالب، ثم عمرو بن العاص"
            ),
            optionsEn = listOf(
                "Ja'far, then Zayd, then Khalid, then Ibn Rawahah",
                "Khalid, then Zayd, then Ja'far, then Abu Ubaydah",
                "Zayd ibn Harithah, then Ja'far ibn Abi Talib, then Abdullah ibn Rawahah, then Khalid ibn al-Walid (RA)",
                "Zayd, then Ibn Rawahah, then Ja'far, then Amr ibn al-As"
            ),
            correctIndex = 2,
            explanationAr = "في صحيح البخاري (٤٢٦١ و٤٢٦٢): أمّر النبي ﷺ زيد بن حارثة، فإن قُتل فجعفر، فإن قُتل فعبد الله بن رواحة، فلما استشهدوا أخذ الراية سيف من سيوف الله (خالد بن الوليد) ففتح الله على يديه.",
            explanationEn = "Bukhari (#4261–4262): Zayd -> Ja'far -> Abdullah ibn Rawahah -> Khalid ibn al-Walid (Sayfullah).",
            referenceAr = "صحيح البخاري (٤٢٦١–٤٢٦٢) · كتاب المغازي"
        ),
        GrandCompetitionQuestion(
            id = "sr_u04",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من هو الصحابي الذي أُطلق عليه (غسيل الملائكة) يوم أُحد، ومن الصحابي الذي اهتزّ لموته عرش الرحمن؟",
            questionEn = "Which Companion was washed by the angels at Uhud, and for whose death did the Throne of the Most Merciful shake?",
            optionsAr = listOf(
                "مصعب بن عمير، وحمزة بن عبد المطلب",
                "خبيب بن عدي، وجعفر بن أبي طالب",
                "أنس بن النضر، وسعد بن عبادة",
                "حنظلة بن أبي عامر (غسيل الملائكة)، وسعد بن معاذ رضي الله عنه (اهتز لموته عرش الرحمن)"
            ),
            optionsEn = listOf(
                "Mus'ab ibn Umayr, and Hamzah ibn Abd al-Muttalib",
                "Khubayb ibn Adi, and Ja'far ibn Abi Talib",
                "Anas ibn an-Nadr, and Sa'd ibn Ubadah",
                "Hanzalah ibn Abi Amir (washed by angels), and Sa'd ibn Mu'adh (RA) (the Throne shook)"
            ),
            correctIndex = 3,
            explanationAr = "حنظلة بن أبي عامر خرج إلى أحد جُنُباً حين سمع النداء فغسّلته الملائكة، وسعد بن معاذ سيد الأوس قال فيه النبي ﷺ في الصحيحين (البخاري ٣٨٠٣ ومسلم ٢٤٦٦): «اهتز عرش الرحمن لموت سعد بن معاذ».",
            explanationEn = "Hanzalah ibn Abi Amir was washed by angels at Uhud, and the Throne shook at the death of Sa'd ibn Mu'adh (Bukhari #3803, Muslim #2466).",
            referenceAr = "صحيح البخاري (٣٨٠٣) وصحيح مسلم (٢٤٦٦)"
        ),
        GrandCompetitionQuestion(
            id = "sr_u05",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "في غزوة بدر الكبرى (١٧ رمضان السنة ٢ هـ): من الصحابي الذي أشار على النبي ﷺ بتغيير موضع معسكر الجيش إلى أقرب ماء من القوم وتغوير ما وراءه؟",
            questionEn = "At the Battle of Badr (2 AH), which Companion advised the Prophet ﷺ to relocate the camp to the nearest water well to Quraysh?",
            optionsAr = listOf(
                "الحُباب بن المنذر بن الجموح رضي الله عنه",
                "سلمان الفارسي رضي الله عنه",
                "سعد بن معاذ رضي الله عنه",
                "المقداد بن عمرو رضي الله عنه"
            ),
            optionsEn = listOf(
                "Al-Hubab ibn al-Mundhir (RA)",
                "Salman al-Farsi (RA)",
                "Sa'd ibn Mu'adh (RA)",
                "Al-Miqdad ibn Amr (RA)"
            ),
            correctIndex = 0,
            explanationAr = "سأل الحباب بن المنذر رضي الله عنه النبي ﷺ: أهو منزل أنزلكه الله أم هو الرأي والحرب والمكيدة؟ فلما قال ﷺ «بل هو الرأي والحرب والمكيدة» أشار بالنزول عند أدنى ماء من القوم فأخذ النبي ﷺ بمشورته.",
            explanationEn = "Al-Hubab ibn al-Mundhir (RA) famously asked if the campsite was divine revelation or strategy, and the Prophet ﷺ adopted his tactical plan.",
            referenceAr = "السيرة النبوية لابن هشام وزاد المعاد لابن القيم"
        ),
        GrandCompetitionQuestion(
            id = "sr_u06",
            category = CompetitionCategory.SEERAH_HISTORY,
            difficulty = CompetitionDifficulty.SCHOLAR,
            questionAr = "من آخر من مات من الصحابة رضي الله عنهم على الإطلاق على الراجح عند أئمة الحديث والتاريخ (توفي نحو سنة ١١٠ هـ بمكة)؟",
            questionEn = "Who is widely recognized by Hadith historians as the very last surviving Companion of the Prophet ﷺ (d. ~110 AH in Makkah)?",
            optionsAr = listOf(
                "أنس بن مالك رضي الله عنه (بالبصرة سنة ٩٣ هـ)",
                "أبو الطفيل عامر بن واثلة الليثي رضي الله عنه",
                "سهل بن سعد الساعدي رضي الله عنه (بالمدينة سنة ٩١ هـ)",
                "عبد الله بن أبي أوفى رضي الله عنه (بالكوفة سنة ٨٧ هـ)"
            ),
            optionsEn = listOf(
                "Anas ibn Malik (RA) (Basrah, 93 AH)",
                "Abu at-Tufayl Amir ibn Wathilah al-Laythi (RA)",
                "Sahl ibn Sa'd as-Sa'idi (RA) (Madinah, 91 AH)",
                "Abdullah ibn Abi Awfa (RA) (Kufah, 87 AH)"
            ),
            correctIndex = 1,
            explanationAr = "أجمع أئمة الحديث (ومنهم الإمام مسلم في صحيحه ٢٣٤٠ وابن حجر في الإصابة) على أن آخر الصحابة موتاً مطلقاً هو أبو الطفيل عامر بن واثلة الليثي رضي الله عنه، وتوفي بمكة سنة ١١٠ هـ تقريباً.",
            explanationEn = "Imam Muslim (#2340) and Ibn Hajar confirm Abu at-Tufayl Amir ibn Wathilah (RA) was the last Companion to pass away (~110 AH).",
            referenceAr = "صحيح مسلم (٢٣٤٠) والإصابة لابن حجر"
        )
    )

    val allUltraHardQuestions: List<GrandCompetitionQuestion> =
        sahihainUltraHardQuestions + eliteMultiDomainUltraHardQuestions
}
