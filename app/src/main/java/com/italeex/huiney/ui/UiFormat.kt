package com.italeex.huiney.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM HH:mm")

private val DAY_LETTERS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

fun formatDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DATE_TIME_FORMAT.format(Instant.ofEpochMilli(millis).atZone(zone))

fun formatMinute(minute: Int): String {
    val safe = minute.mod(24 * 60)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}

fun formatDays(mask: Int): String =
    DAY_LETTERS.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.joinToString(" ")
