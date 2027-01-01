package com.example.powerlifter_companion

import com.example.powerlifter_companion.util.PickerDates
import java.util.Calendar
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class PickerDatesTest {

    private val originalZone = TimeZone.getDefault()

    @After
    fun restoreZone() = TimeZone.setDefault(originalZone)

    private fun local(day: Int, hour: Int): Long = Calendar.getInstance().run {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, 30)
        timeInMillis
    }

    private fun dayOf(time: Long): Int =
        Calendar.getInstance().apply { timeInMillis = time }.get(Calendar.DAY_OF_MONTH)

    @Test
    fun keepsTheSameDayInEveryTimeZone() {
        for (zone in listOf("America/New_York", "Pacific/Auckland", "Pacific/Honolulu", "UTC")) {
            TimeZone.setDefault(TimeZone.getTimeZone(zone))
            val now = local(31, 20)
            for (hour in listOf(0, 12, 23)) {
                assertEquals(15, dayOf(PickerDates.fromPicker(PickerDates.toPicker(local(15, hour)), now)))
            }
            assertEquals(now, PickerDates.fromPicker(PickerDates.toPicker(now), now))
        }
    }
}
