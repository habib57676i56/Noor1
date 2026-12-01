package com.example.ui.i18n

/**
 * Comprehensive Uzbek (O'zbekcha — Latin script) localization dictionary and
 * dynamic pattern translator for NOOR Islamic Companion.
 */
object UzbekTranslations {

    fun translate(en: String): String {
        if (en.isBlank()) return en
        EXACT[en]?.let { return it }

        // Dynamic pattern translations
        if (en.startsWith("Settings (")) {
            return en.replaceFirst("Settings", "Sozlamalar")
        }
        if (en.startsWith("Page ") && en.endsWith(" / 604")) {
            val page = en.removePrefix("Page ").removeSuffix(" / 604")
            return "$page-sahifa / 604"
        }
        if (en.startsWith("Page ")) {
            val rest = en.removePrefix("Page ")
            return "$rest-sahifa"
        }
        if (en.startsWith("Juz ")) {
            val rest = en.removePrefix("Juz ")
            return "$rest-juz"
        }
        if (en.startsWith("Surah ")) {
            return en.replaceFirst("Surah ", "Sura ")
        }
        if (en.startsWith("Ayah ")) {
            return en.replaceFirst("Ayah ", "Oyat ")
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
            val prayer = en.removeSuffix(" Prayer Alert")
            return "$prayer namozi eslatmasi"
        }
        if (en.startsWith("Round ")) {
            return "${en.removePrefix("Round ")}-davra"
        }
        if (en.startsWith("Repeat ") && en.endsWith("x")) {
            val num = en.removePrefix("Repeat ").removeSuffix("x")
            return "Takrorlash ${num}x"
        }
        if (en.startsWith("Found ") && en.endsWith(" verses")) {
            val num = en.removePrefix("Found ").removeSuffix(" verses")
            return "Topildi: $num oyat"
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
        if (en.startsWith("Status: Completed by ")) {
            return "Holati: ${en.removePrefix("Status: Completed by ")} tomonidan yakunlandi ✓"
        }
        if (en.startsWith("Status: Claimed by ")) {
            return "Holati: ${en.removePrefix("Status: Claimed by ")} band qilgan"
        }
        if (en.startsWith("Invite Code: ")) {
            return "Taklif kodi: ${en.removePrefix("Invite Code: ")}"
        }
        if (en.startsWith("Next: ")) {
            return "Keyingi: ${en.removePrefix("Next: ")}"
        }
        if (en.endsWith(" · Buffering...")) {
            return "${en.removeSuffix(" · Buffering...")} · Yuklanmoqda..."
        }
        if (en.endsWith(" Days")) {
            return "${en.removeSuffix(" Days")} kun"
        }
        if (en.endsWith(" min")) {
            return "${en.removeSuffix(" min")} daq"
        }
        if (en.endsWith(" Ayahs")) {
            return "${en.removeSuffix(" Ayahs")} oyat"
        }
        if (en.endsWith(" Verses")) {
            return "${en.removeSuffix(" Verses")} oyat"
        }
        if (en.endsWith(" Hadiths")) {
            return "${en.removeSuffix(" Hadiths")} hadis"
        }
        if (en.endsWith(" Participants")) {
            return "${en.removeSuffix(" Participants")} ishtirokchi"
        }

        return en
    }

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

        // ==================== HOME SCREEN & DASHBOARD ====================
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

        // ==================== NEW V4.2.24 SUPER FEATURES ====================
        // 1. Shared Family Khatm Room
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
        "Status: Open to claim" to "Holati: Band qilish uchun ochiq",
        "Open Juz in Mushaf" to "Juz boshini Mushafda ochish",
        "Claim" to "Band qilish",
        "Mark Done ✓" to "O'qib tugatdim ✓",
        "Release" to "Bandni bekor qilish",
        "Delete Khatm Room?" to "Xatm xonasi o'chirilsinmi?",
        "This will permanently delete the room for all participants." to "Bu xona barcha ishtirokchilar uchun butunlay o'chiriladi.",
        "Open" to "Bo'sh",
        "Claimed" to "Band qilingan",
        "Done ✓" to "Tugallangan ✓",
        "30 Juz Progress" to "30 juz bo'yicha natija",
        "Leave Room" to "Xonadan chiqish",

        // 2. Spiritual Wrapped Report
        "Spiritual Wrapped Report" to "Haftalik va oylik ibodat hisoboti",
        "Worship Wrapped" to "Ibodat hisoboti",
        "Weekly & Monthly Shareable Worship Summary Card (1080×1350 PNG)" to "Namoz, tilovat va tasbehlaringizning ulashiladigan HD hisoboti (PNG)",
        "Your personal Islamic worship summary ready to share" to "Namoz, Qur'on va zikrlaringizning go'zal yakuniy hisoboti",
        "Weekly (7 Days)" to "Haftalik (7 kun)",
        "Monthly (30 Days)" to "Oylik (30 kun)",
        "Share Card PNG" to "Kartani ulashish (PNG)",
        "Save HD" to "HD saqlash",
        "Prayers Logged" to "O'qilgan namozlar",
        "Quran Verses" to "O'qilgan oyatlar",
        "Tasbih Count" to "Tasbehlar soni",
        "Adhkar Completed" to "Bajarilgan zikrlar",
        "Hadiths Memorized" to "Yodlangan hadislar",
        "Active Streak" to "Uzluksiz kunlar",
        "Choose Card Theme" to "Karta mavzusini tanlang",

        // 3. Lock-Screen, Always-On & Widget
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
        "Shows today's Ayah/Hadith silently on lock screen without sound or vibration" to "Qulf ekranida tovushsiz va tebranishsiz kun oyati va hadisini ko'rsatadi",
        "Silent Lock-Screen Ayah Banner enabled ✓" to "Qulf ekranidagi sokin oyat paneli yoqildi ✓",
        "Lock-Screen Ayah banner enabled ✓" to "Qulf ekranidagi oyat paneli yoqildi ✓",
        "Lock-Screen Ayah banner disabled" to "Qulf ekranidagi oyat paneli o'chirildi",
        "Please enable notifications for NOOR" to "NOOR uchun bildirishnomalarni yoqing",
        "Notification permission is required for Lock-Screen banner" to "Qulf ekrani paneli uchun bildirishnoma ruxsati kerak",
        "Home Screen Daily Ayah + Tasbih Widget" to "Bosh ekranda «Kun oyati + Tezkor Tasbeh» vidjeti",
        "Add Widget to Home Screen" to "Vidjetni bosh ekranga qo'shish",
        "Brightness" to "Yorqinlik",
        "Tap × or Back to Exit" to "Chiqish uchun × yoki Orqaga bosing",

        // ==================== SETTINGS SCREEN ====================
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
        "Language (اللغة)" to "Til (O'zbekcha / Русский / العربية / English)",
        "Language / Til" to "Til (O'zbekcha / Русский / العربية / English)",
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
        "Account & Display Name" to "Hisob va ko'rinadigan ism",
        "Account Profile Photo" to "Profil rasmi",
        "Change Profile Photo" to "Profil rasmini o'zgartirish",
        "Change Name" to "Ismni o'zgartirish",
        "Change Display Name" to "Hisob ismini o'zgartirish",
        "New Name" to "Yangi ism",
        "Restore Original Google Photo" to "Asl Google profil rasmini tiklash",
        "Save Changes" to "O'zgarishlarni saqlash",

        // ==================== QURAN, MUSHAF & AUDIO ====================
        "Surah" to "Sura",
        "Surahs" to "Suralar",
        "Juz" to "Juz",
        "Ayah" to "Oyat",
        "Bookmarks" to "Xatcho'plar",
        "Choose Surah" to "Surani tanlash",
        "Choose Reciter" to "Qorini tanlash",
        "Reciter" to "Qori",
        "Reciters" to "Qorilar",
        "Prev" to "Oldingi",
        "Next" to "Keyingi",
        "← Previous" to "← Oldingi oyat",
        "Next →" to "Keyingi oyat →",
        "Full-Screen Mode" to "To'liq ekran rejimi",
        "Exit Full-Screen" to "To'liq ekrandan chiqish",
        "Highlight Settings" to "Ajratib ko'rsatish sozlamalari",
        "Tap an Ayah for actions · Tap empty space for full screen" to "Oyatni bosing · To'liq ekran uchun bo'sh joyni bosing",
        "Read Here" to "Shu yerdan o'qish",
        "Listen" to "Tinglash",
        "Memorize" to "Yodlash",
        "Tafsir" to "Tafsir",
        "Tafsir Al-Muyassar" to "Tafsiri Muyassar",
        "Verified Asbab al-Nuzul" to "Tasdiqlangan nuzul sababi",
        "I'rab" to "E'rob",
        "Sarf" to "Sarf",
        "Repeat Range" to "Oraliqni takrorlash",
        "Saved" to "Saqlangan",
        "Favorite" to "Sevimli",
        "Favorites" to "Sevimlilar",
        "Recent" to "So'nggi",
        "Playlists" to "Pleylistlar",
        "Duas" to "Duolar",
        "Add Hifz" to "Hifz rejasi",
        "Copy" to "Nusxalash",
        "Share" to "Ulashish",
        "Close menu" to "Menyuni yopish",
        "Tap outside the Ayah to dismiss" to "Yopish uchun oyat tashqarisiga bosing",
        "Positioned below Ayah to keep text clear" to "Oyat matni yopilmasligi uchun pastda joylashgan",
        "Ayah copied to clipboard" to "Oyat buferga nusxalandi",
        "Share Ayah" to "Oyatni ulashish",
        "Jump in Madinah Mushaf" to "Madina Mushafida o'tish",
        "Page Number (1 - 604)" to "Sahifa raqami (1 - 604)",
        "Or Juz Number (1 - 30)" to "Yoki Juz raqami (1 - 30)",
        "Go to Juz" to "Juzga o'tish",
        "Go to Page" to "Sahifaga o'tish",
        "Retry" to "Qayta urinish",
        "Uthmani Text" to "Usmoniy matn",
        "Download Coordinates" to "Koordinatalarni yuklab olish",
        "Download All 604 Pages" to "Barcha 604 sahifani yuklab olish",
        "Import Local ZIP Pack (Offline)" to "Mahalliy ZIP to'plamini yuklash (oflayn)",
        "Clear Cached Pages" to "Kesh sahifalarni tozalash",
        "Offline Madinah Mushaf Manager (604 Pages)" to "Oflayn Madina Mushafi boshqaruvi (604 sahifa)",
        "Exact glyph coordinates DB activated" to "Aniq oyat koordinatalari bazasi faollashtirildi",
        "Invalid glyph coordinates file" to "Koordinata fayli yaroqsiz",
        "Collapse top controls" to "Yuqori boshqaruvni yig'ish",
        "Auto" to "Avto",
        "Sepia" to "Qog'oz",
        "Night" to "Tungi",
        "Scroll" to "Aylantirish",
        "Stop Mic" to "Mikrofonni to'xtatish",
        "Mic Follow" to "Ovozli kuzatuv",
        "Auto-Scrolling" to "Avto-aylantirish ishlayapti",
        "Auto-Scroll Paused" to "Avto-aylantirish to'xtatildi",
        "Auto-Scroll" to "Avto-aylantirish",
        "Speed:" to "Tezlik:",
        "Quality:" to "Sifat:",
        "Live Sync" to "Jonli sinxron",
        "Listen & Follow Active..." to "Tinglash va kuzatish faol...",
        "Allow & Start" to "Ruxsat berish va boshlash",
        "Yasser Al-Dosari" to "Yosir Ad-Dosariy",
        "YASSER AL-DOSARI — QURAN RECITATIONS" to "YOSIR AD-DOSARIY — QUR'ON TILOVATLARI",
        "Open in Mushaf" to "Mushafda ochish",
        "Stop Recitation" to "Tilovatni to'xtatish",
        "Listen to Ayah (Alafasy)" to "Oyatni tinglash (Alafasiy)",
        "Tafsir & Audio" to "Tafsir va Audio",

        // ==================== MEMORIZATION & STT ====================
        "Quran Memorization" to "Qur'on yodlash (Hifz)",
        "Calm space for memorization, recitation & review" to "Yodlash, tilovat va takrorlash uchun qulay muhit",
        "Recite" to "Tilovat",
        "Test" to "Sinov",
        "Progress" to "Natijalar",
        "More Tools" to "Qo'shimcha vositalar",
        "Stop" to "To'xtatish",
        "Record" to "Yozib olish",
        "Pause" to "Pauza",
        "Resume" to "Davom ettirish",
        "Check" to "Tekshirish",
        "Evaluate" to "Baholash",
        "Clear" to "Tozalash",
        "Recognized" to "Aniqlangan matn",
        "Play Recording" to "Yozuvni tinglash",
        "Play My Recording" to "Yozuvimni tinglash",
        "Pause Recording" to "Yozuvni to'xtatish",
        "Delete Recording" to "Yozuvni o'chirish",
        "Record Voice" to "Ovoz yozish",
        "Stop & Save" to "To'xtatish va saqlash",
        "Start Reciting" to "Tilovatni boshlash",
        "Stop & Evaluate" to "To'xtatish va baholash",
        "Voice Input" to "Tizim ovozli kiritishi",
        "Range:" to "Oraliq:",
        "Reveal" to "Ko'rsatish",
        "Hide to Test" to "Sinov uchun yashirish",
        "Word-by-Word Check" to "So'zma-so'z tekshirish",
        "Type or edit recited text" to "Tilovat matnini kiriting yoki tahrirlang",
        "1. Voice Recorder (Real M4A)" to "1. Ovoz yozgich (M4A)",
        "2. Arabic Speech-to-Text & Memorization Check" to "2. Arabcha nutqni matnga aylantirish va tekshirish",
        "Your recognized Arabic recitation text will appear here live..." to "Tilovatingizdan aniqlangan arabcha matn shu yerda ko'rinadi...",
        "Excellent" to "A'lo",
        "Good — Minor Review" to "Yaxshi — biroz takrorlash kerak",
        "Needs Revision" to "Qayta takrorlash kerak",
        "Recognition Unclear — Retry or Teacher Review" to "Nutq aniq emas — qayta urinib ko'ring yoki ustozga tekshirtiring",
        "Microphone permission is required for speech recognition." to "Nutqni aniqlash uchun mikrofon ruxsati kerak.",
        "Microphone permission denied." to "Mikrofon ruxsati rad etildi.",
        "Microphone permission is required before recording." to "Ovoz yozish uchun mikrofon ruxsati kerak.",
        "By Page (1–604)" to "Sahifa bo'yicha (1–604)",
        "By Surah (1–114)" to "Sura bo'yicha (1–114)",
        "Write-As-Recite" to "Aytganda yozish",
        "Ayah by Ayah" to "Oyatma-oyat",
        "Mistake Alert Sound" to "Xato ogohlantirish tovushi",
        "Reset Page" to "Sahifani qaytarish",

        // ==================== TASBIH & ADHKAR ====================
        "Realistic 3D Misbaha" to "Haqiqiy 3D Tasbeh",
        "20 Luxury Bead Colors" to "20 ta hashamatli munchoq rangi",
        "Step Back" to "Orqaga qaytarish",
        "Step Back (-1)" to "Orqaga (-1)",
        "Back (-1)" to "Orqaga (-1)",
        "Count (+1)" to "Hisob (+1)",
        "Custom" to "Maxsus",
        "Add Dhikr" to "Zikr qo'shish",
        "Add Custom Dhikr" to "Shaxsiy zikr qo'shish",
        "Dhikr Text" to "Zikr matni",
        "Label (Optional)" to "Nomi yoki tarjimasi",
        "Default Target" to "Standart maqsad",
        "Set Custom Target" to "Maxsus maqsad belgilash",
        "Quick & Custom Dhikr" to "Tezkor va maxsus zikrlar",
        "Recent Sessions" to "So'nggi mashg'ulotlar",
        "Start Dhikr" to "Zikrni boshlash",
        "Tap anywhere to begin (swipe left-right to decrease)" to "Boshlash uchun istalgan joyni bosing (kamaytirish uchun chapga-o'ngga suring)",

        // ==================== REMINDERS, ADHAN, PRAYERS, QIBLA ====================
        "Morning, Evening & Tahajjud Reminders" to "Tonggi, Kechki va Tahajjud eslatmalari",
        "Morning Prayer & Adhkar" to "Bomdod va tonggi zikrlar",
        "Evening Adhkar Reminder" to "Kechki zikrlar eslatmasi",
        "Tahajjud & Qiyam Al-Layl" to "Tahajjud va tungi namoz (Qiyomul-layl)",
        "Wake up in the blessed last third of the night" to "Kechaning muborak so'nggi uchdan birida uyg'oning",
        "Daily morning prayer & fortress adhkar alert" to "Har kungi Bomdod va tonggi zikr eslatmasi",
        "Daily evening remembrance & tranquility alert" to "Har kungi kechki zikr va sokinlik eslatmasi",
        "Reminder Time" to "Eslatma vaqti",
        "Custom Sound" to "Maxsus ovoz",
        "Choose Reminder Sound" to "Eslatma ovozini tanlash",
        "Import Audio from Device" to "Qurilmadan audio fayl tanlash",
        "Preview" to "Tinglash",
        "Test Alert" to "Sinov",
        "Stop Sound" to "Ovozni to'xtatish",
        "Set Reminder Time" to "Eslatma vaqtini belgilash",
        "Hour" to "Soat",
        "Minute" to "Daqiqa",
        "Quick Presets" to "Tezkor vaqtlar",
        "Tahajjud Alerts" to "Tahajjud",
        "Calculation Method" to "Hisoblash usuli",
        "Asr Madhhab" to "Asr mazhabi",
        "Shafi'i / Standard" to "Shofe'iy / Standart",
        "Hanafi" to "Hanafiy",
        "Location" to "Joylashuv",
        "Detect GPS Location" to "GPS orqali aniqlash",
        "Select City" to "Shaharni tanlash",
        "Calibration" to "Kalibrlash",
        "Qibla Direction" to "Qibla yo'nalishi",
        "Distance to Kaaba" to "Ka'bagacha masofa",
        "Facing Qibla" to "Qiblaga to'g'ri yuzlandingiz ✓",

        // ==================== COMPETITIONS, QUIZ & CERTIFICATES ====================
        "NOOR Competitions" to "NOOR Musobaqalari 🏆",
        "Scholarly Contests · Pass/Fail · Honor Roll" to "Ilmiy savollar · Muvaffaqiyat · Faxriy ro'yxat",
        "Islamic Quiz" to "Islomiy viktorina",
        "Start Quiz" to "Viktorinani boshlash",
        "Next Question" to "Keyingi savol",
        "Submit Answer" to "Javobni yuborish",
        "Score" to "Ball",
        "Correct" to "To'g'ri",
        "Wrong" to "Noto'g'ri",
        "Passed" to "Muvaffaqiyatli o'tdi ✓",
        "Try Again" to "Qayta urinish",
        "Leaderboard" to "Peshqadamlar jadvali",
        "Honor Roll" to "Faxriy ro'yxat",
        "Certificates" to "Sertifikatlar",
        "Official Certificates" to "Rasmiy sertifikatlar",
        "My Certificates" to "Mening sertifikatlarim",
        "Share Certificate" to "Sertifikatni ulashish",
        "Download Certificate" to "Sertifikatni yuklab olish",
        "Verify Certificate" to "Sertifikatni tekshirish",
        "Hard Mode" to "Qiyin daraja",
        "Sahih Bukhari & Muslim" to "Sahih al-Buxoriy va Muslim",
        "Hadith Science" to "Hadis ilmi",
        "Fiqh & Rulings" to "Fiqh va shariat hukmlari",
        "Quran & Tajweed" to "Qur'on va Tajvid",

        // ==================== ECOSYSTEM HUB & ALL 45+ MODULES ====================
        "NOOR Islamic Ecosystem" to "NOOR Islomiy Ekotizimi",
        "Complete Offline-First Islamic Platform — Zero Subscriptions" to "To'liq oflayn ishlaydigan bepul islomiy platforma — obunasiz",
        "100% Offline-Ready Ecosystem" to "100% oflayn ishlashga tayyor tizim",
        "Live Online Super-Features" to "Jonli internet super-imkoniyatlari",
        "Essential Daily Islamic Tools" to "Asosiy kundalik islomiy vositalar",
        "Core Learning Systems" to "Asosiy ta'lim tizimlari",
        "Quran Education, Worship & Family" to "Qur'on ta'limi, ibodat va oila",
        "Islamic References & Local Admin" to "Islomiy manbalar va mahalliy boshqaruv",
        "NOOR Halaqat" to "NOOR Halqalari",
        "Circles, Students, Teachers & Assessments" to "Halqalar, talabalar, ustozlar va baholash",
        "NOOR Hifz AI" to "Aqlli Hifz (Yodlash)",
        "Live Mic Check, Hidden Tests & Schedules" to "Jonli mikrofon tekshiruvi, yashirin sinovlar va rejalar",
        "NOOR Local AI" to "NOOR Mahalliy Aqlli Yordamchi",
        "100% Offline Cited Islamic Q&A" to "100% internetsiz manbali islomiy savol-javob",
        "NOOR Library" to "NOOR Islomiy Kutubxonasi",
        "Tafseer, Hadith, Fiqh, Seerah & Import" to "Tafsir, Hadis, Fiqh, Siyrat va kitob yuklash",
        "NOOR Tajweed" to "NOOR Tajvid",
        "Rules, Audio Ayahs & Quizzes" to "Tajvid qoidalari, audio misollar va testlar",
        "Khatm & Fasting" to "Xatm va Ro'za",
        "Multiple Khatm Plans & Sunnah Fasting" to "Qur'on xatm rejalari, sunnat va qazo ro'zalar",
        "NOOR Notes" to "Qur'on qaydlarim",
        "Personal Ayah Notes & Collections" to "Shaxsiy oyat qaydlari va to'plamlar",
        "NOOR Kids" to "Bolalar uchun NOOR",
        "Short Surahs, Stories & Parent Controls" to "Qisqa suralar, hikoyalar va ota-ona nazorati",
        "Videos" to "Videolar",
        "NOOR Videos" to "NOOR Videolar",
        "NOOR Islamic Videos" to "NOOR islomiy videolari",
        "Quran Lessons, Tajweed & Islamic Cartoons" to "Qur'on darslari, Tajvid va islomiy multfilmlar",
        "Quran & Tajweed Lessons" to "Qur'on va Tajvid darslari",
        "Islamic Cartoons" to "Islomiy multfilmlar",
        "Prophets & Quran Stories" to "Payg'ambarlar va Qur'on qissalari",
        "My Local Videos" to "Mening mahalliy videolarim",
        "Pick Local Video" to "Qurilmadan video tanlash",
        "Watch" to "Ko'rish",
        "Publish" to "Nashr",
        "Publish Video" to "Video nashr qilish",
        "Publish New Video" to "Yangi video nashr qilish",
        "Publish Video with Cover" to "Muqovali video nashr qilish",
        "Edit Video Details" to "Video ma'lumotlarini tahrirlash",
        "Cover Photo" to "Muqova rasmi",
        "Pick Video" to "Video tanlash",
        "Video Title" to "Video nomi",
        "Description" to "Tavsif",
        "Channel / Speaker" to "Kanal / Ustoz",
        "Duration" to "Davomiyligi",
        "Edit" to "Tahrirlash",
        "Delete" to "O'chirish",
        "Delete Video" to "Videoni o'chirish",
        "Delete Published Video" to "Nashr qilingan videoni o'chirish",
        "NOOR Hadith" to "NOOR Hadislari",
        "Verified Hadith & Explanations" to "Sahih hadislar va sharhlari",
        "NOOR Tafseer" to "NOOR Tafsiri",
        "Concise Tafseer & Asbab al-Nuzul" to "Qisqa tafsir va nuzul sabablari",
        "NOOR Duaa" to "NOOR Duolari",
        "Authentic Quranic & Prophetic Duas" to "Sahih Qur'oniy va nabaviy duolar",
        "NOOR Radio" to "NOOR Qur'on Radiosi",
        "Live Quran & Tafseer Radio Streams" to "Jonli Qur'on va tafsir radio efirlari",
        "Offline Super Admin" to "Oflayn Bosh Administrator",
        "Local RBAC Admin, KB & JSON Backup" to "Mahalliy boshqaruv, bilim bazasi va JSON zaxira",
        "Zakat Calculator" to "Zakot kalkulyatori",
        "Wealth, Gold, Silver, Business & Zakat al-Fitr" to "Mol, oltin, kumush, savdo va Fitr zakoti",
        "99 Names of Allah" to "Allohning 99 go'zal ismlari",
        "All 99 Beautiful Names with Meanings & Search" to "Barcha 99 ism, ma'nolari va qidiruv",
        "Wudu, Umrah & Ruqyah" to "Tahorat, Umra va Ruqya",
        "Step-by-Step Wudu, Umrah Rituals & Ruqyah" to "Bosqichma-bosqich tahorat, Umra va Ruqya",
        "Zakat" to "Zakot",
        "99 Names" to "99 Ism",
        "Guides" to "Qo'llanma",
        "Missed Prayers (Qada)" to "Qazo namozlar kuzatuvchisi",
        "Track & Complete Missed Prayers Daily" to "Qazo namozlarni har kuni kuzatib o'qing",
        "Inheritance (Mirath)" to "Meros taqsimoti (Meros)",
        "Shariah Estate Shares, Awl, Radd & Blocking" to "Shariat ulushlari, Avl, Radd va Hijob",
        "Islamic Card Designer" to "Islomiy kartochka dizayneri",
        "Create & Share Luxury Ayah & Dua Cards" to "Oyat va duo kartochkalarini yarating va ulashing",
        "Qada" to "Qazo",
        "Mirath" to "Meros",
        "Cards" to "Kartalar",
        "Live Makkah & Madinah" to "Makka va Madina jonli efir",
        "24/7 Live Kaaba & Nabawi Streams + Weather" to "Ka'ba va Nabaviy 24/7 jonli efiri va ob-havo",
        "Global Quran & Tafsir" to "Qur'on qidiruvi va Tafsirlar",
        "Global Quran & Multi-Tafsir" to "Qur'on qidiruvi va ko'p tilli tafsirlar",
        "Search All 6,236 Ayahs + Multi-Tafsir & Audio" to "6236 oyat qidiruvi, tafsirlar va jonli tilovat",
        "Live Hadith Encyclopedia" to "Jonli Hadislar ensiklopediyasi",
        "Bukhari, Muslim & Hadith Hifz" to "Buxoriy, Muslim va Hadis yodlash",
        "Full Sahihain + Gentle Hadith Memorization & Motivation" to "To'liq Sahihayn + oson hadis yodlash va rag'batlantirish",
        "Verified Hadiths with Grading, Notes (AR/EN/UZ)" to "Sahih hadislar, daraja va sharhlar (O'zbekcha)",
        "Haramain" to "Haramayn",
        "Quran Search" to "Qur'on izlash",
        "Live Hadith" to "Hadislar",
        "Bukhari & Hifz" to "Sahihayn va Hifz",
        "Quran I'rab & Sarf" to "Qur'on E'robi va Sarfi",
        "Word-by-Word Grammatical I'rab & Morphology" to "114 sura uchun so'zma-so'z e'rob va sarf tahlili",
        "I'rab & Sarf" to "E'rob va Sarf",
        "Crescent Observatory" to "Hilol va Oy rasadxonasi",
        "Live 3D Moon, 28 Lunar Mansions & Sighting" to "Jonli 3D Oy, 28 oy manzili va hilol ko'rinishi",
        "Crescent Lab" to "Hilol rasadxonasi",
        "Global Adhan & Qira'at" to "Ummat Azoni va Noyob Qiroatlar",
        "12 Islamic Cities Live Adhan + Rare Qira'at Vault" to "12 islom shahri jonli azoni + Varsh, Qolun va Mujavvad",
        "Ummah Pulse" to "Ummat nafasi",
        "Quran Mutashabihat Lab" to "Qur'on Mutashobihotlari",
        "Word-Level Verse Diffs, Hifz Rules & Live Scanner" to "So'zma-so'z farqlar, oltin qoidalar va jonli skaner",
        "Mutashabihat" to "Mutashobihot",
        "Seerah Atlas & Shama'il" to "Siyrat atlasi va Shamoil",
        "Interactive Hijrah GPS Map, Seerah & Sunnah Revival" to "Hijrat GPS xaritasi, siyrat va sunnatlarni tiriltirish",
        "Seerah Atlas" to "Siyrat atlasi",
        "Quran Root & Qira'at Universe" to "Qur'on ildizlari va Qiroatlar",
        "Living Root Galaxy (6,236 Ayahs) + 10 Qira'at + Sanad" to "Jonli ildiz galaktikasi (6236 oyat) + 10 Qiroat + Oltin Sanad",
        "Root Galaxy" to "Ildiz galaktikasi",
        "3D Earth & Qibla Globe" to "3D Yer shari va Qibla yoyi",
        "Real 3D Satellite Earth & Qibla" to "3D Sun'iy yo'ldosh Yer va Qibla",
        "Real Blue Satellite 3D Earth, Deep Street Zoom & Golden Qibla Arc" to "Haqiqiy 3D Yer shari, chuqur yaqinlashtirish va oltin Qibla yoyi",
        "Interactive 3D Earth, Live Day/Night & Geodesic Qibla Arc" to "Interaktiv 3D Yer, jonli kun-tun va oltin Qibla yoyi",
        "3D Globe" to "3D Globus",
        "Quranic Soul Remedy" to "Qur'ondan qalb shifosi",
        "Emotional Quranic Prescriptions, Live Audio & Dhikr Halo" to "Holatingizga mos oyatlar, jonli tilovat va zikr nafas halqasi",
        "Soul Remedy" to "Qalb shifosi",
        "Cosmic Signs & 25 Prophets" to "Koinot mo'jizalari va 25 Payg'ambar",
        "Cosmic Signs, Parables & Complete 25 Prophets Atlas" to "Ilmiy oyatlar, Qur'on masallari va 25 payg'ambar atlasi",
        "25 Prophets" to "25 Payg'ambar",
        "Golden Calligraphy Studio" to "Zarhal Xattotlik Studiyasi",
        "Touch Noor Sparks, 5 Gold-Leaf Themes, Live Audio & HD Art" to "Oltin nur uchqunlari, 5 zarhal palitra, jonli tilovat va HD saqlash",
        "Calligraphy" to "Xattotlik",
        "Islamic Acoustic Sanctuary" to "Sokinlik va Audio Voha",
        "4-Layer Live Rain/Breeze/Stream Mixer + Sakinah Quran & Timer" to "4 qatlamli yomg'ir/shabada/suv mikseri + Qur'on tilovati va taymer",
        "Sanctuary" to "Sokinlik",
        "Golden Islamic Astrolabe" to "Oltin Islomiy Asturlob",
        "Interactive Brass Astrolabe & 15 Historic Arabic Stars Live" to "Interaktiv oltin asturlob va 15 tarixiy arab yulduzlari jonli xaritasi",
        "Astrolabe" to "Asturlob",
        "Yasser Al-Dosari · Iraqi Maqam" to "Yosir Ad-Dosariy · Iroq maqomi",
        "10 Viral YouTube & Haramain Iraqi-Maqam Recitations + Live Studio" to "Haram va YouTube'dagi 10 mashhur xushu'li tilovat + studiya",
        "Quranic Waqf, Ibtida & Breath Lab" to "Vaqf, Ibtido va Nafas laboratoriyasi",
        "7 Mushaf Waqf Signs, Husary Audio, Breath-Span Trainer & Quiz" to "7 vaqf belgisi, Husoriy tilovati, nafas mashqi va test",
        "Moon Phase & Eclipse Observatory" to "Oy fazalari va tutilish rasadxonasi",
        "Real-Time 3D-Shaded Moon, 30-Day Scrubber & Verified 2026–2028 Eclipses" to "Jonli 3D Oy, 30 kunlik jadval va 2026–2028 tutilishlar",
        "Live Prophetic Sundial & Shadow Lab" to "Nabaviy quyosh soati va soya laboratoriyasi",
        "Real Solar Altitude, Live Gnomon Shadow, Compass Align & Kaaba Zenith" to "Quyosh balandligi, jonli soya va Ka'ba zenit rasadxonasi",
        "Golden Sanad Tree & 10 Qira'at" to "Oltin Sanad shajarasi va 10 Qiroat",
        "Unbroken Chain to Prophet ﷺ · 10 Imams, 20 Rawis & Live Audio" to "Payg'ambarimizgacha ﷺ uzluksiz sanad · 10 imom, 20 roviy",
        "Last Third of Night & Sacred Meeqat" to "Kechaning so'nggi uchdan biri va Miqot",
        "Live 24h Astronomical Dial for Tahajjud, Duha, Zawal & Friday Hour" to "Tahajjud, Zuho, Zavol va Juma soati uchun 24 soatlik jonli soat",
        "SM-2 Spaced Repetition Hifz" to "SM-2 aqlli takrorlash (Hifz)",
        "Scientific SM-2 Memory Engine + Custom Cards & Live Ayah Audio" to "Ilmiy SM-2 xotira tizimi + kartochkalar va jonli oyat audiosi",
        "Live Mic Tajweed & Madd" to "Jonli mikrofon Tajvid va Mad tahlili",
        "Real Hardware Mic DSP for Madd Harakaat, Live Spectrum & Breath" to "Mad harakatlari, jonli spektr va nafas uchun real mikrofon tahlili",
        "7 Quranic Maqamat Academy" to "7 Qur'oniy maqomlar akademiyasi",
        "Real Microtonal Scale Synth (Quarter-Tone), Live Recitations & Quiz" to "Haqiqiy chorak tonli sintezator, jonli tilovatlar va quloq testi",
        "Real Anatomy Makharij Lab" to "Harflar maxraji anatomik laboratoriyasi",
        "Real Anatomical Vocal Tract Photo (28 Letters), Color Tajweed & Quiz" to "28 harf uchun aniq anatomik rasm, rangli tajvid va sinov",
        "Heart Noor Muhasabah Radar" to "Qalb muhosabasi va nur radari",
        "6-Axis Golden Spiritual Radar, 7-Day Trend & Quranic Remedy" to "6 o'lchovli ruhiy radar, 7 kunlik dinamika va Qur'oniy shifo",
        "Authentic Asbab al-Nuzul" to "Sahih Asbobun-nuzul atlasi",
        "Verified Revelation Occasions from Bukhari & Muslim + Mushaf" to "Buxoriy va Muslimdan oyatlar nozil bo'lish sabablari + Mushaf",
        "Makharij Lab" to "Maxrajlar",
        "Voice Madd" to "Mad tahlili",
        "7 Maqamat" to "7 Maqom",
        "Sanad Tree" to "Sanad daraxti",
        "Last Third" to "Kecha oxiri",
        "Hifz SM-2" to "SM-2 Hifz",
        "Dosari Iraqi" to "Dosari Iroq",
        "Sundial" to "Quyosh soati",
        "Heart Radar" to "Qalb hisobi",
        "Asbab Nuzul" to "Nuzul sababi",
        "Waqf Lab" to "Vaqf ilmi",
        "Moon & Eclipse" to "Oy va tutilish"
    )
}
