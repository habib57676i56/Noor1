package com.example

import com.example.domain.calendar.HijriCalendarEngine
import com.example.domain.certificates.CertificateCategory
import com.example.domain.certificates.CertificateTheme
import com.example.domain.certificates.NoorCertificateRenderer
import com.example.domain.model.AppLanguage
import com.example.notifications.SunnahReminderConfig
import com.example.notifications.SunnahRemindersManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NoorLaunchGrowthFeaturesTest {

    @Test
    fun sunnahReminderConfig_countsAndAllEnabledFlag_areAccurate() {
        val none = SunnahReminderConfig()
        assertEquals(0, none.activeCount)
        assertFalse(none.allEnabled)

        val partial = none.copy(kahfFridayEnabled = true, witrPrayerEnabled = true)
        assertEquals(2, partial.activeCount)
        assertFalse(partial.allEnabled)

        val all = SunnahReminderConfig(
            kahfFridayEnabled = true,
            monThuFastingEnabled = true,
            whiteDaysFastingEnabled = true,
            duhaPrayerEnabled = true,
            witrPrayerEnabled = true,
            salawatDailyEnabled = true
        )
        assertEquals(6, all.activeCount)
        assertTrue(all.allEnabled)
    }

    @Test
    fun computeNextWeekdayTriggerMillis_alwaysTargetsRequestedDayInFuture() {
        val utc = TimeZone.getTimeZone("UTC")
        // Thursday, 2026-06-11 10:00 UTC
        val thursdayMorning = Calendar.getInstance(utc).apply {
            set(2026, Calendar.JUNE, 11, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val fridayTrigger = SunnahRemindersManager.computeNextWeekdayTriggerMillis(
            targetDaysOfWeek = setOf(Calendar.FRIDAY),
            hour = 9,
            minute = 0,
            nowMillis = thursdayMorning,
            timeZone = utc
        )
        assertTrue(fridayTrigger > thursdayMorning)
        val fridayCal = Calendar.getInstance(utc).apply { timeInMillis = fridayTrigger }
        assertEquals(Calendar.FRIDAY, fridayCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(9, fridayCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, fridayCal.get(Calendar.MINUTE))

        // Mon/Thu eve targets Sunday or Wednesday -> from Thursday morning, next should be Sunday
        val monThuEveTrigger = SunnahRemindersManager.computeNextWeekdayTriggerMillis(
            targetDaysOfWeek = setOf(Calendar.SUNDAY, Calendar.WEDNESDAY),
            hour = 20,
            minute = 30,
            nowMillis = thursdayMorning,
            timeZone = utc
        )
        val eveCal = Calendar.getInstance(utc).apply { timeInMillis = monThuEveTrigger }
        assertEquals(Calendar.SUNDAY, eveCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(20, eveCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, eveCal.get(Calendar.MINUTE))
    }

    @Test
    fun computeNextWhiteDaysEveTriggerMillis_targetsHijri12To14AndSkipsRamadan() {
        val utc = TimeZone.getTimeZone("UTC")
        // Start of Shawwal / mid-year non-Ramadan date: 2026-06-01
        val juneStart = Calendar.getInstance(utc).apply {
            set(2026, Calendar.JUNE, 1, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val trigger = SunnahRemindersManager.computeNextWhiteDaysEveTriggerMillis(
            hour = 20,
            minute = 0,
            hijriAdjustmentDays = 0,
            nowMillis = juneStart,
            timeZone = utc
        )
        assertTrue(trigger > juneStart)
        val cal = Calendar.getInstance(utc).apply { timeInMillis = trigger }
        val hijri = HijriCalendarEngine.gregorianToHijri(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            dayAdjustment = 0
        )
        assertNotEquals("White Days reminder should skip Ramadan", 9, hijri.month)
        assertTrue("Expected Hijri eve day 12..14, got ${hijri.day}", hijri.day in 12..14)
    }

    @Test
    fun sunnahRemindersCopy_hasNonBlankArabicAndEnglishForAllSixKeys() {
        val keys = listOf("kahf", "mon_thu", "white_days", "duha", "witr", "salawat")
        for (key in keys) {
            val (arTitle, arBody) = SunnahRemindersManager.copyFor(key, AppLanguage.ARABIC)
            val (enTitle, enBody) = SunnahRemindersManager.copyFor(key, AppLanguage.ENGLISH)
            assertTrue("Arabic title blank for $key", arTitle.isNotBlank())
            assertTrue("Arabic body blank for $key", arBody.isNotBlank())
            assertTrue("English title blank for $key", enTitle.isNotBlank())
            assertTrue("English body blank for $key", enBody.isNotBlank())
        }
    }

    @Test
    fun certificatesMetadata_andSerialCode_areCompleteAndWellFormed() {
        assertEquals(4, CertificateTheme.entries.size)
        assertEquals(5, CertificateCategory.entries.size)

        val serial = NoorCertificateRenderer.generateSerialCode(1_750_000_000_000L)
        assertTrue(serial.startsWith("NOOR-"))
        assertEquals(11, serial.length) // "NOOR-" + 6 digits

        for (cat in CertificateCategory.entries) {
            assertTrue(cat.badgeAr.isNotBlank())
            assertTrue(cat.badgeEn.isNotBlank())
            assertTrue(cat.defaultTitleAr.isNotBlank())
            assertTrue(cat.defaultTitleEn.isNotBlank())
        }
    }

    @Test
    fun officialWinnerCertificateSpec_hasDeterministicSerialMatchingAdminAndWinnerVault() {
        val entry = com.example.data.cloud.CompetitionEntryDoc(
            id = "entry_sahihain_winner_01",
            contestantName = "أحمد الخطيب",
            city = "دمشق",
            competitionTitleAr = "بطولة صحيح البخاري ومسلم الكبرى",
            scorePercent = 96,
            correctCount = 24,
            totalQuestions = 25,
            resultStatus = "PASSED",
            adminAwardStatus = "WINNER",
            awardRank = 1,
            awardRewardText = "جائزة المركز الأول الذهبية"
        )
        val serial1 = NoorCertificateRenderer.generateEntrySerialCode(entry.id)
        val serial2 = NoorCertificateRenderer.generateEntrySerialCode(entry.id)
        assertEquals(serial1, serial2)
        assertTrue(serial1.startsWith("NOOR-"))

        val spec = com.example.ui.screens.buildOfficialWinnerSpec(
            entry = entry,
            theme = CertificateTheme.EMERALD_ROYAL,
            channelUrl = "https://t.me/Noor_ui",
            isArabic = true
        )
        assertEquals("أحمد الخطيب", spec.recipientName)
        assertEquals(serial1, spec.serialCode)
        assertTrue(spec.scoreBadge.contains("96%"))
        assertTrue(spec.detailLine.contains("جائزة المركز الأول الذهبية"))
    }

    @Test
    fun dailyNoorCalligraphyCatalog_has18VerifiedNonBlankItems_andSafeIndexWrapping() {
        val items = com.example.data.local.catalog.DailyNoorCalligraphyCatalog.items
        assertEquals(18, items.size)
        for (item in items) {
            assertTrue("Blank id", item.id.isNotBlank())
            assertTrue("Blank arabicText for ${item.id}", item.arabicText.isNotBlank())
            assertTrue("Blank englishText for ${item.id}", item.englishText.isNotBlank())
            assertTrue("Blank sourceAr for ${item.id}", item.sourceAr.isNotBlank())
            assertTrue("Blank sourceEn for ${item.id}", item.sourceEn.isNotBlank())
        }
        assertEquals(items.first(), com.example.data.local.catalog.DailyNoorCalligraphyCatalog.byIndex(0))
        assertEquals(items.first(), com.example.data.local.catalog.DailyNoorCalligraphyCatalog.byIndex(18))
        assertEquals(items.last(), com.example.data.local.catalog.DailyNoorCalligraphyCatalog.byIndex(-1))
        assertEquals(items.first(), com.example.data.local.catalog.DailyNoorCalligraphyCatalog.wisdomForDay(1))
    }

    @Test
    fun sharedKhatmRoomDoc_progressAndInviteCodeHelpers_areAccurate() {
        val normalized = com.example.data.cloud.SharedKhatmRoomDoc.normalizeInviteCode("  nr-48 29! ")
        assertEquals("NR4829", normalized)

        val generated = com.example.data.cloud.SharedKhatmRoomDoc.generateInviteCode()
        assertEquals(6, generated.length)
        assertTrue(generated.startsWith("NR"))

        val room = com.example.data.cloud.SharedKhatmRoomDoc(
            id = "NR4829",
            inviteCode = "NR4829",
            titleAr = "ختمة العائلة",
            creatorUid = "uid_creator",
            juzStatus = mapOf(
                "1" to "COMPLETED",
                "2" to "COMPLETED",
                "3" to "COMPLETED",
                "4" to "CLAIMED",
                "5" to "CLAIMED"
            ),
            juzHolderUid = mapOf(
                "1" to "uid_creator",
                "2" to "uid_member_a",
                "3" to "uid_member_b",
                "4" to "uid_member_a",
                "5" to "uid_member_c"
            )
        )
        assertEquals(3, room.completedJuzCount)
        assertEquals(2, room.claimedJuzCount)
        assertEquals(10, room.progressPercent) // 3/30 = 10%
        assertEquals(4, room.participantCount) // creator + a + b + c
    }

    @Test
    fun uzbekAndRussianLocalization_coversCoreUiCalendarAndDailyWisdomCatalog() {
        val uz = com.example.domain.model.AppLanguage.UZBEK
        val ru = com.example.domain.model.AppLanguage.RUSSIAN

        // Core & new features L10n.pick translations must not fall back to English
        assertEquals("Oilaviy jamoaviy Xatm xonasi", com.example.ui.i18n.L10n.pick(uz, "غرفة الختمة الجماعية", "Shared Family Khatm Room"))
        assertEquals("Семейная комната Хатма Корана", com.example.ui.i18n.L10n.pick(ru, "غرفة الختمة الجماعية", "Shared Family Khatm Room"))
        assertEquals("Haftalik va oylik ibodat hisoboti", com.example.ui.i18n.L10n.pick(uz, "التقرير الإيماني", "Spiritual Wrapped Report"))
        assertEquals("Духовный отчёт поклонений", com.example.ui.i18n.L10n.pick(ru, "التقرير الإيماني", "Spiritual Wrapped Report"))
        assertEquals("Qulf ekrani, Doimiy ekran va Vidjet", com.example.ui.i18n.L10n.pick(uz, "شاشة القفل", "Lock-Screen, Always-On & Widget"))
        assertEquals("Экран блокировки, Always-On и Виджет", com.example.ui.i18n.L10n.pick(ru, "شاشة القفل", "Lock-Screen, Always-On & Widget"))

        // Dynamic templates in UZ and RU
        assertEquals("12-juz", com.example.ui.i18n.L10n.pick(uz, "الجزء ١٢", "Juz 12"))
        assertEquals("Джуз 12", com.example.ui.i18n.L10n.pick(ru, "الجزء ١٢", "Juz 12"))
        assertEquals("604-sahifa / 604", com.example.ui.i18n.L10n.pick(uz, "صفحة ٦٠٤", "Page 604 / 604"))
        assertEquals("Страница 604 / 604", com.example.ui.i18n.L10n.pick(ru, "صفحة ٦٠٤", "Page 604 / 604"))

        // Hijri calendar in UZ and RU
        val ramadanDate = com.example.domain.model.HijriDateModel(1448, 9, 15, "رمضان", "Ramadan")
        assertTrue(com.example.domain.calendar.HijriCalendarEngine.formatHijri(ramadanDate, uz).contains("Ramazon"))
        assertTrue(com.example.domain.calendar.HijriCalendarEngine.formatHijri(ramadanDate, ru).contains("Рамадан"))

        // All 18 Daily Wisdom items have authentic non-blank Uzbek and Russian texts
        for (item in com.example.data.local.catalog.DailyNoorCalligraphyCatalog.items) {
            assertTrue("Blank uzbekText for ${item.id}", item.uzbekText.isNotBlank())
            assertTrue("Blank russianText for ${item.id}", item.russianText.isNotBlank())
            assertTrue("Blank sourceUz for ${item.id}", item.sourceUz.isNotBlank())
            assertTrue("Blank sourceRu for ${item.id}", item.sourceRu.isNotBlank())
            assertEquals(item.uzbekText, item.textFor(uz))
            assertEquals(item.russianText, item.textFor(ru))
        }

        // Zero-English-leak multi-phrase & word-boundary fallback verification for dynamic/unlisted strings
        val sampleDynamicPrompts = listOf(
            "Download offline audio for daily prayer reminders",
            "Save custom settings and sync your account",
            "Search nearby mosques and check Qibla direction",
            "Claimed (5)",
            "Done (12)",
            "Status: Completed ✓ by Ahmad"
        )
        val forbiddenEnglishWords = listOf("Download", "offline", "settings", "account", "nearby", "Search", "Claimed", "Completed")
        for (prompt in sampleDynamicPrompts) {
            val uzOut = com.example.ui.i18n.L10n.pick(uz, "نص عربي", prompt)
            val ruOut = com.example.ui.i18n.L10n.pick(ru, "نص عربي", prompt)
            assertNotEquals("Uzbek returned untranslated English for: $prompt", prompt, uzOut)
            assertNotEquals("Russian returned untranslated English for: $prompt", prompt, ruOut)
            for (bad in forbiddenEnglishWords) {
                assertFalse("Leaked English word '$bad' in Uzbek: $uzOut", uzOut.contains(bad, ignoreCase = true))
                assertFalse("Leaked English word '$bad' in Russian: $ruOut", ruOut.contains(bad, ignoreCase = true))
            }
        }
    }
}
