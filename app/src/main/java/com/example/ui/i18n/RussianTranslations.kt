package com.example.ui.i18n

/**
 * Comprehensive Russian (Русский) localization dictionary and
 * dynamic pattern translator for NOOR Islamic Companion.
 */
object RussianTranslations {

    fun translate(en: String): String {
        if (en.isBlank()) return en
        EXACT[en]?.let { return it }

        // Dynamic pattern translations
        if (en.startsWith("Settings (")) {
            return en.replaceFirst("Settings", "Настройки")
        }
        if (en.startsWith("Page ") && en.endsWith(" / 604")) {
            val page = en.removePrefix("Page ").removeSuffix(" / 604")
            return "Страница $page / 604"
        }
        if (en.startsWith("Page ")) {
            val rest = en.removePrefix("Page ")
            return "Страница $rest"
        }
        if (en.startsWith("Juz ")) {
            val rest = en.removePrefix("Juz ")
            return "Джуз $rest"
        }
        if (en.startsWith("Surah ")) {
            return en.replaceFirst("Surah ", "Сура ")
        }
        if (en.startsWith("Ayah ")) {
            return en.replaceFirst("Ayah ", "Аят ")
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
            val prayer = en.removeSuffix(" Prayer Alert")
            return "Напоминание о намазе $prayer"
        }
        if (en.startsWith("Round ")) {
            return "Круг ${en.removePrefix("Round ")}"
        }
        if (en.startsWith("Repeat ") && en.endsWith("x")) {
            val num = en.removePrefix("Repeat ").removeSuffix("x")
            return "Повтор ${num}x"
        }
        if (en.startsWith("Found ") && en.endsWith(" verses")) {
            val num = en.removePrefix("Found ").removeSuffix(" verses")
            return "Найдено аятов: $num"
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
        if (en.startsWith("Status: Completed by ")) {
            return "Статус: Завершил(а) ${en.removePrefix("Status: Completed by ")} ✓"
        }
        if (en.startsWith("Status: Claimed by ")) {
            return "Статус: Взял(а) ${en.removePrefix("Status: Claimed by ")}"
        }
        if (en.startsWith("Invite Code: ")) {
            return "Код приглашения: ${en.removePrefix("Invite Code: ")}"
        }
        if (en.startsWith("Next: ")) {
            return "Далее: ${en.removePrefix("Next: ")}"
        }
        if (en.endsWith(" · Buffering...")) {
            return "${en.removeSuffix(" · Buffering...")} · Загрузка..."
        }
        if (en.endsWith(" Days")) {
            return "${en.removeSuffix(" Days")} дн."
        }
        if (en.endsWith(" min")) {
            return "${en.removeSuffix(" min")} мин"
        }
        if (en.endsWith(" Ayahs")) {
            return "${en.removeSuffix(" Ayahs")} аятов"
        }
        if (en.endsWith(" Verses")) {
            return "${en.removeSuffix(" Verses")} аятов"
        }
        if (en.endsWith(" Hadiths")) {
            return "${en.removeSuffix(" Hadiths")} хадисов"
        }
        if (en.endsWith(" Participants")) {
            return "${en.removeSuffix(" Participants")} участн."
        }

        return en
    }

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

        // ==================== HOME SCREEN & DASHBOARD ====================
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

        // ==================== NEW V4.2.24 SUPER FEATURES ====================
        // 1. Shared Family Khatm Room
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
        "Status: Open to claim" to "Статус: Свободен для выбора",
        "Open Juz in Mushaf" to "Открыть Джуз в Мусхафе",
        "Claim" to "Взять себе",
        "Mark Done ✓" to "Прочитано ✓",
        "Release" to "Освободить",
        "Delete Khatm Room?" to "Удалить комнату Хатма?",
        "This will permanently delete the room for all participants." to "Комната будет навсегда удалена для всех участников.",
        "Claimed" to "Занят",
        "Done ✓" to "Завершено ✓",
        "30 Juz Progress" to "Прогресс по 30 джузам",
        "Leave Room" to "Выйти из комнаты",

        // 2. Spiritual Wrapped Report
        "Spiritual Wrapped Report" to "Духовный отчёт поклонений",
        "Worship Wrapped" to "Итоги поклонений",
        "Weekly & Monthly Shareable Worship Summary Card (1080×1350 PNG)" to "Еженедельная и ежемесячная карточка итогов поклонений (PNG)",
        "Your personal Islamic worship summary ready to share" to "Ваш личный отчёт намазов, чтения Корана и зикров в красивой открытке",
        "Weekly (7 Days)" to "За неделю (7 дн.)",
        "Monthly (30 Days)" to "За месяц (30 дн.)",
        "Share Card PNG" to "Поделиться PNG",
        "Save HD" to "Сохранить HD",
        "Prayers Logged" to "Совершено намазов",
        "Quran Verses" to "Прочитано аятов",
        "Tasbih Count" to "Количество тасбихов",
        "Adhkar Completed" to "Выполнено азкаров",
        "Hadiths Memorized" to "Выучено хадисов",
        "Active Streak" to "Серия дней",
        "Choose Card Theme" to "Выберите тему карточки",

        // 3. Lock-Screen, Always-On & Widget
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
        "Shows today's Ayah/Hadith silently on lock screen without sound or vibration" to "Показывает аят и хадис дня на экране блокировки без звука и вибрации",
        "Silent Lock-Screen Ayah Banner enabled ✓" to "Тихий баннер аята на экране блокировки включён ✓",
        "Lock-Screen Ayah banner enabled ✓" to "Баннер аята на экране блокировки включён ✓",
        "Lock-Screen Ayah banner disabled" to "Баннер аята на экране блокировки выключен",
        "Please enable notifications for NOOR" to "Включите уведомления для приложения NOOR",
        "Notification permission is required for Lock-Screen banner" to "Для баннера экрана блокировки требуется разрешение на уведомления",
        "Home Screen Daily Ayah + Tasbih Widget" to "Виджет «Аят дня + Быстрый Тасбих» на главный экран",
        "Add Widget to Home Screen" to "Добавить виджет на главный экран",
        "Brightness" to "Яркость",
        "Tap × or Back to Exit" to "Нажмите × или Назад для выхода",

        // ==================== SETTINGS SCREEN ====================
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
        "Language (اللغة)" to "Язык (Русский / العربية / English / O'zbekcha)",
        "Language / Til" to "Язык (Русский / العربية / English / O'zbekcha)",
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
        "Account & Display Name" to "Аккаунт и имя",
        "Account Profile Photo" to "Фото профиля",
        "Change Profile Photo" to "Изменить фото профиля",
        "Change Name" to "Изменить имя",
        "Change Display Name" to "Изменить отображаемое имя",
        "New Name" to "Новое имя",
        "Restore Original Google Photo" to "Восстановить исходное фото Google",
        "Save Changes" to "Сохранить изменения",

        // ==================== QURAN, MUSHAF & AUDIO ====================
        "Surah" to "Сура",
        "Surahs" to "Суры",
        "Juz" to "Джуз",
        "Ayah" to "Аят",
        "Bookmarks" to "Закладки",
        "Choose Surah" to "Выбрать суру",
        "Choose Reciter" to "Выбрать чтеца",
        "Reciter" to "Чтец",
        "Reciters" to "Чтецы",
        "Prev" to "Назад",
        "Next" to "Далее",
        "← Previous" to "← Предыдущий",
        "Next →" to "Следующий →",
        "Full-Screen Mode" to "Полноэкранный режим",
        "Exit Full-Screen" to "Выйти из полного экрана",
        "Highlight Settings" to "Настройки выделения",
        "Tap an Ayah for actions · Tap empty space for full screen" to "Нажмите на аят для действий · Нажмите пустое место для полного экрана",
        "Read Here" to "Читать отсюда",
        "Listen" to "Слушать",
        "Memorize" to "Заучивание",
        "Tafsir" to "Тафсир",
        "Tafsir Al-Muyassar" to "Тафсир аль-Муяссар",
        "Verified Asbab al-Nuzul" to "Достоверные причины ниспослания",
        "I'rab" to "И'раб",
        "Sarf" to "Сарф",
        "Repeat Range" to "Повтор диапазона",
        "Saved" to "Сохранено",
        "Favorite" to "Избранное",
        "Favorites" to "Избранное",
        "Recent" to "Недавние",
        "Playlists" to "Плейлисты",
        "Duas" to "Дуа",
        "Add Hifz" to "В план Хифза",
        "Copy" to "Копировать",
        "Share" to "Поделиться",
        "Close menu" to "Закрыть меню",
        "Tap outside the Ayah to dismiss" to "Нажмите вне аята, чтобы закрыть",
        "Positioned below Ayah to keep text clear" to "Расположено под аятом, чтобы не закрывать текст",
        "Ayah copied to clipboard" to "Аят скопирован в буфер обмена",
        "Share Ayah" to "Поделиться аятом",
        "Jump in Madinah Mushaf" to "Перейти в Мединском мусхафе",
        "Page Number (1 - 604)" to "Номер страницы (1 - 604)",
        "Or Juz Number (1 - 30)" to "Или номер Джуза (1 - 30)",
        "Go to Juz" to "Перейти к Джузу",
        "Go to Page" to "Перейти к странице",
        "Retry" to "Повторить",
        "Uthmani Text" to "Усманский текст",
        "Download Coordinates" to "Скачать координаты",
        "Download All 604 Pages" to "Скачать все 604 страницы",
        "Import Local ZIP Pack (Offline)" to "Импортировать локальный ZIP (офлайн)",
        "Clear Cached Pages" to "Очистить кэш страниц",
        "Offline Madinah Mushaf Manager (604 Pages)" to "Менеджер офлайн-мусхафа (604 стр.)",
        "Exact glyph coordinates DB activated" to "База точных координат аятов активирована",
        "Invalid glyph coordinates file" to "Неверный файл координат аятов",
        "Collapse top controls" to "Свернуть верхнюю панель",
        "Auto" to "Авто",
        "Sepia" to "Сепия",
        "Night" to "Ночной",
        "Scroll" to "Прокрутка",
        "Stop Mic" to "Стоп микр.",
        "Mic Follow" to "Следить голосом",
        "Auto-Scrolling" to "Автопрокрутка активна",
        "Auto-Scroll Paused" to "Автопрокрутка на паузе",
        "Auto-Scroll" to "Автопрокрутка",
        "Speed:" to "Скорость:",
        "Quality:" to "Качество:",
        "Live Sync" to "Синхронизация",
        "Listen & Follow Active..." to "Прослушивание и слежение активно...",
        "Allow & Start" to "Разрешить и начать",
        "Yasser Al-Dosari" to "Ясир ад-Досари",
        "YASSER AL-DOSARI — QURAN RECITATIONS" to "ЯСИР АД-ДОСАРИ — ЧТЕНИЕ КОРАНА",
        "Open in Mushaf" to "Открыть в Мусхафе",
        "Stop Recitation" to "Остановить чтение",
        "Listen to Ayah (Alafasy)" to "Слушать аят (Алафаси)",
        "Tafsir & Audio" to "Тафсир и Аудио",

        // ==================== MEMORIZATION & STT ====================
        "Quran Memorization" to "Заучивание Корана (Хифз)",
        "Calm space for memorization, recitation & review" to "Спокойное пространство для заучивания, чтения и повторения",
        "Recite" to "Чтение",
        "Test" to "Проверка",
        "Progress" to "Прогресс",
        "More Tools" to "Ещё инструменты",
        "Stop" to "Стоп",
        "Record" to "Запись",
        "Pause" to "Пауза",
        "Resume" to "Продолжить",
        "Check" to "Проверить",
        "Evaluate" to "Оценить",
        "Clear" to "Очистить",
        "Recognized" to "Распознано",
        "Play Recording" to "Прослушать запись",
        "Play My Recording" to "Прослушать мою запись",
        "Pause Recording" to "Пауза записи",
        "Delete Recording" to "Удалить запись",
        "Record Voice" to "Записать голос",
        "Stop & Save" to "Стоп и сохранить",
        "Start Reciting" to "Начать чтение",
        "Stop & Evaluate" to "Стоп и оценить",
        "Voice Input" to "Голосовой ввод",
        "Range:" to "Диапазон:",
        "Reveal" to "Показать",
        "Hide to Test" to "Скрыть для теста",
        "Word-by-Word Check" to "Проверка по словам",
        "Type or edit recited text" to "Введите или отредактируйте прочитанный текст",
        "1. Voice Recorder (Real M4A)" to "1. Диктофон (M4A)",
        "2. Arabic Speech-to-Text & Memorization Check" to "2. Распознавание арабской речи и проверка Хифза",
        "Your recognized Arabic recitation text will appear here live..." to "Здесь в реальном времени появится распознанный арабский текст...",
        "Excellent" to "Отлично",
        "Good — Minor Review" to "Хорошо — нужно немного повторить",
        "Needs Revision" to "Требуется повторение",
        "Recognition Unclear — Retry or Teacher Review" to "Речь нечёткая — повторите или проверьте с учителем",
        "Microphone permission is required for speech recognition." to "Для распознавания речи требуется доступ к микрофону.",
        "Microphone permission denied." to "Доступ к микрофону отклонён.",
        "Microphone permission is required before recording." to "Для записи голоса требуется доступ к микрофону.",
        "By Page (1–604)" to "По страницам (1–604)",
        "By Surah (1–114)" to "По сурам (1–114)",
        "Write-As-Recite" to "Писать при чтении",
        "Ayah by Ayah" to "Аят за аятом",
        "Mistake Alert Sound" to "Звук при ошибке",
        "Reset Page" to "Сбросить страницу",

        // ==================== TASBIH & ADHKAR ====================
        "Realistic 3D Misbaha" to "Реалистичные 3D чётки",
        "20 Luxury Bead Colors" to "20 материалов и цветов бусин",
        "Step Back" to "Назад",
        "Step Back (-1)" to "Назад (-1)",
        "Back (-1)" to "Назад (-1)",
        "Count (+1)" to "Счёт (+1)",
        "Custom" to "Свой",
        "Add Dhikr" to "Добавить зикр",
        "Add Custom Dhikr" to "Добавить свой зикр",
        "Dhikr Text" to "Текст зикра",
        "Label (Optional)" to "Перевод или название",
        "Default Target" to "Цель по умолчанию",
        "Set Custom Target" to "Установить свою цель",
        "Quick & Custom Dhikr" to "Быстрые и свои зикры",
        "Recent Sessions" to "Недавние сессии",
        "Start Dhikr" to "Выбрать зикр",
        "Tap anywhere to begin (swipe left-right to decrease)" to "Нажмите в любом месте (свайп влево-вправо уменьшит счёт)",

        // ==================== REMINDERS, ADHAN, PRAYERS, QIBLA ====================
        "Morning, Evening & Tahajjud Reminders" to "Утренние, вечерние и Тахаджуд напоминания",
        "Morning Prayer & Adhkar" to "Фаджр и утренние азкары",
        "Evening Adhkar Reminder" to "Вечерние азкары",
        "Tahajjud & Qiyam Al-Layl" to "Тахаджуд и ночная молитва",
        "Wake up in the blessed last third of the night" to "Просыпайтесь в благословенную последнюю треть ночи",
        "Daily morning prayer & fortress adhkar alert" to "Ежедневное напоминание о Фаджре и утренних азкарах",
        "Daily evening remembrance & tranquility alert" to "Ежедневное напоминание о вечерних азкарах",
        "Reminder Time" to "Время напоминания",
        "Custom Sound" to "Свой звук",
        "Choose Reminder Sound" to "Выбрать звук напоминания",
        "Import Audio from Device" to "Импортировать аудио с устройства",
        "Preview" to "Прослушать",
        "Test Alert" to "Тест",
        "Stop Sound" to "Остановить звук",
        "Set Reminder Time" to "Установить время",
        "Hour" to "Час",
        "Minute" to "Минута",
        "Quick Presets" to "Быстрые пресеты",
        "Tahajjud Alerts" to "Тахаджуд",
        "Calculation Method" to "Метод расчёта",
        "Asr Madhhab" to "Мазхаб для Асра",
        "Shafi'i / Standard" to "Шафиитский / Стандарт",
        "Hanafi" to "Ханафитский",
        "Location" to "Местоположение",
        "Detect GPS Location" to "Определить по GPS",
        "Select City" to "Выбрать город",
        "Calibration" to "Калибровка",
        "Qibla Direction" to "Направление Киблы",
        "Distance to Kaaba" to "Расстояние до Каабы",
        "Facing Qibla" to "Вы направлены точно к Кибле ✓",

        // ==================== COMPETITIONS, QUIZ & CERTIFICATES ====================
        "NOOR Competitions" to "Конкурсы NOOR 🏆",
        "Scholarly Contests · Pass/Fail · Honor Roll" to "Сложные вопросы · Зачёт · Доска почёта",
        "Islamic Quiz" to "Исламская викторина",
        "Start Quiz" to "Начать викторину",
        "Next Question" to "Следующий вопрос",
        "Submit Answer" to "Ответить",
        "Score" to "Баллы",
        "Correct" to "Верно",
        "Wrong" to "Неверно",
        "Passed" to "Пройдено ✓",
        "Try Again" to "Попробовать снова",
        "Leaderboard" to "Таблица лидеров",
        "Honor Roll" to "Доска почёта",
        "Certificates" to "Сертификаты",
        "Official Certificates" to "Официальные сертификаты",
        "My Certificates" to "Мои сертификаты",
        "Share Certificate" to "Поделиться сертификатом",
        "Download Certificate" to "Скачать сертификат",
        "Verify Certificate" to "Проверить сертификат",
        "Hard Mode" to "Сложный уровень",
        "Sahih Bukhari & Muslim" to "Сахих аль-Бухари и Муслим",
        "Hadith Science" to "Наука хадиса",
        "Fiqh & Rulings" to "Фикх и шариатские нормы",
        "Quran & Tajweed" to "Коран и Таджвид",

        // ==================== ECOSYSTEM HUB & ALL 45+ MODULES ====================
        "NOOR Islamic Ecosystem" to "Исламская экосистема NOOR",
        "Complete Offline-First Islamic Platform — Zero Subscriptions" to "Полная офлайн-платформа для мусульман — бесплатно и без подписок",
        "100% Offline-Ready Ecosystem" to "100% готовая офлайн-экосистема",
        "Live Online Super-Features" to "Онлайн-функции в реальном времени",
        "Essential Daily Islamic Tools" to "Основные исламские инструменты",
        "Core Learning Systems" to "Основные системы обучения",
        "Quran Education, Worship & Family" to "Обучение Корану, поклонение и семья",
        "Islamic References & Local Admin" to "Исламские источники и управление",
        "NOOR Halaqat" to "Кружки NOOR",
        "Circles, Students, Teachers & Assessments" to "Кружки, ученики, учителя и оценки",
        "NOOR Hifz AI" to "Умный Хифз NOOR",
        "Live Mic Check, Hidden Tests & Schedules" to "Проверка голосом, скрытые тесты и расписание",
        "NOOR Local AI" to "Локальный помощник NOOR",
        "100% Offline Cited Islamic Q&A" to "100% офлайн ответы с исламскими источниками",
        "NOOR Library" to "Исламская библиотека NOOR",
        "Tafseer, Hadith, Fiqh, Seerah & Import" to "Тафсир, Хадисы, Фикх, Сира и импорт книг",
        "NOOR Tajweed" to "Таджвид NOOR",
        "Rules, Audio Ayahs & Quizzes" to "Правила, аудио-примеры и тесты",
        "Khatm & Fasting" to "Хатм и Пост",
        "Multiple Khatm Plans & Sunnah Fasting" to "Планы хатма Корана и посты по Сунне",
        "NOOR Notes" to "Заметки к Корану",
        "Personal Ayah Notes & Collections" to "Личные заметки к аятам и подборки",
        "NOOR Kids" to "NOOR для детей",
        "Short Surahs, Stories & Parent Controls" to "Короткие суры, истории и родительский контроль",
        "Videos" to "Видео",
        "NOOR Videos" to "NOOR Видео",
        "NOOR Islamic Videos" to "Исламские видео NOOR",
        "Quran Lessons, Tajweed & Islamic Cartoons" to "Уроки Корана, Таджвид и исламские мультфильмы",
        "Quran & Tajweed Lessons" to "Уроки Корана и Таджвида",
        "Islamic Cartoons" to "Исламские мультфильмы",
        "Prophets & Quran Stories" to "Истории пророков и Корана",
        "My Local Videos" to "Мои локальные видео",
        "Pick Local Video" to "Выбрать видео с устройства",
        "Watch" to "Смотреть",
        "Publish" to "Опубликовать",
        "Publish Video" to "Опубликовать видео",
        "Publish New Video" to "Новое видео",
        "Publish Video with Cover" to "Опубликовать видео с обложкой",
        "Edit Video Details" to "Редактировать видео",
        "Cover Photo" to "Обложка",
        "Pick Video" to "Выбрать видео",
        "Video Title" to "Название видео",
        "Description" to "Описание",
        "Channel / Speaker" to "Канал / Лектор",
        "Duration" to "Длительность",
        "Edit" to "Изменить",
        "Delete" to "Удалить",
        "Delete Video" to "Удалить видео",
        "Delete Published Video" to "Удалить опубликованное видео",
        "NOOR Hadith" to "Хадисы NOOR",
        "Verified Hadith & Explanations" to "Достоверные хадисы и разъяснения",
        "NOOR Tafseer" to "Тафсир NOOR",
        "Concise Tafseer & Asbab al-Nuzul" to "Краткий тафсир и причины ниспослания",
        "NOOR Duaa" to "Дуа NOOR",
        "Authentic Quranic & Prophetic Duas" to "Достоверные дуа из Корана и Сунны",
        "NOOR Radio" to "Радио Корана NOOR",
        "Live Quran & Tafseer Radio Streams" to "Прямые эфиры Корана и Тафсира",
        "Offline Super Admin" to "Локальный Супер-Админ",
        "Local RBAC Admin, KB & JSON Backup" to "Локальное управление, база знаний и JSON-бэкап",
        "Zakat Calculator" to "Калькулятор Закята",
        "Wealth, Gold, Silver, Business & Zakat al-Fitr" to "Имущество, золото, серебро, бизнес и Закят аль-Фитр",
        "99 Names of Allah" to "99 имён Аллаха",
        "All 99 Beautiful Names with Meanings & Search" to "Все 99 прекрасных имён со смыслом и поиском",
        "Wudu, Umrah & Ruqyah" to "Вуду, Умра и Рукья",
        "Step-by-Step Wudu, Umrah Rituals & Ruqyah" to "Пошаговое омовение, обряды Умры и Рукья",
        "Zakat" to "Закят",
        "99 Names" to "99 имён",
        "Guides" to "Гиды",
        "Missed Prayers (Qada)" to "Пропущенные намазы (Каза)",
        "Track & Complete Missed Prayers Daily" to "Учёт и восполнение пропущенных намазов",
        "Inheritance (Mirath)" to "Наследство (Мирас)",
        "Shariah Estate Shares, Awl, Radd & Blocking" to "Доли по Шариату, Авль, Радд и Хиджаб",
        "Islamic Card Designer" to "Конструктор открыток",
        "Create & Share Luxury Ayah & Dua Cards" to "Создавайте и делитесь открытками с аятами и дуа",
        "Qada" to "Каза",
        "Mirath" to "Мирас",
        "Cards" to "Открытки",
        "Live Makkah & Madinah" to "Мекка и Медина — прямой эфир",
        "24/7 Live Kaaba & Nabawi Streams + Weather" to "Трансляция Каабы и Мечети Пророка 24/7 + погода",
        "Global Quran & Tafsir" to "Поиск по Корану и Тафсир",
        "Global Quran & Multi-Tafsir" to "Глобальный поиск по Корану и Тафсиры",
        "Search All 6,236 Ayahs + Multi-Tafsir & Audio" to "Поиск по всем 6236 аятам + Тафсиры и аудио",
        "Live Hadith Encyclopedia" to "Энциклопедия Хадисов",
        "Bukhari, Muslim & Hadith Hifz" to "Бухари, Муслим и заучивание хадисов",
        "Full Sahihain + Gentle Hadith Memorization & Motivation" to "Полные Сахихайн + удобное заучивание хадисов",
        "Verified Hadiths with Grading, Notes (AR/EN/UZ)" to "Достоверные хадисы, степень и комментарии",
        "Haramain" to "Харамейн",
        "Quran Search" to "Поиск Корана",
        "Live Hadith" to "Хадисы",
        "Bukhari & Hifz" to "Бухари и Хадисы",
        "Quran I'rab & Sarf" to "И'раб и Сарф Корана",
        "Word-by-Word Grammatical I'rab & Morphology" to "Пословный грамматический разбор И'раб и Сарф",
        "I'rab & Sarf" to "И'раб и Сарф",
        "Crescent Observatory" to "Наблюдение Луны и затмений",
        "Live 3D Moon, 28 Lunar Mansions & Sighting" to "3D Луна в реальном времени, 28 стоянок и видимость",
        "Crescent Lab" to "Луна и хиляль",
        "Global Adhan & Qira'at" to "Азан мира и редкие Кирааты",
        "12 Islamic Cities Live Adhan + Rare Qira'at Vault" to "Время 12 столиц ислама + Варш, Калун и Муджаввад",
        "Ummah Pulse" to "Пульс Уммы",
        "Quran Mutashabihat Lab" to "Муташабихат Корана",
        "Word-Level Verse Diffs, Hifz Rules & Live Scanner" to "Отличия похожих аятов, правила Хифза и сканер",
        "Mutashabihat" to "Муташабихат",
        "Seerah Atlas & Shama'il" to "Атлас Сиры и Шамаиль",
        "Interactive Hijrah GPS Map, Seerah & Sunnah Revival" to "Интерактивная GPS-карта Хиджры, Сира и Сунна",
        "Seerah Atlas" to "Атлас Сиры",
        "Quran Root & Qira'at Universe" to "Корни Корана и 10 Кираатов",
        "Living Root Galaxy (6,236 Ayahs) + 10 Qira'at + Sanad" to "Галактика корней (6236 аятов) + 10 Кираатов + Санад",
        "Root Galaxy" to "Галактика корней",
        "3D Earth & Qibla Globe" to "3D Земля и Кибла",
        "Real 3D Satellite Earth & Qibla" to "3D Спутниковая Земля и Кибла",
        "Real Blue Satellite 3D Earth, Deep Street Zoom & Golden Qibla Arc" to "3D спутниковая Земля, зум до улиц и золотая дуга Киблы",
        "Interactive 3D Earth, Live Day/Night & Geodesic Qibla Arc" to "Интерактивная 3D Земля, день/ночь и дуга Киблы",
        "3D Globe" to "3D Глобус",
        "Quranic Soul Remedy" to "Исцеление сердца Кораном",
        "Emotional Quranic Prescriptions, Live Audio & Dhikr Halo" to "Аяты для душевного покоя, живое чтение и дыхание с зикром",
        "Soul Remedy" to "Исцеление сердца",
        "Cosmic Signs & 25 Prophets" to "Знамения и 25 Пророков",
        "Cosmic Signs, Parables & Complete 25 Prophets Atlas" to "Научные знамения, притчи и атлас 25 пророков",
        "25 Prophets" to "25 Пророков",
        "Golden Calligraphy Studio" to "Студия каллиграфии",
        "Touch Noor Sparks, 5 Gold-Leaf Themes, Live Audio & HD Art" to "Искры света, 5 золотых тем, живое чтение и сохранение HD",
        "Calligraphy" to "Каллиграфия",
        "Islamic Acoustic Sanctuary" to "Звуки спокойствия",
        "4-Layer Live Rain/Breeze/Stream Mixer + Sakinah Quran & Timer" to "Микшер дождя, ветра и воды + чтение Корана и таймер сна",
        "Sanctuary" to "Спокойствие",
        "Golden Islamic Astrolabe" to "Исламская астролябия",
        "Interactive Brass Astrolabe & 15 Historic Arabic Stars Live" to "Интерактивная астролябия и карта 15 арабских звёзд",
        "Astrolabe" to "Астролябия",
        "Yasser Al-Dosari · Iraqi Maqam" to "Ясир ад-Досари · Иракский макам",
        "10 Viral YouTube & Haramain Iraqi-Maqam Recitations + Live Studio" to "10 знаменитых трогательных чтений из Мекки и YouTube",
        "Quranic Waqf, Ibtida & Breath Lab" to "Лаборатория Вакфа и дыхания",
        "7 Mushaf Waqf Signs, Husary Audio, Breath-Span Trainer & Quiz" to "7 знаков остановки, аудио Хусари, тренажёр дыхания и тест",
        "Moon Phase & Eclipse Observatory" to "Фазы Луны и затмения",
        "Real-Time 3D-Shaded Moon, 30-Day Scrubber & Verified 2026–2028 Eclipses" to "3D Луна в реальном времени, календарь 30 дней и затмения 2026–2028",
        "Live Prophetic Sundial & Shadow Lab" to "Солнечные часы Сунны и тень",
        "Real Solar Altitude, Live Gnomon Shadow, Compass Align & Kaaba Zenith" to "Высота солнца, длина тени, компас и зенит над Каабой",
        "Golden Sanad Tree & 10 Qira'at" to "Древо Санада и 10 Кираатов",
        "Unbroken Chain to Prophet ﷺ · 10 Imams, 20 Rawis & Live Audio" to "Непрерывная цепочка к Пророку ﷺ · 10 имамов и 20 передатчиков",
        "Last Third of Night & Sacred Meeqat" to "Последняя треть ночи и Микат",
        "Live 24h Astronomical Dial for Tahajjud, Duha, Zawal & Friday Hour" to "Астрономические часы для Тахаджуда, Духа, Заваля и часа пятницы",
        "SM-2 Spaced Repetition Hifz" to "Интервальное повторение (SM-2)",
        "Scientific SM-2 Memory Engine + Custom Cards & Live Ayah Audio" to "Научный алгоритм памяти SM-2 + карточки и аудио аятов",
        "Live Mic Tajweed & Madd" to "Анализ Мадда и Таджвида по микрофону",
        "Real Hardware Mic DSP for Madd Harakaat, Live Spectrum & Breath" to "Анализ длительности мадда, живой спектр и дыхание по микрофону",
        "7 Quranic Maqamat Academy" to "Академия 7 макамов Корана",
        "Real Microtonal Scale Synth (Quarter-Tone), Live Recitations & Quiz" to "Синтезатор четвертитонов, живое чтение и тест слуха",
        "Real Anatomy Makharij Lab" to "Анатомия Махраджа (28 букв)",
        "Real Anatomical Vocal Tract Photo (28 Letters), Color Tajweed & Quiz" to "Анатомическая схема речевого аппарата, цветной таджвид и тест",
        "Heart Noor Muhasabah Radar" to "Самоотчёт сердца (Мухасаба)",
        "6-Axis Golden Spiritual Radar, 7-Day Trend & Quranic Remedy" to "6-осевой духовный радар, динамика за 7 дней и рецепт из Корана",
        "Authentic Asbab al-Nuzul" to "Достоверные причины ниспослания",
        "Verified Revelation Occasions from Bukhari & Muslim + Mushaf" to "Истории ниспослания аятов из Бухари и Муслима + Мусхаф",
        "Makharij Lab" to "Махрадж",
        "Voice Madd" to "Анализ Мадда",
        "7 Maqamat" to "7 Макамов",
        "Sanad Tree" to "Древо Санада",
        "Last Third" to "Треть ночи",
        "Hifz SM-2" to "SM-2 Хифз",
        "Dosari Iraqi" to "Досари (Ирак)",
        "Sundial" to "Солн. часы",
        "Heart Radar" to "Мухасаба",
        "Asbab Nuzul" to "Асбаб Нузуль",
        "Waqf Lab" to "Наука Вакфа",
        "Moon & Eclipse" to "Луна и затмения"
    )
}
