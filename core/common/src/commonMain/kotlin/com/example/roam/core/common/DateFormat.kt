package com.example.roam.core.common

import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.DayOfWeekNames
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

private val LongDate = LocalDate.Format {
    day(padding = Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_FULL)
    char(' ')
    year()
}

// No year: an editorial heading for the here and now, e.g. "Thursday, 25 December".
private val Editorial = LocalDate.Format {
    dayOfWeek(DayOfWeekNames.ENGLISH_FULL)
    char(',')
    char(' ')
    day(padding = Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_FULL)
}

/** The local calendar date of a UTC-epoch-millisecond instant. The key journal data is grouped by. */
fun localDateOf(epochMilliseconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): LocalDate =
    Instant.fromEpochMilliseconds(epochMilliseconds).toLocalDateTime(timeZone).date

/** A calendar date as "14 March 2026". */
fun formatDate(date: LocalDate): String = LongDate.format(date)

/** A UTC-epoch-millisecond instant as a calendar date where the user is, e.g. "14 March 2026". */
fun formatDate(epochMilliseconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
    formatDate(localDateOf(epochMilliseconds, timeZone))

/** A warm editorial heading for [date], e.g. "Thursday, 25 December". */
fun editorialDate(date: LocalDate): String = Editorial.format(date)

/** A timeline heading for [date] relative to [today]: "Today", "Yesterday", else the full date. */
fun relativeDateLabel(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minus(1, DateTimeUnit.DAY) -> "Yesterday"
    else -> formatDate(date)
}
