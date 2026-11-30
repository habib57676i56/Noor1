package com.example.domain.competition

/**
 * 56 Specialized Ultra-Hard Scholarly Questions covering the exact core disciplines:
 * 1. Hadith Completion + Companion Narrator + Compiler/Mukhrij (18 Qs — تكملة الحديث + اسم الراوي + المُخرِّج)
 * 2. Fiqh Shar'i Legal Rulings (16 Qs — الأحكام الشرعية الدقيقة في الفقه)
 * 3. Quran Verse Completion & Mutashabihat (10 Qs — تكملة الآيات المتشابهة)
 * 4. Applied Quranic Tajweed — Hafs 'an 'Asim (12 Qs — أحكام التجويد الدقيقة)
 *
 * Note: Every question's 4 options are automatically shuffled with balanced slot distribution
 * across rows [0, 1, 2, 3] on every single attempt by [GrandCompetitionEngine.buildQuestionSet].
 */
object SpecializedScholarlyQuestionBank {

    // =========================================================================
    // 1. HADITH COMPLETION, NARRATOR & MUKHRIJ (18 Ultra-Hard Questions)
    // =========================================================================
    val hadithCompletionAndIsnadQuestions: List<GrandCompetitionQuestion> = listOf(
        // --- A. Hadith Text Completion with Narrator & Mukhrij (10 Qs) ---
        GrandCompetitionQuestion(
            id = "hd_cmp_01",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث المتفق عليه (عن أنس بن مالك): «ثَلاثٌ مَن كُنَّ فيهِ وجدَ حلاوةَ الإيمانِ: أنْ يَكونَ اللَّهُ ورَسولُهُ أحَبَّ إلَيْهِ ممَّا سِواهُما، وأنْ يُحِبَّ المَرْءَ لا يُحِبُّهُ إلَّا لِلَّهِ...»",
            questionEn = "Complete the agreed-upon Hadith (Anas ibn Malik): 'Whoever has three traits tastes the sweetness of faith: Allah and His Messenger are dearer to him than all else, he loves a person only for Allah's sake, and...'",
            optionsAr = listOf(
                "«وأنْ يَكْرَهَ أنْ يَعُودَ في الكُفْرِ كَما يَكْرَهُ أنْ يُقْذَفَ في النَّارِ»",
                "«وأنْ يُحِبَّ لأخيهِ المسلمِ ما يُحِبُّ لنفسِهِ من الخيرِ»",
                "«وأنْ يُقيمَ الصلاةَ ويُؤتيَ الزكاةَ ويَصومَ رمضانَ إيماناً واحتساباً»",
                "«وأنْ يَصبرَ على البلاءِ ويَشكرَ عندَ الرخاءِ»"
            ),
            optionsEn = listOf(
                "'And he hates to return to disbelief as he hates to be thrown into the Fire'",
                "'And he loves for his brother what he loves for himself'",
                "'And he establishes prayer and gives Zakat faithfully'",
                "'And he remains patient in hardship and grateful in ease'"
            ),
            correctIndex = 0,
            explanationAr = "التكملة الصحيحة: «وأنْ يَكْرَهَ أنْ يَعُودَ في الكُفْرِ كَما يَكْرَهُ أنْ يُقْذَفَ في النَّارِ» (وفي رواية البخاري: بعد إذ أنقذه الله منه). الراوي: أنس بن مالك رضي الله عنه · المُخرِّج: متفق عليه (البخاري ١٦، مسلم ٤٣).",
            explanationEn = "Exact completion: '...and hates to return to disbelief as he hates to be cast into the Fire.' Narrator: Anas ibn Malik (RA) · Source: Agreed upon (Bukhari #16, Muslim #43).",
            referenceAr = "الراوي: أنس بن مالك · المُخرِّج: متفق عليه (البخاري ١٦، مسلم ٤٣)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_02",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل حديث السبعة الذين يظلهم الله (عن أبي هريرة، متفق عليه): «...ورَجُلٌ تَصَدَّقَ بصَدَقَةٍ فأخْفاها حتَّى...»",
            questionEn = "Complete the agreed-upon Hadith of the Seven Shaded by Allah (Abu Hurayrah): '...a man who gives charity so secretly that...'",
            optionsAr = listOf(
                "«لا يَراها أحدٌ مِن أهلِ بَيْتِهِ، ورَجُلٌ قامَ الليلَ والناسُ نِيامٌ»",
                "«لا تَعْلَمَ شِمالُهُ ما تُنْفِقُ يَمِينُهُ، ورَجُلٌ ذَكَرَ اللَّهَ خالِياً ففاضَتْ عَيْناهُ»",
                "«لا تَعْلَمَ يَمِينُهُ ما تُنْفِقُ شِمالُهُ، ورَجُلٌ صامَ النهارَ للهِ وحدَهُ»",
                "«لا يَعْرِفُها إلَّا المَلَكانِ، ورَجُلٌ بَكَى مِن خَشْيَةِ اللَّهِ في المَلأِ»"
            ),
            optionsEn = listOf(
                "'No one in his household sees it, and a man who prays at night'",
                "'His left hand does not know what his right hand spends, and a man who remembers Allah in seclusion and his eyes overflow'",
                "'His right hand does not know what his left hand spends, and a man who fasts'",
                "'Only the two angels know it, and a man who weeps publicly'"
            ),
            correctIndex = 1,
            explanationAr = "التكملة الصحيحة في البخاري (٦٦٠) ومسلم (١٠٣١): «حتَّى لا تَعْلَمَ شِمالُهُ ما تُنْفِقُ يَمِينُهُ، ورَجُلٌ ذَكَرَ اللَّهَ خالِياً ففاضَتْ عَيْناهُ» (لاحظ: في رواية مسلم المقلوبة عن بعض الرواة وردت «لا تعلم يمينه» لكن المحفوظ الأشهر المتفق عليه «لا تعلم شماله ما تنفق يمينه» وتتمته «ورجل ذكر الله خالياً ففاضت عيناه»). الراوي: أبو هريرة · المُخرِّج: متفق عليه.",
            explanationEn = "Exact wording: 'his left hand does not know what his right hand spends, and a man who remembers Allah in solitude and his eyes overflow.' Narrator: Abu Hurayrah (RA) · Source: Bukhari #660, Muslim #1031.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: متفق عليه (البخاري ٦٦٠، مسلم ١٠٣١)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_03",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل حديث صحيح مسلم (رقم ٢٥٦٤ عن أبي هريرة): «لا تَحاسَدُوا، ولا تَناجَشُوا، ولا تَباغَضُوا، ولا تَدابَرُوا، ولا يَبِعْ بَعْضُكُمْ على بَيْعِ بَعْضٍ، وكُونُوا عِبادَ اللَّهِ إخْواناً...»",
            questionEn = "Complete the Sahih Muslim Hadith (#2564, Abu Hurayrah): 'Do not envy one another, do not inflate prices, do not hate one another... and be servants of Allah as brothers...'",
            optionsAr = listOf(
                "«المُسْلِمُ أخُو المُسْلِمِ، لا يَغُشُّهُ ولا يَغْتابُهُ ولا يَضْرِبُهُ، الإيمانُ في القَلْبِ»",
                "«المُؤْمِنُ مِرْآةُ المُؤْمِنِ، يَنصَحُ لَهُ في الغَيْبِ والشَّهادَةِ»",
                "«المُسْلِمُ أخُو المُسْلِمِ، لا يَظْلِمُهُ ولا يَخْذُلُهُ ولا يَحْقِرُهُ، التَّقْوَى هاهُنا — ويُشيرُ إلى صَدْرِهِ ثلاثَ مرَّاتٍ»",
                "«المُسْلِمُ مَن سَلِمَ المُسْلِمُونَ مِن لِسانِهِ ويَدِهِ، والمُهاجِرُ مَن هَجَرَ ما نَهَى اللَّهُ عَنْهُ»"
            ),
            optionsEn = listOf(
                "'A Muslim is the brother of a Muslim: he does not cheat, backbite, or strike him'",
                "'A believer is the mirror of his brother in absence and presence'",
                "'A Muslim is the brother of a Muslim: he does not wrong him, forsake him, or despise him. Taqwa is right here—pointing to his chest three times'",
                "'A Muslim is the one from whose tongue and hand Muslims are safe'"
            ),
            correctIndex = 2,
            explanationAr = "التكملة الصحيحة: «المُسْلِمُ أخُو المُسْلِمِ، لا يَظْلِمُهُ ولا يَخْذُلُهُ ولا يَحْقِرُهُ، التَّقْوَى هاهُنا — ويُشيرُ إلى صَدْرِهِ ثلاثَ مرَّاتٍ — بِحَسْبِ امْرِئٍ مِنَ الشَّرِّ أنْ يَحْقِرَ أخاهُ المُسْلِمَ». الراوي: أبو هريرة رضي الله عنه · المُخرِّج: انفرد به الإمام مسلم بتمامه (٢٥٦٤).",
            explanationEn = "Exact completion: 'A Muslim is the brother of a Muslim: he does not wrong him, forsake him, or despise him. Taqwa is here (pointing to his chest 3 times).' Narrator: Abu Hurayrah · Source: Sahih Muslim #2564.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: صحيح مسلم (٢٥٦٤)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_04",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث المتفق عليه (عن أبي موسى الأشعري): «إنَّما مَثَلُ الجَلِيسِ الصَّالِحِ والجَلِيسِ السَّوْءِ كَحامِلِ المِسْكِ ونافِخِ الكِيرِ؛ فَحامِلُ المِسْكِ: إمَّا أنْ يُحْذِيَكَ، وإمَّا أنْ تَبْتاعَ منه، وإمَّا...»",
            questionEn = "Complete the agreed-upon Hadith (Abu Musa al-Ash'ari): 'The parable of the good and bad companion is like the musk bearer and the blacksmith's bellows; the musk bearer either gives you some, sells you some, or...'",
            optionsAr = listOf(
                "«أنْ يُعَلِّمَكَ صِنْعَتَهُ، ونافِخُ الكِيرِ: إمَّا أنْ يُؤْذِيَ عَيْنَكَ أوْ يَحْرِقَ يَدَكَ»",
                "«أنْ يَصْحَبَكَ إلى الخَيْرِ، ونافِخُ الكِيرِ: يُسَوِّدُ وَجْهَكَ بِالدُّخانِ»",
                "«أنْ تَجْلِسَ في ظِلِّهِ، ونافِخُ الكِيرِ: يُفْسِدُ مَتاعَكَ»",
                "«أنْ تَجِدَ منه رِيحاً طَيِّبَةً، ونافِخُ الكِيرِ: إمَّا أنْ يُحْرِقَ ثِيابَكَ، وإمَّا أنْ تَجِدَ رِيحاً خَبِيثَةً»"
            ),
            optionsEn = listOf(
                "'Teaches you his trade, while the bellows harms your eyes'",
                "'Accompanies you to good, while the bellows blackens your face'",
                "'Lets you sit in his shade, while the bellows ruins your goods'",
                "'You find a pleasant fragrance from him; and the bellows either burns your clothes or you find a foul odor'"
            ),
            correctIndex = 3,
            explanationAr = "التكملة الصحيحة: «وإمَّا أنْ تَجِدَ منه رِيحاً طَيِّبَةً، ونافِخُ الكِيرِ: إمَّا أنْ يُحْرِقَ ثِيابَكَ، وإمَّا أنْ تَجِدَ رِيحاً خَبِيثَةً». الراوي: أبو موسى الأشعري رضي الله عنه · المُخرِّج: متفق عليه (البخاري ٥٥٣٤، مسلم ٢٦٢٨).",
            explanationEn = "Exact completion: '...or you catch a pleasant scent from him; and the bellows either burns your garment or gives off a foul odor.' Narrator: Abu Musa al-Ash'ari · Source: Bukhari #5534, Muslim #2628.",
            referenceAr = "الراوي: أبو موسى الأشعري · المُخرِّج: متفق عليه (البخاري ٥٥٣٤، مسلم ٢٦٢٨)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_05",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل حديث السبع الموبقات (عن أبي هريرة، متفق عليه): «الشِّرْكُ باللَّهِ، والسِّحْرُ، وقَتْلُ النَّفْسِ الَّتي حَرَّمَ اللَّهُ إلَّا بالحَقِّ، وأَكْلُ الرِّبا، وأَكْلُ مالِ اليَتِيمِ، والتَّوَلِّي يَومَ الزَّحْفِ، و...»",
            questionEn = "Complete the 7th destructive sin in the agreed-upon Hadith of As-Sab' al-Mubiqat (Abu Hurayrah): Shirk, magic, unlawful killing, Riba, consuming the orphan's wealth, fleeing battle, and...",
            optionsAr = listOf(
                "«قَذْفُ المُحْصَناتِ المُؤْمِناتِ الغافِلاتِ»",
                "«عُقُوقُ الوالِدَيْنِ وشَهادَةُ الزُّورِ»",
                "«شُرْبُ الخَمْرِ ولَعِبُ المَيْسِرِ»",
                "«قَطِيعَةُ الرَّحِمِ والتَّفْرِيقُ بَينَ المُسْلِمِينَ»"
            ),
            optionsEn = listOf(
                "'Slandering chaste, believing, unsuspecting women'",
                "'Disobedience to parents and false testimony'",
                "'Drinking intoxicants and gambling'",
                "'Severing ties of kinship'"
            ),
            correctIndex = 0,
            explanationAr = "السابعة بنص الحديث المتفق عليه هي: «وقَذْفُ المُحْصَناتِ المُؤْمِناتِ الغافِلاتِ» (أما عقوق الوالدين وشهادة الزور فذكرتا في حديث «أكبر الكبائر» عن أبي بكرة). الراوي: أبو هريرة · المُخرِّج: متفق عليه (البخاري ٢٧٦٦، مسلم ٨٩).",
            explanationEn = "The 7th Mubiqah is slandering chaste, believing, unsuspecting women. Narrator: Abu Hurayrah (RA) · Source: Bukhari #2766, Muslim #89.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: متفق عليه (البخاري ٢٧٦٦، مسلم ٨٩)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_06",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث المتفق عليه (عن عدي بن حاتم الطائي): «ما مِنكُم مِن أحَدٍ إلَّا سَيُكَلِّمُهُ رَبُّهُ لَيْسَ بيْنَهُ وبيْنَهُ تَرْجُمانٌ... فاتَّقُوا النَّارَ ولو بشِقِّ تَمْرَةٍ، فمَن لم يَجِدْ...»",
            questionEn = "Complete the agreed-upon Hadith (Adi ibn Hatim): 'Shield yourselves from the Fire even with half a date; and whoever cannot find even that...'",
            optionsAr = listOf(
                "«فَبِتَسْبِيحَةٍ في السَّحَرِ»",
                "«فَبِكَلِمَةٍ طَيِّبَةٍ»",
                "«فَبِصَلاةِ رَكْعَتَيْنِ في جَوْفِ اللَّيْلِ»",
                "«فَبِتَبَسُّمٍ في وَجْهِ أخِيهِ»"
            ),
            optionsEn = listOf(
                "'Then with a Tasbih at dawn'",
                "'Then with a kind/good word'",
                "'Then with two Rak'ahs at night'",
                "'Then with a smile to his brother'"
            ),
            correctIndex = 1,
            explanationAr = "التكملة الصحيحة: «فمَن لم يَجِدْ فَبِكَلِمَةٍ طَيِّبَةٍ». الراوي: عدي بن حاتم الطائي رضي الله عنه · المُخرِّج: متفق عليه (البخاري ٦٠٢٣ و٧٥١٢، مسلم ١٠١٦).",
            explanationEn = "Exact completion: '...then with a good word (Fa-bi-kalimatin tayyibah).' Narrator: Adi ibn Hatim (RA) · Source: Bukhari #6023, Muslim #1016.",
            referenceAr = "الراوي: عدي بن حاتم · المُخرِّج: متفق عليه (البخاري ٦٠٢٣، مسلم ١٠١٦)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_07",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث الجامع في صحيح مسلم (رقم ٢٦٩٩ عن أبي هريرة): «مَن نَفَّسَ عن مُؤْمِنٍ كُرْبَةً مِن كُرَبِ الدُّنْيا نَفَّسَ اللَّهُ عنْه كُرْبَةً مِن كُرَبِ يَومِ القِيامَةِ، ومَن يَسَّرَ على مُعْسِرٍ يَسَّرَ اللَّهُ عليه في الدُّنْيا والآخِرَةِ، ومَن سَتَرَ مُسْلِماً سَتَرَهُ اللَّهُ في الدُّنْيا والآخِرَةِ، و...»",
            questionEn = "Complete the comprehensive Hadith in Sahih Muslim (#2699, Abu Hurayrah): '...Whoever conceals a Muslim, Allah conceals him in this world and the Hereafter; and...'",
            optionsAr = listOf(
                "«مَن أعانَ ضَعِيفاً كَتَبَ اللَّهُ لَهُ أجْرَ شَهِيدٍ»",
                "«لا يَزالُ المُؤْمِنُ في ظِلِّ صَدَقَتِهِ يَومَ القِيامَةِ»",
                "«اللَّهُ في عَوْنِ العَبْدِ ما كانَ العَبْدُ في عَوْنِ أخِيهِ»",
                "«أحَبُّ الأعمالِ إلى اللَّهِ سُرُورٌ تُدْخِلُهُ على مُسْلِمٍ»"
            ),
            optionsEn = listOf(
                "'Whoever assists the weak receives a martyr's reward'",
                "'The believer remains under the shade of his charity'",
                "'Allah is in the aid of the servant so long as the servant is in the aid of his brother'",
                "'The most beloved deed is bringing joy to a Muslim'"
            ),
            correctIndex = 2,
            explanationAr = "التكملة الصحيحة بنص صحيح مسلم: «واللَّهُ في عَوْنِ العَبْدِ ما كانَ العَبْدُ في عَوْنِ أخِيهِ، ومَن سَلَكَ طَرِيقاً يَلْتَمِسُ فيهِ عِلْماً سَهَّلَ اللَّهُ لَهُ بهِ طَرِيقاً إلى الجَنَّةِ...». الراوي: أبو هريرة · المُخرِّج: انفرد به الإمام مسلم بتمامه (٢٦٩٩).",
            explanationEn = "Exact continuation: 'And Allah is in the aid of the servant as long as the servant is in the aid of his brother.' Narrator: Abu Hurayrah · Source: Sahih Muslim #2699.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: صحيح مسلم (٢٦٩٩)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_08",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل حديث علامات المنافق (عن عبد الله بن عمرو، متفق عليه): «أرْبَعٌ مَن كُنَّ فيه كانَ مُنافِقاً خالِصاً، ومَن كانَتْ فيه خَصْلَةٌ منهنَّ كانَتْ فيه خَصْلَةٌ مِنَ النِّفاقِ حتَّى يَدَعَها: إذا اؤْتُمِنَ خانَ، وإذا حَدَّثَ كَذَبَ، وإذا عاهَدَ غَدَرَ...»",
            questionEn = "Complete the 4th trait in the agreed-upon Hadith of Hypocrisy (Abdullah ibn Amr): when entrusted he betrays, when he speaks he lies, when he makes a covenant he breaks it, and...",
            optionsAr = listOf(
                "«وإذا وعَدَ أخْلَفَ»",
                "«وإذا غَضِبَ ظَلَمَ»",
                "«وإذا سُئِلَ بَخِلَ»",
                "«وإذا خاصَمَ فَجَرَ»"
            ),
            optionsEn = listOf(
                "'When he promises he breaks it'",
                "'When he gets angry he wrongs others'",
                "'When asked he is stingy'",
                "'When he disputes he behaves wickedly (Fajara)'"
            ),
            correctIndex = 3,
            explanationAr = "في حديث الأربع عن عبد الله بن عمرو بن العاص (البخاري ٣٤، مسلم ٥٨): الخصلة الرابعة هي «وإذا خاصَمَ فَجَرَ» (أما «إذا وعد أخلف» ففي حديث الثلاث عن أبي هريرة). الراوي: عبد الله بن عمرو · المُخرِّج: متفق عليه.",
            explanationEn = "The 4th sign in Abdullah ibn Amr's narration is 'when he quarrels he acts wickedly (Fajara)'. Narrator: Abdullah ibn Amr · Source: Bukhari #34, Muslim #58.",
            referenceAr = "الراوي: عبد الله بن عمرو · المُخرِّج: متفق عليه (البخاري ٣٤، مسلم ٥٨)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_09",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث المتفق عليه (عن أبي هريرة): «لَيْسَ الشَّدِيدُ بالصُّرَعَةِ، إنَّما الشَّدِيدُ...» وما معنى «الصُّرَعَة»؟",
            questionEn = "Complete the agreed-upon Hadith (Abu Hurayrah): 'The strong one is not the one who overcomes people by wrestling (As-Sura'ah); rather, the strong one is...'",
            optionsAr = listOf(
                "«الَّذي يَمْلِكُ نَفْسَهُ عِنْدَ الغَضَبِ» · والصُّرَعَة: الذي يَصْرَعُ الناسَ بقُوَّتِهِ في المُصارَعة",
                "«الَّذي يَغْلِبُ نَفْسَهُ عِنْدَ الشَّهْوَةِ» · والصُّرَعَة: السريع في الجري",
                "«الَّذي يَثْبُتُ في ساحةِ القِتالِ» · والصُّرَعَة: حامل السلاح الثقيل",
                "«الَّذي يَقُومُ اللَّيْلَ ولا يَفْتُرُ» · والصُّرَعَة: كثير السهر"
            ),
            optionsEn = listOf(
                "'The one who controls himself at the time of anger' · As-Sura'ah means a powerful wrestler",
                "'The one who conquers desire' · As-Sura'ah means a fast runner",
                "'The one steadfast in battle' · As-Sura'ah means carrying heavy armor",
                "'The one who prays all night' · As-Sura'ah means staying awake"
            ),
            correctIndex = 0,
            explanationAr = "التكملة الصحيحة: «إنَّما الشَّدِيدُ الَّذي يَمْلِكُ نَفْسَهُ عِنْدَ الغَضَبِ». الراوي: أبو هريرة رضي الله عنه · المُخرِّج: متفق عليه (البخاري ٦١١٤، مسلم ٢٦٠٩).",
            explanationEn = "Exact completion: '...the one who controls himself when angry.' Narrator: Abu Hurayrah (RA) · Source: Bukhari #6114, Muslim #2609.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: متفق عليه (البخاري ٦١١٤، مسلم ٢٦٠٩)"
        ),
        GrandCompetitionQuestion(
            id = "hd_cmp_10",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الحديث · الراوي والمُخرِّج",
            subtopicEn = "Hadith Completion · Narrator & Source",
            questionAr = "أكمل الحديث المتفق عليه (عن أبي هريرة): «مَن كانَ يُؤْمِنُ باللَّهِ واليَومِ الآخِرِ فَلْيَقُلْ خَيْراً أوْ لِيَصْمُتْ، ومَن كانَ يُؤْمِنُ باللَّهِ واليَومِ الآخِرِ فَلْيُكْرِمْ جارَهُ، ومَن كانَ يُؤْمِنُ باللَّهِ واليَومِ الآخِرِ...»",
            questionEn = "Complete the third clause of the agreed-upon Hadith (Abu Hurayrah): '...speak good or remain silent... honor his neighbor... and whoever believes in Allah and the Last Day...'",
            optionsAr = listOf(
                "«فَلْيَصِلْ رَحِمَهُ» (فقط، دون ذكر الضيف في هذا اللفظ)",
                "«فَلْيُكْرِمْ ضَيْفَهُ»",
                "«فَلْيَبَرَّ والِدَيْهِ»",
                "«فَلْيَتَصَدَّقْ مِن مالِهِ»"
            ),
            optionsEn = listOf(
                "'Let him uphold kinship ties' (only, without mention of the guest)",
                "'Let him honor his guest (Fal-yukrim dayfahu)'",
                "'Let him honor his parents'",
                "'Let him give charity from his wealth'"
            ),
            correctIndex = 1,
            explanationAr = "الخصال الثلاث في هذا الحديث (البخاري ٦٠١٨، مسلم ٤٧): «فليقل خيراً أو ليصمت»، و«فليكرم جاره» (أو «فلا يؤذ جاره»)، و«فليكرم ضيفه» (ووردت «فليصل رحمه» في رواية أخرى في البخاري ٦١٣٨ مع «فليكرم ضيفه»). الراوي: أبو هريرة · المُخرِّج: متفق عليه.",
            explanationEn = "The third clause in Bukhari #6018 & Muslim #47 is 'let him honor his guest'. Narrator: Abu Hurayrah (RA) · Source: Agreed upon.",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: متفق عليه (البخاري ٦٠١٨، مسلم ٤٧)"
        ),

        // --- B. Exact Companion Narrator & Mukhrij in Sahihain (8 Qs) ---
        GrandCompetitionQuestion(
            id = "hd_nm_01",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «إنَّ الحَلالَ بَيِّنٌ وإنَّ الحَرامَ بَيِّنٌ، وبيْنَهُما مُشْتَبِهاتٌ لا يَعْلَمُهُنَّ كَثِيرٌ مِنَ النَّاسِ... ألا وإنَّ في الجَسَدِ مُضْغَةً» — من الصحابي راويه، وما مُخرِّجه؟",
            questionEn = "Who is the Companion narrator and what is the compiler/source (Mukhrij) of 'The lawful is clear and the unlawful is clear... there is a morsel of flesh in the body'?",
            optionsAr = listOf(
                "الراوي: عبد الله بن مسعود · المُخرِّج: انفرد به مسلم",
                "الراوي: أبو الدرداء · المُخرِّج: انفرد به البخاري",
                "الراوي: النُّعْمان بن بَشِير رضي الله عنهما · المُخرِّج: متفق عليه (البخاري ٥٢، مسلم ١٥٩٩)",
                "الراوي: أبو هريرة رضي الله عنه · المُخرِّج: متفق عليه"
            ),
            optionsEn = listOf(
                "Narrator: Ibn Mas'ud · Mukhrij: Muslim only",
                "Narrator: Abu ad-Darda · Mukhrij: Bukhari only",
                "Narrator: An-Nu'man ibn Bashir (RA) · Mukhrij: Agreed upon (Bukhari #52, Muslim #1599)",
                "Narrator: Abu Hurayrah (RA) · Mukhrij: Agreed upon"
            ),
            correctIndex = 2,
            explanationAr = "الراوي هو الصحابي الجليل النعمان بن بشير الأنصاري رضي الله عنهما (أول مولود للأنصار بعد الهجرة)، والمُخرِّج: متفق عليه في صحيح البخاري (٥٢ و٢٠٥١) وصحيح مسلم (١٥٩٩).",
            explanationEn = "Narrated by An-Nu'man ibn Bashir (RA) and agreed upon in Sahih al-Bukhari (#52) and Sahih Muslim (#1599).",
            referenceAr = "الراوي: النعمان بن بشير · المُخرِّج: متفق عليه (البخاري ٥٢، مسلم ١٥٩٩)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_02",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «البِرُّ حُسْنُ الخُلُقِ، والإثْمُ ما حاكَ في صَدْرِكَ وكَرِهْتَ أنْ يَطَّلِعَ عليه النَّاسُ» — من الصحابي راويه، وما مُخرِّجه في الصحيحين؟",
            questionEn = "Who is the Companion narrator and exact Mukhrij of 'Righteousness is good character, and sin is what wavers in your chest and you hate for people to know'?",
            optionsAr = listOf(
                "الراوي: وابِصة بن معبد فقط · المُخرِّج: متفق عليه",
                "الراوي: أبو ذر الغفاري · المُخرِّج: انفرد به البخاري",
                "الراوي: معاذ بن جبل · المُخرِّج: متفق عليه",
                "الراوي: النَّوَّاس بن سَمْعان الأنصاري رضي الله عنه · المُخرِّج: انفرد به الإمام مسلم (٢٥٥٣)"
            ),
            optionsEn = listOf(
                "Narrator: Wabisah ibn Ma'bad only · Mukhrij: Agreed upon",
                "Narrator: Abu Dharr · Mukhrij: Bukhari only",
                "Narrator: Mu'adh ibn Jabal · Mukhrij: Agreed upon",
                "Narrator: An-Nawwas ibn Sam'an al-Ansari (RA) · Mukhrij: Uniquely in Sahih Muslim (#2553)"
            ),
            correctIndex = 3,
            explanationAr = "الراوي هو النَّوَّاس بن سمعان الأنصاري رضي الله عنه، وانفرد به الإمام مسلم في كتاب البر والصلة (رقم ٢٥٥٣) دون البخاري (أما حديث «استفت قلبك» فحديث آخر عن وابصة بن معبد في مسند أحمد والدارمي).",
            explanationEn = "Narrated by An-Nawwas ibn Sam'an (RA) and uniquely recorded in Sahih Muslim (#2553).",
            referenceAr = "الراوي: النواس بن سمعان · المُخرِّج: صحيح مسلم (٢٥٥٣)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_03",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «الطُّهُورُ شَطْرُ الإِيمانِ، والحمدُ للهِ تَمْلأُ المِيزانَ... والصَّلاةُ نُورٌ، والصَّدَقَةُ بُرْهانٌ، والصَّبْرُ ضِياءٌ، والقُرْآنُ حُجَّةٌ لكَ أوْ عَلَيْكَ» — من الصحابي راويه وما مُخرِّجه؟",
            questionEn = "Who is the Companion narrator and exact Mukhrij of 'Purity is half of faith, Alhamdulillah fills the scale... and the Quran is a proof for you or against you'?",
            optionsAr = listOf(
                "الراوي: أبو مالك الأشعري رضي الله عنه · المُخرِّج: انفرد به الإمام مسلم (٢٢٣)",
                "الراوي: أبو موسى الأشعري رضي الله عنه · المُخرِّج: متفق عليه",
                "الراوي: أبو هريرة رضي الله عنه · المُخرِّج: انفرد به البخاري",
                "الراوي: سلمان الفارسي رضي الله عنه · المُخرِّج: متفق عليه"
            ),
            optionsEn = listOf(
                "Narrator: Abu Malik al-Ash'ari (RA) · Mukhrij: Uniquely in Sahih Muslim (#223)",
                "Narrator: Abu Musa al-Ash'ari (RA) · Mukhrij: Agreed upon",
                "Narrator: Abu Hurayrah (RA) · Mukhrij: Bukhari only",
                "Narrator: Salman al-Farsi (RA) · Mukhrij: Agreed upon"
            ),
            correctIndex = 0,
            explanationAr = "الراوي هو أبو مالك الحارث بن عاصم الأشعري رضي الله عنه (انتبه للخلط الشائع مع أبي موسى الأشعري!)، والمُخرِّج: انفرد به الإمام مسلم في كتاب الطهارة (رقم ٢٢٣) ولم يخرجه البخاري.",
            explanationEn = "Narrated by Abu Malik al-Ash'ari (RA) — often confused with Abu Musa — and uniquely recorded in Sahih Muslim (#223).",
            referenceAr = "الراوي: أبو مالك الأشعري · المُخرِّج: صحيح مسلم (٢٢٣)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_04",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «خَيْرُكُمْ مَن تَعَلَّمَ القُرْآنَ وعَلَّمَهُ» — من الصحابي راويه، وأين أُخرج في الصحيحين؟",
            questionEn = "Who narrated 'The best among you are those who learn the Quran and teach it' and where is it in the Sahihain?",
            optionsAr = listOf(
                "الراوي: أُبيّ بن كعب رضي الله عنه · المُخرِّج: متفق عليه",
                "الراوي: عثمان بن عفان رضي الله عنه · المُخرِّج: انفرد به الإمام البخاري (٥٠٢٧) دون مسلم",
                "الراوي: عبد الله بن مسعود رضي الله عنه · المُخرِّج: انفرد به مسلم",
                "الراوي: علي بن أبي طالب رضي الله عنه · المُخرِّج: متفق عليه"
            ),
            optionsEn = listOf(
                "Narrator: Ubayy ibn Ka'b (RA) · Mukhrij: Agreed upon",
                "Narrator: Uthman ibn Affan (RA) · Mukhrij: Uniquely in Sahih al-Bukhari (#5027), not in Muslim",
                "Narrator: Ibn Mas'ud (RA) · Mukhrij: Muslim only",
                "Narrator: Ali ibn Abi Talib (RA) · Mukhrij: Agreed upon"
            ),
            correctIndex = 1,
            explanationAr = "الراوي هو الخليفة الراشد عثمان بن عفان رضي الله عنه، وقد انفرد بإخراجه الإمام البخاري في كتاب فضائل القرآن (رقم ٥٠٢٧) ولم يخرجه الإمام مسلم في صحيحه.",
            explanationEn = "Narrated by Caliph Uthman ibn Affan (RA) and uniquely recorded in Sahih al-Bukhari (#5027), not in Sahih Muslim.",
            referenceAr = "الراوي: عثمان بن عفان · المُخرِّج: صحيح البخاري (٥٠٢٧)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_05",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «مَنْ أَحْدَثَ في أَمْرِنا هذا ما ليسَ فيهِ فهُوَ رَدٌّ» (وفي رواية: «من عمل عملاً ليس عليه أمرنا فهو رد») — من راويته، وما مُخرِّجه؟",
            questionEn = "Who narrated 'Whoever innovates in this matter of ours what is not part of it, it is rejected' and what is its Mukhrij?",
            optionsAr = listOf(
                "الراوي: عمر بن الخطاب رضي الله عنه · المُخرِّج: انفرد به البخاري",
                "الراوي: العرباض بن سارية رضي الله عنه · المُخرِّج: متفق عليه",
                "الراوية: أم المؤمنين عائشة رضي الله عنها · المُخرِّج: متفق عليه (البخاري ٢٦٩٧، مسلم ١٧١٨)",
                "الراوي: عبد الله بن عمر رضي الله عنهما · المُخرِّج: انفرد به مسلم"
            ),
            optionsEn = listOf(
                "Narrator: Umar ibn al-Khattab · Mukhrij: Bukhari only",
                "Narrator: Al-Irbad ibn Sariyah · Mukhrij: Agreed upon",
                "Narrator: Aishah (RA) · Mukhrij: Agreed upon (Bukhari #2697, Muslim #1718)",
                "Narrator: Ibn Umar · Mukhrij: Muslim only"
            ),
            correctIndex = 2,
            explanationAr = "روته أم المؤمنين عائشة رضي الله عنها، وأخرجه البخاري (٢٦٩٧) ومسلم (١٧١٨) بلفظ «من أحدث...»، وانفرد مسلم بلفظ «من عمل عملاً ليس عليه أمرنا فهو رد».",
            explanationEn = "Narrated by Aishah (RA); agreed upon in Bukhari (#2697) and Muslim (#1718).",
            referenceAr = "الراوية: عائشة رضي الله عنها · المُخرِّج: متفق عليه (البخاري ٢٦٩٧، مسلم ١٧١٨)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_06",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «كُلُّ أُمَّتي يَدْخُلُونَ الجَنَّةَ إلَّا مَن أَبَى، قالوا: يا رسولَ الله ومَن يأبى؟ قال: مَن أطاعني دخلَ الجنةَ ومَن عصاني فقد أبى» — من راويه وأين أُخرج؟",
            questionEn = "Who narrated 'All of my Ummah will enter Paradise except those who refuse...' and where is it recorded in the Sahihain?",
            optionsAr = listOf(
                "الراوي: أنس بن مالك · المُخرِّج: متفق عليه",
                "الراوي: عبد الله بن عباس · المُخرِّج: انفرد به مسلم",
                "الراوي: جابر بن عبد الله · المُخرِّج: متفق عليه",
                "الراوي: أبو هريرة رضي الله عنه · المُخرِّج: انفرد به الإمام البخاري (٧٢٨٠) دون مسلم"
            ),
            optionsEn = listOf(
                "Narrator: Anas ibn Malik · Mukhrij: Agreed upon",
                "Narrator: Ibn Abbas · Mukhrij: Muslim only",
                "Narrator: Jabir ibn Abdullah · Mukhrij: Agreed upon",
                "Narrator: Abu Hurayrah (RA) · Mukhrij: Uniquely in Sahih al-Bukhari (#7280), not in Muslim"
            ),
            correctIndex = 3,
            explanationAr = "رواه أبو هريرة رضي الله عنه، وانفرد بإخراجه الإمام البخاري في كتاب الاعتصام بالكتاب والسنة (رقم ٧٢٨٠) ولم يخرجه الإمام مسلم.",
            explanationEn = "Narrated by Abu Hurayrah (RA) and uniquely recorded in Sahih al-Bukhari (#7280).",
            referenceAr = "الراوي: أبو هريرة · المُخرِّج: صحيح البخاري (٧٢٨٠)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_07",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «إنَّ أحَدَكُمْ يُجْمَعُ خَلْقُهُ في بَطْنِ أُمِّهِ أَرْبَعِينَ يَوْماً نُطْفَةً، ثُمَّ يَكونُ عَلَقَةً مِثْلَ ذلكَ... ثُمَّ يُرْسَلُ إلَيْهِ المَلَكُ فَيَنْفُخُ فيهِ الرُّوحَ ويُؤْمَرُ بأَرْبَعِ كَلِماتٍ» — من راويه وما مُخرِّجه؟",
            questionEn = "Who narrated the Hadith of embryonic stages & the angel writing 4 decrees, and what is its Mukhrij?",
            optionsAr = listOf(
                "الراوي: عبد الله بن مسعود رضي الله عنه · المُخرِّج: متفق عليه (البخاري ٣٢٠٨، مسلم ٢٦٤٣)",
                "الراوي: حذيفة بن أسيد الغفاري · المُخرِّج: انفرد به البخاري",
                "الراوي: أنس بن مالك رضي الله عنه · المُخرِّج: انفرد به مسلم",
                "الراوي: علي بن أبي طالب رضي الله عنه · المُخرِّج: متفق عليه"
            ),
            optionsEn = listOf(
                "Narrator: Abdullah ibn Mas'ud (RA) · Mukhrij: Agreed upon (Bukhari #3208, Muslim #2643)",
                "Narrator: Hudhayfah ibn Usayd · Mukhrij: Bukhari only",
                "Narrator: Anas ibn Malik · Mukhrij: Muslim only",
                "Narrator: Ali ibn Abi Talib · Mukhrij: Agreed upon"
            ),
            correctIndex = 0,
            explanationAr = "رواه عبد الله بن مسعود رضي الله عنه (وقال: حدثنا رسول الله ﷺ وهو الصادق المصدوق)، وهو متفق عليه في البخاري (٣٢٠٨) ومسلم (٢٦٤٣)، والكلمات الأربع: رزقه وأجله وعمله وشقي أو سعيد.",
            explanationEn = "Narrated by Abdullah ibn Mas'ud (RA); agreed upon in Bukhari (#3208) and Muslim (#2643).",
            referenceAr = "الراوي: عبد الله بن مسعود · المُخرِّج: متفق عليه (البخاري ٣٢٠٨، مسلم ٢٦٤٣)"
        ),
        GrandCompetitionQuestion(
            id = "hd_nm_08",
            category = CompetitionCategory.HADITH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "اسم الراوي والمُخرِّج",
            subtopicEn = "Narrator & Compiler (Mukhrij)",
            questionAr = "حديث «دَعْ ما يَرِيبُكَ إلى ما لا يَرِيبُكَ» — من الصحابي راويه، وما مُخرِّجه الصحيح؟",
            questionEn = "Who is the Companion narrator and accurate Mukhrij of 'Leave that which makes you doubt for that which does not make you doubt'?",
            optionsAr = listOf(
                "الراوي: أبو هريرة رضي الله عنه · المُخرِّج: متفق عليه",
                "الراوي: الحسن بن علي رضي الله عنهما · المُخرِّج: الترمذي (٢٥١٨) والنسائي وأحمد (وليس مسنداً في الصحيحين)",
                "الراوي: الحسين بن علي رضي الله عنهما · المُخرِّج: انفرد به مسلم",
                "الراوي: النعمان بن بشير رضي الله عنهما · المُخرِّج: انفرد به البخاري"
            ),
            optionsEn = listOf(
                "Narrator: Abu Hurayrah · Mukhrij: Agreed upon",
                "Narrator: Al-Hasan ibn Ali (RA) · Mukhrij: At-Tirmidhi (#2518), An-Nasa'i & Ahmad (not chained in Sahihain)",
                "Narrator: Al-Husayn ibn Ali · Mukhrij: Muslim only",
                "Narrator: An-Nu'man ibn Bashir · Mukhrij: Bukhari only"
            ),
            correctIndex = 1,
            explanationAr = "رواه سبط رسول الله ﷺ الحسن بن علي رضي الله عنهما، وأخرجه الترمذي (٢٥١٨ وقال: حسن صحيح) والنسائي وأحمد، ولم يخرجه البخاري ومسلم مسنداً (وإنما علّقه البخاري في البيوع).",
            explanationEn = "Narrated by Al-Hasan ibn Ali (RA) and recorded in Tirmidhi (#2518), An-Nasa'i, and Ahmad—not chained in Bukhari or Muslim.",
            referenceAr = "الراوي: الحسن بن علي · المُخرِّج: الترمذي (٢٥١٨) والنسائي"
        )
    )

