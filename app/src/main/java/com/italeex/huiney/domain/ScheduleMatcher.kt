package com.italeex.huiney.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

object ScheduleMatcher {

    fun isActive(now: Long, daysMask: Int?, startMinute: Int?, endMinute: Int?, zone: ZoneId): Boolean {
        if (daysMask == null || startMinute == null || endMinute == null) return false
        if (startMinute !in MINUTES_OF_DAY || endMinute !in MINUTES_OF_DAY) return false
        if (startMinute == endMinute) return false

        val dateTime = Instant.ofEpochMilli(now).atZone(zone)
        val minuteOfDay = minuteOfDay(dateTime.toLocalTime())
        val dayBit = 1 shl (dateTime.dayOfWeek.value - 1)

        return if (startMinute < endMinute) {
            (daysMask and dayBit) != 0 && minuteOfDay >= startMinute && minuteOfDay < endMinute
        } else {
            val startsToday = (daysMask and dayBit) != 0 && minuteOfDay >= startMinute
            val yesterday = dateTime.minusDays(1)
            val yesterdayBit = 1 shl (yesterday.dayOfWeek.value - 1)
            val spillsFromYesterday = (daysMask and yesterdayBit) != 0 && minuteOfDay < endMinute
            startsToday || spillsFromYesterday
        }
    }

    private fun minuteOfDay(time: LocalTime): Int = time.hour * 60 + time.minute

    private val MINUTES_OF_DAY = 0 until 24 * 60
}
