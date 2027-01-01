package com.example.powerlifter_companion.util

import java.util.Calendar
import java.util.TimeZone

/**
 * Material's date picker describes a day as midnight UTC, while the app stores
 * real moments. Converting through the calendar day keeps an evening workout
 * from landing on the day before or after.
 */
object PickerDates {

    /** The local calendar day of [time], as the picker expects it. */
    fun toPicker(time: Long): Long {
        val local = Calendar.getInstance().apply { timeInMillis = time }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).run {
            clear()
            set(
                local.get(Calendar.YEAR),
                local.get(Calendar.MONTH),
                local.get(Calendar.DAY_OF_MONTH)
            )
            timeInMillis
        }
    }

    /** Noon local time on the picked day, or [now] when that day is today. */
    fun fromPicker(picked: Long, now: Long): Long {
        if (picked == toPicker(now)) return now
        val day = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = picked }
        return Calendar.getInstance().run {
            clear()
            set(
                day.get(Calendar.YEAR),
                day.get(Calendar.MONTH),
                day.get(Calendar.DAY_OF_MONTH),
                12,
                0
            )
            timeInMillis
        }
    }
}
