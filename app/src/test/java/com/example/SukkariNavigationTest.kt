package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.model.AppTab
import com.example.data.prefs.PreferencesManager
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SukkariNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainActivity_allBottomNavigationTabs_switchCleanlyAndIncludeSchedule() {
        // Do not let persistent PIN data from a previous test hide the bottom navigation.
        runBlocking {
            PreferencesManager(composeRule.activity).setPin("")
        }
        composeRule.waitForIdle()

        // All 5 tabs appear in the bottom NavigationBar
        AppTab.entries.forEach { tab ->
            composeRule.onNodeWithTag("nav_${tab.name.lowercase()}").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("redesigned_home_screen").assertIsDisplayed()\n\n        // Navigate to Schedule tab
        composeRule.onNodeWithTag("nav_schedule").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("جدول قياسات السكر").assertIsDisplayed()

        // Navigate to Monitor tab
        composeRule.onNodeWithTag("nav_monitor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("منحنى الجلوكوز", substring = true).assertExists()

        // Navigate to Log tab
        composeRule.onNodeWithTag("nav_log").performClick()
        composeRule.waitForIdle()

        // Navigate to More tab
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ربط حساس Libre 3", substring = true).assertExists()

        // Navigate back to Home tab
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
    }
}
