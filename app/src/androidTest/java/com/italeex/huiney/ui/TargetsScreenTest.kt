package com.italeex.huiney.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.italeex.huiney.data.InstalledApp
import com.italeex.huiney.ui.targets.TargetsScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TargetsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val apps = listOf(
        InstalledApp(packageName = "com.zhiliaoapp.musically", label = "TikTok"),
        InstalledApp(packageName = "org.telegram.messenger", label = "Telegram"),
    )

    @Test
    fun appsTab_showsList_filtersBySearch_andTapAdds() {
        var added: InstalledApp? = null
        composeRule.setContent {
            TargetsScreen(apps = apps, onAddApp = { added = it })
        }

        composeRule.onNodeWithText("TikTok").assertExists()
        composeRule.onNodeWithText("Telegram").assertExists()

        composeRule.onNodeWithTag("targets_search").performTextInput("tik")
        composeRule.onNodeWithText("TikTok").assertExists()
        composeRule.onNodeWithText("Telegram").assertDoesNotExist()

        composeRule.onNodeWithText("TikTok").performClick()
        assertEquals("com.zhiliaoapp.musically", added?.packageName)
    }

    @Test
    fun sitesTab_ignoresEmpty_andAddsNormalizedHost() {
        var site: String? = null
        composeRule.setContent {
            TargetsScreen(apps = emptyList(), onAddSite = { site = it })
        }

        composeRule.onNodeWithText("Сайты").performClick()
        composeRule.onNodeWithTag("site_add").performClick()
        assertNull(site)

        composeRule.onNodeWithTag("site_field").performTextInput("https://www.tiktok.com/@me")
        composeRule.onNodeWithTag("site_add").performClick()
        assertEquals("tiktok.com", site)
    }
}
