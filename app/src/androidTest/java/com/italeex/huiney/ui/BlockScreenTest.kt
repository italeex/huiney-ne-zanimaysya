package com.italeex.huiney.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.italeex.huiney.ui.block.BlockScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class BlockScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsTitleAndCallsCallbacks() {
        var wentBack = false
        val savedNote = AtomicReference<String>()

        composeRule.setContent {
            BlockScreen(
                packageLabel = "TikTok",
                onBackToWork = { wentBack = true },
                onGrantUnlock = {},
                onSaveNote = { savedNote.set(it) },
            )
        }

        composeRule.onNodeWithText("Хуйней не занимайся").assertExists()
        composeRule.onNodeWithText("TikTok заблокировано").assertExists()

        composeRule.onNodeWithText("Назад к работе").performScrollTo().performClick()
        assertTrue(wentBack)

        composeRule.onNodeWithTag("note_field").performTextInput("хотел проверить сообщение")
        composeRule.onNodeWithText("Сохранить и вернуться").performScrollTo().performClick()
        assertEquals("хотел проверить сообщение", savedNote.get())
    }

    @Test
    fun unlockButtonStartsWithCountdown() {
        composeRule.setContent {
            BlockScreen(
                packageLabel = "TikTok",
                onBackToWork = {},
                onGrantUnlock = {},
                onSaveNote = {},
            )
        }

        composeRule.onNodeWithText("5 минут").performClick()
        composeRule.onNodeWithText("Отменить").assertIsDisplayed()
    }
}
