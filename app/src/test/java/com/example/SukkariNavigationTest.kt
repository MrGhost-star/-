package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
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

        // Only daily-use areas live in the bottom navigation.
        val primaryTabs = listOf(
            AppTab.HOME,
            AppTab.MONITOR,
            AppTab.SCHEDULE,
            AppTab.LOG,
            AppTab.MEDICATIONS,
        )
        primaryTabs.forEach { tab ->
            composeRule.onNodeWithTag("nav_${tab.name.lowercase()}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("redesigned_home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_manage_sensor_button").assertExists()
        composeRule.onNodeWithTag("hero_add_reading_button").assertExists()

        // Libre 3 monitoring and the measurements schedule are direct tabs.
        composeRule.onNodeWithTag("nav_monitor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("monitor_tab_0").assertIsDisplayed()
        composeRule.onNodeWithTag("monitor_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("جدول قياسات السكر التفاعلي", substring = true).assertExists()

        composeRule.onNodeWithTag("nav_schedule").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schedule_main_list").assertIsDisplayed()
        composeRule.onNodeWithTag("schedule_calendar_button").assertIsDisplayed()

        // Food logging has its own tab.
        composeRule.onNodeWithTag("nav_log").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nutrition_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("nutrition_food_search").performTextInput("كبسة")
        composeRule.onNodeWithTag("nutrition_screen").performScrollToNode(hasText("كبسة دجاج"))
        composeRule.onNodeWithText("كبسة دجاج").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("تسجيل وجبة").assertIsDisplayed()
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_meal_manual_button").assertIsDisplayed()

        // Medication logging is a first-class tab, not nested under More.
        composeRule.onNodeWithTag("nav_medications").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("إضافة دواء حسب الوصفة الطبية").assertIsDisplayed()

        // Less-used services remain accessible from Home.
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_more_hub_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_hub_list").assertIsDisplayed()
        composeRule.onNodeWithText("بقية الخدمات").assertExists()
        composeRule.onNodeWithTag("more_hub_list")
            .performScrollToNode(hasText("الإعدادات والخصوصية والنسخ المشفر", substring = true))
        composeRule.onNodeWithText("الإعدادات والخصوصية والنسخ المشفر", substring = true).assertExists()

    }
}
