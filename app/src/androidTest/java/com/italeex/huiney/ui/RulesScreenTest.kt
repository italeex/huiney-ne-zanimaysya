package com.italeex.huiney.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.italeex.huiney.domain.Rule as BlockingRule
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.TargetKind
import com.italeex.huiney.ui.rules.RuleEditScreen
import com.italeex.huiney.ui.rules.RulesScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class RulesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun list_showsRule_andSwitchCallsBack() {
        var toggled: Long? = null
        val rule = BlockingRule(
            id = 10,
            name = "Работа",
            enabled = true,
            daysMask = 0b00111,
            startMinute = 540,
            endMinute = 1080,
            targetIds = setOf(1L),
        )
        composeRule.setContent {
            RulesScreen(
                rules = listOf(rule),
                onToggle = { toggled = it },
                onDelete = {},
                onAdd = {},
                onOpen = {},
            )
        }

        composeRule.onNodeWithText("Работа").assertExists()
        composeRule.onNodeWithText("09:00–18:00", substring = true).assertExists()
        composeRule.onNodeWithTag("rule_switch_10").performClick()
        assertEquals(10L, toggled)
    }

    @Test
    fun editor_saveWithNameDaysAndTarget_callsOnSave() {
        var saved: BlockingRule? = null
        val target = Target(1, TargetKind.APP, "com.zhiliaoapp.musically", "TikTok")
        composeRule.setContent {
            RuleEditScreen(
                initial = null,
                targets = listOf(target),
                onSave = { saved = it },
            )
        }

        composeRule.onNodeWithTag("rule_name").performTextInput("Работа")
        composeRule.onNodeWithText("Пн").performClick()
        composeRule.onNodeWithText("Ср").performClick()
        composeRule.onNodeWithTag("rule_target_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("rule_save").performScrollTo().performClick()

        val rule = saved
        assertNotNull(rule)
        assertEquals("Работа", rule?.name)
        assertEquals(1 or 4, rule?.daysMask)
        assertEquals(540, rule?.startMinute)
        assertEquals(1080, rule?.endMinute)
        assertEquals(setOf(1L), rule?.targetIds)
    }
}
