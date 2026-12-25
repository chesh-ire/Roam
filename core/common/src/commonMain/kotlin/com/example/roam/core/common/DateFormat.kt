package com.example.roam.core.common

import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.MonthNames
import kotlinx.datetime.format.Padding
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime

private val LongDate = LocalDate.Format {
    day(padding = Padding.NONE)
    char(' ')
    monthName(MonthNames.ENGLISH_FULL)
    char(' ')
    year()
}

/** UTC epoch milliseconds as a calendar date where the user is, e.g. "14 March 2026". */
fun formatDate(epochMilliseconds: Long, timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
    LongDate.format(Instant.fromEpochMilliseconds(epochMilliseconds).toLocalDateTime(timeZone).date)
