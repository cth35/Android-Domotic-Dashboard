package com.domoboard.app.power

import com.domoboard.app.model.AppSettings
import java.util.Calendar

/** Minute-precision local-time schedules, including ranges that cross midnight. */
object NightModeSchedule {

    fun isNightNow(settings: AppSettings, now: Calendar = Calendar.getInstance()): Boolean {
        if (!settings.nightModeEnabled) return false
        return isTimeInNightRange(
            hour = now.get(Calendar.HOUR_OF_DAY),
            minute = now.get(Calendar.MINUTE),
            startHour = settings.nightStartHour,
            startMinute = settings.nightStartMinute,
            endHour = settings.nightEndHour,
            endMinute = settings.nightEndMinute
        )
    }

    /** The start is included, the end is excluded, and an empty range is inactive. */
    fun isTimeInNightRange(
        hour: Int,
        minute: Int,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ): Boolean {
        val current = minuteOfDay(hour, minute)
        val start = minuteOfDay(startHour, startMinute)
        val end = minuteOfDay(endHour, endMinute)
        return when {
            start == end -> false
            start < end -> current in start until end
            else -> current >= start || current < end
        }
    }

    fun isHourInNightRange(hour: Int, startHour: Int, endHour: Int): Boolean =
        isTimeInNightRange(hour, 0, startHour, 0, endHour, 0)

    fun nextOccurrenceMillis(hour: Int, minute: Int, now: Calendar = Calendar.getInstance()): Long {
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun minuteOfDay(hour: Int, minute: Int): Int =
        hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)
}
