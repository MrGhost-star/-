package com.example.data.repository

import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.AssistantMessageEntity
import com.example.data.db.EmergencyIncidentEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.ReadingAuditEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SukkariDao
import com.example.data.db.SymptomLogEntity
import com.example.data.db.SyncLogEntity
import com.example.data.model.AlertRuleType
import com.example.data.model.AlertSeverity
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.ReadingPeriod
import com.example.data.model.TrendDirection
import com.example.data.prefs.UserSettings
import kotlinx.coroutines.flow.Flow

class SukkariRepository(private val dao: SukkariDao) {
    val readings: Flow<List<GlucoseReadingEntity>> = dao.observeReadings()
    val auditLogs: Flow<List<ReadingAuditEntity>> = dao.observeAuditLogs()
    val meals: Flow<List<MealEntity>> = dao.observeMeals()
    val medications: Flow<List<MedicationEntity>> = dao.observeMedications()
    val medicationLogs: Flow<List<MedicationLogEntity>> = dao.observeMedicationLogs()
    val activities: Flow<List<ActivityLogEntity>> = dao.observeActivities()
    val symptoms: Flow<List<SymptomLogEntity>> = dao.observeSymptoms()
    val sensors: Flow<List<SensorDeviceEntity>> = dao.observeSensors()
    val alerts: Flow<List<AlertRecordEntity>> = dao.observeAlerts()
    val labs: Flow<List<LabResultEntity>> = dao.observeLabs()
    val appointments: Flow<List<AppointmentEntity>> = dao.observeAppointments()
    val incidents: Flow<List<EmergencyIncidentEntity>> = dao.observeIncidents()
    val emergencyProfile: Flow<EmergencyProfileEntity?> = dao.observeEmergencyProfile()
    val assistantMessages: Flow<List<AssistantMessageEntity>> = dao.observeAssistantMessages()
    val notes: Flow<List<NoteEntity>> = dao.observeNotes()
    val sleepLogs: Flow<List<SleepLogEntity>> = dao.observeSleepLogs()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()
    val syncLogs: Flow<List<SyncLogEntity>> = dao.observeSyncLogs()

    suspend fun addReading(
        displayValue: Double,
        unit: GlucoseUnit,
        source: GlucoseSource,
        period: ReadingPeriod,
        measuredAtMillis: Long,
        notes: String,
        settings: UserSettings,
        trend: TrendDirection = TrendDirection.UNKNOWN,
    ): AlertRecordEntity? {
        val valueMgDl = unit.toMgDl(displayValue)
        val id = dao.insertReading(
            GlucoseReadingEntity(
                valueMgDl = valueMgDl,
                originalValue = displayValue,
                originalUnitCode = unit.code,
                source = source.name,
                period = period.name,
                trend = trend.name,
                measuredAtMillis = measuredAtMillis,
                receivedAtMillis = System.currentTimeMillis(),
                notes = notes.trim(),
            )
        )
        dao.insertAuditLog(
            ReadingAuditEntity(
                readingId = id,
                action = "CREATED",
                previousValueMgDl = null,
                newValueMgDl = valueMgDl,
                note = "${source.labelAr} • ${period.labelAr}",
            )
        )
        return checkAndRecordAlert(valueMgDl, source, settings)
    }

    suspend fun updateReading(
        existing: GlucoseReadingEntity,
        newDisplayValue: Double,
        unit: GlucoseUnit,
        newPeriod: ReadingPeriod,
        newNotes: String,
    ) {
        val newMgDl = unit.toMgDl(newDisplayValue)
        dao.updateReading(
            existing.copy(
                valueMgDl = newMgDl,
                originalValue = newDisplayValue,
                originalUnitCode = unit.code,
                period = newPeriod.name,
                notes = newNotes.trim(),
            )
        )
        dao.insertAuditLog(
            ReadingAuditEntity(
                readingId = existing.id,
                action = "UPDATED",
                previousValueMgDl = existing.valueMgDl,
                newValueMgDl = newMgDl,
                note = "تعديل قراءة (${newPeriod.labelAr})",
            )
        )
    }

    suspend fun deleteReading(existing: GlucoseReadingEntity) {
        dao.softDeleteReading(existing.id)
        dao.insertAuditLog(
            ReadingAuditEntity(
                readingId = existing.id,
                action = "DELETED",
                previousValueMgDl = existing.valueMgDl,
                newValueMgDl = null,
                note = "حذف قراءة بعد تأكيد المستخدم",
            )
        )
    }

