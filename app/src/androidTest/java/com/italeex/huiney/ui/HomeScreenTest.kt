package com.italeex.huiney.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.italeex.huiney.domain.Target
import com.italeex.huiney.domain.TargetKind
import com.italeex.huiney.ui.home.HomeScreen
import com.italeex.huiney.ui.home.HomeUiState
import com.italeex.huiney.ui.home.Mode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyState_showsNoBlockAndSessionButtons() {
        var picked = 0
        composeRule.setContent {
            HomeScreen(
                state = HomeUiState(mode = Mode.SOFT),
                onStartSession = { picked = it },
                onGrantUnlock = {},
            )
        }

        composeRule.onNodeWithText("Нет блокировки").assertIsDisplayed()
        composeRule.onNodeWithText("25 мин").performClick()
        assertEquals(25, picked)
        composeRule.onNodeWithText("45 мин").assertExists()
        composeRule.onNodeWithText("60 мин").assertExists()
        composeRule.onNodeWithText("5 минут").assertExists()
    }

    @Test
    fun blockedState_showsUntilTargets_andUnlockCallsBack() {
        var unlocked = false
        composeRule.setContent {
            HomeScreen(
                state = HomeUiState(
                    mode = Mode.HARD,
                    blockedNow = true,
                    blockedUntil = 1_700_000_000_000L,
                    targets = listOf(Target(1, TargetKind.APP, "com.zhiliaoapp.musically", "TikTok")),
                ),
                onStartSession = {},
                onGrantUnlock = { unlocked = true },
            )
        }

        composeRule.onNodeWithText("Заблокировано до", substring = true).assertExists()
        composeRule.onNodeWithText("TikTok").assertExists()
        composeRule.onNodeWithText("5 минут").performScrollTo().performClick()
        assertTrue(unlocked)
    }
}
