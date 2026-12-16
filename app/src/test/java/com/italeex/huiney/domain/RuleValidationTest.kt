package com.italeex.huiney.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleValidationTest {

    @Test
    fun emptyName_isError() {
        assertTrue(validateRule("", 1, 540, 1080) is RuleValidation.Error)
    }

    @Test
    fun noDaysSelected_isError() {
        assertTrue(validateRule("Работа", 0, 540, 1080) is RuleValidation.Error)
    }

    @Test
    fun startEqualsEnd_isError() {
        assertTrue(validateRule("Работа", 1, 540, 540) is RuleValidation.Error)
    }

    @Test
    fun validWeekdayWindow_isOk() {
        assertEquals(RuleValidation.Ok, validateRule("Работа", 1, 540, 1080))
    }

    @Test
    fun overnightWindow_isOk() {
        assertEquals(RuleValidation.Ok, validateRule("Ночь", 1, 1380, 120))
    }

    @Test
    fun parsesTime() {
        assertEquals(570, parseTimeToMinute("09:30"))
        assertEquals(0, parseTimeToMinute("0:00"))
        assertEquals(null, parseTimeToMinute("25:00"))
        assertEquals(null, parseTimeToMinute("abc"))
    }
}