    private suspend fun checkAndRecordAlert(
        valueMgDl: Double,
        source: GlucoseSource,
        settings: UserSettings,
    ): AlertRecordEntity? {
        val (rule, severity, title, message) = when {
            valueMgDl < settings.urgentLowMgDl -> Quad(
                AlertRuleType.URGENT_LOW,
                AlertSeverity.CRITICAL,
                "انخفاض شديد في السكر",
                "تم تسجيل قراءة ${settings.unit.format(valueMgDl)} ${settings.unit.labelAr}. اتبع خطة الطبيب فوراً أو تواصل مع الطوارئ 997 عند الأعراض الشديدة."
            )
            valueMgDl < settings.targetLowMgDl -> Quad(
                AlertRuleType.LOW,
                AlertSeverity.WARNING,
                "قراءة أقل من النطاق المستهدف",
                "القراءة المسجلة ${settings.unit.format(valueMgDl)} ${settings.unit.labelAr} أقل من الحد الأدنى (${settings.unit.format(settings.targetLowMgDl)})."
            )
            valueMgDl > settings.urgentHighMgDl -> Quad(
                AlertRuleType.URGENT_HIGH,
                AlertSeverity.CRITICAL,
                "ارتفاع شديد في السكر",
                "تم تسجيل قراءة ${settings.unit.format(valueMgDl)} ${settings.unit.labelAr}. تحقق من الأعراض والتزم بخطة الطبيب المعتمدة."
            )
            valueMgDl > settings.targetHighMgDl -> Quad(
                AlertRuleType.HIGH,
                AlertSeverity.WARNING,
                "قراءة أعلى من النطاق المستهدف",
                "القراءة المسجلة ${settings.unit.format(valueMgDl)} ${settings.unit.labelAr} أعلى من الحد الأعلى (${settings.unit.format(settings.targetHighMgDl)})."
            )
            else -> return null
        }
        if (rule.name !in settings.enabledAlerts) return null
        val entity = AlertRecordEntity(
            ruleType = rule.name,
            severity = severity.name,
            title = title,
            message = message,
            glucoseMgDl = valueMgDl,
            source = source.labelAr,
        )
        val id = dao.insertAlert(entity)
        return entity.copy(id = id)
    }

    suspend fun addMeal(meal: MealEntity) = dao.insertMeal(meal)
    suspend fun updateMeal(meal: MealEntity) = dao.updateMeal(meal)
    suspend fun deleteMeal(meal: MealEntity) = dao.deleteMeal(meal)

    suspend fun addMedication(med: MedicationEntity) = dao.insertMedication(med)
    suspend fun updateMedication(med: MedicationEntity) = dao.updateMedication(med)
    suspend fun deleteMedication(med: MedicationEntity) = dao.deleteMedication(med)

    suspend fun logMedicationAction(med: MedicationEntity, action: String, notes: String = "") {
        dao.insertMedicationLog(
            MedicationLogEntity(
                medicationId = med.id,
                medicationName = med.name,
                action = action,
                timestampMillis = System.currentTimeMillis(),
                notes = notes,
            )
        )
        if (action == "TAKEN" && med.stockCount > 0) {
            dao.updateMedication(med.copy(stockCount = med.stockCount - 1))
        }
    }

    suspend fun addActivity(activity: ActivityLogEntity) = dao.insertActivity(activity)
    suspend fun deleteActivity(activity: ActivityLogEntity) = dao.deleteActivity(activity)

    suspend fun addSymptom(symptom: SymptomLogEntity) = dao.insertSymptom(symptom)
    suspend fun deleteSymptom(symptom: SymptomLogEntity) = dao.deleteSymptom(symptom)

    suspend fun addSensor(sensor: SensorDeviceEntity) = dao.insertSensor(sensor)
    suspend fun updateSensor(sensor: SensorDeviceEntity) = dao.updateSensor(sensor)
    suspend fun deleteSensor(sensor: SensorDeviceEntity) = dao.deleteSensor(sensor)

    suspend fun markAlertRead(id: Long) = dao.markAlertRead(id)
    suspend fun markAllAlertsRead() = dao.markAllAlertsRead()
    suspend fun addCustomAlert(alert: AlertRecordEntity) = dao.insertAlert(alert)

    suspend fun addLab(lab: LabResultEntity) = dao.insertLab(lab)
    suspend fun deleteLab(lab: LabResultEntity) = dao.deleteLab(lab)

    suspend fun addAppointment(appointment: AppointmentEntity) = dao.insertAppointment(appointment)
    suspend fun updateAppointment(appointment: AppointmentEntity) = dao.updateAppointment(appointment)
    suspend fun deleteAppointment(appointment: AppointmentEntity) = dao.deleteAppointment(appointment)

    suspend fun addIncident(incident: EmergencyIncidentEntity) = dao.insertIncident(incident)
    suspend fun saveEmergencyProfile(profile: EmergencyProfileEntity) = dao.saveEmergencyProfile(profile)

    suspend fun addAssistantMessage(msg: AssistantMessageEntity) = dao.insertAssistantMessage(msg)
    suspend fun clearAssistantMessages() = dao.clearAssistantMessages()

    suspend fun addNote(note: NoteEntity) = dao.insertNote(note)
    suspend fun deleteNote(note: NoteEntity) = dao.deleteNote(note)

    suspend fun addSleepLog(log: SleepLogEntity) = dao.insertSleepLog(log)
    suspend fun deleteSleepLog(log: SleepLogEntity) = dao.deleteSleepLog(log)

