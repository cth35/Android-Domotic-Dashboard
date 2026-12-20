package com.domoboard.app.power

import com.domoboard.app.model.AppSettings
import com.domoboard.app.model.DashboardConfig
import java.util.Calendar
import java.util.TimeZone
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightModeScheduleTest {

    @Test
    fun overnightRangeIncludesStartAndExcludesEndToTheMinute() {
        assertFalse(isNight(22, 29))
        assertTrue(isNight(22, 30))
        assertTrue(isNight(23, 59))
        assertTrue(isNight(0, 0))
        assertTrue(isNight(7, 14))
        assertFalse(isNight(7, 15))
    }

    @Test
    fun rangeWithinOneHourIsNotEmpty() {
        fun inside(minute: Int) =
            NightModeSchedule.isTimeInNightRange(10, minute, 10, 15, 10, 45)
        assertFalse(inside(14))
        assertTrue(inside(15))
        assertTrue(inside(44))
        assertFalse(inside(45))
    }

    @Test
    fun reversedMinutesWithinOneHourCrossMidnight() {
        assertTrue(NightModeSchedule.isTimeInNightRange(10, 50, 10, 45, 10, 15))
        assertTrue(NightModeSchedule.isTimeInNightRange(0, 0, 10, 45, 10, 15))
        assertFalse(NightModeSchedule.isTimeInNightRange(10, 30, 10, 45, 10, 15))
        assertFalse(NightModeSchedule.isTimeInNightRange(10, 15, 10, 45, 10, 15))
    }

    @Test
    fun identicalTimesAreInactive() {
        for (minute in 0 until 24 * 60) {
            assertFalse(NightModeSchedule.isTimeInNightRange(minute / 60, minute % 60, 22, 30, 22, 30))
        }
    }

    @Test
    fun legacyConfigurationDefaultsToWholeHours() {
        val settings = Json.decodeFromString<DashboardConfig>(
            """{"settings":{"nightModeEnabled":true,"nightStartHour":22,"nightEndHour":7}}"""
        ).settings
        assertEquals(0, settings.nightStartMinute)
        assertEquals(0, settings.nightEndMinute)
        assertTrue(NightModeSchedule.isNightNow(settings, at(22, 0)))
        assertFalse(NightModeSchedule.isNightNow(settings, at(7, 0)))
        assertFalse(NightModeSchedule.isNightNow(settings.copy(nightModeEnabled = false), at(22, 0)))
    }

    @Test
    fun minutesSurviveJsonRoundTripAndControlTheSchedule() {
        val settings = AppSettings(
            nightModeEnabled = true, nightStartHour = 22, nightStartMinute = 30,
            nightEndHour = 7, nightEndMinute = 15
        )
        val restored = Json.decodeFromString<AppSettings>(Json.encodeToString(settings))
        assertEquals(settings, restored)
        assertFalse(NightModeSchedule.isNightNow(restored, at(22, 29)))
        assertTrue(NightModeSchedule.isNightNow(restored, at(22, 30)))
        assertFalse(NightModeSchedule.isNightNow(restored, at(7, 15)))
    }

    @Test
    fun upcomingAlarmKeepsMinutesAndClearsSeconds() {
        assertEquals(at(22, 45).timeInMillis,
            NightModeSchedule.nextOccurrenceMillis(22, 45, at(22, 30, second = 45)))
    }

    @Test
    fun elapsedAndExactAlarmTimesMoveToTheNextDay() {
        assertEquals(at(22, 30, day = 21).timeInMillis,
            NightModeSchedule.nextOccurrenceMillis(22, 30, at(22, 30)))
        assertEquals(at(22, 30, day = 21).timeInMillis,
            NightModeSchedule.nextOccurrenceMillis(22, 30, at(22, 30, second = 45)))
        assertEquals(at(0, 0, day = 21).timeInMillis,
            NightModeSchedule.nextOccurrenceMillis(0, 0, at(23, 59)))
    }

    private fun isNight(hour: Int, minute: Int): Boolean =
        NightModeSchedule.isTimeInNightRange(hour, minute, 22, 30, 7, 15)

    private fun at(hour: Int, minute: Int, day: Int = 20, second: Int = 0): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, day, hour, minute, second)
        }
}
