package com.italeex.huiney.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.italeex.huiney.ui.onboarding.OnboardingScreen
import com.italeex.huiney.ui.onboarding.OnboardingState
import com.italeex.huiney.ui.home.Mode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsPermissions_copyCommand_andNextCompletes() {
        var copied = false
        var completed = false
        composeRule.setContent {
            OnboardingScreen(
                state = OnboardingState(mode = Mode.HARD, isDeviceOwner = true),
                onCopyCommand = { copied = true },
                onOpenAccessibility = {},
                onOpenNotificationAccess = {},
                onComplete = { completed = true },
            )
        }

        composeRule.onNodeWithText("Жёсткий режим").assertExists()
        composeRule.onNodeWithText("Спец. возможности", substring = true).assertExists()
        composeRule.onNodeWithText("Доступ к уведомлениям", substring = true).assertExists()
        composeRule.onNodeWithText("Device Owner", substring = true).assertExists()
        composeRule.onNodeWithTag("copy_command").performScrollTo().performClick()
        assertTrue(copied)
        composeRule.onNodeWithTag("onboarding_next").performScrollTo().performClick()
        assertTrue(completed)
    }

    @Test
    fun softMode_whenNotDeviceOwner() {
        composeRule.setContent {
            OnboardingScreen(
                state = OnboardingState(mode = Mode.SOFT, isDeviceOwner = false),
                onCopyCommand = {},
                onOpenAccessibility = {},
                onOpenNotificationAccess = {},
                onComplete = {},
            )
        }

        composeRule.onNodeWithText("Мягкий режим").assertExists()
    }
}