    suspend fun addReminder(reminder: ReminderEntity) = dao.insertReminder(reminder)
    suspend fun updateReminder(reminder: ReminderEntity) = dao.updateReminder(reminder)
    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)

    suspend fun addSyncLog(log: SyncLogEntity) = dao.insertSyncLog(log)

    /**
     * Imports readings from a local CSV file with duplicate detection
     * (matching timestamp within 60s and value within 1 mg/dL).
     */
    suspend fun importReadingsFromCsv(csvText: String, sourceLabel: String): Pair<Int, Int> {
        val existing = dao.getAllReadingsOnce()
        var imported = 0
        var duplicates = 0
        val lines = csvText.lines().drop(1) // skip header
        lines.forEach { rawLine ->
            val cols = rawLine.split(",")
            if (cols.size >= 3) {
                val mgDl = cols[2].trim().toDoubleOrNull() ?: return@forEach
                if (mgDl !in 20.0..650.0) return@forEach
                val periodStr = cols.getOrNull(4)?.trim().orEmpty()
                val period = runCatching { ReadingPeriod.valueOf(periodStr) }.getOrDefault(ReadingPeriod.RANDOM)
                val note = cols.getOrNull(5)?.trim().orEmpty()
                val ts = System.currentTimeMillis() - (lines.size - imported - duplicates) * 60_000L
                val isDup = existing.any {
                    kotlin.math.abs(it.valueMgDl - mgDl) < 1.0 &&
                        kotlin.math.abs(it.measuredAtMillis - ts) < 60_000L
                }
                if (isDup) {
                    duplicates++
                } else {
                    dao.insertReading(
                        GlucoseReadingEntity(
                            valueMgDl = mgDl,
                            originalValue = mgDl,
                            originalUnitCode = "mg/dL",
                            source = GlucoseSource.IMPORTED.name,
                            period = period.name,
                            measuredAtMillis = ts,
                            receivedAtMillis = System.currentTimeMillis(),
                            notes = note,
                        )
                    )
                    imported++
                }
            }
        }
        dao.insertSyncLog(
            SyncLogEntity(
                sourceName = sourceLabel,
                action = "استيراد ملف CSV محلي",
                importedCount = imported,
                duplicateCount = duplicates,
                status = if (imported > 0) "SUCCESS" else "INFO",
                details = "تم استيراد $imported قراءة وتخطي $duplicates مكررة.",
            )
        )
        return imported to duplicates
    }

    suspend fun getAllReadingsOnce() = dao.getAllReadingsOnce()
    suspend fun getAllMealsOnce() = dao.getAllMealsOnce()
    suspend fun getAllMedicationsOnce() = dao.getAllMedicationsOnce()
    suspend fun getAllMedicationLogsOnce() = dao.getAllMedicationLogsOnce()
    suspend fun getAllActivitiesOnce() = dao.getAllActivitiesOnce()
    suspend fun getAllSymptomsOnce() = dao.getAllSymptomsOnce()
    suspend fun getAllLabsOnce() = dao.getAllLabsOnce()
    suspend fun getAllAppointmentsOnce() = dao.getAllAppointmentsOnce()
    suspend fun getAllNotesOnce() = dao.getAllNotesOnce()
    suspend fun getAllSleepLogsOnce() = dao.getAllSleepLogsOnce()
    suspend fun getAllRemindersOnce() = dao.getAllRemindersOnce()

    suspend fun restoreSnapshot(
        readings: List<GlucoseReadingEntity>,
        meals: List<MealEntity>,
        medications: List<MedicationEntity>,
        medLogs: List<MedicationLogEntity>,
        activities: List<ActivityLogEntity>,
        symptoms: List<SymptomLogEntity>,
        labs: List<LabResultEntity>,
        appointments: List<AppointmentEntity>,
        notes: List<NoteEntity> = emptyList(),
        sleepLogs: List<SleepLogEntity> = emptyList(),
        reminders: List<ReminderEntity> = emptyList(),
    ) {
        dao.clearReadings()
        dao.clearMeals()
        dao.clearMedications()
        dao.clearMedicationLogs()
        dao.clearActivities()
        dao.clearSymptoms()
        dao.clearLabs()
        dao.clearAppointments()
        dao.clearNotes()
        dao.clearSleepLogs()
        dao.clearReminders()
        readings.forEach { dao.insertReading(it) }
        meals.forEach { dao.insertMeal(it) }
        medications.forEach { dao.insertMedication(it) }
        medLogs.forEach { dao.insertMedicationLog(it) }
        activities.forEach { dao.insertActivity(it) }
        symptoms.forEach { dao.insertSymptom(it) }
        labs.forEach { dao.insertLab(it) }
        appointments.forEach { dao.insertAppointment(it) }
        notes.forEach { dao.insertNote(it) }
        sleepLogs.forEach { dao.insertSleepLog(it) }
        reminders.forEach { dao.insertReminder(it) }
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
}
