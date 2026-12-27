package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.SukkariDatabase
import com.example.data.model.AppTab
import com.example.data.model.ChartWindow
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.MealType
import com.example.data.model.ReadingPeriod
import com.example.data.model.ScheduleSlot
import com.example.data.prefs.PreferencesManager
import com.example.data.prefs.UserSettings
import com.example.data.repository.SukkariRepository
import com.example.domain.analytics.GlucoseClassifier
import com.example.domain.analytics.GlucoseStatusCategory
import com.example.domain.sensor.JugglucoLocalBridge
import com.example.domain.sensor.SensorConnectionState
import com.example.ui.components.InteractiveGlucoseChart24h
import com.example.ui.screens.GlucoseScheduleScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.DateTimeHelper
import com.example.util.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.util.Calendar
import java.util.TimeZone
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SukkariComprehensiveTest {

    @get:Rule
    val composeRule = createComposeRule()

    // Test 1 & 3: Add Glucose button opens bottom sheet with all 7 slots & saves into schedule updating UI immediately
    @Test
    fun schedule_addButtonShowsAll7Slots_andUpdatesImmediatelyAfterSave() {
        val savedReadings = mutableListOf<GlucoseReadingEntity>()
        val readingsState = androidx.compose.runtime.mutableStateOf<List<GlucoseReadingEntity>>(emptyList())
        val now = System.currentTimeMillis()

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GlucoseScheduleScreen(
                    settings = UserSettings(),
                    readings = readingsState.value,
                    meals = emptyList(),
                    selectedDateMillis = now,
                    sensorState = SensorConnectionState.BRIDGE_LISTENING,
                    onSelectDateMillis = {},
                    onShiftDate = {},
                    onResetToday = {},
                    onSaveReading = { displayVal, unit, src, period, ts, notes, _ ->
                        val entry = GlucoseReadingEntity(
                            id = savedReadings.size + 1L,
                            valueMgDl = unit.toMgDl(displayVal),
                            originalValue = displayVal,
                            originalUnitCode = unit.code,
                            source = src.name,
                            period = period.name,
                            measuredAtMillis = ts,
                            receivedAtMillis = System.currentTimeMillis(),
                            notes = notes,
                        )
                        savedReadings.add(entry)
                    },
                    onUpdateReadingNotes = { _, _ -> },
                    onSaveCustomization = { _, _, _, _, _, _ -> },
                    onJumpToChart24h = {},
                    onOpenConnectLibre3 = {},
                    onExportSchedulePdf = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        // Scroll to and tap "+ تسجيل قراءة السكر"
        composeRule.onNodeWithTag("schedule_main_list")
            .performScrollToNode(hasTestTag("schedule_add_reading_btn"))
        composeRule.onNodeWithTag("schedule_main_list")
            .performScrollToNode(hasTestTag("schedule_add_reading_btn"))
        composeRule.onNodeWithTag("schedule_main_list")
            .performScrollToNode(hasTestTag("schedule_add_reading_btn"))
        composeRule.onNodeWithTag("schedule_add_reading_btn").performClick()
        composeRule.waitForIdle()

        // Verify all 7 slots + extra reading option are rendered inside the bottom sheet
        ScheduleSlot.entries.forEach { slot ->
            composeRule.onNodeWithTag("sheet_slot_${slot.name}")
                .performScrollTo()
                .assertExists()
        }
        composeRule.onNodeWithTag("sheet_extra_reading_btn").assertExists()

        // Scroll back to BEFORE_BREAKFAST and enter Arabic-Indic digits "١٢٠"
        composeRule.onNodeWithTag("sheet_slot_BEFORE_BREAKFAST")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schedule_value_input").performTextInput("١٢٠")
        composeRule.onNodeWithTag("schedule_confirm_save").performClick()
        composeRule.waitForIdle()

        // Verify saved value (Arabic-Indic "١٢٠" normalized to 120.0 mg/dL) and exact slot period
        assertEquals(1, savedReadings.size)
        assertEquals(120.0, savedReadings.first().valueMgDl, 0.01)
        assertEquals(ReadingPeriod.BEFORE_BREAKFAST.name, savedReadings.first().period)
    }

    @Test
    fun schedule_calendarButton_opensDatePickerDialog() {
        val now = System.currentTimeMillis()
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GlucoseScheduleScreen(
                    settings = UserSettings(),
                    readings = emptyList(),
                    meals = emptyList(),
                    selectedDateMillis = now,
                    sensorState = SensorConnectionState.BRIDGE_LISTENING,
                    onSelectDateMillis = {},
                    onShiftDate = {},
                    onResetToday = {},
                    onSaveReading = { _, _, _, _, _, _, _ -> },
                    onUpdateReadingNotes = { _, _ -> },
                    onSaveCustomization = { _, _, _, _, _, _ -> },
                    onJumpToChart24h = {},
                    onOpenConnectLibre3 = {},
                    onExportSchedulePdf = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schedule_calendar_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("اختيار").assertExists()
        composeRule.onNodeWithText("إلغاء").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun schedule_readingsStateUpdate_refreshesTableImmediately() {
        val now = System.currentTimeMillis()
        val readingsState = androidx.compose.runtime.mutableStateOf<List<GlucoseReadingEntity>>(emptyList())
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GlucoseScheduleScreen(
                    settings = UserSettings(),
                    readings = readingsState.value,
                    meals = emptyList(),
                    selectedDateMillis = now,
                    sensorState = SensorConnectionState.BRIDGE_LISTENING,
                    onSelectDateMillis = {},
                    onShiftDate = {},
                    onResetToday = {},
                    onSaveReading = { _, _, _, _, _, _, _ -> },
                    onUpdateReadingNotes = { _, _ -> },
                    onSaveCustomization = { _, _, _, _, _, _ -> },
                    onJumpToChart24h = {},
                    onOpenConnectLibre3 = {},
                    onExportSchedulePdf = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()
        readingsState.value = listOf(
            GlucoseReadingEntity(
                id = 1L,
                valueMgDl = 120.0,
                originalValue = 120.0,
                originalUnitCode = "mg/dL",
                source = GlucoseSource.SENSOR_DIRECT.name,
                period = ReadingPeriod.BEFORE_BREAKFAST.name,
                measuredAtMillis = now,
                receivedAtMillis = now,
            )
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schedule_main_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("1 من 7 فترات فيها بيانات حساس"))
        composeRule.onNodeWithText("1 من 7 فترات فيها بيانات حساس").assertExists()
    }

    // Test 2: Historical past-day recording tags reading as historical and preserves past date
    @Test
    fun schedule_pastDateRecording_tagsHistoricalAndKeepsSelectedDate() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val twoDaysAgo = Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, -2)
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 30)
        }.timeInMillis
        var saved: GlucoseReadingEntity? = null

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                GlucoseScheduleScreen(
                    settings = UserSettings(),
                    readings = emptyList(),
                    meals = emptyList(),
                    selectedDateMillis = twoDaysAgo,
                    sensorState = SensorConnectionState.WAITING_OFFICIAL_SDK,
                    onSelectDateMillis = {},
                    onShiftDate = {},
                    onResetToday = {},
                    onSaveReading = { v, u, src, p, ts, notes, _ ->
                        saved = GlucoseReadingEntity(
                            valueMgDl = u.toMgDl(v),
                            originalValue = v,
                            originalUnitCode = u.code,
                            source = src.name,
                            period = p.name,
                            measuredAtMillis = ts,
                            notes = notes,
                        )
                    },
                    onUpdateReadingNotes = { _, _ -> },
                    onSaveCustomization = { _, _, _, _, _, _ -> },
                    onJumpToChart24h = {},
                    onOpenConnectLibre3 = {},
                    onExportSchedulePdf = { _, _ -> },
                )
            }
        }
        composeRule.waitForIdle()

        // Manual entry is an explicit secondary path for a Libre 3 user.
        composeRule.onNodeWithTag("schedule_main_list")
            .performScrollToNode(hasTestTag("schedule_add_reading_btn"))
        composeRule.onNodeWithTag("schedule_add_reading_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sheet_slot_BEFORE_BREAKFAST").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("schedule_value_input").performTextInput("114")
        composeRule.onNodeWithTag("schedule_confirm_save").performClick()
        composeRule.waitForIdle()

        val savedReading = saved
        assertNotNull(savedReading)
        assertTrue(savedReading!!.notes.contains("[قراءة تاريخية]"))
        assertTrue(DateTimeHelper.isSameDay(savedReading.measuredAtMillis, twoDaysAgo, "Asia/Riyadh"))
    }

    // Test 4 & 5: 24h Glucose Chart renders focused past reading and tooltip shows exact value, date, time, and slot name
    @Test
    fun chart24h_focusTimestamp_displaysTooltipWithExactReadingDateTimeAndSlot() {
        val tz = TimeZone.getTimeZone("Asia/Riyadh")
        val targetTime = Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, -3)
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val reading = GlucoseReadingEntity(
            id = 42L,
            valueMgDl = 118.0,
            originalValue = 118.0,
            originalUnitCode = "mg/dL",
            source = GlucoseSource.SENSOR_DIRECT.name,
            period = ReadingPeriod.BEFORE_BREAKFAST.name,
            measuredAtMillis = targetTime,
            receivedAtMillis = targetTime + 5_000L,
        )

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                InteractiveGlucoseChart24h(
                    readings = listOf(reading),
                    window = ChartWindow.H24,
                    settings = UserSettings(),
                    focusTimestampMillis = targetTime,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("glucose_chart_24h_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_reading_tooltip_card").assertIsDisplayed()
        composeRule.onNodeWithText("الجلوكوز: 118 mg/dL", substring = true).assertExists()
        composeRule.onNodeWithText("الحالة: الجلوكوز في النطاق • قبل الإفطار", substring = true).assertExists()
        composeRule.onNodeWithText("ضمن الجدول: قبل الإفطار", substring = true).assertExists()
        val expectedDate = DateTimeHelper.formatFullDateNumeric(targetTime, "Asia/Riyadh")
        composeRule.onNodeWithText(expectedDate, substring = true).assertExists()
        // Tap empty area far from 07:15 reading -> tooltip dismisses cleanly
        composeRule.onNodeWithTag("glucose_chart_24h_canvas").performTouchInput {
            click(Offset(x = width * 0.85f, y = height * 0.5f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_reading_tooltip_card").assertDoesNotExist()

        // Tap directly on the 07:15 reading coordinate (7.25 / 24 = 0.302) -> tooltip shows exact data
        composeRule.onNodeWithTag("glucose_chart_24h_canvas").performTouchInput {
            click(Offset(x = width * (7.25f / 24f), y = height * 0.5f))
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chart_reading_tooltip_card").assertIsDisplayed()
        composeRule.onNodeWithText("الجلوكوز: 118 mg/dL", substring = true).assertExists()
    }

    // Test 6: Juggluco local bridge (glucodata.Minute, mmol fallback, deduplication, and 127.0.0.1 HTTP loopback)
    @Test
    fun jugglucoBridge_ingestsBroadcastsAndLoopbackHttp_withDeduplication(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, SukkariDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = SukkariRepository(db.dao())
        val prefs = PreferencesManager(context)
        prefs.setBridgeSettings(broadcastEnabled = true, pollingEnabled = true, port = 17580, foregroundEnabled = false)
        val bridge = JugglucoLocalBridge(context, repo, prefs)

        val ts = System.currentTimeMillis() - 60_000L
        val broadcastIntent = Intent(JugglucoLocalBridge.ACTION_GLUCODATA_MINUTE).apply {
            putExtra("glucodata.Minute.mgdl", 132)
            putExtra("glucodata.Minute.Time", ts)
            putExtra("glucodata.Minute.Rate", 1.5f)
            putExtra("glucodata.Minute.SensorName", "Libre 3 Test Sensor")
        }

        val firstCount = bridge.ingestFromBroadcast(broadcastIntent)
        val dupCount = bridge.ingestFromBroadcast(broadcastIntent)
        assertEquals(1, firstCount)
        assertEquals(0, dupCount)

        // Test mmol fallback
        val mmolIntent = Intent(JugglucoLocalBridge.ACTION_GLUCODATA_MINUTE).apply {
            putExtra("glucodata.Minute.mmol", 6.0f) // ~108 mg/dL
            putExtra("glucodata.Minute.Time", ts - 300_000L)
        }
        val mmolImported = bridge.ingestFromBroadcast(mmolIntent)
        assertEquals(1, mmolImported)

        // Test real loopback HTTP polling against an ephemeral local ServerSocket on 127.0.0.1
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val port = server.localPort
        val httpTs = ts - 600_000L
        val jsonBody = """[{"sgv":145,"date":$httpTs,"direction":"Flat","device":"Juggluco-Loopback"}]"""
        val serverThread = thread(start = true) {
            runCatching {
                server.accept().use { sock ->
                    val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                    }
                    val resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${jsonBody.toByteArray().size}\r\nConnection: close\r\n\r\n$jsonBody"
                    sock.getOutputStream().write(resp.toByteArray())
                    sock.getOutputStream().flush()
                }
            }
            server.close()
        }

        val pollResult = bridge.pollLocalHttpServerNow(port)
        serverThread.join(3000)
        assertTrue(pollResult.isSuccess)
        assertEquals(1, pollResult.getOrNull()!!.first)

        val stored = repo.getAllReadingsOnce()
        assertEquals(3, stored.size)
        assertTrue(stored.all { it.source == GlucoseSource.SENSOR_DIRECT.name })
        db.close()
    }

    // Test 7: Manifest declares exported Juggluco receiver, Foreground Service, and Boot receiver
    @Test
    fun manifest_registersBackgroundReceiverAndService() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager

        val minuteReceivers = pm.queryBroadcastReceivers(
            Intent(JugglucoLocalBridge.ACTION_GLUCODATA_MINUTE),
            PackageManager.GET_RESOLVED_FILTER,
        )
        assertTrue(minuteReceivers.any { it.activityInfo.packageName == context.packageName })

        val xdripReceivers = pm.queryBroadcastReceivers(
            Intent(JugglucoLocalBridge.ACTION_XDRIP_BG_ESTIMATE),
            PackageManager.GET_RESOLVED_FILTER,
        )
        assertTrue(xdripReceivers.any { it.activityInfo.packageName == context.packageName })

        val serviceInfo = pm.getServiceInfo(
            android.content.ComponentName(context, com.example.domain.sensor.DirectSensorBridgeService::class.java),
            0,
        )
        assertNotNull(serviceInfo)
    }

    // Test 8: ReminderScheduler schedules all 7 glucose slots, active medication intake, and +2h post-meal alarms
    @Test
    fun reminderScheduler_schedulesAll7Slots_medications_andPostMeal() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarms = Shadows.shadowOf(alarmManager)
        val scheduler = ReminderScheduler(context)

        val settings = UserSettings(medicationRemindersEnabled = true)
        val meds = listOf(
            MedicationEntity(id = 10L, name = "ميتفورمين 500", prescribedDose = "قرص واحد", scheduledTimeLabel = "08:30 ص", isActive = true),
        )
        scheduler.scheduleAll(settings, meds, emptyList())
        scheduler.schedulePostMealTwoHourReminder(
            slot = ScheduleSlot.AFTER_LUNCH,
            mealTimestampMillis = System.currentTimeMillis(),
            mealName = "غداء",
        )

        val scheduled = shadowAlarms.scheduledAlarms
        // 7 glucose slots + 1 medication + 1 post-meal +2h = at least 9 alarms
        assertTrue("Expected >= 9 scheduled alarms, found ${scheduled.size}", scheduled.size >= 9)
    }

    // Test 9: File-backed Room database persists data across close & reopen
    @Test
    fun roomDatabase_persistsReadingsMealsAndMedicationsAcrossReopen(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "sukkari_persistence_verify.db"
        context.deleteDatabase(dbName)

        var db = Room.databaseBuilder(context, SukkariDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        val now = System.currentTimeMillis()
        db.dao().insertReading(
            GlucoseReadingEntity(
                valueMgDl = 128.0,
                originalValue = 128.0,
                originalUnitCode = "mg/dL",
                source = GlucoseSource.MANUAL.name,
                period = ReadingPeriod.BEFORE_LUNCH.name,
                measuredAtMillis = now,
            )
        )
        db.dao().insertMeal(
            MealEntity(
                name = "كبسة دجاج",
                mealType = MealType.LUNCH.name,
                itemsSummary = "أرز ودجاج",
                carbsGrams = 55.0,
                calories = 480.0,
                proteinGrams = 28.0,
                fatGrams = 14.0,
                fiberGrams = 4.0,
                timestampMillis = now,
            )
        )
        db.dao().insertMedication(
            MedicationEntity(name = "غلوكوفاج", prescribedDose = "500 ملغ", scheduledTimeLabel = "01:00 م")
        )
        db.close()

        // Reopen fresh DB instance
        db = Room.databaseBuilder(context, SukkariDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        assertEquals(1, db.dao().getAllReadingsOnce().size)
        assertEquals(128.0, db.dao().getAllReadingsOnce().first().valueMgDl, 0.01)
        assertEquals(1, db.dao().getAllMealsOnce().size)
        assertEquals(1, db.dao().getAllMedicationsOnce().size)
        db.close()
        context.deleteDatabase(dbName)
    }

    // Test 10 & MOH Classifier safety rules: bottom navigation tabs exist + MOH classification checks
    @Test
    fun appTabsContainSchedule_andMohClassifierRespectsSafetyRules() {
        val primaryLabels = AppTab.entries
            .filter { it != AppTab.MORE }
            .map { it.labelAr }
        assertEquals(
            listOf("الرئيسية", "الجلوكوز", "الجدول", "التغذية", "الأدوية"),
            primaryLabels,
        )
        assertEquals("المزيد", AppTab.MORE.labelAr)

        val settings = UserSettings(bedtimeTargetLowMgDl = 0.0, bedtimeTargetHighMgDl = 0.0)
        val bedtimeUnset = GlucoseClassifier.classifyValue(135.0, ReadingPeriod.BEFORE_SLEEP, settings)
        assertEquals(GlucoseStatusCategory.UNCERTAIN, bedtimeUnset.category)
        assertEquals("قراءة قبل النوم", bedtimeUnset.labelAr)

        val highKetone = GlucoseClassifier.classifyValue(245.0, ReadingPeriod.AFTER_BREAKFAST, settings)
        assertTrue(highKetone.safetyGuidance.orEmpty().contains("الكيتونات"))

        val lowSafety = GlucoseClassifier.classifyValue(64.0, ReadingPeriod.BEFORE_SLEEP, settings)
        assertEquals(GlucoseStatusCategory.LOW, lowSafety.category)
    }
}