    // =========================================================================
    // 2. FIQH SHAR'I LEGAL RULINGS (16 Ultra-Hard Questions — الأحكام الشرعية)
    // =========================================================================
    val fiqhShariRulingsQuestions: List<GrandCompetitionQuestion> = listOf(
        GrandCompetitionQuestion(
            id = "fq_hk_01",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الطهارة",
            subtopicEn = "Shar'i Ruling · Purity (Taharah)",
            questionAr = "ما الحكم الشرعي في المسح على الخفين إذا لبسهما المكلف على طهارة التيمم (لفقد الماء) ثم وجد الماء لاحقاً؟",
            questionEn = "What is the Shar'i ruling on wiping over leather socks (Khuffayn) if they were put on after Tayammum (due to lack of water) and water is later found?",
            optionsAr = listOf(
                "يجوز له المسح عليهما يوماً وليلة للمقيم باتفاق المذاهب",
                "لا يصح المسح عليهما عند جمهور الفقهاء لأن التيمم مبيح للصلاة وليس طهارة مائية كاملة، فيلزمه نزعهما وغسل رجليه",
                "يمسح عليهما لصلاة واحدة فقط ثم ينزعهما",
                "يسقط عنه غسل الرجلين تماماً ويكتفي بالمسح"
            ),
            optionsEn = listOf(
                "Permitted to wipe for 24 hours by consensus",
                "Not valid according to the majority of jurists; he must remove them and wash his feet since Tayammum is not water-purification",
                "He may wipe for one prayer only",
                "Washing the feet is waived permanently"
            ),
            correctIndex = 1,
            explanationAr = "شرط المسح على الخفين أن يلبسهما على طهارة مائية كاملة (وضوء كامل)، فلو لبسهما بعد التيمم ثم وجد الماء بطل تيممه ولزمه نزعهما وغسل رجليه عند جمهور الفقهاء (الحنفية والشافعية والحنابلة والمالكية).",
            explanationEn = "The majority of scholars require wearing the Khuffs after full water Wudu; once water is available, Tayammum ends and the feet must be washed.",
            referenceAr = "المغني لابن قدامة والمجموع للنووي · باب المسح على الخفين"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_02",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصلاة",
            subtopicEn = "Shar'i Ruling · Prayer (Salah)",
            questionAr = "ما الحكم الشرعي لمن نسي ركناً من أركان الصلاة (كالركوع أو السجدة الثانية) ولم يتذكره إلا بعد أن وصل إلى موضعه في الركعة التي تليها؟",
            questionEn = "What is the Shar'i ruling if a worshiper forgets a pillar (Rukn) like Ruku' and only remembers after reaching the same position in the next Rak'ah?",
            optionsAr = listOf(
                "يكتفي بسجود السهو في آخر الصلاة وتصح الركعتان معاً",
                "تبطل صلاته كلها فوراً ويجب عليه قطعها وإعادتها من البداية",
                "تُلغى الركعة التي نسي فيها الركن، وتقوم الركعة التالية مقامها، ثم يأتي بركعة بدل الملغاة ويسجد للسهو",
                "يرجع فوراً في الركعة الحالية ليسجد للركعة السابقة ويكمل"
            ),
            optionsEn = listOf(
                "Sujud as-Sahw alone suffices and both Rak'ahs count",
                "The entire prayer is immediately void and must be restarted",
                "The incomplete Rak'ah is annulled, the current Rak'ah replaces it, he adds a replacement Rak'ah at the end, and performs Sujud as-Sahw",
                "He goes back mid-Rak'ah to perform the missed pillar"
            ),
            correctIndex = 2,
            explanationAr = "الركن لا يُجبر بسجود السهو وحده؛ فإن تذكره قبل وصوله إلى موضعه من الركعة التالية رجع فأتى به، وإن تذكره بعد وصوله لموضعه في التالية لغت الركعة الناقصة وقامت التالية مقامها وأتى بركعة ثم سجد للسهو.",
            explanationEn = "A missed pillar cannot be compensated by Sujud as-Sahw alone; once the same point in the next Rak'ah is reached, the defective Rak'ah is voided and replaced.",
            referenceAr = "الشرح الممتع والمغني · باب سجود السهو"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_03",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصلاة",
            subtopicEn = "Shar'i Ruling · Prayer (Salah)",
            questionAr = "ما الحكم الشرعي في إمامة المسبوق: إذا أدرك المأموم الإمام وهو راكع فكبّر تكبيرة الإحرام واقفاً ثم ركع وأدرك الطمأنينة مع الإمام قبل رفعه؟",
            questionEn = "What is the Shar'i ruling if a latecomer joins the Imam in Ruku', says Takbirat al-Ihram standing, and achieves stillness in Ruku' before the Imam rises?",
            optionsAr = listOf(
                "لا يدرك الركعة مطلقاً لأن الفاتحة سقطت منه",
                "يدرك الركعة ولو كبّر تكبيرة الإحرام وهو منحنٍ في الركوع",
                "يُخيّر بين احتساب الركعة أو إعادتها",
                "يدرك الركعة وتصح صلاته عند الجمهور (الأئمة الأربعة) لحديث أبي بكرة في الصحيح، بشرط أن يكبّر للإحرام منتصباً قائماً"
            ),
            optionsEn = listOf(
                "The Rak'ah never counts because Al-Fatihah was missed",
                "It counts even if Takbirat al-Ihram is said while already bowed",
                "He has the choice to count it or repeat it",
                "He catches the Rak'ah according to the four Madhhabs (Hadith of Abu Bakrah), provided Takbirat al-Ihram is uttered while standing upright"
            ),
            correctIndex = 3,
            explanationAr = "مذهب الأئمة الأربعة أن من أدرك الإمام راكعاً بعد أن كبّر تكبيرة الإحرام قائماً فقد أدرك الركعة، لحديث أبي بكرة في صحيح البخاري (٧٨٣) حين ركع دون الصف فقال له النبي ﷺ: «زادك الله حرصاً ولا تعد» ولم يأمره بإعادة الركعة.",
            explanationEn = "All four Madhhabs hold that catching Ruku' after an upright Takbirat al-Ihram counts as catching the Rak'ah (Bukhari #783).",
            referenceAr = "صحيح البخاري (٧٨٣) · فقه صلاة الجماعة"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_04",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصيام",
            subtopicEn = "Shar'i Ruling · Fasting (Siyam)",
            questionAr = "ما الحكم الشرعي لمن أكل أو شرب في نهار رمضان ناسياً صومه، وما دليله من الصحيحين؟",
            questionEn = "What is the Shar'i ruling for someone who eats or drinks forgetfully during a Ramadan fast, and what is the Sahihain proof?",
            optionsAr = listOf(
                "صومه صحيح تام ولا قضاء عليه ولا كفارة عند الجمهور؛ لقوله ﷺ: «فليتم صومه فإنما أطعمه الله وسقاه»",
                "يفسد صومه وعليه القضاء دون كفارة عند الجمهور",
                "يفسد صومه وعليه القضاء والكفارة المغلظة",
                "يصح صومه في النفل فقط أما في فرض رمضان فعليه القضاء عند الجمهور"
            ),
            optionsEn = listOf(
                "His fast remains completely valid with neither Qada nor Kaffarah according to the majority: 'Let him complete his fast, for Allah fed him and gave him drink'",
                "His fast breaks and requires Qada without Kaffarah",
                "His fast breaks and requires Qada plus major Kaffarah",
                "Valid only in voluntary fasts, not Ramadan"
            ),
            correctIndex = 0,
            explanationAr = "اتفق الجمهور (الحنفية والشافعية والحنابلة) على أن من أكل أو شرب ناسياً في رمضان أو غيره فصومه صحيح ولا قضاء عليه، لحديث أبي هريرة المتفق عليه (البخاري ١٩٣٣، مسلم ١١٥٥)؛ وخالف المالكية في فرض رمضان فأوجبوا القضاء فقط.",
            explanationEn = "The majority (Hanafi, Shafi'i, Hanbali) rule the fast completely valid without Qada based on Bukhari #1933 & Muslim #1155.",
            referenceAr = "صحيح البخاري (١٩٣٣) وصحيح مسلم (١١٥٥)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_05",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصيام",
            subtopicEn = "Shar'i Ruling · Fasting (Siyam)",
            questionAr = "ما الحكم الشرعي في الكفارة المغلّظة لمن جامع زوجته عمداً في نهار رمضان وهو صائم مقيم غير معذور؟",
            questionEn = "What is the Shar'i ruling on the sequence of expiation (Kaffarah) for intentional marital intercourse during a Ramadan fast?",
            optionsAr = listOf(
                "على التخيير بين العتق أو الصيام أو إطعام ٦٠ مسكيناً عند الجمهور",
                "على الترتيب عند الجمهور: عتق رقبة، فإن لم يجد فصيام شهرين متتابعين، فإن لم يستطع فإطعام ستين مسكيناً، مع القضاء",
                "إطعام عشرة مساكين فقط ككفارة اليمين",
                "صيام ثلاثة أيام متتابعات مع الاستغفار فقط"
            ),
            optionsEn = listOf(
                "Free choice among freeing a slave, fasting, or feeding 60 poor people",
                "Strictly sequential (according to the majority): freeing a slave; if unable, fasting 2 consecutive months; if unable, feeding 60 needy people, plus making up the day",
                "Feeding 10 needy people like an oath expiation",
                "Fasting 3 consecutive days only"
            ),
            correctIndex = 1,
            explanationAr = "ثبت في الصحيحين من حديث أبي هريرة (البخاري ١٩٣٦، مسلم ١١١١) أن الكفارة على الترتيب (عند الحنفية والشافعية والحنابلة): عتق رقبة، فإن عجز فصيام شهرين متتابعين، فإن عجز فإطعام ستين مسكيناً، مع قضاء ذلك اليوم.",
            explanationEn = "Bukhari (#1936) & Muslim (#1111) establish the strict sequential expiation: freeing a slave -> 2 consecutive months fasting -> feeding 60 poor.",
            referenceAr = "صحيح البخاري (١٩٣٦) وصحيح مسلم (١١١١)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_06",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصيام",
            subtopicEn = "Shar'i Ruling · Fasting (Siyam)",
            questionAr = "ما الحكم الشرعي في صيام يومَي عيد الفطر وعيد الأضحى؟",
            questionEn = "What is the Shar'i ruling on fasting on the days of Eid al-Fitr and Eid al-Adha?",
            optionsAr = listOf(
                "مكروه كراهة تنزيهية فقط ويصح الصيام لو نذره",
                "مباح لمن عليه قضاء رمضان فقط",
                "حرام بالإجماع ولا ينعقد صومهما أصلاً لا فرضاً ولا نفلاً ولا نذراً",
                "يجوز صيام عيد الفطر ويحرم عيد الأضحى فقط"
            ),
            optionsEn = listOf(
                "Merely disliked (Makruh) and valid if vowed",
                "Permissible only for making up missed Ramadan days",
                "Strictly Haram by scholarly consensus; fasting on them is invalid whether obligatory, voluntary, or vowed",
                "Permissible on Eid al-Fitr, Haram only on Eid al-Adha"
            ),
            correctIndex = 2,
            explanationAr = "أجمع العلماء على تحريم صيام يومي العيدين وعدم انعقاد الصوم فيهما، لحديث أبي سعيد الخدري المتفق عليه (البخاري ١٩٩١، مسلم ٨٢٧): «نهى النبي ﷺ عن صوم يوم الفطر والنحر».",
            explanationEn = "There is absolute scholarly consensus that fasting on both Eids is Haram and invalid (Bukhari #1991, Muslim #827).",
            referenceAr = "صحيح البخاري (١٩٩١) وصحيح مسلم (٨٢٧)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_07",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الزكاة",
            subtopicEn = "Shar'i Ruling · Zakat",
            questionAr = "ما الحكم الشرعي في مقدار الواجب إخراجه في «الرِّكاز» (الكنز المدفون من عهد الجاهلية إذا وُجد)، وهل يُشترط له الحول؟",
            questionEn = "What is the Shar'i ruling on the rate due on Rikaz (buried pre-Islamic treasure), and does it require a lunar year (Hawl)?",
            optionsAr = listOf(
                "ربع العشر (٢.٥٪) ويشترط مرور حول كامل",
                "العشر (١٠٪) ويشترط بلوغ النصاب والحول",
                "لا زكاة فيه مطلقاً بل هو لقطة يُعرّف سنة",
                "الخُمس (٢٠٪) فوراً عند وجوده بلا اشتراط حول؛ لقوله ﷺ في الصحيحين: «وفي الرِّكاز الخُمس»"
            ),
            optionsEn = listOf(
                "2.5% after one full lunar year",
                "10% requiring both Nisab and Hawl",
                "No Zakat; treated as lost property",
                "One-fifth (20%) immediately upon discovery with no Hawl required: 'And in Rikaz is one-fifth'"
            ),
            correctIndex = 3,
            explanationAr = "اتفق الفقهاء على وجوب الخُمس (٢٠٪) في الركاز فوراً بلا حول، لحديث أبي هريرة المتفق عليه (البخاري ١٤٩٩، مسلم ١٧١٠): «العجماء جبار... وفي الركاز الخمس».",
            explanationEn = "Jurists agree Rikaz requires 20% (Khums) immediately with no Hawl (Bukhari #1499, Muslim #1710).",
            referenceAr = "صحيح البخاري (١٤٩٩) وصحيح مسلم (١٧١٠)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_08",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الحج",
            subtopicEn = "Shar'i Ruling · Hajj",
            questionAr = "ما الفرق الشرعي الدقيق بين ترك «ركن» من أركان الحج (كالوقوف بعرفة أو طواف الإفاضة) وبين ترك «واجب» من واجبات الحج (كالمبيت بمنى أو رمي الجمار)؟",
            questionEn = "What is the exact Shar'i legal difference between omitting a Pillar (Rukn) of Hajj vs omitting an Obligation (Wajib) of Hajj?",
            optionsAr = listOf(
                "ترك الركن لا يصح الحج بدونه ولا يُجبر بدم، بينما ترك الواجب يصح معه الحج ويُجبر بدم (هدي) مع الإثم إن كان متعمداً بلا عذر",
                "كلاهما يُجبر بدم (ذبح شاة) ويصح الحج مطلقاً",
                "ترك الواجب يبطل الحج كالركن تماماً عند الجمهور",
                "ترك الركن يُجبر بصيام ثلاثة أيام فقط في الحج"
            ),
            optionsEn = listOf(
                "Omitting a Rukn invalidates Hajj and cannot be compensated by a sacrifice (Dam); omitting a Wajib leaves Hajj valid but requires Dam (and carries sin if intentional)",
                "Both are compensated by slaughtering a sheep",
                "Omitting a Wajib invalidates Hajj just like a Rukn",
                "Omitting a Rukn is compensated by fasting 3 days"
            ),
            correctIndex = 0,
            explanationAr = "القاعدة المقررة في فقه الحج: أركان الحج الأربعة (الإحرام، الوقوف بعرفة، طواف الإفاضة، السعي عند الجمهور) لا يتم الحج إلا بها ولا تُجبر بدم؛ أما الواجبات (كالمبيت بمزدلفة ومنى والرمي والحلق) فمن تركها صح حجه وعليه دم جبراناً للنقص.",
            explanationEn = "A Hajj Rukn (Ihram, Arafah, Tawaf al-Ifadah, Sa'i) cannot be replaced by Dam; a missed Wajib keeps Hajj valid with a compensatory Dam.",
            referenceAr = "المغني لابن قدامة والمجموع للنووي · كتاب الحج"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_09",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه البيوع",
            subtopicEn = "Shar'i Ruling · Transactions (Buyu')",
            questionAr = "في فقه المعاملات المالية: ما الحكم الشرعي لبيع الذهب بالذهب أو الفضة بالفضة مع التفاضل في الوزن (مثلاً ١٠ غرام ذهب قديم بـ ٩ غرام ذهب جديد) أو مع تأجيل القبض؟",
            questionEn = "In Islamic financial jurisprudence, what is the Shar'i ruling on exchanging gold for gold with unequal weights or delayed delivery?",
            optionsAr = listOf(
                "يجوز التفاضل لأجل أجرة الصياغة والمصنعية",
                "محرم شرعاً ويدخل في ربا الفضل (عند التفاضل) وربا النسيئة (عند التأجيل)، ويجب التماثل وزناً والتقابض يداً بيد",
                "يجوز التأجيل إذا اتفق الطرفان وكتبا عقداً",
                "مكروه فقط إذا كان الذهب مستعملاً"
            ),
            optionsEn = listOf(
                "Unequal weights are permitted to cover crafting fees",
                "Strictly Haram: unequal weight is Riba al-Fadl and delay is Riba an-Nasi'ah; equal weight and hand-to-hand delivery are mandatory",
                "Delay is permitted by written mutual contract",
                "Merely disliked for used jewelry"
            ),
            correctIndex = 1,
            explanationAr = "في صحيح مسلم (١٥٨٧) عن عبادة بن الصامت: «الذهب بالذهب، والفضة بالفضة... مثلاً بمثل، سواءً بسواء، يداً بيد». فالصحيح شرعاً بيع الذهب القديم بنقود مستقلة ثم شراء الجديد بها في عقد منفصل دون اشتراط.",
            explanationEn = "Sahih Muslim (#1587) mandates 'like for like, equal for equal, hand to hand' when exchanging gold for gold.",
            referenceAr = "صحيح مسلم (١٥٨٧) · كتاب المساقاة وباب الربا"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_10",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · الأيمان والكفارات",
            subtopicEn = "Shar'i Ruling · Oaths & Expiations",
            questionAr = "ما الحكم الشرعي في «كفارة اليمين» المنعقدة عند الحنث فيها بنص سورة المائدة (آية ٨٩) من حيث التخيير والترتيب؟",
            questionEn = "What is the exact Shar'i structure of Oath Expiation (Kaffarat al-Yamin) in Surah Al-Ma'idah (5:89) regarding choice vs sequence?",
            optionsAr = listOf(
                "الترتيب في الجميع: لا ينتقل من الإطعام إلى الكسوة إلا عند العجز",
                "التخيير في الجميع: يجوز صيام ثلاثة أيام مباشرة حتى مع القدرة على الإطعام",
                "تخيير أولاً بين ثلاثة (إطعام ١٠ مساكين، أو كسوتهم، أو تحرير رقبة)، فإن عجز عن الثلاثة جميعاً انتقل بالترتيب إلى صيام ٣ أيام",
                "إطعام ٦٠ مسكيناً أو صيام شهرين متتابعين"
            ),
            optionsEn = listOf(
                "Strictly sequential across all four options",
                "Free choice across all four including fasting 3 days even if wealthy",
                "Choice among three first (feeding 10 needy, clothing 10, or freeing a slave); ONLY if unable to do all three does one move sequentially to fasting 3 days",
                "Feeding 60 needy or fasting 2 months"
            ),
            correctIndex = 2,
            explanationAr = "قال الله تعالى: ﴿فَكَفَّارَتُهُ إِطْعَامُ عَشَرَةِ مَسَاكِينَ... أَوْ كِسْوَتُهُمْ أَوْ تَحْرِيرُ رَقَبَةٍ ۖ فَمَن لَّمْ يَجِدْ فَصِيَامُ ثَلَاثَةِ أَيَّامٍ﴾ (المائدة: ٨٩)، فلا يجزئ الصيام لمن قدر على الإطعام أو الكسوة بالإجماع.",
            explanationEn = "Al-Ma'idah 5:89 gives choice among feeding 10, clothing 10, or freeing a slave; fasting 3 days is valid ONLY if unable to fulfill those three.",
            referenceAr = "سورة المائدة: ٨٩ · فقه الأيمان والكفارات"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_11",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الأسرة والعدة",
            subtopicEn = "Shar'i Ruling · Family Law & Iddah",
            questionAr = "ما الحكم الشرعي في عِدّة المرأة الحامل إذا تُوفي عنها زوجها قبل أن تضع حملها بأيام قليلة؟",
            questionEn = "What is the Shar'i ruling on the waiting period (Iddah) of a pregnant widow who gives birth just days after her husband's death?",
            optionsAr = listOf(
                "تعتدّ بأبعد الأجلين (تنتظر أربعة أشهر وعشراً ولو وضعت حملها)",
                "تعتدّ ثلاثة قروء بعد الوضع",
                "تعتدّ أربعة أشهر وعشراً بالإضافة إلى مدة النفاس",
                "تنتهي عدتها بوضع حملها مطلقاً ولو بعد الوفاة بيوم واحد عند جمهور العلماء؛ لقوله تعالى ﴿وَأُولَاتُ الْأَحْمَالِ أَجَلُهُنَّ أَن يَضَعْنَ حَمْلَهُنَّ﴾ وقصة سُبيعة الأسلمية في الصحيحين"
            ),
            optionsEn = listOf(
                "She must wait the longer of the two periods (4 months 10 days)",
                "She waits three menstrual cycles after delivery",
                "She waits 4 months 10 days plus postnatal bleeding",
                "Her Iddah ends immediately upon giving birth according to the majority (At-Talaq 65:4 and the agreed-upon case of Subay'ah al-Aslamiyyah)"
            ),
            correctIndex = 3,
            explanationAr = "أفتى النبي ﷺ سُبيعة الأسلمية حين وضعت بعد وفاة زوجها بليالٍ أنها قد حلّت وانتهت عدتها بوضع الحمل، وهو متفق عليه في البخاري (٣٩٩١) ومسلم (١٤٨٤) وقول جمهور الصحابة والأئمة الأربعة.",
            explanationEn = "The Prophet ﷺ ruled for Subay'ah al-Aslamiyyah (Bukhari #3991, Muslim #1484) that giving birth ends the Iddah of a pregnant widow.",
            referenceAr = "سورة الطلاق: ٤ · البخاري (٣٩٩١) ومسلم (١٤٨٤)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_12",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الصلاة",
            subtopicEn = "Shar'i Ruling · Prayer (Salah)",
            questionAr = "ما الحكم الشرعي في «قراءة الفاتحة للمنفرد والإمام» في كل ركعة من الصلاة عند جمهور الفقهاء (المالكية والشافعية والحنابلة)؟",
            questionEn = "What is the Shar'i ruling on reciting Surah Al-Fatihah for an Imam or solo worshiper in every Rak'ah according to the majority (Maliki, Shafi'i, Hanbali)?",
            optionsAr = listOf(
                "ركن من أركان الصلاة لا تصح الصلاة إلا بها؛ لقوله ﷺ: «لا صلاة لمن لم يقرأ بفاتحة الكتاب»",
                "سنة مؤكدة تُجبر بسجود السهو إذا تُركت",
                "واجب في الركعتين الأوليين ومستحب في الأخيرتين",
                "شرط لصحة الصلاة الجهرية فقط دون السرية"
            ),
            optionsEn = listOf(
                "A Pillar (Rukn) of prayer without which prayer is invalid: 'There is no prayer for one who does not recite Al-Fatihah'",
                "An emphasized Sunnah compensated by Sujud as-Sahw",
                "Wajib in the first two Rak'ahs and optional in the last two",
                "Required only in audible prayers"
            ),
            correctIndex = 0,
            explanationAr = "ذهب المالكية والشافعية والحنابلة إلى أن قراءة الفاتحة ركن في كل ركعة للإمام والمنفرد، لحديث عبادة بن الصامت المتفق عليه (البخاري ٧٥٦، مسلم ٣٩٤): «لا صلاة لمن لم يقرأ بفاتحة الكتاب».",
            explanationEn = "Malikis, Shafi'is, and Hanbalis rule Al-Fatihah a pillar in every Rak'ah for solo and Imam (Bukhari #756, Muslim #394).",
            referenceAr = "صحيح البخاري (٧٥٦) وصحيح مسلم (٣٩٤)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_13",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه البيوع",
            subtopicEn = "Shar'i Ruling · Transactions (Buyu')",
            questionAr = "ما الحكم الشرعي لـ «بيع العِينة» (أن يبيع سلعة بثمن مؤجل مثلاً ١٢٠٠، ثم يشتريها البائع نفسه من المشتري فوراً بثمن حالّ أقل مثلاً ١٠٠٠) عند جمهور العلماء؟",
            questionEn = "What is the Shar'i ruling on Bay' al-Inah (selling an item on credit for 1200 and immediately buying it back from the buyer for 1000 cash) according to the majority?",
            optionsAr = listOf(
                "حلال مباح عند جميع المذاهب الأربعة بلا خلاف",
                "حرام وباطل عند الجمهور (الحنفية والمالكية والحنابلة) لأنه حيلة صريحة على الربا القرضي",
                "مكروه كراهة تنزيهية فقط مع صحة العقدين",
                "يجوز في العقارات دون السلع المنقولة"
            ),
            optionsEn = listOf(
                "Unanimously permissible across all four schools",
                "Haram and void according to the majority (Hanafi, Maliki, Hanbali) as a direct legal stratagem for interest-bearing loans",
                "Merely disliked while both contracts remain valid",
                "Permissible for real estate only"
            ),
            correctIndex = 1,
            explanationAr = "بيع العينة محرم عند الجمهور (الحنفية والمالكية والحنابلة) لحديث ابن عمر في سنن أبي داود (٣٤٦٢): «إذا تبايعتم بالعينة... سلط الله عليكم ذلاً»، ولأن حقيقته إقراض ١٠٠٠ حالّة بـ ١٢٠٠ مؤجلة والسلعة مجرد حيلة.",
            explanationEn = "The majority prohibit Bay' al-Inah as disguised Riba (Sunan Abi Dawud #3462).",
            referenceAr = "سنن أبي داود (٣٤٦٢) والمغني لابن قدامة"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_14",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه المعاملات",
            subtopicEn = "Shar'i Ruling · Transactions (Buyu')",
            questionAr = "ما الحكم الشرعي في «خِيار المجلس» (حق كل من البائع والمشتري في فسخ البيع ما داما في مجلس العقد لم يتفرقا بأبدانهما)؟",
            questionEn = "What is the Shar'i ruling on Khiyar al-Majlis (each party's right to cancel a sale before physically parting from the session)?",
            optionsAr = listOf(
                "لا يثبت إلا إذا اشترطه المشتري كتابةً في العقد",
                "يثبت للمشتري وحده دون البائع",
                "ثابت شرعاً لكل من المتبايعين ما لم يتفرقا أو يختارا إمضاءه (عند الشافعية والحنابلة)، لحديث «البيعان بالخيار ما لم يتفرقا» في الصحيحين",
                "يثبت لمدة ثلاثة أيام كاملة بعد التفرق تلقائياً"
            ),
            optionsEn = listOf(
                "Only applies if written into the contract",
                "Applies only to the buyer, never the seller",
                "Established by Sunnah for both parties until they part or choose to finalize (Shafi'i & Hanbali schools), based on the agreed-upon Hadith",
                "Automatically extends for 3 full days after parting"
            ),
            correctIndex = 2,
            explanationAr = "ثبت في الصحيحين من حديث حكيم بن حزام وابن عمر (البخاري ٢٠٧٩، مسلم ١٥٣٢): «البيعان بالخيار ما لم يتفرقا»، وبه أخذ الشافعية والحنابلة وأهل الحديث.",
            explanationEn = "Bukhari (#2079) & Muslim (#1532) state: 'The two parties to a sale have the option so long as they have not parted.'",
            referenceAr = "صحيح البخاري (٢٠٧٩) وصحيح مسلم (١٥٣٢)"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_15",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · فقه الطهارة",
            subtopicEn = "Shar'i Ruling · Purity (Taharah)",
            questionAr = "ما الحكم الشرعي إذا لم يجد المسلم ماءً فتيمم وصلى، ثم وجد الماء بعد الفراغ من الصلاة والوقت ما زال باقياً؟",
            questionEn = "What is the Shar'i ruling if a Muslim performs Tayammum, completes his prayer, and then finds water while the prayer time has not yet expired?",
            optionsAr = listOf(
                "تبطل صلاته ويجب عليه الوضوء وإعادة الصلاة فوراً",
                "يعيد الصلاة استحباباً فقط في صلاة الظهر والعصر",
                "يعيدها إذا كان مسافراً ولا يعيدها إن كان مقيماً",
                "صلاته صحيحة مجزئة ولا إعادة عليه عند جمهور العلماء (لقصة الصحابيين في سنن أبي داود والنسائي حين قال ﷺ للذي لم يُعد: «أصبت السنة وأجزأتك صلاتك»)"
            ),
            optionsEn = listOf(
                "His prayer is void and must be repeated immediately",
                "Must repeat only for Dhuhr and Asr",
                "Repeats if traveling, not if resident",
                "His prayer is valid and needs NO repetition according to the majority (Hadith of the two Companions: 'You followed the Sunnah and your prayer sufficed')"
            ),
            correctIndex = 3,
            explanationAr = "الراجح الذي عليه جمهور الفقهاء أنه لا يعيد الصلاة إذا وجد الماء بعد الفراغ منها ولو بقي الوقت، لحديث أبي سعيد الخدري في سنن أبي داود (٣٣٨) والنسائي حين قال النبي ﷺ لمن لم يُعد: «أصبت السنة وأجزأتك صلاتك».",
            explanationEn = "The Prophet ﷺ told the Companion who did not repeat his prayer upon finding water after finishing: 'You hit the Sunnah and your prayer sufficed' (Abu Dawud #338).",
            referenceAr = "سنن أبي داود (٣٣٨) وسنن النسائي · باب التيمم"
        ),
        GrandCompetitionQuestion(
            id = "fq_hk_16",
            category = CompetitionCategory.FIQH_AQEEDAH,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "حكم شرعي · أصول الأحكام",
            subtopicEn = "Shar'i Ruling · Usul al-Ahkam",
            questionAr = "في علم أصول الفقه: ما الفرق الشرعي الدقيق بين «الحكم التكليفي» (٥ أقسام) و«الحكم الوضعي» (مثل السبب والشرط والمانع والصحة والبطلان)؟",
            questionEn = "In Usul al-Fiqh, what is the precise distinction between Taklifi rulings (5 types) and Wad'i rulings (Sabab, Shart, Mani', Sihhah, Butlan)?",
            optionsAr = listOf(
                "الحكم التكليفي يتعلق بخطاب الطلب أو التخيير (واجب، مندوب، محرم، مكروه، مباح)، أما الحكم الوضعي فخطاب جعل الشيء سبباً أو شرطاً أو مانعاً أو صحيحاً أو فاسداً ولا يُشترط فيه قدرة المكلف كزوال الشمس سبباً للظهر",
                "الحكم التكليفي خاص بالعبادات والحكم الوضعي خاص بالمعاملات فقط",
                "الحكم الوضعي هو ما وضعه الفقهاء باجتهادهم دون دليل شرعي",
                "الحكم التكليفي يشمل الصحيح والفاسد والمانع فقط"
            ),
            optionsEn = listOf(
                "Taklifi addresses obligation/prohibition/choice (Wajib, Mandub, Haram, Makruh, Mubah), while Wad'i designates legal causes, conditions, impediments, validity, or invalidity (not requiring human capacity, e.g., sun's zenith causing Dhuhr)",
                "Taklifi is only for worship; Wad'i is only for commerce",
                "Wad'i means jurist-invented laws without scripture",
                "Taklifi consists solely of valid, invalid, and impediment"
            ),
            correctIndex = 0,
            explanationAr = "الحكم التكليفي خمسة أقسام (الواجب، المندوب، المباح، المكروه، المحرم) ويُشترط فيه قدرة المكلف، أما الحكم الوضعي فهو جعل الشارع شيئاً سبباً (كغروب الشمس للمغرب) أو شرطاً (كالوضوء للصلاة) أو مانعاً (كالحيض للصلاة) أو صحيحاً أو باطلاً.",
            explanationEn = "Taklifi comprises the 5 moral/legal injunctions requiring capacity; Wad'i comprises declarative legal links (cause, condition, impediment, validity).",
            referenceAr = "روضة الناظر لابن قدامة والورقات للجويني"
        )
    )

