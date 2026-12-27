package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.AssistantMessageEntity
import com.example.data.db.EmergencyIncidentEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.ReadingAuditEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SyncLogEntity
import com.example.data.db.SukkariDatabase
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.prefs.PreferencesManager
import com.example.data.prefs.UserSettings
import com.example.data.repository.SukkariRepository
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.sensor.Libre3ReadingSelection
import com.example.util.EncryptedBackupManager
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
        // This test writes a PIN to the app-wide DataStore. Clear it so the
        // activity/navigation tests never inherit a lock screen from another test.
        runBlocking {
            PreferencesManager(context).setPin("")
        }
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

        val importedStats = GlucoseAnalyticsEngine.computeStats(
            readings = listOf(
                reading(start, 100.0, GlucoseSource.IMPORTED),
                reading(start + 5 * 60_000L, 200.0, GlucoseSource.IMPORTED),
            ),
            settings = settings,
        )
        assertNull(importedStats.tirPercent)
        assertNull(importedStats.gmiPercent)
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
    fun encryptedBackupRoundTripPreservesRoomTableIdsAndMedicationRelations() = runBlocking {
        val measuredAt = System.currentTimeMillis() - 10 * 60_000L
        val reading = reading(measuredAt, 127.0, GlucoseSource.SENSOR_DIRECT).copy(
            id = 101L,
            rateMgDlPerMin = 0.4,
        )
        val medication = MedicationEntity(
            id = 501L,
            name = "اختبار دواء",
            prescribedDose = "حسب الوصفة",
            startDateMillis = measuredAt - 86_400_000L,
        )
        val medicationLog = MedicationLogEntity(
            id = 502L,
            medicationId = medication.id,
            medicationName = medication.name,
            action = "TAKEN",
            timestampMillis = measuredAt,
        )
        val meal = MealEntity(
            id = 201L,
            name = "وجبة اختبار",
            mealType = "BREAKFAST",
            itemsSummary = "خبز وبيض",
            carbsGrams = 25.0,
            calories = 200.0,
            proteinGrams = 10.0,
            fatGrams = 8.0,
            fiberGrams = 3.0,
            photoUri = "content://test/meal",
            isFavorite = true,
            timestampMillis = measuredAt,
        )
        val activity = ActivityLogEntity(
            id = 301L,
            activityType = "WALKING",
            durationMinutes = 20,
            intensity = "LIGHT",
            startTimeMillis = measuredAt,
        )
        val symptom = com.example.data.db.SymptomLogEntity(
            id = 401L,
            symptomName = "دوخة",
            severity = 2,
            durationMinutes = 5,
            timestampMillis = measuredAt,
            nearestMealName = meal.name,
        )
        val audit = ReadingAuditEntity(
            id = 102L,
            readingId = reading.id,
            action = "CREATED",
            previousValueMgDl = null,
            newValueMgDl = reading.valueMgDl,
            note = "اختبار حفظ سجل التعديل",
            timestampMillis = measuredAt,
        )
        val sensor = SensorDeviceEntity(
            id = 601L,
            name = "Libre 3",
            manufacturer = "Abbott",
            sensorType = "LIBRE_3",
            modelNumber = "Test",
            startedAtMillis = measuredAt,
        )
        val alert = AlertRecordEntity(
            id = 701L,
            ruleType = "LOW",
            severity = "WARNING",
            title = "تنبيه اختبار",
            message = "اختبار تخزين التنبيه",
            glucoseMgDl = 65.0,
            timestampMillis = measuredAt,
        )
        val lab = LabResultEntity(
            id = 801L,
            testName = "HbA1c",
            category = "DIABETES",
            resultValue = 6.7,
            unit = "%",
            testDateMillis = measuredAt,
            attachmentUri = "content://test/lab",
        )
        val appointment = AppointmentEntity(
            id = 901L,
            title = "موعد اختبار",
            category = "DOCTOR",
            dateTimeMillis = measuredAt,
        )
        val incident = EmergencyIncidentEntity(
            id = 1001L,
            timestampMillis = measuredAt,
            eventType = "HYPO",
            glucoseMgDl = 60.0,
        )
        val profile = EmergencyProfileEntity(
            patientName = "مستخدم اختبار",
            emergencyContactPhone = "0000000000",
        )
        val assistant = AssistantMessageEntity(
            id = 1101L,
            isUser = true,
            content = "رسالة اختبار",
            timestampMillis = measuredAt,
        )
        val note = NoteEntity(id = 1201L, text = "ملاحظة اختبار", timestampMillis = measuredAt)
        val sleep = SleepLogEntity(
            id = 1301L,
            durationMinutes = 420,
            qualityRating = 4,
            timestampMillis = measuredAt,
        )
        val reminder = ReminderEntity(
            id = 1401L,
            category = "MEDICATION",
            title = "تذكير اختبار",
            hour = 8,
            minute = 0,
            repeatDaysLabel = "يومياً",
        )
        val sync = SyncLogEntity(
            id = 1501L,
            sourceName = "اختبار",
            action = "BACKUP",
            status = "SUCCESS",
            timestampMillis = measuredAt,
        )

        val uri = EncryptedBackupManager.createEncryptedBackupFile(
            context = context,
            password = "a-strong-test-password-2026",
            readings = listOf(reading),
            meals = listOf(meal),
            medications = listOf(medication),
            medLogs = listOf(medicationLog),
            activities = listOf(activity),
            symptoms = listOf(symptom),
            labs = listOf(lab),
            appointments = listOf(appointment),
            notes = listOf(note),
            sleepLogs = listOf(sleep),
            reminders = listOf(reminder),
            auditLogs = listOf(audit),
            sensors = listOf(sensor),
            alerts = listOf(alert),
            incidents = listOf(incident),
            emergencyProfile = profile,
            assistantMessages = listOf(assistant),
            syncLogs = listOf(sync),
        )
        val encryptedText = context.contentResolver.openInputStream(uri)!!
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val backup = EncryptedBackupManager.decryptBackup(
            encryptedText,
            "a-strong-test-password-2026",
        )

        assertEquals(101L, backup.readings.single().id)
        assertEquals(0.4, backup.readings.single().rateMgDlPerMin!!, 0.001)
        assertEquals(501L, backup.medications.single().id)
        assertEquals(502L, backup.medLogs.single().id)
        assertEquals(501L, backup.medLogs.single().medicationId)
        assertEquals(201L, backup.meals.single().id)
        assertTrue(backup.meals.single().isFavorite)
        assertEquals(102L, backup.auditLogs.single().id)
        assertEquals(601L, backup.sensors.single().id)
        assertEquals(701L, backup.alerts.single().id)
        assertEquals(1001L, backup.incidents.single().id)
        assertEquals("مستخدم اختبار", backup.emergencyProfile?.patientName)
        assertEquals(1101L, backup.assistantMessages.single().id)
        assertEquals(1501L, backup.syncLogs.single().id)

        repository.restoreSnapshot(
            readings = backup.readings,
            meals = backup.meals,
            medications = backup.medications,
            medLogs = backup.medLogs,
            activities = backup.activities,
            symptoms = backup.symptoms,
            labs = backup.labs,
            appointments = backup.appointments,
            notes = backup.notes,
            sleepLogs = backup.sleepLogs,
            reminders = backup.reminders,
            auditLogs = backup.auditLogs,
            sensors = backup.sensors,
            alerts = backup.alerts,
            incidents = backup.incidents,
            emergencyProfile = backup.emergencyProfile,
            assistantMessages = backup.assistantMessages,
            syncLogs = backup.syncLogs,
        )

        assertEquals(501L, database.dao().getAllMedicationsOnce().single().id)
        assertEquals(501L, database.dao().getAllMedicationLogsOnce().single().medicationId)
        assertEquals(601L, database.dao().getAllSensorsOnce().single().id)
        assertEquals(701L, database.dao().getAllAlertsOnce().single().id)
        assertEquals(102L, database.dao().getAllAuditLogsOnce().single().id)
        assertNotNull(database.dao().getEmergencyProfileOnce())
    }

    @Test
    fun dailyScheduleAverageIgnoresEmptySlotsAndReturnsNullForAnEmptyDay() {
        assertEquals(
            150.0,
            GlucoseAnalyticsEngine.computeDailyScheduleAverageMgDl(
                listOf(100.0, 200.0, null, null, null, null, null),
            )!!,
            0.001,
        )
        assertEquals(
            180.0,
            GlucoseAnalyticsEngine.computeDailyScheduleAverageMgDl(
                listOf(100.0, 200.0, 240.0, null, 180.0, null, null),
            )!!,
            0.001,
        )
        assertNull(GlucoseAnalyticsEngine.computeDailyScheduleAverageMgDl(List(7) { null }))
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

    @Test
    fun libre3MonitorSelectionExcludesManualImportedAndDeletedReadings() {
        val oldSensor = reading(1_780_000_000_000L, 112.0, GlucoseSource.SENSOR_DIRECT)
        val newSensor = reading(1_780_000_300_000L, 124.0, GlucoseSource.SENSOR_DIRECT)
        val manual = reading(1_780_000_100_000L, 140.0, GlucoseSource.MANUAL)
        val imported = reading(1_780_000_200_000L, 150.0, GlucoseSource.IMPORTED)
        val deletedSensor = reading(1_780_000_400_000L, 130.0, GlucoseSource.SENSOR_DIRECT)
            .copy(isDeleted = true)

        val selected = Libre3ReadingSelection.sensorOnly(
            listOf(newSensor, manual, deletedSensor, imported, oldSensor),
        )

        assertEquals(
            listOf(oldSensor.measuredAtMillis, newSensor.measuredAtMillis),
            selected.map { it.measuredAtMillis },
        )
        assertTrue(selected.all { it.source == GlucoseSource.SENSOR_DIRECT.name && !it.isDeleted })
    }

    @Test
    fun libre3MonitorSelectionReturnsEmptyWhenNoSensorReadingsExist() {
        val values = listOf(
            reading(1_780_000_000_000L, 100.0, GlucoseSource.MANUAL),
            reading(1_780_000_300_000L, 120.0, GlucoseSource.IMPORTED),
        )

        assertTrue(Libre3ReadingSelection.sensorOnly(values).isEmpty())
    }

}
