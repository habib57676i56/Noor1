package com.example.ui.i18n

/**
 * Comprehensive Zero-English-Leak Uzbek (O'zbekcha — Latin script) localization engine
 * for NOOR Islamic Companion:
 * 1. Exact high-craft literary Uzbek translations for core & ecosystem UI strings.
 * 2. Dynamic pattern templates for numbers, pages, juzs, dates, counts & statuses.
 * 3. Safe multi-phrase & whole-word vocabulary fallback ensuring zero stray English UI words.
 */
object UzbekTranslations {

    fun translate(en: String): String {
        if (en.isBlank()) return en
        EXACT[en]?.let { return it }

        // Dynamic pattern translations
        translateDynamicPatterns(en)?.let { return it }

        // Safe multi-phrase + word-boundary fallback for any remaining composed UI strings
        return translateFallback(en)
    }

    private fun translateDynamicPatterns(en: String): String? {
        if (en.startsWith("Settings (")) {
            return en.replaceFirst("Settings", "Sozlamalar")
        }
        if (en.startsWith("Page ") && en.endsWith(" / 604")) {
            val page = en.removePrefix("Page ").removeSuffix(" / 604")
            return "$page-sahifa / 604"
        }
        if (en.startsWith("Page ") && en.removePrefix("Page ").all { it.isDigit() }) {
            return "${en.removePrefix("Page ")}-sahifa"
        }
        if (en.startsWith("Juz ") && en.removePrefix("Juz ").all { it.isDigit() }) {
            return "${en.removePrefix("Juz ")}-juz"
        }
        if (en.startsWith("Surah ")) {
            return en.replaceFirst("Surah ", "Sura ")
        }
        if (en.startsWith("Ayah ") && en.removePrefix("Ayah ").all { it.isDigit() }) {
            return "${en.removePrefix("Ayah ")}-oyat"
        }
        if (en.startsWith("Loading Madinah Mushaf page ")) {
            val rest = en.removePrefix("Loading Madinah Mushaf page ").removeSuffix("...")
            return "Madina Mushafi $rest-sahifasi yuklanmoqda..."
        }
        if (en.startsWith("Recording: ")) {
            return "Yozilmoqda: ${en.removePrefix("Recording: ")}"
        }
        if (en.startsWith("Last recording (")) {
            return "Oxirgi yozuv (${en.removePrefix("Last recording (")}"
        }
        if (en.startsWith("SpeechRecognizer error code: ")) {
            return "Nutqni aniqlash xato kodi: ${en.removePrefix("SpeechRecognizer error code: ")}"
        }
        if (en.startsWith("Test Mode")) {
            return en.replaceFirst("Test Mode", "Sinov rejimi")
        }
        if (en.startsWith("Download Surah ")) {
            return en.replaceFirst("Download Surah ", "Surani yuklab olish: ").replace(" Pages", " sahifalari")
        }
        if (en.startsWith("Download Full Juz ")) {
            return "${en.removePrefix("Download Full Juz ")}-juzni to'liq yuklab olish"
        }
        if (en.startsWith("Synced Recitation: ")) {
            return "Sinxron tilovat: ${en.removePrefix("Synced Recitation: ").replace("Ayah", "Oyat").replace("Word", "So'z")}"
        }
        if (en.endsWith(" Prayer Alert")) {
            return "${en.removeSuffix(" Prayer Alert")} namozi eslatmasi"
        }
        if (en.startsWith("Round ")) {
            return "${en.removePrefix("Round ")}-davra"
        }
        if (en.startsWith("Repeat ") && en.endsWith("x")) {
            return "Takrorlash ${en.removePrefix("Repeat ")}"
        }
        if (en.startsWith("Found ") && en.endsWith(" verses")) {
            return "Topildi: ${en.removePrefix("Found ").removeSuffix(" verses")} oyat"
        }
        if (en.startsWith("Last 7 Days")) {
            return en.replaceFirst("Last 7 Days", "Oxirgi 7 kun")
        }
        if (en.startsWith("Last 30 Days")) {
            return en.replaceFirst("Last 30 Days", "Oxirgi 30 kun")
        }
        if (en.startsWith("Tap to reveal Ayah ")) {
            val num = en.removePrefix("Tap to reveal Ayah ").substringBefore(" ")
            return "$num-oyatni ko'rish va yodlaganingizni sinash uchun bosing"
        }
        if (en.startsWith("Word Meanings: ")) {
            return "So'zlar ma'nosi: ${en.removePrefix("Word Meanings: ")}"
        }
        if (en.startsWith("Circles: ") && en.contains("Students: ")) {
            return en
                .replace("Circles:", "Halqalar:")
                .replace("Students:", "Talabalar:")
                .replace("Books:", "Kitoblar:")
                .replace("AI KB:", "Bilim bazasi:")
                .replace("Khatm:", "Xatmlar:")
        }
        if (en.startsWith("Quran Goal (") && en.endsWith(" Ayahs)")) {
            val inner = en.removePrefix("Quran Goal (").removeSuffix(" Ayahs)")
            return "Qur'on virdi ($inner oyat)"
        }
        if (en.startsWith("Tasbeeh Goal (") && en.endsWith(")")) {
            val inner = en.removePrefix("Tasbeeh Goal (").removeSuffix(")")
            return "Tasbeh maqsadi ($inner)"
        }
        if (en.startsWith("Adhkar Completed Today (") && en.endsWith(")")) {
            val inner = en.removePrefix("Adhkar Completed Today (").removeSuffix(")")
            return "Bugun bajarilgan zikrlar ($inner)"
        }
        if (en.endsWith(" sessions") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} mashg'ulot"
        }
        if (en.startsWith("Status: Completed by ")) {
            return "Holati: ${en.removePrefix("Status: Completed by ")} tomonidan yakunlandi ✓"
        }
        if (en.startsWith("Status: Claimed by ")) {
            return "Holati: ${en.removePrefix("Status: Claimed by ")} band qilgan"
        }
        if (en.startsWith("Invite Code: ")) {
            return "Taklif kodi: ${en.removePrefix("Invite Code: ")}"
        }
        if (en.startsWith("Claimed (") && en.endsWith(")")) {
            return "Band (${en.removePrefix("Claimed (").removeSuffix(")")})"
        }
        if (en.startsWith("Done (") && en.endsWith(")")) {
            return "Tugallandi (${en.removePrefix("Done (").removeSuffix(")")})"
        }
        if (en.startsWith("Open (") && en.endsWith(")")) {
            return "Bo'sh (${en.removePrefix("Open (").removeSuffix(")")})"
        }
        if (en.endsWith(" · Buffering...")) {
            return "${en.removeSuffix(" · Buffering...")} · Yuklanmoqda..."
        }
        if (en.startsWith("Next: ")) {
            return "Keyingi: ${translateFallback(en.removePrefix("Next: "))}"
        }
        if (en.endsWith(" Days") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} kun"
        }
        if (en.endsWith(" days") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} kun"
        }
        if (en.endsWith(" min") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} daq"
        }
        if (en.endsWith(" Ayahs") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} oyat"
        }
        if (en.endsWith(" Verses") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} oyat"
        }
        if (en.endsWith(" Hadiths") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} hadis"
        }
        if (en.endsWith(" Participants") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} ishtirokchi"
        }
        return null
    }

    private fun translateFallback(input: String): String {
        // Never alter pure URLs, emails, invite codes, or Arabic-only strings
        if (input.startsWith("http://") || input.startsWith("https://") || !input.any { it in 'A'..'Z' || it in 'a'..'z' }) {
            return input
        }
        var result = input

        // 1. Multi-word English phrases (longest first)
        for ((phrase, uz) in PHRASE_MAP) {
            if (result.contains(phrase, ignoreCase = true)) {
                result = Regex("(?i)\\b${Regex.escape(phrase)}\\b").replace(result) { match ->
                    preserveLeadingCase(match.value, uz)
                }
            }
        }

        // 2. Clean whole-word English vocabulary replacement
        result = WORD_REGEX.replace(result) { match ->
            val word = match.value
            if (word in PRESERVED_TOKENS) return@replace word
            val lower = word.lowercase()
            val mapped = WORD_MAP[lower] ?: return@replace word
            preserveLeadingCase(word, mapped)
        }

        return result
    }

    private fun preserveLeadingCase(original: String, translated: String): String {
        if (original.isEmpty() || translated.isEmpty()) return translated
        return if (original[0].isUpperCase() && translated[0].isLowerCase()) {
            translated.replaceFirstChar { it.uppercaseChar() }
        } else {
            translated
        }
    }

    private val WORD_REGEX = Regex("\\b[A-Za-z][A-Za-z']*\\b")

    private val PRESERVED_TOKENS = setOf(
        "NOOR", "HD", "PNG", "JPG", "PDF", "GPS", "OLED", "MP3", "M4A", "SM",
        "APK", "JSON", "ZIP", "URL", "API", "KB", "MB", "GB", "AM", "PM", "AR",
        "EN", "UZ", "RU", "DSP", "RBAC", "Google", "YouTube", "WhatsApp", "Telegram",
        "Android", "Instagram", "Allah", "Muhammad", "Quran", "Mushaf", "Sahih",
        "Bukhari", "Muslim", "Alafasy", "Husary", "Osama", "Kaaba", "Makkah", "Madinah"
    )

    private val PHRASE_MAP: List<Pair<String, String>> = listOf(
        "Prayer Times" to "Namoz vaqtlari",
        "Holy Quran" to "Qur'oni Karim",
        "Hijri Calendar" to "Hijriy taqvim",
        "Qibla Compass" to "Qibla kompasi",
        "Qibla Direction" to "Qibla yo'nalishi",
        "Morning Adhkar" to "Tonggi zikrlar",
        "Evening Adhkar" to "Kechki zikrlar",
        "Daily Adhkar" to "Kunlik zikrlar",
        "Sunnah Fasting" to "Sunnat ro'za",
        "Sunnah Reminders" to "Sunnat eslatmalari",
        "Lock Screen" to "Qulf ekrani",
        "Home Screen" to "Bosh ekran",
        "Always-On" to "Doimiy ekran",
        "Dark Mode" to "Tungi rejim",
        "Light Mode" to "Kunduzgi rejim",
        "Sign In" to "Kirish",
        "Sign Out" to "Chiqish",
        "Log Out" to "Chiqish",
        "Try Again" to "Qayta urinish",
        "No Internet" to "Internet yo'q",
        "Check your internet connection" to "Internet aloqangizni tekshiring",
        "Tap to" to "Bosing:",
        "Tap anywhere" to "Istalgan joyni bosing",
        "Search city" to "Shaharni qidiring",
        "Select City" to "Shaharni tanlang",
        "Calculation Method" to "Hisoblash usuli",
        "Offline Verified" to "Oflayn tasdiqlangan",
        "Daily Goal" to "Kunlik maqsad",
        "Active Streak" to "Uzluksiz kunlar",
        "Current Streak" to "Joriy davomiylik",
        "Reading Progress" to "O'qish natijasi",
        "Worship Activity" to "Ibodat faolligi",
        "Consistency Milestones" to "Davomiylik yutuqlari",
        "Custom Daily Routines" to "Shaxsiy kunlik vazifalar",
        "Add Routine" to "Vazifa qo'shish",
        "Share Card" to "Kartani ulashish",
        "Save to Gallery" to "Galereyaga saqlash",
        "Copied to clipboard" to "Buferga nusxalandi",
        "Play Audio" to "Audioni tinglash",
        "Stop Audio" to "Audioni to'xtatish",
        "Voice Recorder" to "Ovoz yozgich",
        "Super Admin" to "Bosh administrator",
        "Honor Roll" to "Faxriy ro'yxat",
        "Certificate ID" to "Sertifikat raqami",
        "Issue Date" to "Berilgan sana",
        "Winner Name" to "G'olib ismi",
        "1st Place" to "1-o'rin",
        "2nd Place" to "2-o'rin",
        "3rd Place" to "3-o'rin",
        "No results found" to "Hech qanday natija topilmadi",
        "Coming soon" to "Tez kunda",
        "Not available" to "Mavjud emas",
        "All rights reserved" to "Barcha huquqlar himoyalangan",
        "Distance to Kaaba" to "Ka'bagacha masofa",
        "Walking time" to "Piyoda vaqt",
        "Open in Maps" to "Xaritada ochish",
        "Get Directions" to "Yo'nalishni ko'rish",
        "Start Test" to "Sinovni boshlash",
        "Next Question" to "Keyingi savol",
        "Previous Question" to "Oldingi savol",
        "Correct Answer" to "To'g'ri javob",
        "Wrong Answer" to "Noto'g'ri javob",
        "Final Score" to "Yakuniy ball",
        "Time Left" to "Qolgan vaqt",
        "Last Updated" to "Oxirgi yangilanish",
        "Choose Theme" to "Mavzuni tanlang",
        "Font Size" to "Shrift o'lchami",
        "Text Size" to "Matn o'lchami",
        "Sound Effects" to "Tovush effektlari",
        "Notification Permission" to "Bildirishnoma ruxsati",
        "Location Permission" to "Joylashuv ruxsati",
        "Microphone Permission" to "Mikrofon ruxsati",
        "Grant Permission" to "Ruxsat berish",
        "Open Settings" to "Sozlamalarni ochish",
        "Read More" to "Batafsil o'qish",
        "Learn More" to "Ko'proq bilish",
        "Quick Actions" to "Tezkor amallar",
        "Quick Access" to "Tezkor kirish",
        "Recommended" to "Tavsiya etiladi",
        "Popular" to "Mashhur",
        "Featured" to "Tanlangan",
        "New" to "Yangi"
    )

    private val WORD_MAP: Map<String, String> = mapOf(
        // Islamic core vocabulary
        "prayer" to "namoz",
        "prayers" to "namozlar",
        "prayed" to "o'qildi",
        "fajr" to "Bomdod",
        "sunrise" to "Quyosh chiqishi",
        "dhuhr" to "Peshin",
        "asr" to "Asr",
        "maghrib" to "Shom",
        "isha" to "Xufton",
        "tahajjud" to "Tahajjud",
        "duha" to "Zuho",
        "qiyam" to "Qiyomul-layl",
        "witr" to "Vitr",
        "jummah" to "Juma",
        "friday" to "Juma",
        "adhan" to "Azon",
        "iqamah" to "Iqomat",
        "qibla" to "Qibla",
        "mosque" to "masjid",
        "mosques" to "masjidlar",
        "surah" to "sura",
        "surahs" to "suralar",
        "ayah" to "oyat",
        "ayahs" to "oyatlar",
        "verse" to "oyat",
        "verses" to "oyatlar",
        "juz" to "juz",
        "hizb" to "hizb",
        "page" to "sahifa",
        "pages" to "sahifalar",
        "khatm" to "Xatm",
        "hifz" to "Hifz",
        "tajweed" to "Tajvid",
        "tafsir" to "Tafsir",
        "tafseer" to "Tafsir",
        "hadith" to "hadis",
        "hadiths" to "hadislar",
        "sunnah" to "Sunnat",
        "seerah" to "Siyrat",
        "fiqh" to "Fiqh",
        "aqeedah" to "Aqida",
        "shariah" to "Shariat",
        "dhikr" to "zikr",
        "adhkar" to "zikrlar",
        "tasbih" to "Tasbeh",
        "tasbeeh" to "Tasbeh",
        "dua" to "duo",
        "duas" to "duolar",
        "supplication" to "duo",
        "supplications" to "duolar",
        "remembrance" to "zikr",
        "fasting" to "ro'za",
        "ramadan" to "Ramazon",
        "hijri" to "Hijriy",
        "gregorian" to "Milodiy",
        "zakat" to "Zakot",
        "charity" to "sadaqa",
        "wudu" to "tahorat",
        "ablution" to "tahorat",
        "umrah" to "Umra",
        "hajj" to "Haj",
        "ruqyah" to "Ruqya",
        "qada" to "Qazo",
        "mirath" to "Meros",
        "inheritance" to "meros",
        "reciter" to "qori",
        "reciters" to "qorilar",
        "recitation" to "tilovat",
        "recitations" to "tilovatlar",
        "recite" to "tilovat qilish",
        "prophet" to "Payg'ambar",
        "prophets" to "Payg'ambarlar",
        "blessed" to "muborak",
        "authentic" to "sahih",
        "verified" to "tasdiqlangan",
        "islamic" to "islomiy",
        "spiritual" to "ruhiy",
        "worship" to "ibodat",
        "faith" to "iymon",
        "mercy" to "rahmat",
        "forgiveness" to "mag'firat",
        "patience" to "sabr",
        "gratitude" to "shukr",
        "paradise" to "Jannat",
        "heart" to "qalb",
        "soul" to "ruh",
        "peace" to "tinchlik",
        "light" to "nur",
        "guidance" to "hidoyat",
        "knowledge" to "ilm",
        "scholar" to "olim",
        "scholarly" to "ilmiy",
        "teacher" to "ustoz",
        "student" to "talaba",
        "students" to "talabalar",
        "circle" to "halqa",
        "circles" to "halqalar",
        "family" to "oila",
        "friends" to "do'stlar",
        "community" to "jamoa",
        "ummah" to "Ummat",
        "moon" to "Oy",
        "crescent" to "Hilol",
        "eclipse" to "tutilish",
        "sun" to "Quyosh",
        "shadow" to "soya",
        "star" to "yulduz",
        "stars" to "yulduzlar",
        "sky" to "osmon",
        "earth" to "Yer",
        "globe" to "Globus",
        "astrolabe" to "Asturlob",
        "calligraphy" to "xattotlik",
        "gold" to "oltin",
        "golden" to "oltin",
        "silver" to "kumush",
        "emerald" to "zumrad",
        "obsidian" to "qora",
        "royal" to "shohona",

        // Common UI / App vocabulary
        "home" to "Bosh sahifa",
        "settings" to "Sozlamalar",
        "profile" to "Profil",
        "account" to "Hisob",
        "language" to "Til",
        "theme" to "Mavzu",
        "themes" to "Mavzular",
        "appearance" to "Ko'rinish",
        "dark" to "qorong'i",
        "night" to "tungi",
        "day" to "kun",
        "days" to "kunlar",
        "daily" to "kunlik",
        "week" to "hafta",
        "weekly" to "haftalik",
        "month" to "oy",
        "monthly" to "oylik",
        "year" to "yil",
        "yearly" to "yillik",
        "today" to "bugun",
        "tomorrow" to "ertaga",
        "yesterday" to "kecha",
        "now" to "hozir",
        "time" to "vaqt",
        "times" to "vaqtlar",
        "hour" to "soat",
        "hours" to "soat",
        "minute" to "daqiqa",
        "minutes" to "daqiqa",
        "second" to "soniya",
        "seconds" to "soniya",
        "date" to "sana",
        "calendar" to "taqvim",
        "schedule" to "jadval",
        "schedules" to "jadvallar",
        "reminder" to "eslatma",
        "reminders" to "eslatmalar",
        "alert" to "ogohlantirish",
        "alerts" to "ogohlantirishlar",
        "notification" to "bildirishnoma",
        "notifications" to "bildirishnomalar",
        "alarm" to "budilnik",
        "timer" to "taymer",
        "countdown" to "ortga hisob",
        "remaining" to "qolgan",
        "next" to "keyingi",
        "previous" to "oldingi",
        "current" to "joriy",
        "upcoming" to "yaqinlashayotgan",
        "recent" to "so'nggi",
        "latest" to "eng yangi",
        "history" to "tarix",
        "progress" to "natija",
        "summary" to "xulosa",
        "report" to "hisobot",
        "statistics" to "statistika",
        "stats" to "statistika",
        "streak" to "davomiylik",
        "goal" to "maqsad",
        "goals" to "maqsadlar",
        "target" to "maqsad",
        "milestone" to "yutuq",
        "milestones" to "yutuqlar",
        "achievement" to "yutuq",
        "achievements" to "yutuqlar",
        "badge" to "nishon",
        "award" to "mukofot",
        "reward" to "mukofot",
        "certificate" to "sertifikat",
        "certificates" to "sertifikatlar",
        "winner" to "g'olib",
        "winners" to "g'oliblar",
        "rank" to "o'rin",
        "score" to "ball",
        "points" to "ball",
        "level" to "daraja",
        "quiz" to "viktorina",
        "quizzes" to "viktorinalar",
        "competition" to "musobaqa",
        "competitions" to "musobaqalar",
        "contest" to "tanlov",
        "contests" to "tanlovlar",
        "question" to "savol",
        "questions" to "savollar",
        "answer" to "javob",
        "answers" to "javoblar",
        "correct" to "to'g'ri",
        "wrong" to "noto'g'ri",
        "passed" to "o'tdi",
        "failed" to "o'tmadi",
        "test" to "sinov",
        "tests" to "sinovlar",
        "check" to "tekshirish",
        "verify" to "tekshirish",
        "review" to "takrorlash",
        "practice" to "mashq",
        "learn" to "o'rganish",
        "learning" to "ta'lim",
        "study" to "o'qish",
        "read" to "o'qish",
        "reading" to "o'qish",
        "listen" to "tinglash",
        "listening" to "tinglash",
        "play" to "ijro etish",
        "playing" to "ijro etilmoqda",
        "pause" to "pauza",
        "paused" to "to'xtatilgan",
        "stop" to "to'xtatish",
        "resume" to "davom ettirish",
        "repeat" to "takrorlash",
        "record" to "yozish",
        "recording" to "yozuv",
        "audio" to "audio",
        "sound" to "tovush",
        "sounds" to "tovushlar",
        "voice" to "ovoz",
        "voices" to "ovozlar",
        "volume" to "balandlik",
        "mute" to "ovozsiz",
        "silent" to "sokin",
        "vibration" to "tebranish",
        "speed" to "tezlik",
        "quality" to "sifat",
        "video" to "video",
        "videos" to "videolar",
        "watch" to "ko'rish",
        "live" to "jonli",
        "online" to "onlayn",
        "offline" to "oflayn",
        "local" to "mahalliy",
        "cloud" to "bulutli",
        "sync" to "sinxronlash",
        "synced" to "sinxronlangan",
        "backup" to "zaxira",
        "restore" to "tiklash",
        "export" to "eksport",
        "import" to "import",
        "download" to "yuklab olish",
        "downloaded" to "yuklab olindi",
        "upload" to "yuklash",
        "save" to "saqlash",
        "saved" to "saqlandi",
        "share" to "ulashish",
        "copy" to "nusxalash",
        "copied" to "nusxalandi",
        "edit" to "tahrirlash",
        "delete" to "o'chirish",
        "remove" to "olib tashlash",
        "clear" to "tozalash",
        "reset" to "qaytarish",
        "add" to "qo'shish",
        "create" to "yaratish",
        "new" to "yangi",
        "open" to "ochish",
        "close" to "yopish",
        "cancel" to "bekor qilish",
        "confirm" to "tasdiqlash",
        "apply" to "qo'llash",
        "done" to "tayyor",
        "finish" to "yakunlash",
        "start" to "boshlash",
        "begin" to "boshlash",
        "continue" to "davom etish",
        "back" to "orqaga",
        "skip" to "o'tkazib yuborish",
        "retry" to "qayta urinish",
        "refresh" to "yangilash",
        "update" to "yangilash",
        "search" to "qidirish",
        "find" to "topish",
        "filter" to "saralash",
        "select" to "tanlash",
        "choose" to "tanlash",
        "pick" to "tanlash",
        "change" to "o'zgartirish",
        "set" to "belgilash",
        "enable" to "yoqish",
        "enabled" to "yoqilgan",
        "disable" to "o'chirish",
        "disabled" to "o'chirilgan",
        "active" to "faol",
        "completed" to "yakunlandi",
        "complete" to "yakunlash",
        "available" to "mavjud",
        "unavailable" to "mavjud emas",
        "loading" to "yuklanmoqda",
        "error" to "xatolik",
        "warning" to "ogohlantirish",
        "success" to "muvaffaqiyatli",
        "required" to "majburiy",
        "optional" to "ixtiyoriy",
        "custom" to "maxsus",
        "default" to "standart",
        "auto" to "avto",
        "automatic" to "avtomatik",
        "manual" to "qo'lda",
        "nearby" to "yaqin atrofdagi",
        "nearest" to "eng yaqin",
        "closest" to "eng yaqin",
        "location" to "joylashuv",
        "city" to "shahar",
        "country" to "mamlakat",
        "distance" to "masofa",
        "direction" to "yo'nalish",
        "directions" to "yo'nalishlar",
        "compass" to "kompas",
        "sensor" to "datchik",
        "calibration" to "kalibrlash",
        "wallpaper" to "fon rasmi",
        "gallery" to "galereya",
        "banner" to "tasma",
        "claimed" to "band qilingan",
        "participant" to "ishtirokchi",
        "participants" to "ishtirokchilar",
        "member" to "a'zo",
        "members" to "a'zolar",
        "host" to "tashkilotchi",
        "invite" to "taklif",
        "code" to "kod",
        "codes" to "kodlar",
        "map" to "xarita",
        "compass" to "kompas",
        "weather" to "ob-havo",
        "room" to "xona",
        "rooms" to "xonalar",
        "code" to "kod",
        "invite" to "taklif",
        "join" to "qo'shilish",
        "leave" to "chiqish",
        "member" to "a'zo",
        "members" to "a'zolar",
        "participant" to "ishtirokchi",
        "participants" to "ishtirokchilar",
        "title" to "nom",
        "name" to "ism",
        "description" to "tavsif",
        "notes" to "qaydlar",
        "note" to "qayd",
        "bookmark" to "xatcho'p",
        "bookmarks" to "xatcho'plar",
        "favorite" to "sevimli",
        "favorites" to "sevimlilar",
        "library" to "kutubxona",
        "book" to "kitob",
        "books" to "kitoblar",
        "category" to "bo'lim",
        "categories" to "bo'limlar",
        "section" to "bo'lim",
        "guide" to "qo'llanma",
        "guides" to "qo'llanmalar",
        "tool" to "vosita",
        "tools" to "vositalar",
        "feature" to "imkoniyat",
        "features" to "imkoniyatlar",
        "widget" to "vidjet",
        "widgets" to "vidjetlar",
        "shortcut" to "yorliq",
        "shortcuts" to "yorliqlar",
        "wallpaper" to "fon rasmi",
        "banner" to "panel",
        "card" to "karta",
        "cards" to "kartalar",
        "preview" to "ko'rish",
        "gallery" to "galereya",
        "photo" to "rasm",
        "image" to "rasm",
        "screen" to "ekran",
        "mode" to "rejim",
        "brightness" to "yorqinlik",
        "battery" to "batareya",
        "privacy" to "maxfiylik",
        "support" to "yordam",
        "contact" to "aloqa",
        "about" to "haqida",
        "version" to "versiya",
        "founder" to "asoschi",
        "announcements" to "e'lonlar",
        "admin" to "administrator",
        "user" to "foydalanuvchi",
        "users" to "foydalanuvchilar",
        "all" to "barcha",
        "more" to "ko'proq",
        "less" to "kamroq",
        "show" to "ko'rsatish",
        "hide" to "yashirish",
        "view" to "ko'rish",
        "total" to "jami",
        "count" to "soni",
        "number" to "raqam",
        "session" to "mashg'ulot",
        "sessions" to "mashg'ulotlar",
        "item" to "element",
        "items" to "elementlar",
        "record" to "yozuv",
        "records" to "yozuvlar",
        "logged" to "qayd etilgan",
        "list" to "ro'yxat",
        "menu" to "menyu",
        "options" to "parametrlar",
        "details" to "tafsilotlar",
        "info" to "ma'lumot",
        "help" to "yordam",
        "yes" to "ha",
        "no" to "yo'q",
        "and" to "va",
        "or" to "yoki",
        "with" to "bilan",
        "for" to "uchun",
        "from" to "dan",
        "your" to "sizning",
        "my" to "mening",
        "free" to "bepul",
        "personal" to "shaxsiy",
        "private" to "maxfiy",
        "public" to "ommaviy",
        "official" to "rasmiy",
        "full" to "to'liq",
        "quick" to "tezkor",
        "smart" to "aqlli",
        "ready" to "tayyor",
        "status" to "holat",
        "claimed" to "band qilingan",
        "released" to "bo'shatildi",
        "enter" to "kiriting",
        "write" to "yozing",
        "type" to "kiriting",
        "tap" to "bosing",
        "click" to "bosing",
        "press" to "bosing",
        "swipe" to "suring",
        "scroll" to "aylantiring",
        "step" to "bosqich",
        "steps" to "bosqichlar",
        "rule" to "qoida",
        "rules" to "qoidalar",
        "meaning" to "ma'no",
        "meanings" to "ma'nolar",
        "translation" to "tarjima",
        "translations" to "tarjimalar",
        "explanation" to "sharh",
        "source" to "manba",
        "reference" to "manba",
        "grade" to "daraja",
        "chapter" to "bob",
        "part" to "qism",
        "calculate" to "hisoblash",
        "calculator" to "kalkulyator",
        "amount" to "miqdor",
        "wealth" to "mulk",
        "currency" to "valyuta",
        "price" to "narx",
        "business" to "savdo",
        "weight" to "og'irlik",
        "result" to "natija",
        "results" to "natijalar"
    )

    private val EXACT: Map<String, String> = mapOf(
        // ==================== NAVIGATION & CORE SECTIONS ====================
        "Home" to "Bosh sahifa",
        "Quran" to "Qur'on",
        "Holy Quran" to "Qur'oni Karim",
        "Mushaf" to "Madina Mushafi",
        "Prayers" to "Namoz",
        "Prayer Times" to "Namoz vaqtlari",
        "Qibla" to "Qibla",
        "Qibla Compass" to "Qibla kompasi",
        "Adhkar" to "Zikrlar",
        "Morning & Evening Adhkar" to "Tonggi va kechki zikrlar",
        "Tasbih" to "Tasbeh",
        "Tasbeeh" to "Tasbeh",
        "Audio" to "Audio",
        "Islamic Audio Library" to "Islomiy audio kutubxona",
        "Stats" to "Statistika",
        "Statistics" to "Statistika",
        "Worship Progress" to "Ibodat natijalari",
        "Settings" to "Sozlamalar",
        "More" to "Ko'proq",
        "Calendar" to "Taqvim",
        "Hijri Calendar" to "Hijriy taqvim",
        "Open Quran" to "Qur'onni ochish",
        "Resume Reading" to "O'qishni davom ettirish",
        "Listen Quran" to "Qur'on tinglash",
        "Adhan" to "Azon",
        "Nearby Mosques" to "Yaqin masjidlar",
        "Live GPS distance & directions" to "Aniq GPS masofa va yo'nalish",
        "Mosque Finder" to "Masjidlar xaritasi",
        "Find Nearby Mosques" to "Yaqin masjidlarni topish",
        "Back" to "Orqaga",
        "Search" to "Qidirish",
        "Search city..." to "Shaharni qidiring...",
        "Select City" to "Shaharni tanlang",
        "Calculation Method" to "Hisoblash usuli",
        "Go" to "Izlash",
        "All" to "Barchasi",
        "Done" to "Tayyor",
        "OK" to "Yaxshi",
        "Yes" to "Ha",
        "No" to "Yo'q",
        "Confirm" to "Tasdiqlash",
        "Continue" to "Davom etish",
        "Start" to "Boshlash",
        "Finish" to "Yakunlash",
        "Refresh" to "Yangilash",
        "Loading..." to "Yuklanmoqda...",
        "Copied" to "Nusxalandi",
        "Apply" to "Qo'llash",
        "Add" to "Qo'shish",
        "Create" to "Yaratish",
        "Join" to "Qo'shilish",
        "Open" to "Ochish",
        "View" to "Ko'rish",
        "Enable" to "Yoqish",
        "Disable" to "O'chirish",
        "Enabled" to "Yoqilgan",
        "Disabled" to "O'chirilgan",
        "Active" to "Faol",
        "Completed" to "Yakunlandi",
        "Pending" to "Kutilmoqda",
        "Filter" to "Saralash",
        "Sort" to "Tartiblash",
        "More Options" to "Qo'shimcha parametrlar",

        // ==================== HOME, STATS & DASHBOARD ====================
        "Assalamu Alaikum" to "Assalomu alaykum",
        "Today's Prayer Times" to "Bugungi namoz vaqtlari",
        "See All" to "Barchasini ko'rish",
        "Show All" to "Barchasini ko'rsatish",
        "Show More" to "Ko'proq ko'rsatish",
        "Show Less" to "Yig'ish",
        "Show More NOOR Tools" to "NOOR bo'limlarini kengaytirish",
        "Daily" to "Kunlik",
        "Weekly" to "Haftalik",
        "Monthly" to "Oylik",
        "Today" to "Bugun",
        "This Week" to "Shu hafta",
        "This Month" to "Shu oy",
        "Total" to "Jami",
        "Streak" to "Davomiylik",
        "Today's Worship Checklist" to "Bugungi ibodatlar ro'yxati",
        "Personal Worship Dashboard" to "Shaxsiy ibodat paneli",
        "Daily worship goals, custom routines & private milestones" to "Kunlik ibodat maqsadlari, shaxsiy vazifalar va yutuqlaringiz",
        "Weekly & Monthly Spiritual Wrapped ✨" to "Haftalik va oylik ibodat hisoboti ✨",
        "Generate a shareable luxury worship summary card (PNG)" to "Ulashish uchun tayyor chiroyli ibodat hisoboti kartasini yarating (PNG)",
        "Custom Daily Routines" to "Shaxsiy kunlik ibodat vazifalari",
        "Add Routine" to "Vazifa qo'shish",
        "Add Custom Daily Routine" to "Shaxsiy kunlik vazifa qo'shish",
        "e.g. Read Surah Al-Mulk" to "Masalan: Mulk surasini o'qish",
        "Active Worship Days" to "Faol ibodat kunlari",
        "The most beloved deeds to Allah are consistent" to "Allohga eng suyukli amal — davomli bo'lganidir",
        "Total Tasbih" to "Jami tasbeh",
        "Completed Adhkar" to "Bajarilgan zikrlar",
        "items completed" to "zikr bajarildi",
        "Quran Reading" to "Qur'on tilovati",
        "reading records" to "tilovat qaydlari",
        "Logged Prayers" to "O'qilgan namozlar",
        "prayers logged" to "namoz o'qildi",
        "Worship Activity" to "Ibodat faolligi",
        "Consistency Milestones" to "Davomiylik yutuqlari",
        "Ayah of the Day" to "Kun oyati",
        "Hadith of the Day" to "Kun hadisi",
        "Dhikr of the Day" to "Kun zikri",
        "Next Prayer" to "Keyingi namoz",
        "Time Remaining" to "Qolgan vaqt",
        "Current Prayer" to "Joriy namoz",
        "Prayed ✓" to "O'qildi ✓",
        "Entered — tap to mark prayed" to "Vaqti kirdi — belgilash uchun bosing",
        "Not entered yet" to "Vaqti hali kirmadi",
        "Daily Goal" to "Kunlik maqsad",
        "Remember us in your sincere prayers" to "Bizni ham solih duolaringizda unutmang",
        "Share NOOR App" to "NOOR ilovasini ulashish",
        "Invite Friends" to "Do'stlarni taklif qilish",

        // ==================== SHARED KHATM, WRAPPED, LOCKSCREEN ====================
        "Shared Family Khatm Room" to "Oilaviy jamoaviy Xatm xonasi",
        "Family & Friends Khatm Room" to "Oila va do'stlar Xatm xonasi",
        "Family Khatm" to "Jamoaviy Xatm",
        "Live 30-Juz Collaborative Quran Khatm with 6-Letter Invite Codes" to "Oila va do'stlar bilan 30 juzni jonli taqsimlash va taklif kodi",
        "Complete 30 Juz together with live cloud sync & invite codes" to "30 juzni oila va do'stlar bilan birgalikda jonli yakunlang",
        "Sign in to Join Live Khatm Rooms" to "Jamoaviy Xatm xonalariga qo'shilish uchun kiring",
        "Shared 30-Juz Khatm rooms sync live across family devices using your Google account." to "30 juzlik jamoaviy Xatm xonalari Google hisobingiz orqali barcha qurilmalarda jonli sinxronlanadi.",
        "Sign In via Settings" to "Sozlamalar orqali kirish",
        "Create New Khatm Room" to "Yangi Xatm xonasi ochish",
        "Create Khatm Room" to "Xatm xonasi yaratish",
        "Join with Invite Code" to "Taklif kodi bilan qo'shilish",
        "Enter 6-character code (e.g. NR4829)" to "6 belgili kodni kiriting (masalan: NR4829)",
        "Join Room" to "Xonaga kirish",
        "My Khatm Rooms" to "Mening Xatm xonalarim",
        "Recent Rooms" to "So'nggi xonalar",
        "Room Title" to "Xatm xonasi nomi",
        "Dedication / Dua (Optional)" to "Niyat yoki duo (ixtiyoriy)",
        "Share Invite" to "Taklifni ulashish",
        "Copy Code" to "Kodni nusxalash",
        "Open to claim" to "Bo'sh (band qilish mumkin)",
        "Tap to claim" to "Band qilish",
        "Status: Open to claim" to "Holati: Band qilish uchun ochiq",
        "Open Juz in Mushaf" to "Juz boshini Mushafda ochish",
        "Claim" to "Band qilish",
        "Mark Done ✓" to "O'qib tugatdim ✓",
        "Release" to "Bandni bekor qilish",
        "Delete Khatm Room?" to "Xatm xonasi o'chirilsinmi?",
        "This will permanently delete the room for all participants." to "Bu xona barcha ishtirokchilar uchun butunlay o'chiriladi.",
        "Claimed" to "Band qilingan",
        "Done ✓" to "Tugallangan ✓",
        "✨ Alhamdulillah! Full 30/30 Khatm Completed!" to "✨ Alhamdulillah! 30/30 to'liq Xatm yakunlandi — Alloh qabul qilsin 🤲",
        "30 Juz Progress" to "30 juz bo'yicha natija",
        "Leave Room" to "Xonadan chiqish",

        "Spiritual Wrapped Report" to "Haftalik va oylik ibodat hisoboti",
        "Worship Wrapped" to "Ibodat hisoboti",
        "Weekly & Monthly Shareable Worship Summary Card (1080×1350 PNG)" to "Namoz, tilovat va tasbehlaringizning ulashiladigan HD hisoboti (PNG)",
        "Your personal Islamic worship summary ready to share" to "Namoz, Qur'on va zikrlaringizning go'zal yakuniy hisoboti",
        "Weekly (7 Days)" to "Haftalik (7 kun)",
        "Monthly (30 Days)" to "Oylik (30 kun)",
        "Share Card PNG" to "Kartani ulashish (PNG)",
        "Save HD" to "HD saqlash",
        "Saved HD Wrapped report to Gallery ✓" to "HD ibodat hisoboti Galereyaga saqlandi ✓",
        "Prayers Logged" to "O'qilgan namozlar",
        "Quran Verses" to "O'qilgan oyatlar",
        "Tasbih Count" to "Tasbehlar soni",
        "Adhkar Completed" to "Bajarilgan zikrlar",
        "Hadiths Memorized" to "Yodlangan hadislar",
        "Active Streak" to "Uzluksiz kunlar",
        "Choose Card Theme" to "Karta mavzusini tanlang",

        "Lock-Screen, Always-On & Widget" to "Qulf ekrani, Doimiy ekran va Vidjet",
        "Lock & Always-On" to "Qulf va Doimiy ekran",
        "Amiri Lock-Screen Wallpaper, OLED Always-On Mode & Home Widget" to "Qulf ekrani xattotlik foni, OLED doimiy ekran va tasbeh vidjeti",
        "Amiri Arabic Calligraphy on Lock Screen, Always-On OLED & Home Widget" to "Qulf ekrani, doimiy OLED ekran va bosh ekran vidjetida go'zal xattotlik",
        "Always-On Calligraphy Sanctuary" to "Doimiy OLED xattotlik ekrani",
        "Pitch-black battery-saving display with live clock, Hijri date, next prayer & drifting calligraphy" to "Qora OLED rejim: jonli soat, hijriy sana, keyingi namoz va harakatlanuvchi xattotlik",
        "Launch Always-On Mode 🌙" to "Doimiy ekranni yoqish 🌙",
        "Lock-Screen Calligraphy Wallpaper Preview" to "Qulf ekrani xattotlik fonini ko'rish",
        "Choose from 18 Verified Ayat & Hadiths:" to "18 ta tasdiqlangan oyat va hadisdan tanlang:",
        "Or write your own Ayah / Dhikr" to "Yoki o'zingiz xohlagan oyat/zikrni yozing",
        "Lock-Screen calligraphy wallpaper applied! Lock your phone to view it ✨" to "Qulf ekrani foni muvaffaqiyatli o'rnatildi! Ko'rish uchun ekraningizni qulflang ✨",
        "Could not apply directly — save HD to Gallery instead" to "To'g'ridan-to'g'ri o'rnatib bo'lmadi — HD sifatda Galereyaga saqlang",
        "Set Lock Screen" to "Qulf ekraniga o'rnatish",
        "Saved 1080×2400 HD wallpaper ✓" to "1080×2400 HD fon Galereyaga saqlandi ✓",
        "Silent Lock-Screen Ayah Banner" to "Qulf ekranida sokin oyat paneli",
        "Keeps today's Ayah/Hadith silently visible on your lock screen with zero battery drain" to "Qulf ekranida batareya sarflamasdan va tovushsiz kun oyatini ko'rsatib turadi",
        "Silent Lock-Screen Ayah Banner enabled ✓" to "Qulf ekranidagi sokin oyat paneli yoqildi ✓",
        "Lock-Screen Ayah banner enabled ✓" to "Qulf ekranidagi oyat paneli yoqildi ✓",
        "Lock-Screen Ayah banner disabled" to "Qulf ekranidagi oyat paneli o'chirildi",
        "Please enable notifications for NOOR" to "NOOR uchun bildirishnomalarni yoqing",
        "Please allow notifications for NOOR" to "NOOR uchun bildirishnoma ruxsatini yoqing",
        "Notification permission is required for Lock-Screen banner" to "Qulf ekrani paneli uchun bildirishnoma ruxsati kerak",
        "Home Widget: Daily Ayah + Quick Tasbih" to "Bosh ekran vidjeti: Kun oyati + Tezkor Tasbeh",
        "Add Widget to Home Screen" to "Vidjetni bosh ekranga qo'shish",
        "Tap anywhere to hide controls · OLED burn-in protection active" to "Tugmalarni yashirish uchun bosing · OLED himoyasi faol",

        // ==================== SETTINGS, QURAN, AUDIO, MEMORIZATION, ECOSYSTEM ====================
        "Account, language, reciter, alerts, support & privacy" to "Hisob, til, qori, bildirishnomalar, yordam va maxfiylik",
        "Verified NOOR Account" to "Tasdiqlangan NOOR hisobi",
        "Sign Out" to "Chiqish",
        "Sign In with Google" to "Google orqali kirish",
        "Open Super Admin Control Center" to "Bosh administrator markazini ochish",
        "NOOR — Founder, Support & Announcements" to "NOOR — Asoschi, yordam va e'lonlar",
        "About the Founder — Osama" to "Asoschi haqida — Usoma",
        "Official Contact & Support Center" to "Rasmiy aloqa va yordam markazi",
        "Notification & Announcements Center" to "Bildirishnomalar va e'lonlar markazi",
        "Personal Greeting Name (Local Only)" to "Shaxsiy salomlashish ismi (faqat qurilmada)",
        "Enter your name..." to "Ismingizni kiriting...",
        "Save" to "Saqlash",
        "Preferred Quran Reciter" to "Afzal Qur'on qorisi",
        "Audio Streaming Quality" to "Audio oqim sifati",
        "Daily Quran Goal (Ayahs)" to "Kunlik Qur'on maqsadi (oyatlar)",
        "Appearance" to "Ko'rinish",
        "Dark" to "Qorong'i",
        "Light" to "Yorug'",
        "System" to "Tizim",
        "Prayer Times & Location" to "Namoz vaqtlari va joylashuv",
        "Adhan Voice & Sound Settings" to "Azon ovozi va tovush sozlamalari",
        "Customize" to "Sozlash",
        "Offline Local Super Admin" to "Oflayn mahalliy boshqaruv",
        "Hub" to "Markaz",
        "Notifications & Reminders" to "Bildirishnomalar va eslatmalar",
        "Persistent Prayer Times Bar" to "Doimiy namoz vaqtlari paneli",
        "Pre-Prayer Alert" to "Namozdan oldin ogohlantirish",
        "Off" to "O'chiq",
        "m" to "daq",
        "Morning Adhkar (6:30 AM)" to "Tonggi zikrlar (06:30)",
        "Evening Adhkar (5:30 PM)" to "Kechki zikrlar (17:30)",
        "Daily Quran Reminder (9:00 PM)" to "Kunlik Qur'on eslatmasi (21:00)",
        "Tasbih Reminder (3:00 PM)" to "Tasbeh eslatmasi (15:00)",
        "Send Test Notification" to "Sinov bildirishnomasini yuborish",
        "Sound & Haptics" to "Tovush va tebranish",
        "Tasbih & Adhkar Vibration" to "Tasbeh va zikr tebranishi",
        "Tasbih Click Sound" to "Tasbeh bosish tovushi",
        "Home Screen Shortcuts & Widgets" to "Bosh ekran yorliqlari va vidjetlari",
        "Privacy & Local Backup" to "Maxfiylik va mahalliy zaxira",
        "Backup" to "Zaxiralash",
        "Restore" to "Tiklash",
        "Reset Application" to "Ilovani asl holiga qaytarish",
        "Confirm Full Reset" to "To'liq qaytarishni tasdiqlash",
        "Reset" to "Qaytarish",
        "Cancel" to "Bekor qilish",
        "Close" to "Yopish",
        "Offline Verified ✓" to "Oflayn tasdiqlangan ✓",
        "NOOR Islamic Ecosystem" to "NOOR Islomiy Ekotizimi",
        "Complete Offline-First Islamic Platform — Zero Subscriptions" to "To'liq oflayn ishlaydigan bepul islomiy platforma — obunasiz",
        "100% Offline-Ready Ecosystem" to "100% oflayn ishlashga tayyor tizim",
        "Live Online Super-Features" to "Jonli internet super-imkoniyatlari",
        "Essential Daily Islamic Tools" to "Asosiy kundalik islomiy vositalar",
        "Core Learning Systems" to "Asosiy ta'lim tizimlari",
        "Quran Education, Worship & Family" to "Qur'on ta'limi, ibodat va oila",
        "Islamic References & Local Admin" to "Islomiy manbalar va mahalliy boshqaruv",
        "NOOR Halaqat" to "NOOR Halqalari",
        "NOOR Hifz AI" to "Aqlli Hifz (Yodlash)",
        "NOOR Local AI" to "NOOR Mahalliy Aqlli Yordamchi",
        "NOOR Library" to "NOOR Islomiy Kutubxonasi",
        "NOOR Tajweed" to "NOOR Tajvid",
        "Khatm & Fasting" to "Xatm va Ro'za",
        "NOOR Competitions" to "NOOR Musobaqalari 🏆",
        "NOOR Notes" to "Qur'on qaydlarim",
        "NOOR Kids" to "Bolalar uchun NOOR",
        "NOOR Videos" to "NOOR Videolar",
        "NOOR Hadith" to "NOOR Hadislari",
        "NOOR Tafseer" to "NOOR Tafsiri",
        "NOOR Duaa" to "NOOR Duolari",
        "NOOR Radio" to "NOOR Qur'on Radiosi",
        "Offline Super Admin" to "Oflayn Bosh Administrator",
        "Zakat Calculator" to "Zakot kalkulyatori",
        "99 Names of Allah" to "Allohning 99 go'zal ismlari",
        "Wudu, Umrah & Ruqyah" to "Tahorat, Umra va Ruqya",
        "Missed Prayers (Qada)" to "Qazo namozlar kuzatuvchisi",
        "Inheritance (Mirath)" to "Meros taqsimoti (Meros)",
        "Islamic Card Designer" to "Islomiy kartochka dizayneri",
        "Live Makkah & Madinah" to "Makka va Madina jonli efir",
        "Global Quran & Tafsir" to "Qur'on qidiruvi va Tafsirlar",
        "Bukhari, Muslim & Hadith Hifz" to "Buxoriy, Muslim va Hadis yodlash",
        "Quran I'rab & Sarf" to "Qur'on E'robi va Sarfi",
        "Crescent Observatory" to "Hilol va Oy rasadxonasi",
        "Global Adhan & Qira'at" to "Ummat Azoni va Noyob Qiroatlar",
        "Quran Mutashabihat Lab" to "Qur'on Mutashobihotlari",
        "Seerah Atlas & Shama'il" to "Siyrat atlasi va Shamoil",
        "Quran Root & Qira'at Universe" to "Qur'on ildizlari va Qiroatlar",
        "Real 3D Satellite Earth & Qibla" to "3D Sun'iy yo'ldosh Yer va Qibla",
        "Quranic Soul Remedy" to "Qur'ondan qalb shifosi",
        "Cosmic Signs & 25 Prophets" to "Koinot mo'jizalari va 25 Payg'ambar",
        "Golden Calligraphy Studio" to "Zarhal Xattotlik Studiyasi",
        "Islamic Acoustic Sanctuary" to "Sokinlik va Audio Voha",
        "Golden Islamic Astrolabe" to "Oltin Islomiy Asturlob",
        "Yasser Al-Dosari · Iraqi Maqam" to "Yosir Ad-Dosariy · Iroq maqomi",
        "Quranic Waqf, Ibtida & Breath Lab" to "Vaqf, Ibtido va Nafas laboratoriyasi",
        "Moon Phase & Eclipse Observatory" to "Oy fazalari va tutilish rasadxonasi",
        "Live Prophetic Sundial & Shadow Lab" to "Nabaviy quyosh soati va soya laboratoriyasi",
        "Golden Sanad Tree & 10 Qira'at" to "Oltin Sanad shajarasi va 10 Qiroat",
        "Last Third of Night & Sacred Meeqat" to "Kechaning so'nggi uchdan biri va Miqot",
        "SM-2 Spaced Repetition Hifz" to "SM-2 aqlli takrorlash (Hifz)",
        "Live Mic Tajweed & Madd" to "Jonli mikrofon Tajvid va Mad tahlili",
        "7 Quranic Maqamat Academy" to "7 Qur'oniy maqomlar akademiyasi",
        "Real Anatomy Makharij Lab" to "Harflar maxraji anatomik laboratoriyasi",
        "Heart Noor Muhasabah Radar" to "Qalb muhosabasi va nur radari",
        "Authentic Asbab al-Nuzul" to "Sahih Asbobun-nuzul atlasi",
        // Theme titles
        "Emerald Royal" to "Shohona Zumrad",
        "Kaaba Obsidian" to "Ka'ba Qora Oltini",
        "Medina Parchment" to "Madina Qog'ozi",
        "Sapphire Night" to "Yoqut Tun",
        // Islamic Occasions
        "Islamic New Year" to "Hijriy Yangi yil",
        "Day of Tasu'a" to "Tosu'o kuni",
        "Day of Ashura" to "Ashuro kuni",
        "12 Rabi' al-Awwal" to "Mavlidun-Nabiy (12 Rabiul-avval)",
        "Isra and Mi'raj" to "Isro va Me'roj kechasi",
        "Mid-Sha'ban" to "Sha'bon oyining yarmi (Baroat)",
        "Start of Ramadan" to "Ramazon oyining boshlanishi",
        "Last 10 Nights of Ramadan" to "Ramazonning oxirgi 10 kechasi",
        "27th Night (Laylat al-Qadr)" to "Qadr kechasi (27-kecha)",
        "Eid al-Fitr" to "Ramazon Hayiti (Iyd al-Fitr)",
        "Day of Arafah" to "Arafa kuni",
        "Eid al-Adha" to "Qurbon Hayiti (Iyd al-Adho)",
        // Progressive Hifz, Videos, Biometric Lock, Security Audit & Offline Pack Manager
        "By Page (1–604)" to "Sahifa bo'yicha (1–604)",
        "By Surah (1–114)" to "Sura bo'yicha (1–114)",
        "Write-As-Recite" to "Aytganda yozish",
        "NOOR Islamic Videos" to "NOOR islomiy videolari",
        "Islamic Cartoons" to "Islomiy multfilmlar",
        "Biometric & Device Lock" to "Biometrik va qurilma qulfi",
        "Require Fingerprint / Biometric Lock for Notes" to "Qaydlar uchun barmoq izi / biometrik qulf",
        "Require Biometric Unlock for Super Admin" to "Bosh administrator panelini biometrik qulflash",
        "Unlock with Biometrics" to "Biometriya bilan ochish",
        "Locked for Privacy" to "Maxfiylik uchun qulflangan",
        "Verify your identity using fingerprint, face, or device PIN to access this protected section." to "Ushbu himoyalangan bo'limga kirish uchun barmoq izi, yuz yoki PIN-kod orqali shaxsingizni tasdiqlang.",
        "Firebase App Check" to "Firebase App Check",
        "Run Integrity & Room Encryption Audit" to "Shifrlash va ma'lumotlar bazasi yaxlitligini tekshirish",
        "Complete Offline Readiness Manager" to "To'liq oflayn tayyorlik menejeri",
        "Download Full Offline Pack" to "To'liq oflayn to'plamni yuklab olish",
        "Import Local Mushaf ZIP Pack" to "Mahalliy Mushaf ZIP to'plamini import qilish",
        "Stop Download" to "Yuklab olishni to'xtatish",
        "Account Profile Photo" to "Profil rasmi",
        "Tahajjud & Qiyam Al-Layl" to "Tahajjud va tungi namoz (Qiyomul-layl)",
        "Import Audio from Device" to "Qurilmadan audio fayl tanlash",
        "Change Name" to "Ismni o'zgartirish",
        "Publish Video" to "Video nashr qilish",
        "Cover Photo" to "Muqova rasmi"
    )
}