    // =========================================================================
    // 3. QURAN VERSE COMPLETION & MUTASHABIHAT (10 Ultra-Hard Questions — تكملة الآيات)
    // =========================================================================
    val quranVerseCompletionQuestions: List<GrandCompetitionQuestion> = listOf(
        GrandCompetitionQuestion(
            id = "qr_cmp_01",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية الكريمة بدقة (من سورة البقرة: ٤٨ — واحذر التشابه مع آية ١٢٣!): ﴿وَاتَّقُوا يَوْمًا لَّا تَجْزِي نَفْسٌ عَن نَّفْسٍ شَيْئًا وَلَا يُقْبَلُ مِنْهَا...﴾",
            questionEn = "Complete Al-Baqarah 2:48 precisely (beware the famous similarity with 2:123!): ﴿وَاتَّقُوا يَوْمًا لَّا تَجْزِي نَفْسٌ عَن نَّفْسٍ شَيْئًا وَلَا يُقْبَلُ مِنْهَا...﴾",
            optionsAr = listOf(
                "﴿عَدْلٌ وَلَا تَنفَعُهَا شَفَاعَةٌ وَلَا هُمْ يُنصَرُونَ﴾",
                "﴿شَفَاعَةٌ وَلَا يُؤْخَذُ مِنْهَا عَدْلٌ وَلَا هُمْ يُنصَرُونَ﴾",
                "﴿فِدْيَةٌ وَلَا تَنفَعُهَا شَفَاعَةٌ وَلَا هُمْ يُنصَرُونَ﴾",
                "﴿صَرْفٌ وَلَا عَدْلٌ وَلَا هُمْ يُنصَرُونَ﴾"
            ),
            optionsEn = listOf(
                "﴿عَدْلٌ وَلَا تَنفَعُهَا شَفَاعَةٌ وَلَا هُمْ يُنصَرُونَ﴾ (2:123 wording!)",
                "﴿شَفَاعَةٌ وَلَا يُؤْخَذُ مِنْهَا عَدْلٌ وَلَا هُمْ يُنصَرُونَ﴾",
                "﴿فِدْيَةٌ وَلَا تَنفَعُهَا شَفَاعَةٌ وَلَا هُمْ يُنصَرُونَ﴾",
                "﴿صَرْفٌ وَلَا عَدْلٌ وَلَا هُمْ يُنصَرُونَ﴾"
            ),
            correctIndex = 1,
            explanationAr = "في البقرة آية (٤٨) تقدّمت الشفاعة بلفظ ﴿وَلَا يُقْبَلُ مِنْهَا شَفَاعَةٌ وَلَا يُؤْخَذُ مِنْهَا عَدْلٌ وَلَا هُمْ يُنصَرُونَ﴾، أما في آية (١٢٣) فتقدّم العدل بلفظ ﴿وَلَا يُقْبَلُ مِنْهَا عَدْلٌ وَلَا تَنفَعُهَا شَفَاعَةٌ وَلَا هُمْ يُنصَرُونَ﴾.",
            explanationEn = "Al-Baqarah 2:48 reads 'wa la yuqbalu minha shafa'atun wa la yu'khadhu minha adlun'; 2:123 reverses the order to 'adlun wa la tanfa'uha shafa'atun'.",
            referenceAr = "سورة البقرة: ٤٨ (مقارنة بآية ١٢٣)"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_02",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية بدقة (من سورة البقرة: ١٢٦ — دعاء إبراهيم عليه السلام، واحذر التشابه مع سورة إبراهيم: ٣٥!): ﴿وَإِذْ قَالَ إِبْرَاهِيمُ رَبِّ اجْعَلْ هَٰذَا...﴾",
            questionEn = "Complete Prophet Ibrahim's supplication in Al-Baqarah 2:126 (beware Surah Ibrahim 14:35!): ﴿وَإِذْ قَالَ إِبْرَاهِيمُ رَبِّ اجْعَلْ هَٰذَا...﴾",
            optionsAr = listOf(
                "﴿الْبَلَدَ آمِنًا وَاجْنُبْنِي وَبَنِيَّ أَن نَّعْبُدَ الْأَصْنَامَ﴾",
                "﴿الْبَلَدَ آمِنًا وَارْزُقْ أَهْلَهُ مِنَ الثَّمَرَاتِ﴾",
                "﴿بَلَدًا آمِنًا وَارْزُقْ أَهْلَهُ مِنَ الثَّمَرَاتِ مَنْ آمَنَ مِنْهُم بِاللَّهِ وَالْيَوْمِ الْآخِرِ﴾",
                "﴿بَلَدًا آمِنًا وَاجْنُبْنِي وَبَنِيَّ أَن نَّعْبُدَ الْأَصْنَامَ﴾"
            ),
            optionsEn = listOf(
                "﴿الْبَلَدَ آمِنًا وَاجْنُبْنِي وَبَنِيَّ أَن نَّعْبُدَ الْأَصْنَامَ﴾ (Surah Ibrahim 14:35!)",
                "﴿الْبَلَدَ آمِنًا وَارْزُقْ أَهْلَهُ مِنَ الثَّمَرَاتِ﴾ (with Al-Balad)",
                "﴿بَلَدًا آمِنًا وَارْزُقْ أَهْلَهُ مِنَ الثَّمَرَاتِ مَنْ آمَنَ مِنْهُم بِاللَّهِ وَالْيَوْمِ الْآخِرِ﴾ (indefinite Baladan)",
                "﴿بَلَدًا آمِنًا وَاجْنُبْنِي وَبَنِيَّ...﴾"
            ),
            correctIndex = 2,
            explanationAr = "في البقرة (١٢٦) جاءت نكرة ﴿بَلَدًا آمِنًا﴾ لأن مكة لم تكن بلداً بعد حين دعا، ثم ﴿وَارْزُقْ أَهْلَهُ مِنَ الثَّمَرَاتِ...﴾؛ بينما في سورة إبراهيم (٣٥) جاءت معرفة ﴿هَٰذَا الْبَلَدَ آمِنًا وَاجْنُبْنِي وَبَنِيَّ...﴾ بعد أن صارت بلداً مأهولاً.",
            explanationEn = "Al-Baqarah 2:126 uses indefinite 'Baladan aminan' followed by 'warzuq ahlahu', whereas Surah Ibrahim 14:35 uses definite 'al-Balada aminan'.",
            referenceAr = "سورة البقرة: ١٢٦ (مقارنة بسورة إبراهيم: ٣٥)"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_03",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية الكريمة بدقة (من سورة آل عمران: ١٠٢): ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ حَقَّ تُقَاتِهِ...﴾",
            questionEn = "Complete Surah Al-Imran (3:102) accurately: ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ حَقَّ تُقَاتِهِ...﴾",
            optionsAr = listOf(
                "﴿وَقُولُوا قَوْلًا سَدِيدًا﴾",
                "﴿وَابْتَغُوا إِلَيْهِ الْوَسِيلَةَ وَجَاهِدُوا فِي سَبِيلِهِ﴾",
                "﴿وَلْتَنظُرْ نَفْسٌ مَّا قَدَّمَتْ لِغَدٍ﴾",
                "﴿وَلَا تَمُوتُنَّ إِلَّا وَأَنتُم مُّسْلِمُونَ﴾"
            ),
            optionsEn = listOf(
                "﴿وَقُولُوا قَوْلًا سَدِيدًا﴾ (Al-Ahzab 33:70)",
                "﴿وَابْتَغُوا إِلَيْهِ الْوَسِيلَةَ...﴾ (Al-Ma'idah 5:35)",
                "﴿وَلْتَنظُرْ نَفْسٌ مَّا قَدَّمَتْ لِغَدٍ﴾ (Al-Hashr 59:18)",
                "﴿وَلَا تَمُوتُنَّ إِلَّا وَأَنتُم مُّسْلِمُونَ﴾"
            ),
            correctIndex = 3,
            explanationAr = "الآية ١٠٢ من سورة آل عمران: ﴿يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ حَقَّ تُقَاتِهِ وَلَا تَمُوتُنَّ إِلَّا وَأَنتُم مُّسْلِمُونَ﴾، وتليها مباشرةً آية الاعتصام ﴿وَاعْتَصِمُوا بِحَبْلِ اللَّهِ جَمِيعًا وَلَا تَفَرَّقُوا﴾.",
            explanationEn = "Al-Imran 3:102 concludes with 'wa la tamutunna illa wa antum muslimun'.",
            referenceAr = "سورة آل عمران: ١٠٢"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_04",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية بدقة (من سورة الإسراء: ٣١ — واحذر التشابه مع سورة الأنعام: ١٥١!): ﴿وَلَا تَقْتُلُوا أَوْلَادَكُمْ خَشْيَةَ إِمْلَاقٍ...﴾",
            questionEn = "Complete Surah Al-Isra (17:31) precisely (beware Al-An'am 6:151!): ﴿وَلَا تَقْتُلُوا أَوْلَادَكُمْ خَشْيَةَ إِمْلَاقٍ...﴾",
            optionsAr = listOf(
                "﴿نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ ۚ إِنَّ قَتْلَهُمْ كَانَ خِطْئًا كَبِيرًا﴾",
                "﴿نَّحْنُ نَرْزُقُكُمْ وَإِيَّاهُمْ ۚ إِنَّ قَتْلَهُمْ كَانَ خِطْئًا كَبِيرًا﴾",
                "﴿نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ ۖ وَلَا تَقْرَبُوا الْفَوَاحِشَ﴾",
                "﴿إِنَّ اللَّهَ يَرْزُقُكُمْ وَإِيَّاهُمْ ۚ وَكَانَ ذَٰلِكَ إِثْمًا كَبِيرًا﴾"
            ),
            optionsEn = listOf(
                "﴿نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ ۚ إِنَّ قَتْلَهُمْ كَانَ خِطْئًا كَبِيرًا﴾ (children first!)",
                "﴿نَّحْنُ نَرْزُقُكُمْ وَإِيَّاهُمْ...﴾ (parents first — Al-An'am order!)",
                "﴿نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ ۖ وَلَا تَقْرَبُوا الْفَوَاحِشَ﴾",
                "﴿إِنَّ اللَّهَ يَرْزُقُكُمْ وَإِيَّاهُمْ...﴾"
            ),
            correctIndex = 0,
            explanationAr = "في الإسراء (٣١): ﴿خَشْيَةَ إِمْلَاقٍ﴾ (خوف الفقر بسبب الأولاد) فقدّم رزق الأولاد: ﴿نَّحْنُ نَرْزُقُهُمْ وَإِيَّاكُمْ ۚ إِنَّ قَتْلَهُمْ كَانَ خِطْئًا كَبِيرًا﴾؛ بينما في الأنعام (١٥١): ﴿مِّنْ إِمْلَاقٍ﴾ (فقر واقع بالآباء) فقدّم رزق الآباء: ﴿نَّحْنُ نَرْزُقُكُمْ وَإِيَّاهُمْ﴾!",
            explanationEn = "In Al-Isra 17:31 (fear of poverty from children), children's sustenance is named first: 'Nahnu narzuquhum wa iyyakum'; in Al-An'am 6:151 (existing poverty), parents come first.",
            referenceAr = "سورة الإسراء: ٣١ (مقارنة بالأنعام: ١٥١)"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_05",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية بدقة (من سورة الكهف: ١٠٧–١٠٨): ﴿إِنَّ الَّذِينَ آمَنُوا وَعَمِلُوا الصَّالِحَاتِ كَانَتْ لَهُمْ جَنَّاتُ الْفِرْدَوْسِ نُزُلًا ۝ ...﴾",
            questionEn = "Complete the exact following verse in Surah Al-Kahf (18:108): ﴿...كَانَتْ لَهُمْ جَنَّاتُ الْفِرْدَوْسِ نُزُلًا ۝ ...﴾",
            optionsAr = listOf(
                "﴿خَالِدِينَ فِيهَا أَبَدًا رَّضِيَ اللَّهُ عَنْهُمْ وَرَضُوا عَنْهُ﴾",
                "﴿خَالِدِينَ فِيهَا لَا يَبْغُونَ عَنْهَا حِوَلًا﴾",
                "﴿خَالِدِينَ فِيهَا مَا دَامَتِ السَّمَاوَاتُ وَالْأَرْضُ﴾",
                "﴿خَالِدِينَ فِيهَا وَنِعْمَ أَجْرُ الْعَامِلِينَ﴾"
            ),
            optionsEn = listOf(
                "﴿خَالِدِينَ فِيهَا أَبَدًا رَّضِيَ اللَّهُ عَنْهُمْ...﴾",
                "﴿خَالِدِينَ فِيهَا لَا يَبْغُونَ عَنْهَا حِوَلًا﴾",
                "﴿خَالِدِينَ فِيهَا مَا دَامَتِ السَّمَاوَاتُ وَالْأَرْضُ﴾",
                "﴿خَالِدِينَ فِيهَا وَنِعْمَ أَجْرُ الْعَامِلِينَ﴾"
            ),
            correctIndex = 1,
            explanationAr = "الآية ١٠٨ من سورة الكهف: ﴿خَالِدِينَ فِيهَا لَا يَبْغُونَ عَنْهَا حِوَلًا﴾ أي لا يطلبون عنها تحوُّلاً ولا انتقالاً لكمال نعيمها.",
            explanationEn = "Al-Kahf 18:108 reads: 'Khalidina fiha la yabghuna anha hiwala' (never desiring any transfer from it).",
            referenceAr = "سورة الكهف: ١٠٧–١٠٨"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_06",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية الكريمة بدقة (من سورة يس: ٢٠ — واحذر التشابه مع سورة القصص: ٢٠!): ﴿وَجَاءَ مِنْ أَقْصَى الْمَدِينَةِ رَجُلٌ يَسْعَىٰ قَالَ...﴾",
            questionEn = "Complete Surah Ya-Sin (36:20) accurately (beware Surah Al-Qasas 28:20!): ﴿وَجَاءَ مِنْ أَقْصَى الْمَدِينَةِ رَجُلٌ يَسْعَىٰ قَالَ...﴾",
            optionsAr = listOf(
                "﴿يَا مُوسَىٰ إِنَّ الْمَلَأَ يَأْتَمِرُونَ بِكَ لِيَقْتُلُوكَ فَاخْرُجْ﴾",
                "﴿يَا قَوْمِ إِنِّي لَكُمْ نَذِيرٌ مُّبِينٌ﴾",
                "﴿يَا قَوْمِ اتَّبِعُوا الْمُرْسَلِينَ ۝ اتَّبِعُوا مَن لَّا يَسْأَلُكُمْ أَجْرًا وَهُم مُّهْتَدُونَ﴾",
                "﴿يَا قَوْمِ اعْبُدُوا اللَّهَ مَا لَكُم مِّنْ إِلَٰهٍ غَيْرُهُ﴾"
            ),
            optionsEn = listOf(
                "﴿يَا مُوسَىٰ إِنَّ الْمَلَأَ يَأْتَمِرُونَ بِكَ...﴾ (Al-Qasas 28:20!)",
                "﴿يَا قَوْمِ إِنِّي لَكُمْ نَذِيرٌ مُّبِينٌ﴾",
                "﴿يَا قَوْمِ اتَّبِعُوا الْمُرْسَلِينَ ۝ اتَّبِعُوا مَن لَّا يَسْأَلُكُمْ أَجْرًا وَهُم مُّهْتَدُونَ﴾",
                "﴿يَا قَوْمِ اعْبُدُوا اللَّهَ مَا لَكُم مِّنْ إِلَٰهٍ غَيْرُهُ﴾"
            ),
            correctIndex = 2,
            explanationAr = "لاحظ الفرق اللطيف بين الموضعين: في يس (٢٠) تقدّم الجار والمجرور ﴿وَجَاءَ مِنْ أَقْصَى الْمَدِينَةِ رَجُلٌ يَسْعَىٰ قَالَ يَا قَوْمِ اتَّبِعُوا الْمُرْسَلِينَ﴾، أما في القصص (٢٠) فتقدّم الفاعل ﴿وَجَاءَ رَجُلٌ مِّنْ أَقْصَى الْمَدِينَةِ يَسْعَىٰ قَالَ يَا مُوسَىٰ...﴾.",
            explanationEn = "Ya-Sin 36:20 places 'min aqsa al-madinati' before 'rajulun' and continues 'Ya qawmi ittabi'u al-mursalin'; Al-Qasas 28:20 places 'rajulun' first.",
            referenceAr = "سورة يس: ٢٠–٢١ (مقارنة بالقصص: ٢٠)"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_07",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية بدقة (من سورة الزمر: ٥٣): ﴿قُلْ يَا عِبَادِيَ الَّذِينَ أَسْرَفُوا عَلَىٰ أَنفُسِهِمْ لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا...﴾",
            questionEn = "Complete the exact closing of Surah Az-Zumar (39:53): ﴿...إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا...﴾",
            optionsAr = listOf(
                "﴿إِنَّهُ هُوَ التَّوَّابُ الرَّحِيمُ﴾",
                "﴿وَهُوَ الْغَفُورُ الْوَدُودُ﴾",
                "﴿إِنَّ اللَّهَ كَانَ غَفُورًا رَّحِيمًا﴾",
                "﴿إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ﴾"
            ),
            optionsEn = listOf(
                "﴿إِنَّهُ هُوَ التَّوَّابُ الرَّحِيمُ﴾",
                "﴿وَهُوَ الْغَفُورُ الْوَدُودُ﴾",
                "﴿إِنَّ اللَّهَ كَانَ غَفُورًا رَّحِيمًا﴾",
                "﴿إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ﴾"
            ),
            correctIndex = 3,
            explanationAr = "خاتمة الآية ٥٣ من سورة الزمر هي: ﴿إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ﴾، وتليها ﴿وَأَنِيبُوا إِلَىٰ رَبِّكُمْ وَأَسْلِمُوا لَهُ﴾.",
            explanationEn = "Az-Zumar 39:53 ends precisely with 'Innahu Huwa al-Ghafur ar-Rahim'.",
            referenceAr = "سورة الزمر: ٥٣"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_08",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية الكريمة بدقة (من سورة ق: ١٦–١٨): ﴿وَلَقَدْ خَلَقْنَا الْإِنسَانَ وَنَعْلَمُ مَا تُوَسْوِسُ بِهِ نَفْسُهُ...﴾",
            questionEn = "Complete Surah Qaf (50:16) accurately: ﴿وَلَقَدْ خَلَقْنَا الْإِنسَانَ وَنَعْلَمُ مَا تُوَسْوِسُ بِهِ نَفْسُهُ...﴾",
            optionsAr = listOf(
                "﴿وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ الْوَرِيدِ﴾",
                "﴿وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنكُمْ وَلَٰكِن لَّا تُبْصِرُونَ﴾",
                "﴿مَا يَلْفِظُ مِن قَوْلٍ إِلَّا لَدَيْهِ رَقِيبٌ عَتِيدٌ﴾ (مباشرةً في نفس الآية ١٦)",
                "﴿وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ وَاللَّهُ بِمَا تَعْمَلُونَ بَصِيرٌ﴾"
            ),
            optionsEn = listOf(
                "﴿وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ الْوَرِيدِ﴾",
                "﴿وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنكُمْ وَلَٰكِن لَّا تُبْصِرُونَ﴾ (Al-Waqi'ah 56:85)",
                "﴿مَا يَلْفِظُ مِن قَوْلٍ...﴾ (that is verse 18, not 16!)",
                "﴿وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ...﴾ (Al-Hadid 57:4)"
            ),
            correctIndex = 0,
            explanationAr = "تتمة الآية ١٦ من سورة ق: ﴿وَنَحْنُ أَقْرَبُ إِلَيْهِ مِنْ حَبْلِ الْوَرِيدِ﴾، أما آية ١٧ فـ﴿إِذْ يَتَلَقَّى الْمُتَلَقِّيَانِ...﴾ وآية ١٨ فـ﴿مَّا يَلْفِظُ مِن قَوْلٍ إِلَّا لَدَيْهِ رَقِيبٌ عَتِيدٌ﴾.",
            explanationEn = "Qaf 50:16 finishes with 'wa Nahnu aqrabu ilayhi min hablil-warid'.",
            referenceAr = "سورة ق: ١٦–١٨"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_09",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية الكريمة بدقة (من سورة الشرح: ٥–٨): ﴿فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ ...﴾",
            questionEn = "Complete the two concluding verses of Surah Ash-Sharh (94:7–8) immediately after 'Inna ma'al-usri yusra':",
            optionsAr = listOf(
                "﴿فَإِذَا فَرَغْتَ فَانصَبْ ۝ وَإِلَىٰ رَبِّكَ فَتَوَكَّلْ﴾",
                "﴿فَإِذَا فَرَغْتَ فَانصَبْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَب﴾",
                "﴿فَسَبِّحْ بِحَمْدِ رَبِّكَ وَاسْتَغْفِرْهُ ۝ إِنَّهُ كَانَ تَوَّابًا﴾",
                "﴿فَإِذَا فَرَغْتَ فَاصْبِرْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَب﴾"
            ),
            optionsEn = listOf(
                "﴿فَإِذَا فَرَغْتَ فَانصَبْ ۝ وَإِلَىٰ رَبِّكَ فَتَوَكَّلْ﴾",
                "﴿فَإِذَا فَرَغْتَ فَانصَبْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَب﴾",
                "﴿فَسَبِّحْ بِحَمْدِ رَبِّكَ...﴾",
                "﴿فَإِذَا فَرَغْتَ فَاصْبِرْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَب﴾"
            ),
            correctIndex = 1,
            explanationAr = "الآيتان ٧ و٨ من سورة الشرح: ﴿فَإِذَا فَرَغْتَ فَانصَبْ ۝ وَإِلَىٰ رَبِّكَ فَارْغَب﴾ أي: فإذا فرغت من أشغالك فاجتهد في العبادة والدعاء، واجعل رغبتك إلى ربك وحده.",
            explanationEn = "Ash-Sharh 94:7–8 reads: 'Fa-idha faraghta fansab, wa ila Rabbika farghab.'",
            referenceAr = "سورة الشرح: ٥–٨"
        ),
        GrandCompetitionQuestion(
            id = "qr_cmp_10",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "تكملة الآية · المتشابهات",
            subtopicEn = "Quran Verse Completion",
            questionAr = "أكمل الآية بدقة (من سورة الشعراء: ٨٠–٨٢ على لسان إبراهيم عليه السلام): ﴿وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ ۝ وَالَّذِي يُمِيتُنِي ثُمَّ يُحْيِينِ ۝ ...﴾",
            questionEn = "Complete the exact following verse in Surah Ash-Shu'ara (26:82): ﴿...وَالَّذِي يُمِيتُنِي ثُمَّ يُحْيِينِ ۝ ...﴾",
            optionsAr = listOf(
                "﴿رَبِّ هَبْ لِي حُكْمًا وَأَلْحِقْنِي بِالصَّالِحِينَ﴾ (مباشرةً في آية ٨٢)",
                "﴿وَالَّذِي أَطْمَعُ أَن يَرْحَمَنِي يَوْمَ الْقِيَامَةِ﴾",
                "﴿وَالَّذِي أَطْمَعُ أَن يَغْفِرَ لِي خَطِيئَتِي يَوْمَ الدِّينِ﴾",
                "﴿وَالَّذِي هُوَ يُطْعِمُنِي وَيَسْقِينِ﴾"
            ),
            optionsEn = listOf(
                "﴿رَبِّ هَبْ لِي حُكْمًا...﴾ (that is verse 83!)",
                "﴿وَالَّذِي أَطْمَعُ أَن يَرْحَمَنِي يَوْمَ الْقِيَامَةِ﴾",
                "﴿وَالَّذِي أَطْمَعُ أَن يَغْفِرَ لِي خَطِيئَتِي يَوْمَ الدِّينِ﴾",
                "﴿وَالَّذِي هُوَ يُطْعِمُنِي وَيَسْقِينِ﴾ (that is verse 79!)"
            ),
            correctIndex = 2,
            explanationAr = "الترتيب الدقيق في سورة الشعراء (٧٩–٨٣): ﴿وَالَّذِي هُوَ يُطْعِمُنِي وَيَسْقِينِ﴾ (٧٩) ← ﴿وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ﴾ (٨٠) ← ﴿وَالَّذِي يُمِيتُنِي ثُمَّ يُحْيِينِ﴾ (٨١) ← ﴿وَالَّذِي أَطْمَعُ أَن يَغْفِرَ لِي خَطِيئَتِي يَوْمَ الدِّينِ﴾ (٨٢) ← ﴿رَبِّ هَبْ لِي حُكْمًا...﴾ (٨٣).",
            explanationEn = "Ash-Shu'ara 26:82 is 'Walladhi atma'u an yaghfira li khati'ati yawmad-din'.",
            referenceAr = "سورة الشعراء: ٧٩–٨٣"
        )
    )

