package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.SukkariDatabase
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.prefs.PreferencesManager
import com.example.data.prefs.UserSettings
import com.example.data.repository.SukkariRepository
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.util.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SukkariDataSafetyTest {
    private lateinit var database: SukkariDatabase
    private lateinit var repository: SukkariRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            SukkariDatabase::class.java,
        ).allowMainThreadQueries().build()
        repository = SukkariRepository(database.dao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun reading(timestamp: Long, value: Double, source: GlucoseSource) =
        GlucoseReadingEntity(
            valueMgDl = value,
            originalValue = value,
            originalUnitCode = "mg/dL",
            source = source.name,
            period = ReadingPeriod.RANDOM.name,
            measuredAtMillis = timestamp,
            receivedAtMillis = timestamp,
        )

    @Test
    fun tirUsesElapsedSensorTimeAndNotSparseManualRecords() {
        val start = 1_780_000_000_000L
        val settings = UserSettings(
            targetLowMgDl = 70.0,
            targetHighMgDl = 180.0,
            urgentLowMgDl = 54.0,
        )

        val sensorStats = GlucoseAnalyticsEngine.computeStats(
            readings = listOf(
                reading(start, 100.0, GlucoseSource.SENSOR_DIRECT),
                reading(start + 5 * 60_000L, 200.0, GlucoseSource.SENSOR_DIRECT),
            ),
            settings = settings,
        )
        assertEquals(80.0, sensorStats.tirPercent!!, 0.01)
        assertEquals(20.0, sensorStats.abovePercent!!, 0.01)

        val manualStats = GlucoseAnalyticsEngine.computeStats(
            readings = listOf(
                reading(start, 100.0, GlucoseSource.MANUAL),
                reading(start + 5 * 60_000L, 100.0, GlucoseSource.MANUAL),
            ),
            settings = settings,
        )
        assertNull(manualStats.tirPercent)
        assertNull(manualStats.gmiPercent)
    }

    @Test
    fun cgmGapsLongerThanFifteenMinutesAreNotInterpolated() {
        val start = 1_780_000_000_000L
        val stats = GlucoseAnalyticsEngine.computeStats(
            readings = listOf(
                reading(start, 100.0, GlucoseSource.SENSOR_DIRECT),
                reading(start + 20 * 60_000L, 120.0, GlucoseSource.SENSOR_DIRECT),
            ),
            settings = UserSettings(),
        )
        assertNull(stats.tirPercent)
        assertNull(stats.gmiPercent)
        assertTrue(stats.dataSufficiencyNote.contains("لا توجد بيانات مستشعر"))
    }

    @Test
    fun csvImportPreservesRealTimestampAndQuotedNotesAndSkipsDuplicate() = runBlocking {
        val measuredAt = 1_780_000_000_000L
        val csv = buildString {
            appendLine("MeasuredAtLocal,MeasuredAtEpochMillis,Value_mg_dL,Value_mg/dL,Source,Period,Notes")
            appendLine("\"2026-06-28 09:00\",$measuredAt,123.0,123.0,SENSOR_DIRECT,BEFORE_BREAKFAST,\"ملاحظة فيها فاصلة, وتفصيل\"")
        }

        val first = repository.importReadingsFromCsv(csv, "regression-test")
        assertEquals(1, first.imported)
        assertEquals(0, first.invalidRows)
        val saved = database.dao().getAllReadingsOnce().single()
        assertEquals(measuredAt, saved.measuredAtMillis)
        assertEquals("ملاحظة فيها فاصلة, وتفصيل", saved.notes)
        assertEquals(GlucoseSource.IMPORTED.name, saved.source)

        val second = repository.importReadingsFromCsv(csv, "regression-test-repeat")
        assertEquals(0, second.imported)
        assertEquals(1, second.duplicates)
    }

    @Test
    fun csvRowsWithoutValidMeasurementTimesAreRejectedInsteadOfInventingTimes() = runBlocking {
        val csv = buildString {
            appendLine("MeasuredAtLocal,Value_mg_dL,Source,Period,Notes")
            appendLine("\"today\",130.0,MANUAL,RANDOM,\"no epoch timestamp\"")
        }

        val result = repository.importReadingsFromCsv(csv, "invalid-timestamp-test")
        assertEquals(0, result.imported)
        assertEquals(1, result.invalidRows)
        assertTrue(database.dao().getAllReadingsOnce().isEmpty())
    }

    @Test
    fun pinHashUsesRandomSaltedPbkdf2AndAcceptsLegacyPinForUpgrade() = runBlocking {
        val preferences = PreferencesManager(context)
        preferences.setPin("4826")
        val settings = preferences.settings.first()
        assertTrue(settings.pinHash.startsWith("pbkdf2-sha256" + '$'))
        assertTrue(preferences.verifyPin("4826", settings.pinHash))
        assertFalse(preferences.verifyPin("0000", settings.pinHash))

        val legacyDigest = MessageDigest.getInstance("SHA-256")
            .digest(("sukkari_local_v1_" + "4826").toByteArray(Charsets.UTF_8))
        val legacyHash = legacyDigest.joinToString("") { "%02x".format(it) }
        assertTrue(preferences.verifyPin("4826", legacyHash))
    }

    @Test
    fun customReminderUsesOnlySelectedArabicWeekdays() {
        val scheduler = ReminderScheduler(context)
        val next = scheduler.nextCustomReminderTriggerMillis(
            hour = 8,
            minute = 0,
            repeatDaysLabel = "الأحد والثلاثاء",
            tzId = "Asia/Riyadh",
        )
        assertNotNull(next)
        assertTrue(next!! > System.currentTimeMillis())

        val calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
            timeInMillis = next
        }
        assertTrue(
            calendar.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY ||
                calendar.get(Calendar.DAY_OF_WEEK) == Calendar.TUESDAY
        )
    }
}
