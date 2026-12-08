package com.example.ui.i18n

/**
 * Comprehensive Zero-English-Leak Russian (Русский) localization engine
 * for NOOR Islamic Companion:
 * 1. Exact high-craft Russian translations for core & ecosystem UI strings.
 * 2. Dynamic pattern templates for numbers, pages, juzs, dates, counts & statuses.
 * 3. Safe multi-phrase & whole-word vocabulary fallback ensuring zero stray English UI words.
 */
object RussianTranslations {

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
            return en.replaceFirst("Settings", "Настройки")
        }
        if (en.startsWith("Page ") && en.endsWith(" / 604")) {
            val page = en.removePrefix("Page ").removeSuffix(" / 604")
            return "Страница $page / 604"
        }
        if (en.startsWith("Page ") && en.removePrefix("Page ").all { it.isDigit() }) {
            return "Страница ${en.removePrefix("Page ")}"
        }
        if (en.startsWith("Juz ") && en.removePrefix("Juz ").all { it.isDigit() }) {
            return "Джуз ${en.removePrefix("Juz ")}"
        }
        if (en.startsWith("Surah ")) {
            return en.replaceFirst("Surah ", "Сура ")
        }
        if (en.startsWith("Ayah ") && en.removePrefix("Ayah ").all { it.isDigit() }) {
            return "Аят ${en.removePrefix("Ayah ")}"
        }
        if (en.startsWith("Loading Madinah Mushaf page ")) {
            val rest = en.removePrefix("Loading Madinah Mushaf page ").removeSuffix("...")
            return "Загрузка страницы $rest Мединского мусхафа..."
        }
        if (en.startsWith("Recording: ")) {
            return "Запись: ${en.removePrefix("Recording: ")}"
        }
        if (en.startsWith("Last recording (")) {
            return "Последняя запись (${en.removePrefix("Last recording (")}"
        }
        if (en.startsWith("SpeechRecognizer error code: ")) {
            return "Код ошибки распознавания речи: ${en.removePrefix("SpeechRecognizer error code: ")}"
        }
        if (en.startsWith("Test Mode")) {
            return en.replaceFirst("Test Mode", "Режим проверки")
        }
        if (en.startsWith("Download Surah ")) {
            return en.replaceFirst("Download Surah ", "Скачать суру ").replace(" Pages", " (страницы)")
        }
        if (en.startsWith("Download Full Juz ")) {
            return "Скачать полный Джуз ${en.removePrefix("Download Full Juz ")}"
        }
        if (en.startsWith("Synced Recitation: ")) {
            return "Синхронное чтение: ${en.removePrefix("Synced Recitation: ").replace("Ayah", "Аят").replace("Word", "Слово")}"
        }
        if (en.endsWith(" Prayer Alert")) {
            return "Напоминание о намазе ${en.removeSuffix(" Prayer Alert")}"
        }
        if (en.startsWith("Round ")) {
            return "Круг ${en.removePrefix("Round ")}"
        }
        if (en.startsWith("Repeat ") && en.endsWith("x")) {
            return "Повтор ${en.removePrefix("Repeat ")}"
        }
        if (en.startsWith("Found ") && en.endsWith(" verses")) {
            return "Найдено аятов: ${en.removePrefix("Found ").removeSuffix(" verses")}"
        }
        if (en.startsWith("Last 7 Days")) {
            return en.replaceFirst("Last 7 Days", "Последние 7 дней")
        }
        if (en.startsWith("Last 30 Days")) {
            return en.replaceFirst("Last 30 Days", "Последние 30 дней")
        }
        if (en.startsWith("Tap to reveal Ayah ")) {
            val num = en.removePrefix("Tap to reveal Ayah ").substringBefore(" ")
            return "Нажмите, чтобы показать аят $num и проверить заучивание"
        }
        if (en.startsWith("Word Meanings: ")) {
            return "Значения слов: ${en.removePrefix("Word Meanings: ")}"
        }
        if (en.startsWith("Circles: ") && en.contains("Students: ")) {
            return en
                .replace("Circles:", "Кружки:")
                .replace("Students:", "Ученики:")
                .replace("Books:", "Книги:")
                .replace("AI KB:", "База знаний:")
                .replace("Khatm:", "Хатмы:")
        }
        if (en.startsWith("Quran Goal (") && en.endsWith(" Ayahs)")) {
            val inner = en.removePrefix("Quran Goal (").removeSuffix(" Ayahs)")
            return "Цель Корана ($inner аятов)"
        }
        if (en.startsWith("Tasbeeh Goal (") && en.endsWith(")")) {
            val inner = en.removePrefix("Tasbeeh Goal (").removeSuffix(")")
            return "Цель тасбиха ($inner)"
        }
        if (en.startsWith("Adhkar Completed Today (") && en.endsWith(")")) {
            val inner = en.removePrefix("Adhkar Completed Today (").removeSuffix(")")
            return "Азкары за сегодня ($inner)"
        }
        if (en.endsWith(" sessions") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} сессий"
        }
        if (en.startsWith("Status: Completed by ")) {
            return "Статус: Завершил(а) ${en.removePrefix("Status: Completed by ")} ✓"
        }
        if (en.startsWith("Status: Claimed by ")) {
            return "Статус: Взял(а) ${en.removePrefix("Status: Claimed by ")}"
        }
        if (en.startsWith("Invite Code: ")) {
            return "Код приглашения: ${en.removePrefix("Invite Code: ")}"
        }
        if (en.startsWith("Claimed (") && en.endsWith(")")) {
            return "Занято (${en.removePrefix("Claimed (").removeSuffix(")")})"
        }
        if (en.startsWith("Done (") && en.endsWith(")")) {
            return "Готово (${en.removePrefix("Done (").removeSuffix(")")})"
        }
        if (en.startsWith("Open (") && en.endsWith(")")) {
            return "Свободно (${en.removePrefix("Open (").removeSuffix(")")})"
        }
        if (en.endsWith(" · Buffering...")) {
            return "${en.removeSuffix(" · Buffering...")} · Загрузка..."
        }
        if (en.startsWith("Next: ")) {
            return "Далее: ${translateFallback(en.removePrefix("Next: "))}"
        }
        if (en.endsWith(" Days") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} дн."
        }
        if (en.endsWith(" days") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} дн."
        }
        if (en.endsWith(" min") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} мин"
        }
        if (en.endsWith(" Ayahs") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} аятов"
        }
        if (en.endsWith(" Verses") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} аятов"
        }
        if (en.endsWith(" Hadiths") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} хадисов"
        }
        if (en.endsWith(" Participants") && en.substringBefore(" ").all { it.isDigit() }) {
            return "${en.substringBefore(" ")} участн."
        }
        return null
    }

    private fun translateFallback(input: String): String {
        if (input.startsWith("http://") || input.startsWith("https://") || !input.any { it in 'A'..'Z' || it in 'a'..'z' }) {
            return input
        }
        var result = input

        // 1. Multi-word English phrases (longest first)
        for ((phrase, ru) in PHRASE_MAP) {
            if (result.contains(phrase, ignoreCase = true)) {
                result = Regex("(?i)\\b${Regex.escape(phrase)}\\b").replace(result) { match ->
                    preserveLeadingCase(match.value, ru)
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
        "Android", "Instagram"
    )

    private val PHRASE_MAP: List<Pair<String, String>> = listOf(
        "Prayer Times" to "Время намаза",
        "Holy Quran" to "Священный Коран",
        "Hijri Calendar" to "Календарь Хиджры",
        "Qibla Compass" to "Компас Киблы",
        "Qibla Direction" to "Направление Киблы",
        "Morning Adhkar" to "Утренние азкары",
        "Evening Adhkar" to "Вечерние азкары",
        "Daily Adhkar" to "Ежедневные азкары",
        "Sunnah Fasting" to "Пост по Сунне",
        "Sunnah Reminders" to "Напоминания Сунны",
        "Lock Screen" to "Экран блокировки",
        "Home Screen" to "Главный экран",
        "Always-On" to "Постоянный экран",
        "Dark Mode" to "Тёмная тема",
        "Light Mode" to "Светлая тема",
        "Sign In" to "Войти",
        "Sign Out" to "Выйти",
        "Log Out" to "Выйти",
        "Try Again" to "Попробовать снова",
        "No Internet" to "Нет интернета",
        "Check your internet connection" to "Проверьте подключение к интернету",
        "Tap anywhere" to "Нажмите в любом месте",
        "Search city" to "Поиск города",
        "Select City" to "Выбрать город",
        "Calculation Method" to "Метод расчёта",
        "Offline Verified" to "Проверено офлайн",
        "Daily Goal" to "Дневная цель",
        "Active Streak" to "Серия дней",
        "Current Streak" to "Текущая серия",
        "Reading Progress" to "Прогресс чтения",
        "Worship Activity" to "Активность поклонений",
        "Consistency Milestones" to "Достижения постоянства",
        "Custom Daily Routines" to "Личные ежедневные привычки",
        "Add Routine" to "Добавить привычку",
        "Share Card" to "Поделиться карточкой",
        "Save to Gallery" to "Сохранить в Галерею",
        "Copied to clipboard" to "Скопировано в буфер обмена",
        "Play Audio" to "Включить аудио",
        "Stop Audio" to "Остановить аудио",
        "Voice Recorder" to "Диктофон",
        "Super Admin" to "Супер-Админ",
        "Honor Roll" to "Доска почёта",
        "Certificate ID" to "Номер сертификата",
        "Issue Date" to "Дата выдачи",
        "Winner Name" to "Имя победителя",
        "1st Place" to "1-е место",
        "2nd Place" to "2-е место",
        "3rd Place" to "3-е место",
        "No results found" to "Ничего не найдено",
        "Coming soon" to "Скоро",
        "Not available" to "Недоступно",
        "All rights reserved" to "Все права защищены",
        "Distance to Kaaba" to "Расстояние до Каабы",
        "Walking time" to "Пешком",
        "Open in Maps" to "Открыть на карте",
        "Get Directions" to "Проложить маршрут",
        "Start Test" to "Начать тест",
        "Next Question" to "Следующий вопрос",
        "Previous Question" to "Предыдущий вопрос",
        "Correct Answer" to "Правильный ответ",
        "Wrong Answer" to "Неверный ответ",
        "Final Score" to "Итоговый балл",
        "Time Left" to "Осталось времени",
        "Last Updated" to "Последнее обновление",
        "Choose Theme" to "Выбрать тему",
        "Font Size" to "Размер шрифта",
        "Text Size" to "Размер текста",
        "Sound Effects" to "Звуковые эффекты",
        "Notification Permission" to "Разрешение на уведомления",
        "Location Permission" to "Доступ к геолокации",
        "Microphone Permission" to "Доступ к микрофону",
        "Grant Permission" to "Предоставить доступ",
        "Open Settings" to "Открыть настройки",
        "Read More" to "Читать далее",
        "Learn More" to "Подробнее",
        "Quick Actions" to "Быстрые действия",
        "Quick Access" to "Быстрый доступ",
        "Recommended" to "Рекомендуется",
        "Popular" to "Популярное",
        "Featured" to "Избранное",
        "New" to "Новое"
    )

    private val WORD_MAP: Map<String, String> = mapOf(
        // Islamic core vocabulary
        "allah" to "Аллах",
        "muhammad" to "Мухаммад",
        "quran" to "Коран",
        "mushaf" to "Мусхаф",
        "kaaba" to "Кааба",
        "makkah" to "Мекка",
        "madinah" to "Медина",
        "medina" to "Медина",
        "sahih" to "Сахих",
        "bukhari" to "аль-Бухари",
        "muslim" to "Муслим",
        "alafasy" to "Алафаси",
        "husary" to "аль-Хусари",
        "osama" to "Усама",
        "prayer" to "намаз",
        "prayers" to "намазы",
        "prayed" to "совершён",
        "fajr" to "Фаджр",
        "sunrise" to "Восход",
        "dhuhr" to "Зухр",
        "asr" to "Аср",
        "maghrib" to "Магриб",
        "isha" to "Иша",
        "tahajjud" to "Тахаджуд",
        "duha" to "Духа",
        "qiyam" to "Киям",
        "witr" to "Витр",
        "jummah" to "Джума",
        "friday" to "Пятница",
        "adhan" to "Азан",
        "iqamah" to "Икамат",
        "qibla" to "Кибла",
        "mosque" to "мечеть",
        "mosques" to "мечети",
        "surah" to "сура",
        "surahs" to "суры",
        "ayah" to "аят",
        "ayahs" to "аяты",
        "verse" to "аят",
        "verses" to "аяты",
        "juz" to "джуз",
        "hizb" to "хизб",
        "page" to "страница",
        "pages" to "страницы",
        "khatm" to "Хатм",
        "hifz" to "Хифз",
        "tajweed" to "Таджвид",
        "tafsir" to "Тафсир",
        "tafseer" to "Тафсир",
        "hadith" to "хадис",
        "hadiths" to "хадисы",
        "sunnah" to "Сунна",
        "seerah" to "Сира",
        "fiqh" to "Фикх",
        "aqeedah" to "Акыда",
        "shariah" to "Шариат",
        "dhikr" to "зикр",
        "adhkar" to "азкары",
        "tasbih" to "Тасбих",
        "tasbeeh" to "Тасбих",
        "dua" to "дуа",
        "duas" to "дуа",
        "supplication" to "мольба",
        "supplications" to "мольбы",
        "remembrance" to "поминание",
        "fasting" to "пост",
        "ramadan" to "Рамадан",
        "hijri" to "Хиджра",
        "gregorian" to "Григорианский",
        "zakat" to "Закят",
        "charity" to "садака",
        "wudu" to "омовение",
        "ablution" to "омовение",
        "umrah" to "Умра",
        "hajj" to "Хадж",
        "ruqyah" to "Рукья",
        "qada" to "Каза",
        "mirath" to "Мирас",
        "inheritance" to "наследство",
        "reciter" to "чтец",
        "reciters" to "чтецы",
        "recitation" to "чтение",
        "recitations" to "чтения",
        "recite" to "читать",
        "prophet" to "Пророк",
        "prophets" to "Пророки",
        "blessed" to "благословенный",
        "authentic" to "достоверный",
        "verified" to "проверенный",
        "islamic" to "исламский",
        "spiritual" to "духовный",
        "worship" to "поклонение",
        "faith" to "вера",
        "mercy" to "милость",
        "forgiveness" to "прощение",
        "patience" to "терпение",
        "gratitude" to "благодарность",
        "paradise" to "Рай",
        "heart" to "сердце",
        "soul" to "душа",
        "peace" to "мир",
        "light" to "свет",
        "guidance" to "руководство",
        "knowledge" to "знание",
        "scholar" to "учёный",
        "scholarly" to "научный",
        "teacher" to "учитель",
        "student" to "ученик",
        "students" to "ученики",
        "circle" to "кружок",
        "circles" to "кружки",
        "family" to "семья",
        "friends" to "друзья",
        "community" to "община",
        "ummah" to "Умма",
        "moon" to "Луна",
        "crescent" to "Хиляль",
        "eclipse" to "затмение",
        "sun" to "Солнце",
        "shadow" to "тень",
        "star" to "звезда",
        "stars" to "звёзды",
        "sky" to "небо",
        "earth" to "Земля",
        "globe" to "Глобус",
        "astrolabe" to "Астролябия",
        "calligraphy" to "каллиграфия",
        "gold" to "золото",
        "golden" to "золотой",
        "silver" to "серебро",
        "emerald" to "изумруд",
        "obsidian" to "обсидиан",
        "royal" to "королевский",

        // Common UI / App vocabulary
        "home" to "Главная",
        "settings" to "Настройки",
        "profile" to "Профиль",
        "account" to "Аккаунт",
        "language" to "Язык",
        "theme" to "Тема",
        "themes" to "Темы",
        "appearance" to "Оформление",
        "dark" to "тёмная",
        "night" to "ночь",
        "day" to "день",
        "days" to "дней",
        "daily" to "ежедневно",
        "week" to "неделя",
        "weekly" to "еженедельно",
        "month" to "месяц",
        "monthly" to "ежемесячно",
        "year" to "год",
        "yearly" to "ежегодно",
        "today" to "сегодня",
        "tomorrow" to "завтра",
        "yesterday" to "вчера",
        "now" to "сейчас",
        "time" to "время",
        "times" to "времена",
        "hour" to "час",
        "hours" to "часов",
        "minute" to "минута",
        "minutes" to "минут",
        "second" to "секунда",
        "seconds" to "секунд",
        "date" to "дата",
        "calendar" to "календарь",
        "schedule" to "расписание",
        "schedules" to "расписания",
        "reminder" to "напоминание",
        "reminders" to "напоминания",
        "alert" to "оповещение",
        "alerts" to "оповещения",
        "notification" to "уведомление",
        "notifications" to "уведомления",
        "alarm" to "будильник",
        "timer" to "таймер",
        "countdown" to "отсчёт",
        "remaining" to "осталось",
        "next" to "следующий",
        "previous" to "предыдущий",
        "current" to "текущий",
        "upcoming" to "предстоящие",
        "recent" to "недавние",
        "latest" to "новые",
        "history" to "история",
        "progress" to "прогресс",
        "summary" to "сводка",
        "report" to "отчёт",
        "statistics" to "статистика",
        "stats" to "статистика",
        "streak" to "серия",
        "goal" to "цель",
        "goals" to "цели",
        "target" to "цель",
        "milestone" to "достижение",
        "milestones" to "достижения",
        "achievement" to "достижение",
        "achievements" to "достижения",
        "badge" to "значок",
        "award" to "награда",
        "reward" to "награда",
        "certificate" to "сертификат",
        "certificates" to "сертификаты",
        "winner" to "победитель",
        "winners" to "победители",
        "rank" to "место",
        "score" to "баллы",
        "points" to "баллов",
        "level" to "уровень",
        "quiz" to "викторина",
        "quizzes" to "викторины",
        "competition" to "конкурс",
        "competitions" to "конкурсы",
        "contest" to "конкурс",
        "contests" to "конкурсы",
        "question" to "вопрос",
        "questions" to "вопросы",
        "answer" to "ответ",
        "answers" to "ответы",
        "correct" to "верно",
        "wrong" to "неверно",
        "passed" to "пройдено",
        "failed" to "не пройдено",
        "test" to "тест",
        "tests" to "тесты",
        "check" to "проверить",
        "verify" to "проверить",
        "review" to "повторение",
        "practice" to "практика",
        "learn" to "учить",
        "learning" to "обучение",
        "study" to "изучение",
        "read" to "читать",
        "reading" to "чтение",
        "listen" to "слушать",
        "listening" to "прослушивание",
        "play" to "играть",
        "playing" to "воспроизведение",
        "pause" to "пауза",
        "paused" to "на паузе",
        "stop" to "стоп",
        "resume" to "продолжить",
        "repeat" to "повтор",
        "record" to "запись",
        "recording" to "запись",
        "audio" to "аудио",
        "sound" to "звук",
        "sounds" to "звуки",
        "voice" to "голос",
        "voices" to "голоса",
        "volume" to "громкость",
        "mute" to "без звука",
        "silent" to "тихо",
        "vibration" to "вибрация",
        "speed" to "скорость",
        "quality" to "качество",
        "video" to "видео",
        "videos" to "видео",
        "watch" to "смотреть",
        "live" to "прямой эфир",
        "online" to "онлайн",
        "offline" to "офлайн",
        "local" to "локальный",
        "cloud" to "облако",
        "sync" to "синхронизация",
        "synced" to "синхронизировано",
        "backup" to "бэкап",
        "restore" to "восстановить",
        "export" to "экспорт",
        "import" to "импорт",
        "download" to "скачать",
        "downloaded" to "скачано",
        "upload" to "загрузить",
        "save" to "сохранить",
        "saved" to "сохранено",
        "share" to "поделиться",
        "copy" to "копировать",
        "copied" to "скопировано",
        "edit" to "изменить",
        "delete" to "удалить",
        "remove" to "убрать",
        "clear" to "очистить",
        "reset" to "сброс",
        "add" to "добавить",
        "create" to "создать",
        "new" to "новый",
        "open" to "открыть",
        "close" to "закрыть",
        "cancel" to "отмена",
        "confirm" to "подтвердить",
        "apply" to "применить",
        "done" to "готово",
        "finish" to "завершить",
        "start" to "начать",
        "begin" to "начать",
        "continue" to "продолжить",
        "back" to "назад",
        "skip" to "пропустить",
        "retry" to "повторить",
        "refresh" to "обновить",
        "update" to "обновить",
        "search" to "поиск",
        "find" to "найти",
        "filter" to "фильтр",
        "select" to "выбрать",
        "choose" to "выбрать",
        "pick" to "выбрать",
        "change" to "изменить",
        "set" to "установить",
        "enable" to "включить",
        "enabled" to "включено",
        "disable" to "выключить",
        "disabled" to "выключено",
        "active" to "активно",
        "completed" to "завершено",
        "complete" to "завершить",
        "available" to "доступно",
        "unavailable" to "недоступно",
        "loading" to "загрузка",
        "error" to "ошибка",
        "warning" to "предупреждение",
        "success" to "успешно",
        "required" to "обязательно",
        "optional" to "необязательно",
        "automatic" to "автоматически",
        "nearby" to "поблизости",
        "nearest" to "ближайшие",
        "closest" to "ближайшие",
        "directions" to "маршруты",
        "compass" to "компас",
        "sensor" to "датчик",
        "calibration" to "калибровка",
        "wallpaper" to "обои",
        "gallery" to "галерея",
        "banner" to "панель",
        "claimed" to "занято",
        "participant" to "участник",
        "participants" to "участники",
        "member" to "участник",
        "members" to "участники",
        "host" to "организатор",
        "invite" to "приглашение",
        "code" to "код",
        "codes" to "коды",
        "custom" to "свой",
        "default" to "по умолчанию",
        "auto" to "авто",
        "manual" to "вручную",
        "location" to "геолокация",
        "city" to "город",
        "country" to "страна",
        "distance" to "расстояние",
        "direction" to "направление",
        "map" to "карта",
        "compass" to "компас",
        "weather" to "погода",
        "room" to "комната",
        "rooms" to "комнаты",
        "code" to "код",
        "invite" to "приглашение",
        "join" to "войти",
        "leave" to "выйти",
        "member" to "участник",
        "members" to "участники",
        "participant" to "участник",
        "participants" to "участники",
        "title" to "название",
        "name" to "имя",
        "description" to "описание",
        "notes" to "заметки",
        "note" to "заметка",
        "bookmark" to "закладка",
        "bookmarks" to "закладки",
        "favorite" to "избранное",
        "favorites" to "избранное",
        "library" to "библиотека",
        "book" to "книга",
        "books" to "книги",
        "category" to "категория",
        "categories" to "категории",
        "section" to "раздел",
        "guide" to "руководство",
        "guides" to "руководства",
        "tool" to "инструмент",
        "tools" to "инструменты",
        "feature" to "функция",
        "features" to "функции",
        "widget" to "виджет",
        "widgets" to "виджеты",
        "shortcut" to "ярлык",
        "shortcuts" to "ярлыки",
        "wallpaper" to "обои",
        "banner" to "баннер",
        "card" to "карточка",
        "cards" to "карточки",
        "preview" to "просмотр",
        "gallery" to "галерея",
        "photo" to "фото",
        "image" to "изображение",
        "screen" to "экран",
        "mode" to "режим",
        "brightness" to "яркость",
        "battery" to "батарея",
        "privacy" to "конфиденциальность",
        "support" to "поддержка",
        "contact" to "контакты",
        "about" to "о приложении",
        "version" to "версия",
        "founder" to "основатель",
        "announcements" to "объявления",
        "admin" to "админ",
        "user" to "пользователь",
        "users" to "пользователи",
        "all" to "все",
        "more" to "больше",
        "less" to "меньше",
        "show" to "показать",
        "hide" to "скрыть",
        "view" to "просмотр",
        "total" to "всего",
        "count" to "счёт",
        "number" to "номер",
        "session" to "сессия",
        "sessions" to "сессии",
        "item" to "элемент",
        "items" to "элементов",
        "records" to "записей",
        "logged" to "отмечено",
        "list" to "список",
        "menu" to "меню",
        "options" to "параметры",
        "details" to "подробности",
        "info" to "информация",
        "help" to "помощь",
        "yes" to "да",
        "no" to "нет",
        "and" to "и",
        "or" to "или",
        "with" to "с",
        "for" to "для",
        "from" to "из",
        "your" to "ваш",
        "my" to "мой",
        "free" to "бесплатно",
        "personal" to "личный",
        "private" to "приватный",
        "public" to "публичный",
        "official" to "официальный",
        "full" to "полный",
        "quick" to "быстрый",
        "smart" to "умный",
        "ready" to "готово",
        "status" to "статус",
        "claimed" to "занято",
        "released" to "освобождено",
        "enter" to "введите",
        "write" to "напишите",
        "type" to "введите",
        "tap" to "нажмите",
        "click" to "нажмите",
        "press" to "нажмите",
        "swipe" to "свайп",
        "scroll" to "прокрутка",
        "step" to "шаг",
        "steps" to "шаги",
        "rule" to "правило",
        "rules" to "правила",
        "meaning" to "значение",
        "meanings" to "значения",
        "translation" to "перевод",
        "translations" to "переводы",
        "explanation" to "разъяснение",
        "source" to "источник",
        "reference" to "ссылка",
        "grade" to "степень",
        "chapter" to "глава",
        "part" to "часть",
        "calculate" to "рассчитать",
        "calculator" to "калькулятор",
        "amount" to "сумма",
        "wealth" to "имущество",
        "currency" to "валюта",
        "price" to "цена",
        "business" to "бизнес",
        "weight" to "вес",
        "result" to "результат",
        "results" to "результаты"
    )

    private val EXACT: Map<String, String> = mapOf(
        // ==================== NAVIGATION & CORE SECTIONS ====================
        "Home" to "Главная",
        "Quran" to "Коран",
        "Holy Quran" to "Священный Коран",
        "Mushaf" to "Мусхаф",
        "Prayers" to "Намаз",
        "Prayer Times" to "Время намаза",
        "Qibla" to "Кибла",
        "Qibla Compass" to "Компас Киблы",
        "Adhkar" to "Азкары",
        "Morning & Evening Adhkar" to "Утренние и вечерние азкары",
        "Tasbih" to "Тасбих",
        "Tasbeeh" to "Тасбих",
        "Audio" to "Аудио",
        "Islamic Audio Library" to "Исламская аудиотека",
        "Stats" to "Статистика",
        "Statistics" to "Статистика",
        "Worship Progress" to "Прогресс поклонения",
        "Settings" to "Настройки",
        "More" to "Ещё",
        "Calendar" to "Календарь",
        "Hijri Calendar" to "Календарь Хиджры",
        "Open Quran" to "Открыть Коран",
        "Resume Reading" to "Продолжить чтение",
        "Listen Quran" to "Слушать Коран",
        "Adhan" to "Азан",
        "Nearby Mosques" to "Ближайшие мечети",
        "Live GPS distance & directions" to "Точный GPS, расстояние и маршрут",
        "Mosque Finder" to "Поиск мечетей",
        "Find Nearby Mosques" to "Найти ближайшие мечети",
        "Back" to "Назад",
        "Search" to "Поиск",
        "Search city..." to "Поиск города...",
        "Select City" to "Выбрать город",
        "Calculation Method" to "Метод расчёта",
        "Go" to "Найти",
        "All" to "Все",
        "Done" to "Готово",
        "OK" to "ОК",
        "Yes" to "Да",
        "No" to "Нет",
        "Confirm" to "Подтвердить",
        "Continue" to "Продолжить",
        "Start" to "Начать",
        "Finish" to "Завершить",
        "Refresh" to "Обновить",
        "Loading..." to "Загрузка...",
        "Copied" to "Скопировано",
        "Apply" to "Применить",
        "Add" to "Добавить",
        "Create" to "Создать",
        "Join" to "Присоединиться",
        "Open" to "Открыть",
        "View" to "Просмотр",
        "Enable" to "Включить",
        "Disable" to "Отключить",
        "Enabled" to "Включено",
        "Disabled" to "Выключено",
        "Active" to "Активно",
        "Completed" to "Завершено",
        "Pending" to "Ожидание",
        "Filter" to "Фильтр",
        "Sort" to "Сортировка",
        "More Options" to "Дополнительно",

        // ==================== HOME, STATS & DASHBOARD ====================
        "Assalamu Alaikum" to "Ассаляму алейкум",
        "Today's Prayer Times" to "Время намазов сегодня",
        "See All" to "Смотреть все",
        "Show All" to "Показать все",
        "Show More" to "Показать больше",
        "Show Less" to "Свернуть",
        "Show More NOOR Tools" to "Показать больше разделов NOOR",
        "Daily" to "День",
        "Weekly" to "Неделя",
        "Monthly" to "Месяц",
        "Today" to "Сегодня",
        "This Week" to "Эта неделя",
        "This Month" to "Этот месяц",
        "Total" to "Всего",
        "Streak" to "Серия дней",
        "Today's Worship Checklist" to "Список поклонений на сегодня",
        "Personal Worship Dashboard" to "Личная панель поклонений",
        "Daily worship goals, custom routines & private milestones" to "Дневные цели, личные привычки и достижения поклонений",
        "Weekly & Monthly Spiritual Wrapped ✨" to "Недельный и месячный отчёт поклонений ✨",
        "Generate a shareable luxury worship summary card (PNG)" to "Создайте красивую карточку итогов поклонений (PNG)",
        "Custom Daily Routines" to "Личные ежедневные привычки",
        "Add Routine" to "Добавить",
        "Add Custom Daily Routine" to "Добавить ежедневную привычку",
        "e.g. Read Surah Al-Mulk" to "Например: Читать суру аль-Мульк",
        "Active Worship Days" to "Дни постоянства в поклонении",
        "The most beloved deeds to Allah are consistent" to "Самые любимые Аллаху дела — постоянные",
        "Total Tasbih" to "Всего тасбихов",
        "Completed Adhkar" to "Выполнено азкаров",
        "items completed" to "выполнено",
        "Quran Reading" to "Чтение Корана",
        "reading records" to "записей чтения",
        "Logged Prayers" to "Отмеченные намазы",
        "prayers logged" to "намазов совершено",
        "Worship Activity" to "Активность поклонений",
        "Consistency Milestones" to "Достижения постоянства",
        "Ayah of the Day" to "Аят дня",
        "Hadith of the Day" to "Хадис дня",
        "Dhikr of the Day" to "Зикр дня",
        "Next Prayer" to "Следующий намаз",
        "Time Remaining" to "Осталось времени",
        "Current Prayer" to "Текущий намаз",
        "Prayed ✓" to "Совершён ✓",
        "Entered — tap to mark prayed" to "Время наступило — нажмите для отметки",
        "Not entered yet" to "Время ещё не наступило",
        "Daily Goal" to "Дневная цель",
        "Remember us in your sincere prayers" to "Не забывайте нас в ваших искренних дуа",
        "Share NOOR App" to "Поделиться NOOR",
        "Invite Friends" to "Пригласить друзей",

        // ==================== SHARED KHATM, WRAPPED, LOCKSCREEN ====================
        "Shared Family Khatm Room" to "Семейная комната Хатма Корана",
        "Family & Friends Khatm Room" to "Совместный Хатм с семьёй и друзьями",
        "Family Khatm" to "Общий Хатм",
        "Live 30-Juz Collaborative Quran Khatm with 6-Letter Invite Codes" to "Совместное чтение 30 джузов онлайн с кодом приглашения",
        "Complete 30 Juz together with live cloud sync & invite codes" to "Прочитайте 30 джузов вместе в реальном времени по коду приглашения",
        "Sign in to Join Live Khatm Rooms" to "Войдите, чтобы присоединиться к общему Хатму",
        "Shared 30-Juz Khatm rooms sync live across family devices using your Google account." to "Комнаты совместного Хатма 30 джузов синхронизируются в облаке через аккаунт Google.",
        "Sign In via Settings" to "Войти через Настройки",
        "Create New Khatm Room" to "Создать комнату Хатма",
        "Create Khatm Room" to "Создать Хатм",
        "Join with Invite Code" to "Войти по коду приглашения",
        "Enter 6-character code (e.g. NR4829)" to "Введите 6-значный код (например: NR4829)",
        "Join Room" to "Войти в комнату",
        "My Khatm Rooms" to "Мои комнаты Хатма",
        "Recent Rooms" to "Недавние комнаты",
        "Room Title" to "Название комнаты Хатма",
        "Dedication / Dua (Optional)" to "Намерение или дуа (необязательно)",
        "Share Invite" to "Отправить приглашение",
        "Copy Code" to "Копировать код",
        "Open to claim" to "Свободен (можно взять)",
        "Tap to claim" to "Взять себе",
        "Status: Open to claim" to "Статус: Свободен для выбора",
        "Open Juz in Mushaf" to "Открыть Джуз в Мусхафе",
        "Claim" to "Взять себе",
        "Mark Done ✓" to "Прочитано ✓",
        "Release" to "Освободить",
        "Delete Khatm Room?" to "Удалить комнату Хатма?",
        "This will permanently delete the room for all participants." to "Комната будет навсегда удалена для всех участников.",
        "Claimed" to "Занят",
        "Done ✓" to "Завершено ✓",
        "✨ Alhamdulillah! Full 30/30 Khatm Completed!" to "✨ Альхамдулиллях! Полный Хатм 30/30 завершён — да примет Аллах 🤲",
        "30 Juz Progress" to "Прогресс по 30 джузам",
        "Leave Room" to "Выйти из комнаты",

        "Spiritual Wrapped Report" to "Духовный отчёт поклонений",
        "Worship Wrapped" to "Итоги поклонений",
        "Weekly & Monthly Shareable Worship Summary Card (1080×1350 PNG)" to "Еженедельная и ежемесячная карточка итогов поклонений (PNG)",
        "Your personal Islamic worship summary ready to share" to "Ваш личный отчёт намазов, чтения Корана и зикров в красивой открытке",
        "Weekly (7 Days)" to "За неделю (7 дн.)",
        "Monthly (30 Days)" to "За месяц (30 дн.)",
        "Share Card PNG" to "Поделиться PNG",
        "Save HD" to "Сохранить HD",
        "Saved HD Wrapped report to Gallery ✓" to "HD отчёт сохранён в Галерею ✓",
        "Prayers Logged" to "Совершено намазов",
        "Quran Verses" to "Прочитано аятов",
        "Tasbih Count" to "Количество тасбихов",
        "Adhkar Completed" to "Выполнено азкаров",
        "Hadiths Memorized" to "Выучено хадисов",
        "Active Streak" to "Серия дней",
        "Choose Card Theme" to "Выберите тему карточки",

        "Lock-Screen, Always-On & Widget" to "Экран блокировки, Always-On и Виджет",
        "Lock & Always-On" to "Блокировка и OLED",
        "Amiri Lock-Screen Wallpaper, OLED Always-On Mode & Home Widget" to "Обои с арабской каллиграфией, режим OLED Always-On и виджет тасбиха",
        "Amiri Arabic Calligraphy on Lock Screen, Always-On OLED & Home Widget" to "Каллиграфия аятов и хадисов на экране блокировки, OLED-экране и виджете",
        "Always-On Calligraphy Sanctuary" to "Постоянный экран каллиграфии (OLED)",
        "Pitch-black battery-saving display with live clock, Hijri date, next prayer & drifting calligraphy" to "Чёрный OLED-экран: часы, дата Хиджры, следующий намаз и плавная каллиграфия",
        "Launch Always-On Mode 🌙" to "Запустить постоянный экран 🌙",
        "Lock-Screen Calligraphy Wallpaper Preview" to "Предпросмотр обоев экрана блокировки",
        "Choose from 18 Verified Ayat & Hadiths:" to "Выберите из 18 достоверных аятов и хадисов:",
        "Or write your own Ayah / Dhikr" to "Или напишите свой аят / зикр",
        "Lock-Screen calligraphy wallpaper applied! Lock your phone to view it ✨" to "Обои с каллиграфией установлены на экран блокировки! Заблокируйте телефон ✨",
        "Could not apply directly — save HD to Gallery instead" to "Не удалось установить напрямую — сохраните HD в Галерею",
        "Set Lock Screen" to "На экран блокировки",
        "Saved 1080×2400 HD wallpaper ✓" to "Обои 1080×2400 HD сохранены в Галерею ✓",
        "Silent Lock-Screen Ayah Banner" to "Тихий баннер аята на экране блокировки",
        "Keeps today's Ayah/Hadith silently visible on your lock screen with zero battery drain" to "Тихо показывает аят дня на экране блокировки без расхода батареи",
        "Silent Lock-Screen Ayah Banner enabled ✓" to "Тихий баннер аята на экране блокировки включён ✓",
        "Lock-Screen Ayah banner enabled ✓" to "Баннер аята на экране блокировки включён ✓",
        "Lock-Screen Ayah banner disabled" to "Баннер аята на экране блокировки выключен",
        "Please enable notifications for NOOR" to "Включите уведомления для приложения NOOR",
        "Please allow notifications for NOOR" to "Разрешите уведомления для приложения NOOR",
        "Notification permission is required for Lock-Screen banner" to "Для баннера экрана блокировки требуется разрешение на уведомления",
        "Home Widget: Daily Ayah + Quick Tasbih" to "Виджет главного экрана: Аят дня + Тасбих",
        "Add Widget to Home Screen" to "Добавить виджет на главный экран",
        "Tap anywhere to hide controls · OLED burn-in protection active" to "Нажмите в любом месте, чтобы скрыть кнопки · Защита OLED активна",

        // ==================== SETTINGS, ECOSYSTEM, THEMES, OCCASIONS ====================
        "Account, language, reciter, alerts, support & privacy" to "Аккаунт, язык, чтец, уведомления, поддержка и конфиденциальность",
        "Verified NOOR Account" to "Подтверждённый аккаунт NOOR",
        "Sign Out" to "Выйти",
        "Sign In with Google" to "Войти через Google",
        "Open Super Admin Control Center" to "Открыть панель Супер-Админа",
        "NOOR — Founder, Support & Announcements" to "NOOR — Основатель, поддержка и объявления",
        "About the Founder — Osama" to "Об основателе — Усама",
        "Official Contact & Support Center" to "Официальный центр поддержки",
        "Notification & Announcements Center" to "Центр уведомлений и объявлений",
        "Personal Greeting Name (Local Only)" to "Имя для приветствия (локально)",
        "Enter your name..." to "Введите ваше имя...",
        "Save" to "Сохранить",
        "Preferred Quran Reciter" to "Предпочитаемый чтец Корана",
        "Audio Streaming Quality" to "Качество аудиопотока",
        "Daily Quran Goal (Ayahs)" to "Дневная цель Корана (аяты)",
        "Appearance" to "Оформление",
        "Dark" to "Тёмная",
        "Light" to "Светлая",
        "System" to "Системная",
        "Prayer Times & Location" to "Время намаза и геолокация",
        "Adhan Voice & Sound Settings" to "Голос азана и настройки звука",
        "Customize" to "Настроить",
        "Offline Local Super Admin" to "Локальная панель администратора",
        "Hub" to "Центр",
        "Notifications & Reminders" to "Уведомления и напоминания",
        "Persistent Prayer Times Bar" to "Постоянная панель времени намаза",
        "Pre-Prayer Alert" to "Напоминание перед намазом",
        "Off" to "Выкл",
        "m" to "мин",
        "Morning Adhkar (6:30 AM)" to "Утренние азкары (06:30)",
        "Evening Adhkar (5:30 PM)" to "Вечерние азкары (17:30)",
        "Daily Quran Reminder (9:00 PM)" to "Напоминание о Коране (21:00)",
        "Tasbih Reminder (3:00 PM)" to "Напоминание о тасбихе (15:00)",
        "Send Test Notification" to "Отправить тестовое уведомление",
        "Sound & Haptics" to "Звук и вибрация",
        "Tasbih & Adhkar Vibration" to "Вибрация тасбиха и азкаров",
        "Tasbih Click Sound" to "Звук бусин тасбиха",
        "Home Screen Shortcuts & Widgets" to "Ярлыки и виджеты главного экрана",
        "Privacy & Local Backup" to "Конфиденциальность и резервная копия",
        "Backup" to "Резервная копия",
        "Restore" to "Восстановить",
        "Reset Application" to "Сбросить приложение",
        "Confirm Full Reset" to "Подтвердить полный сброс",
        "Reset" to "Сброс",
        "Cancel" to "Отмена",
        "Close" to "Закрыть",
        "Offline Verified ✓" to "Проверено офлайн ✓",
        "NOOR Islamic Ecosystem" to "Исламская экосистема NOOR",
        "Complete Offline-First Islamic Platform — Zero Subscriptions" to "Полная офлайн-платформа для мусульман — бесплатно и без подписок",
        "100% Offline-Ready Ecosystem" to "100% готовая офлайн-экосистема",
        "Live Online Super-Features" to "Онлайн-функции в реальном времени",
        "Essential Daily Islamic Tools" to "Основные исламские инструменты",
        "Core Learning Systems" to "Основные системы обучения",
        "Quran Education, Worship & Family" to "Обучение Корану, поклонение и семья",
        "Islamic References & Local Admin" to "Исламские источники и управление",
        "NOOR Halaqat" to "Кружки NOOR",
        "NOOR Hifz AI" to "Умный Хифз NOOR",
        "NOOR Local AI" to "Локальный помощник NOOR",
        "NOOR Library" to "Исламская библиотека NOOR",
        "NOOR Tajweed" to "Таджвид NOOR",
        "Khatm & Fasting" to "Хатм и Пост",
        "NOOR Competitions" to "Конкурсы NOOR 🏆",
        "NOOR Notes" to "Заметки к Корану",
        "NOOR Kids" to "NOOR для детей",
        "NOOR Videos" to "NOOR Видео",
        "NOOR Hadith" to "Хадисы NOOR",
        "NOOR Tafseer" to "Тафсир NOOR",
        "NOOR Duaa" to "Дуа NOOR",
        "NOOR Radio" to "Радио Корана NOOR",
        "Offline Super Admin" to "Локальный Супер-Админ",
        "Zakat Calculator" to "Калькулятор Закята",
        "99 Names of Allah" to "99 имён Аллаха",
        "Wudu, Umrah & Ruqyah" to "Вуду, Умра и Рукья",
        "Missed Prayers (Qada)" to "Пропущенные намазы (Каза)",
        "Inheritance (Mirath)" to "Наследство (Мирас)",
        "Islamic Card Designer" to "Конструктор открыток",
        "Live Makkah & Madinah" to "Мекка и Медина — прямой эфир",
        "Global Quran & Tafsir" to "Поиск по Корану и Тафсир",
        "Bukhari, Muslim & Hadith Hifz" to "Бухари, Муслим и заучивание хадисов",
        "Quran I'rab & Sarf" to "И'раб и Сарф Корана",
        "Crescent Observatory" to "Наблюдение Луны и затмений",
        "Global Adhan & Qira'at" to "Азан мира и редкие Кирааты",
        "Quran Mutashabihat Lab" to "Муташабихат Корана",
        "Seerah Atlas & Shama'il" to "Атлас Сиры и Шамаиль",
        "Quran Root & Qira'at Universe" to "Корни Корана и 10 Кираатов",
        "Real 3D Satellite Earth & Qibla" to "3D Спутниковая Земля и Кибла",
        "Quranic Soul Remedy" to "Исцеление сердца Кораном",
        "Cosmic Signs & 25 Prophets" to "Знамения и 25 Пророков",
        "Golden Calligraphy Studio" to "Студия каллиграфии",
        "Islamic Acoustic Sanctuary" to "Звуки спокойствия",
        "Golden Islamic Astrolabe" to "Исламская астролябия",
        "Yasser Al-Dosari · Iraqi Maqam" to "Ясир ад-Досари · Иракский макам",
        "Quranic Waqf, Ibtida & Breath Lab" to "Лаборатория Вакфа и дыхания",
        "Moon Phase & Eclipse Observatory" to "Фазы Луны и затмения",
        "Live Prophetic Sundial & Shadow Lab" to "Солнечные часы Сунны и тень",
        "Golden Sanad Tree & 10 Qira'at" to "Древо Санада и 10 Кираатов",
        "Last Third of Night & Sacred Meeqat" to "Последняя треть ночи и Микат",
        "SM-2 Spaced Repetition Hifz" to "Интервальное повторение (SM-2)",
        "Live Mic Tajweed & Madd" to "Анализ Мадда и Таджвида по микрофону",
        "7 Quranic Maqamat Academy" to "Академия 7 макамов Корана",
        "Real Anatomy Makharij Lab" to "Анатомия Махраджа (28 букв)",
        "Heart Noor Muhasabah Radar" to "Самоотчёт сердца (Мухасаба)",
        "Authentic Asbab al-Nuzul" to "Достоверные причины ниспослания",
        // Theme titles
        "Emerald Royal" to "Королевский изумруд",
        "Kaaba Obsidian" to "Обсидиан Каабы",
        "Medina Parchment" to "Мединский пергамент",
        "Sapphire Night" to "Сапфировая ночь",
        // Islamic Occasions
        "Islamic New Year" to "Исламский Новый год",
        "Day of Tasu'a" to "День Тасуа",
        "Day of Ashura" to "День Ашура",
        "12 Rabi' al-Awwal" to "12 Раби аль-авваль (Мавлид)",
        "Isra and Mi'raj" to "Ночь Исра и Мирадж",
        "Mid-Sha'ban" to "Середина Шаабана (Бараат)",
        "Start of Ramadan" to "Начало месяца Рамадан",
        "Last 10 Nights of Ramadan" to "Последние 10 ночей Рамадана",
        "27th Night (Laylat al-Qadr)" to "Ночь Предопределения (27-я ночь)",
        "Eid al-Fitr" to "Ураза-байрам (Ид аль-Фитр)",
        "Day of Arafah" to "День Арафа",
        "Eid al-Adha" to "Курбан-байрам (Ид аль-Адха)",
        // Progressive Hifz, Videos, Biometric Lock, Security Audit & Offline Pack Manager
        "By Page (1–604)" to "По страницам (1–604)",
        "By Surah (1–114)" to "По сурам (1–114)",
        "Write-As-Recite" to "Письмо по голосу",
        "NOOR Islamic Videos" to "Исламские видео NOOR",
        "Islamic Cartoons" to "Исламские мультфильмы",
        "Biometric & Device Lock" to "Биометрия и блокировка",
        "Require Fingerprint / Biometric Lock for Notes" to "Блокировать заметки отпечатком / биометрией",
        "Require Biometric Unlock for Super Admin" to "Биометрическая защита Супер-Админа",
        "Unlock with Biometrics" to "Разблокировать биометрией",
        "Locked for Privacy" to "Заблокировано для защиты",
        "Verify your identity using fingerprint, face, or device PIN to access this protected section." to "Подтвердите личность отпечатком пальца, лицом или PIN-кодом устройства для доступа к этому разделу.",
        "Firebase App Check" to "Firebase App Check",
        "Run Integrity & Room Encryption Audit" to "Проверить шифрование и целостность БД",
        "Complete Offline Readiness Manager" to "Менеджер полной офлайн-готовности",
        "Download Full Offline Pack" to "Скачать полный офлайн-пакет",
        "Import Local Mushaf ZIP Pack" to "Импортировать локальный ZIP Мусхафа",
        "Stop Download" to "Остановить загрузку"
    )
}
