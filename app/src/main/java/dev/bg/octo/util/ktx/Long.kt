package dev.bg.octo.util.ktx

import android.icu.text.SimpleDateFormat
import dev.bg.octo.data.internal.TimePeriod
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale

fun Long.unixSecondsToShortDate(): String {
    return SimpleDateFormat(
        if (GregorianCalendar().apply { time = Date(this@unixSecondsToShortDate * 1000L) }.get(Calendar.DAY_OF_WEEK) == GregorianCalendar().get(Calendar.DAY_OF_WEEK)) "HH:mm" else "dd'/'MM HH:mm",
        Locale.getDefault()
    ).format(Date(this * 1000L))
}

fun Long.withTimePeriodBound(
    timePeriod: TimePeriod
): Long {
    return when(timePeriod) {
        TimePeriod.Now -> this - 1800
        TimePeriod.Day -> this - (3600 * 24)
        TimePeriod.Week -> this - (3600 * 24 * 7)
        TimePeriod.Month -> this - (3600 * 24 * 31) // presume 31 days
    }
}