    // =========================================================================
    // 4. APPLIED QURANIC TAJWEED — HAFS 'AN 'ASIM (12 Ultra-Hard Questions — أحكام التجويد)
    // =========================================================================
    val quranTajweedQuestions: List<GrandCompetitionQuestion> = listOf(
        GrandCompetitionQuestion(
            id = "qr_tjw_01",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · النون الساكنة",
            subtopicEn = "Tajweed · Noon Sakinah",
            questionAr = "في علم التجويد: ما حكم النون الساكنة في الكلمات الأربع في القرآن ﴿الدُّنْيَا﴾ و﴿بُنْيَانٌ﴾ و﴿صِنْوَانٌ﴾ و﴿قِنْوَانٌ﴾ رغم مجيء الياء والواو بعدها؟",
            questionEn = "In Tajweed, what is the exact ruling for the Noon Sakinah in the four Quranic words الدُّنْيَا، بُنْيَانٌ، صِنْوَانٌ، قِنْوَانٌ despite being followed by Ya or Waw?",
            optionsAr = listOf(
                "إدغام ناقص بغنة بمقدار حركتين",
                "إخفاء حقيقي بغنة مرققة",
                "إدغام كامل بلا غنة",
                "إظهار مُطلق (وجوباً)؛ لأن الإدغام يُشترط فيه أن تكون النون وحرف الإدغام في كلمتين، وهنا اجتمعا في كلمة واحدة لئلا يلتبس بالمضاعف"
            ),
            optionsEn = listOf(
                "Incomplete Idgham with Ghunnah (2 counts)",
                "Real Ikhfa with light Ghunnah",
                "Complete Idgham without Ghunnah",
                "Izhar Mutlaq (obligatory clear pronunciation), because Idgham requires two separate words; these 4 are single words"
            ),
            correctIndex = 3,
            explanationAr = "الكلمات الأربع الوحيدة في القرآن التي جاءت فيها نون ساكنة بعدها واو أو ياء في كلمة واحدة هي: ﴿الدُّنْيَا﴾، ﴿بُنْيَانٌ﴾، ﴿صِنْوَانٌ﴾، ﴿قِنْوَانٌ﴾ وحكمها (الإظهار المطلق) وجوباً عند جميع القراء.",
            explanationEn = "All four single-word occurrences (Ad-Dunya, Bunyan, Sinwan, Qinwan) have obligatory Izhar Mutlaq (no Idgham).",
            referenceAr = "تحفة الأطفال · أحكام النون الساكنة والتنوين"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_02",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · المدود",
            subtopicEn = "Tajweed · Madd Rules",
            questionAr = "ما الكلمة الوحيدة في القرآن الكريم كله (تكررت في موضعين من سورة يونس آية ٥١ و٩١) التي يقع فيها «المدّ اللازم الكَلِمي المُخَفَّف»؟ وما مقداره؟",
            questionEn = "Which is the ONLY word in the entire Quran (occurring twice in Surah Yunus 10:51 & 91) containing Madd Lazim Kalimi Mukhaffaf, and what is its count?",
            optionsAr = listOf(
                "كلمة ﴿آلْآنَ﴾ في سورة يونس (٥١ و٩١) · ومقداره ٦ حركات لزوماً (أو تسهيل همزة الوصل بلا مد)",
                "كلمة ﴿الضَّالِّينَ﴾ في سورة الفاتحة · ومقداره ٦ حركات",
                "كلمة ﴿الطَّامَّةُ﴾ في سورة النازعات · ومقداره ٦ حركات",
                "كلمة ﴿أَتُحَاجُّونِّي﴾ في سورة الأنعام · ومقداره ٦ حركات"
            ),
            optionsEn = listOf(
                "﴿آلْآنَ﴾ in Surah Yunus (10:51 & 91) · 6 counts (or Tasheel without Madd)",
                "﴿الضَّالِّينَ﴾ in Al-Fatihah (that is Muthaqqal!)",
                "﴿الطَّامَّةُ﴾ in An-Nazi'at (that is Muthaqqal!)",
                "﴿أَتُحَاجُّونِّي﴾ in Al-An'am (that is Muthaqqal!)"
            ),
            correctIndex = 0,
            explanationAr = "المد اللازم الكلمي المخفف (أن يأتي بعد حرف المد حرف ساكن غير مشدد في كلمة) لا يوجد في القرآن كله إلا في كلمة ﴿آلْآنَ﴾ في موضعي سورة يونس (٥١ و٩١)؛ أما الضالين والطامة فمد لازم كلمي مثقل لوجود الشدة.",
            explanationEn = "Al-Ana (Yunus 10:51, 91) is the sole word in the Quran with Madd Lazim Kalimi Mukhaffaf (unshaddah Sukun after Madd); the others are Muthaqqal.",
            referenceAr = "تحفة الأطفال والجزريّة · باب أقسام المد اللازم"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_03",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · صفات الحروف",
            subtopicEn = "Tajweed · Letter Attributes (Sifat)",
            questionAr = "في صفات الحروف التي لا ضدّ لها: ما الحرف الوحيد الذي يتصف بصفة «الاستطالة»، وما الحرف الوحيد الذي يتصف بصفة «التفشّي» بالترتيب؟",
            questionEn = "Among non-opposite Tajweed attributes, which single Arabic letter uniquely carries Istitalah (elongation) and which uniquely carries Tafashshi (spreading of air), in exact order?",
            optionsAr = listOf(
                "الطاء (الاستطالة)، والسين (التفشّي)",
                "الضاد (الاستطالة)، والشين (التفشّي)",
                "الراء (الاستطالة)، والصاد (التفشّي)",
                "الضاد (التفشّي)، والشين (الاستطالة)"
            ),
            optionsEn = listOf(
                "Ta (Istitalah), Sin (Tafashshi)",
                "Dad / ض (Istitalah), and Shin / ش (Tafashshi)",
                "Ra (Istitalah), Sad (Tafashshi)",
                "Dad (Tafashshi), Shin (Istitalah)"
            ),
            correctIndex = 1,
            explanationAr = "الاستطالة (امتداد الصوت من أول إحدى حافتي اللسان إلى آخرها) صفة خاصة بحرف الضاد (ض) وحده، والتفشّي (انتشار الهواء في الفم عند النطق بالحرف) صفة خاصة بحرف الشين (ش) وحده. قال ابن الجزري: «وللتفشي الشينُ ضاداً استطل».",
            explanationEn = "As Ibn al-Jazari stated: 'For Tafashshi is Shin, and elongate Dad (Istitalah).'",
            referenceAr = "المقدمة الجزرية · باب صفات الحروف"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_04",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · أحكام الراء",
            subtopicEn = "Tajweed · Rules of Ra (الراء)",
            questionAr = "ما حكم الراء في كلمة ﴿فِرْقٍ﴾ (الشعراء: ٦٣) حالة الوصل، وفي كلمتَي ﴿مِصْرَ﴾ و﴿الْقِطْرِ﴾ حالة الوقف في رواية حفص؟",
            questionEn = "What is the Tajweed ruling on the letter Ra in ﴿فِرْقٍ﴾ (connected) and in ﴿مِصْرَ﴾ & ﴿الْقِطْرِ﴾ (upon stopping) in Hafs?",
            optionsAr = listOf(
                "التفخيم وجوباً في الكلمات الثلاث دون وجه آخر",
                "الترقيق وجوباً في الكلمات الثلاث دون وجه آخر",
                "يجوز فيها الوجهان (التفخيم والترقيق): ففي ﴿فِرْقٍ﴾ وصلاً الترقيق أرجح، وفي ﴿مِصْرَ﴾ وقفاً التفخيم أولى، وفي ﴿الْقِطْرِ﴾ وقفاً الترقيق أولى",
                "الإخفاء والغنة في جميعها"
            ),
            optionsEn = listOf(
                "Obligatory Tafkhim (heavy) in all three",
                "Obligatory Tarqiq (light) in all three",
                "Both Tafkhim & Tarqiq are permitted: Tarqiq is preferred in Firqin (connected) & Al-Qitr (stopping), while Tafkhim is preferred in Misra (stopping)",
                "Ikhfa with Ghunnah in all three"
            ),
            correctIndex = 2,
            explanationAr = "في ﴿فِرْقٍ﴾ وصلاً جاز الوجهان لاجتماع سبب الترقيق (الكسرة قبلها) ومانعه (حرف الاستعلاء المكسور بعدها)، والترقيق أرجح؛ وفي ﴿مِصْرَ﴾ وقفاً جاز الوجهان والتفخيم أولى؛ وفي ﴿الْقِطْرِ﴾ وقفاً جاز الوجهان والترقيق أولى.",
            explanationEn = "All three permit both Tafkhim and Tarqiq; Tarqiq is preferred in Firqin (wasl) and Al-Qitr (waqf), while Tafkhim is preferred in Misra (waqf).",
            referenceAr = "الغاية في علم التجويد وشرح الجزرية · أحكام الراء"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_05",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · الإدغام المتجانس",
            subtopicEn = "Tajweed · Mutajanisayn Idgham",
            questionAr = "ما نوع الإدغام في قوله تعالى ﴿أَحَطتُ﴾ (النمل: ٢٢) و﴿بَسَطتَ﴾ (المائدة: ٢٨) مقارنة بقوله تعالى ﴿ارْكَب مَّعَنَا﴾ (هود: ٤٢) عند حفص؟",
            questionEn = "What type of Idgham occurs in ﴿أَحَطتُ﴾ & ﴿بَسَطتَ﴾ compared to ﴿ارْكَب مَّعَنَا﴾ in Hafs?",
            optionsAr = listOf(
                "كلاهما إدغام متماثلين كامل",
                "كلاهما إدغام متجانسين كامل فتختفي صفة الطاء تماماً في ﴿أَحَطتُ﴾",
                "لا يوجد إدغام في ﴿ارْكَب مَّعَنَا﴾ بل إظهار للباء",
                "كلاهما إدغام متجانسين: لكن ﴿أَحَطتُ﴾ و﴿بَسَطتَ﴾ إدغام ناقص (تبقى فيه صفة الإطباق والاستعلاء للطاء دون قلقلة)، بينما ﴿ارْكَب مَّعَنَا﴾ إدغام كامل بغنة"
            ),
            optionsEn = listOf(
                "Both are complete Mutamathilayn Idgham",
                "Both are complete Mutajanisayn Idgham where Ta completely vanishes",
                "There is no Idgham in Irkab ma'ana",
                "Both are Mutajanisayn Idgham: Ahattu & Basatta are INCOMPLETE (retaining Ta's heaviness/Itbaq without Qalqalah), while Irkab ma'ana is COMPLETE with Ghunnah"
            ),
            correctIndex = 3,
            explanationAr = "الطاء والتاء متجانسان مخرجاً، وعند إدغام الطاء الساكنة في التاء (أحطت، بسطت، فرطتم) يكون الإدغام (ناقصاً) لبقاء صفة الاستعلاء والإطباق للطاء دون قلقلتها؛ أما الباء والميم في ﴿ارْكَب مَّعَنَا﴾ فإدغام متجانسين (كامل) بغنة.",
            explanationEn = "Ta into Ta (Ahattu/Basatta) is incomplete Mutajanisayn Idgham (keeping Itbaq without Qalqalah); Ba into Mim (Irkab ma'ana) is complete Mutajanisayn Idgham with Ghunnah.",
            referenceAr = "شرح المقدمة الجزرية · باب الإدغام المتجانس"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_06",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · الحروف المقطعة",
            subtopicEn = "Tajweed · Muqatta'ah Madd",
            questionAr = "في الحروف المقطعة أوائل السور ﴿الٓمٓ﴾ (البقرة: ١): ما نوع المد في «لام» ثم في «ميم» عند النطق بها متصلة؟",
            questionEn = "In the opening disconnected letters ﴿الٓمٓ﴾ (Al-Baqarah 2:1), what are the exact Madd types in 'Lam' and 'Mim' when recited connected?",
            optionsAr = listOf(
                "«لام»: مد لازم حرفي مُثقَّل (٦ حركات) لإدغام ميم (لام) في ميم (ميم) بغنة؛ و«ميم»: مد لازم حرفي مُخفَّف (٦ حركات) لعدم إدغام آخرها",
                "كلاهما مد طبيعي حركتان فقط",
                "«لام»: مد لازم حرفي مخفف؛ و«ميم»: مد لازم حرفي مثقل",
                "«ألف»: مد لازم ٦ حركات، و«لام» و«ميم»: مد عارض للسكون"
            ),
            optionsEn = listOf(
                "'Lam': Madd Lazim Harfi Muthaqqal (6 counts, due to Mim-into-Mim Idgham); 'Mim': Madd Lazim Harfi Mukhaffaf (6 counts)",
                "Both are natural Madd of 2 counts",
                "'Lam' is Mukhaffaf and 'Mim' is Muthaqqal",
                "'Alif' is 6 counts while Lam & Mim are Madd Arid"
            ),
            correctIndex = 0,
            explanationAr = "ألف لا مدّ فيها أصلاً، و«لامْ» تُدغم ميمها الساكنة في ميم «ميمْ» فتصير مشددة بغنة فيكون (مداً لازماً حرفياً مثقلاً ٦ حركات)، و«ميمْ» آخرها ساكن غير مدغم فتكون (مداً لازماً حرفياً مخففاً ٦ حركات).",
            explanationEn = "Alif has no Madd; Lam's ending Mim merges into Mim (Muthaqqal, 6 counts); Mim ends in unmerged Sukun (Mukhaffaf, 6 counts).",
            referenceAr = "تحفة الأطفال · باب المد اللازم الحرفي"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_07",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · القلقلة",
            subtopicEn = "Tajweed · Qalqalah Levels",
            questionAr = "في مراتب القلقلة (وحروفها «قُطْبُ جَدٍّ»): ما أعلى مراتب القلقلة (القلقلة الكبرى / الأكبر)، وما مثالها الصحيح عند الوقف؟",
            questionEn = "Among the levels of Qalqalah (letters ق ط ب ج د), which is the strongest/highest level and its exact Quranic example upon stopping?",
            optionsAr = listOf(
                "حرف القلقلة الساكن في وسط الكلمة مثل ﴿يَطْمَعُونَ﴾",
                "حرف القلقلة المشدَّد الموقوف عليه مثل ﴿وَتَبَّ﴾ و﴿الْحَقُّ﴾ و﴿الْحَجُّ﴾",
                "حرف القلقلة الساكن المخفف الموقوف عليه مثل ﴿الْفَلَقِ﴾",
                "حرف القلقلة المفتوح في وسط الكلمة مثل ﴿قَتَلَ﴾"
            ),
            optionsEn = listOf(
                "Sakin Qalqalah letter mid-word like ﴿يَطْمَعُونَ﴾",
                "Shaddah (geminated) Qalqalah letter upon stopping like ﴿وَتَبَّ﴾ and ﴿الْحَقُّ﴾",
                "Unshaddah Qalqalah letter upon stopping like ﴿الْفَلَقِ﴾",
                "Voweled Qalqalah letter mid-word"
            ),
            correctIndex = 1,
            explanationAr = "مراتب القلقلة ثلاث: أعلاها (الكبرى / الأكبر) في الموقوف عليه المشدد مثل ﴿وَتَبَّ﴾ و﴿الْحَقُّ﴾، تليها (الوسطى) في الموقوف عليه المخفف مثل ﴿الْفَلَقِ﴾، ثم (الصغرى) في الساكن وسط الكلمة أو الكلام مثل ﴿يَطْمَعُونَ﴾.",
            explanationEn = "The 3 Qalqalah ranks from strongest to lightest: (1) Stopped Shaddah (Watabb, Al-Haqq), (2) Stopped unshaddah (Al-Falaq), (3) Mid-word Sakin (Yatma'un).",
            referenceAr = "المقدمة الجزرية · باب القلقلة"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_08",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · الميم الساكنة",
            subtopicEn = "Tajweed · Meem Sakinah",
            questionAr = "ما الحكم التجويدي للميم الساكنة في قوله تعالى ﴿تَرْمِيهِم بِحِجَارَةٍ﴾، وما الحكم في ﴿وَلَهُم مَّا يَشْتَهُونَ﴾، وما الحكم في ﴿هُمْ فِيهَا﴾ على الترتيب؟",
            questionEn = "In exact order, what are the Meem Sakinah rulings in ﴿تَرْمِيهِم بِحِجَارَةٍ﴾, ﴿وَلَهُم مَّا يَشْتَهُونَ﴾, and ﴿هُمْ فِيهَا﴾?",
            optionsAr = listOf(
                "إظهار شفوي، ثم إخفاء شفوي، ثم إدغام مثلين صغير",
                "إقلاب، ثم إدغام بغنة، ثم إخفاء حقيقي",
                "إخفاء شفوي (بغنة)، ثم إدغام مثلين صغير (بغنة)، ثم إظهار شفوي (ويُشدَّد الإظهار عند الفاء والواو لئلا تختفي الميم!)",
                "إدغام كامل في المواضع الثلاثة جميعها"
            ),
            optionsEn = listOf(
                "Izhar Shafawi, then Ikhfa Shafawi, then Idgham Mithlayn",
                "Iqlab, then Idgham, then Ikhfa Haqiqi",
                "Ikhfa Shafawi (before Ba), Idgham Mithlayn Saghir (before Mim), and emphatic Izhar Shafawi (before Fa/Waw)",
                "Complete Idgham in all three"
            ),
            correctIndex = 2,
            explanationAr = "للميم الساكنة ٣ أحكام: (١) الإخفاء الشفوي عند الباء ﴿تَرْمِيهِم بِحِجَارَةٍ﴾، (٢) إدغام مثلين صغير عند الميم ﴿وَلَهُم مَّا﴾، (٣) الإظهار الشفوي عند باقي الحروف ويُحذر من إخفائها عند الواو والفاء لقرب المخرج واتحاده ﴿هُمْ فِيهَا﴾.",
            explanationEn = "Meem Sakinah before Ba = Ikhfa Shafawi; before Mim = Idgham Mithlayn Saghir; before Fa/Waw = emphatic Izhar Shafawi.",
            referenceAr = "تحفة الأطفال · أحكام الميم الساكنة"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_09",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · الألفات السبع",
            subtopicEn = "Tajweed · The Seven Alifs",
            questionAr = "في رواية حفص عن عاصم: ما حكم الألف ذات الصفر المستطيل ( ۠ ) في «الألفات السبع» مثل ﴿أَنَا۠﴾ و﴿لَّكِنَّا۠﴾ و﴿الظُّنُونَا۠﴾ و﴿الرَّسُولَا۠﴾؟",
            questionEn = "In Hafs 'an 'Asim, what is the ruling of the oblong-zero Alif ( ۠ ) in the Seven Alifs like ﴿أَنَا۠﴾, ﴿لَّكِنَّا۠﴾, ﴿الظُّنُونَا۠﴾?",
            optionsAr = listOf(
                "تثبت الألف وصلاً وتسقط وقفاً",
                "تثبت الألف في الوصل والوقف معاً بمقدار ٤ حركات",
                "تسقط الألف في الوصل والوقف معاً كالصفر المستدير",
                "تثبت الألف مدّاً طبيعياً (حركتين) عند الوقف عليها، وتسقط في حالة الوصل"
            ),
            optionsEn = listOf(
                "Pronounced when connected and dropped when stopping",
                "Pronounced 4 counts in both connection and stopping",
                "Dropped in both connection and stopping like the round zero",
                "Pronounced as a 2-count natural Madd upon STOPPING, and DROPPED when connecting"
            ),
            correctIndex = 3,
            explanationAr = "الصفر المستطيل ( ۠ ) فوق الألفات السبع (أنا، لكنا، الظنونا، الرسولا، السبيلا، قواريرا الأولى، وسلاسلا بخلاف فيها) يدل على إثبات الألف وقفاً وحذفها وصلاً؛ بخلاف الصفر المستدير ( ْ ) الذي يدل على سقوط الحرف وصلاً ووقفاً.",
            explanationEn = "The oblong zero ( ۠ ) indicates an Alif pronounced only when stopping and dropped when continuing.",
            referenceAr = "ضبط مصحف المدينة · أحكام الألفات السبع لحفص"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_10",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · اللامات السواكن",
            subtopicEn = "Tajweed · Lam Sakinah",
            questionAr = "ما حكم لام الفعل ولام الحرف الساكنتين في قوله تعالى ﴿قُل رَّبِّ﴾ و﴿بَل رَّفَعَهُ اللَّهُ﴾ مقارنة بقوله تعالى ﴿بَلْ ۜ رَانَ﴾ (المطففين: ١٤) عند حفص من الشاطبية؟",
            questionEn = "In Hafs (Shatibiyyah), what is the ruling on the Sakin Lam in ﴿قُل رَّبِّ﴾ and ﴿بَل رَّفَعَهُ﴾ compared to ﴿بَلْ ۜ رَانَ﴾ (Al-Mutaffifin 83:14)?",
            optionsAr = listOf(
                "إدغام متقاربين كامل بلا غنة في ﴿قُل رَّبِّ﴾ و﴿بَل رَّفَعَهُ﴾؛ أما ﴿بَلْ ۜ رَانَ﴾ فيمتنع فيها الإدغام بسبب السكتة الواجبة لحفص فتُقرأ بالإظهار والسكت",
                "الإدغام الكامل في المواضع الثلاثة جميعها بلا استثناء",
                "الإظهار في المواضع الثلاثة جميعها",
                "إدغام بغنة في ﴿قُل رَّبِّ﴾ وإخفاء في ﴿بَلْ رَانَ﴾"
            ),
            optionsEn = listOf(
                "Complete Mutagaribayn Idgham (no Ghunnah) in Qul Rabbi & Bal Rafa'ahu; in Bal Ran, obligatory Sakt prevents Idgham so it is pronounced clearly with Sakt",
                "Complete Idgham in all three without exception",
                "Clear Izhar in all three",
                "Idgham with Ghunnah in Qul Rabbi and Ikhfa in Bal Ran"
            ),
            correctIndex = 0,
            explanationAr = "القاعدة: تُدغم اللام الساكنة في الراء (إدغام متقاربين كامل بلا غنة) مثل ﴿قُل رَّبِّ﴾ و﴿بَل رَّفَعَهُ﴾، ويُستثنى لحفص من طريق الشاطبية ﴿كَلَّا ۖ بَلْ ۜ رَانَ﴾ لأن السكت يمنع الإدغام!",
            explanationEn = "Sakin Lam merges completely into Ra (Mutagaribayn), EXCEPT in Bal Ran (83:14) where Hafs's obligatory Sakt blocks Idgham.",
            referenceAr = "الشاطبية وتحفة الأطفال · أحكام لام الفعل والحرف"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_11",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · مراتب الغنة",
            subtopicEn = "Tajweed · Levels of Ghunnah",
            questionAr = "في علم التجويد: ما الترتيب الصحيح لـ «مراتب الغنّة» الأربع من الأكمل (الأطول والأقوى) إلى الأنقص؟",
            questionEn = "What is the exact ranking of the 4 levels of Ghunnah from fullest/strongest to lightest?",
            optionsAr = listOf(
                "المُظهَر ← المُخفى ← المُدغَم ← المُشدَّد",
                "الأكمل: المشدَّد والمدغم الكامل (إنَّ / ممّا) ← الكاملة: المخفى والمدغم الناقص والإقلاب ← الناقصة: الساكن المُظهَر ← الأنقص: المتحرك",
                "المخفى ← المشدَّد ← المتحرك ← الساكن المظهر",
                "جميع مراتب الغنة متساوية في الطول بمقدار حركتين"
            ),
            optionsEn = listOf(
                "Izhar -> Ikhfa -> Idgham -> Shaddah",
                "1st (Akmal): Shaddah & Complete Idgham -> 2nd (Kamilah): Ikhfa, Iqlab & Incomplete Idgham -> 3rd (Naqisah): Clear Sakin -> 4th (Anqas): Voweled",
                "Ikhfa -> Shaddah -> Voweled -> Clear Sakin",
                "All Ghunnah levels have the exact same duration"
            ),
            correctIndex = 1,
            explanationAr = "مراتب الغنة الأربع المتفق عليها عند المحققين: (١) أكمل ما تكون في النون والميم المشددتين والمدغم الكامل بغنة، (٢) كاملة في المخفى والمقلب والمدغم الناقص، (٣) ناقصة في الساكن المظهر، (٤) أنقص ما تكون في المتحرك.",
            explanationEn = "The 4 canonical Ghunnah tiers: Akmal (Shaddah/Idgham), Kamilah (Ikhfa/Iqlab), Naqisah (Izhar Sakin), Anqas (Voweled).",
            referenceAr = "المنير في أحكام التجويد · مراتب الغنة"
        ),
        GrandCompetitionQuestion(
            id = "qr_tjw_12",
            category = CompetitionCategory.QURAN,
            difficulty = CompetitionDifficulty.SCHOLAR,
            subtopicAr = "أحكام التجويد · أنواع المدود",
            subtopicEn = "Tajweed · Madd Hierarchy",
            questionAr = "في قاعدة «أقوى السببين» عند اجتماع سببين للمدّ على حرف مد واحد (مثل ﴿آمِّينَ﴾ و﴿السُّوءَ﴾ وقفاً): ما الترتيب الصحيح لقوة المدود الخمسة من الأقوى إلى الأضعف؟",
            questionEn = "In the Tajweed rule of 'Strongest of Two Madd Causes', what is the exact hierarchy of the 5 secondary Madds from strongest to weakest?",
            optionsAr = listOf(
                "المتصل ← اللازم ← المنفصل ← البدل ← العارض للسكون",
                "البدل ← المتصل ← اللازم ← العارض للسكون ← المنفصل",
                "اللازم ← المتصل ← العارض للسكون ← المنفصل ← البدل (يجمعها: أقوى المدود لازم فما اتصل فعارض فذو انفصال فبدل)",
                "المنفصل ← العارض للسكون ← المتصل ← اللازم ← البدل"
            ),
            optionsEn = listOf(
                "Muttasil -> Lazim -> Munfasil -> Badal -> Arid",
                "Badal -> Muttasil -> Lazim -> Arid -> Munfasil",
                "Lazim -> Muttasil -> Arid lis-Sukun -> Munfasil -> Badal",
                "Munfasil -> Arid -> Muttasil -> Lazim -> Badal"
            ),
            correctIndex = 2,
            explanationAr = "نظمها الشيخ إبراهيم السمنودي في بيته الشهير: «أقوى المدود لازمٌ فما اتّصل * فعارضٌ فذو انفصالٍ فبدل». ففي ﴿آمِّينَ﴾ يجتمع البدل واللازم فيُعمل بالأقوى وهو اللازم (٦ حركات)!",
            explanationEn = "The classic hierarchy (As-Samannudi): Lazim > Muttasil > Arid > Munfasil > Badal. In ﴿آمِّينَ﴾, Lazim overrides Badal.",
            referenceAr = "لآلئ البيان للسمنودي · قاعدة أقوى المدود"
        )
    )

    val allSpecializedQuestions: List<GrandCompetitionQuestion> =
        hadithCompletionAndIsnadQuestions +
            fiqhShariRulingsQuestions +
            quranVerseCompletionQuestions +
            quranTajweedQuestions
}
