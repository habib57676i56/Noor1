package com.example

import com.example.domain.qadr.LaylatAlQadrSignsEngine
import com.example.domain.qadr.NightlyWeatherProfile
import com.example.domain.qadr.QadrUserObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaylatAlQadrSignsEngineTest {

    @Test
    fun waningMoonIllumination_decreasesAcrossLastTenNights() {
        val n21 = LaylatAlQadrSignsEngine.lunarIlluminationForHijriDay(21)
        val n25 = LaylatAlQadrSignsEngine.lunarIlluminationForHijriDay(25)
        val n29 = LaylatAlQadrSignsEngine.lunarIlluminationForHijriDay(29)
        assertTrue("Expected moon on night 21 ($n21%) > night 25 ($n25%)", n21 > n25)
        assertTrue("Expected moon on night 25 ($n25%) > night 29 ($n29%)", n25 > n29)
        assertTrue("Expected waning crescent near end ($n29%)", n29 in 0..18)
    }

    @Test
    fun calmMildClearOddNight_scoresMuchHigherThanStormyEvenNight() {
        val calmWeather = NightlyWeatherProfile(
            dateKey = "2027-03-06",
            nightAvgTempC = 19.0,
            nightAvgHumidityPct = 46.0,
            nightAvgWindKmh = 5.0,
            nightCloudCoverPct = 15.0,
            nightTotalPrecipMm = 0.0,
            nightMaxWmoCode = 0,
            morningCloudCoverPct = 42.0,
            morningWindKmh = 4.0,
            morningPrecipMm = 0.0,
            morningShortwaveWm2 = 160.0,
            morningDirectWm2 = 55.0,
            morningDiffuseRatio = 0.66,
            hasMorningRadiation = true,
            isLiveForecast = true
        )
        val stormyWeather = NightlyWeatherProfile(
            dateKey = "2027-03-05",
            nightAvgTempC = 5.0,
            nightAvgHumidityPct = 95.0,
            nightAvgWindKmh = 34.0,
            nightCloudCoverPct = 98.0,
            nightTotalPrecipMm = 14.0,
            nightMaxWmoCode = 95,
            morningCloudCoverPct = 100.0,
            morningWindKmh = 30.0,
            morningPrecipMm = 6.0,
            morningShortwaveWm2 = 40.0,
            morningDirectWm2 = 2.0,
            morningDiffuseRatio = 0.95,
            hasMorningRadiation = true,
            isLiveForecast = true
        )

        val oddCalm = LaylatAlQadrSignsEngine.evaluateNight(
            nightNumber = 27,
            isPreview = false,
            dateKey = calmWeather.dateKey,
            gregAr = "السبت",
            gregEn = "Sat",
            moonPct = 8,
            baselineNightTempC = 19.0,
            weather = calmWeather,
            observation = QadrUserObservation()
        )
        val evenStorm = LaylatAlQadrSignsEngine.evaluateNight(
            nightNumber = 26,
            isPreview = false,
            dateKey = stormyWeather.dateKey,
            gregAr = "الجمعة",
            gregEn = "Fri",
            moonPct = 15,
            baselineNightTempC = 19.0,
            weather = stormyWeather,
            observation = QadrUserObservation()
        )

        assertTrue("Expected calm odd night (${oddCalm.alignmentScore}) >= 85", oddCalm.alignmentScore >= 85)
        assertTrue("Expected stormy even night (${evenStorm.alignmentScore}) < 50", evenStorm.alignmentScore < 50)
        assertTrue(oddCalm.alignmentScore - evenStorm.alignmentScore >= 35)
    }

    @Test
    fun parseOpenMeteoHourlyProfiles_groupsIslamicNightAndFollowingSunrise() {
        val sampleJson = """
            {
              "hourly": {
                "time": [
                  "2026-12-26T20:00",
                  "2026-12-26T22:00",
                  "2026-12-27T01:00",
                  "2026-12-27T03:00",
                  "2026-12-27T06:00",
                  "2026-12-27T07:00"
                ],
                "temperature_2m": [18.0, 17.0, 16.0, 15.0, 14.0, 15.0],
                "relative_humidity_2m": [50, 52, 54, 56, 60, 58],
                "wind_speed_10m": [6.0, 6.0, 4.0, 4.0, 5.0, 5.0],
                "cloud_cover": [20, 20, 10, 10, 40, 50],
                "precipitation": [0.0, 0.0, 0.0, 0.0, 0.0, 0.0],
                "weather_code": [0, 0, 0, 0, 2, 2],
                "shortwave_radiation": [0, 0, 0, 0, 100.0, 200.0],
                "direct_radiation": [0, 0, 0, 0, 40.0, 80.0]
              }
            }
        """.trimIndent()

        val parsed = LaylatAlQadrSignsEngine.parseOpenMeteoHourlyProfiles(sampleJson)
        val night = parsed["2026-12-26"]
        assertNotNull("Expected night bucket 2026-12-26", night)
        assertEquals(16.5, night!!.nightAvgTempC, 0.01)
        assertEquals(5.0, night.nightAvgWindKmh, 0.01)
        assertEquals(15.0, night.nightCloudCoverPct, 0.01)
        assertTrue(night.hasMorningRadiation)
        assertEquals(0.60, night.morningDiffuseRatio, 0.02)
    }

    @Test
    fun personalObservation_increasesAlignmentWithoutExceeding97() {
        val noObs = LaylatAlQadrSignsEngine.evaluateNight(
            nightNumber = 27,
            isPreview = false,
            dateKey = "2027-03-06",
            gregAr = "السبت",
            gregEn = "Sat",
            moonPct = 8,
            baselineNightTempC = 20.0,
            weather = null,
            observation = QadrUserObservation()
        )
        val withObs = LaylatAlQadrSignsEngine.evaluateNight(
            nightNumber = 27,
            isPreview = false,
            dateKey = "2027-03-06",
            gregAr = "السبت",
            gregEn = "Sat",
            moonPct = 8,
            baselineNightTempC = 20.0,
            weather = null,
            observation = QadrUserObservation(
                sereneHeart = true,
                calmUnusualQuiet = true,
                mildWeatherFelt = true,
                whiteRaylessSunrise = true
            )
        )
        assertTrue(withObs.alignmentScore > noObs.alignmentScore)
        assertTrue(withObs.alignmentScore <= 97)
    }
}
