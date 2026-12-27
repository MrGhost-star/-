package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SukkariDao {
    // Glucose Readings
    @Query("SELECT * FROM glucose_readings WHERE isDeleted = 0 ORDER BY measuredAtMillis DESC")
    fun observeReadings(): Flow<List<GlucoseReadingEntity>>

    @Query("SELECT * FROM glucose_readings WHERE isDeleted = 0 ORDER BY measuredAtMillis DESC")
    suspend fun getAllReadingsOnce(): List<GlucoseReadingEntity>

    @Query("SELECT * FROM glucose_readings ORDER BY measuredAtMillis DESC")
    suspend fun getAllReadingsForBackup(): List<GlucoseReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReading(reading: GlucoseReadingEntity): Long

    @Update
    suspend fun updateReading(reading: GlucoseReadingEntity)

    @Query("UPDATE glucose_readings SET isDeleted = 1 WHERE id = :id")
    suspend fun softDeleteReading(id: Long)

    // Audit Logs
    @Query("SELECT * FROM reading_audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<ReadingAuditEntity>>

    @Insert
    suspend fun insertAuditLog(log: ReadingAuditEntity)

    // Meals
    @Query("SELECT * FROM meals ORDER BY timestampMillis DESC")
    fun observeMeals(): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals ORDER BY timestampMillis DESC")
    suspend fun getAllMealsOnce(): List<MealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEntity): Long

    @Update
    suspend fun updateMeal(meal: MealEntity)

    @Delete
    suspend fun deleteMeal(meal: MealEntity)

    // Medications
    @Query("SELECT * FROM medications ORDER BY isActive DESC, id DESC")
    fun observeMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications")
    suspend fun getAllMedicationsOnce(): List<MedicationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(med: MedicationEntity): Long

    @Update
    suspend fun updateMedication(med: MedicationEntity)

    @Delete
    suspend fun deleteMedication(med: MedicationEntity)

    // Medication Logs
    @Query("SELECT * FROM medication_logs ORDER BY timestampMillis DESC")
    fun observeMedicationLogs(): Flow<List<MedicationLogEntity>>

    @Query("SELECT * FROM medication_logs ORDER BY timestampMillis DESC")
    suspend fun getAllMedicationLogsOnce(): List<MedicationLogEntity>

    @Insert
    suspend fun insertMedicationLog(log: MedicationLogEntity): Long

    // Activities
    @Query("SELECT * FROM activity_logs ORDER BY startTimeMillis DESC")
    fun observeActivities(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY startTimeMillis DESC")
    suspend fun getAllActivitiesOnce(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityLogEntity): Long

    @Delete
    suspend fun deleteActivity(activity: ActivityLogEntity)

    // Symptoms
    @Query("SELECT * FROM symptom_logs ORDER BY timestampMillis DESC")
    fun observeSymptoms(): Flow<List<SymptomLogEntity>>

    @Query("SELECT * FROM symptom_logs ORDER BY timestampMillis DESC")
    suspend fun getAllSymptomsOnce(): List<SymptomLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSymptom(symptom: SymptomLogEntity): Long

    @Delete
    suspend fun deleteSymptom(symptom: SymptomLogEntity)

    // Sensors & Devices
    @Query("SELECT * FROM sensor_devices ORDER BY isActive DESC, startedAtMillis DESC")
    fun observeSensors(): Flow<List<SensorDeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSensor(sensor: SensorDeviceEntity): Long

    @Update
    suspend fun updateSensor(sensor: SensorDeviceEntity)

    @Delete
    suspend fun deleteSensor(sensor: SensorDeviceEntity)

    // Alerts
    @Query("SELECT * FROM alert_records ORDER BY timestampMillis DESC")
    fun observeAlerts(): Flow<List<AlertRecordEntity>>

    @Insert
    suspend fun insertAlert(alert: AlertRecordEntity): Long

    @Query("UPDATE alert_records SET isRead = 1 WHERE id = :id")
    suspend fun markAlertRead(id: Long)

    @Query("UPDATE alert_records SET isRead = 1")
    suspend fun markAllAlertsRead()

    // Lab Results
    @Query("SELECT * FROM lab_results ORDER BY testDateMillis DESC")
    fun observeLabs(): Flow<List<LabResultEntity>>

    @Query("SELECT * FROM lab_results ORDER BY testDateMillis DESC")
    suspend fun getAllLabsOnce(): List<LabResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLab(lab: LabResultEntity): Long

    @Delete
    suspend fun deleteLab(lab: LabResultEntity)

    // Appointments
    @Query("SELECT * FROM appointments ORDER BY dateTimeMillis ASC")
    fun observeAppointments(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments ORDER BY dateTimeMillis ASC")
    suspend fun getAllAppointmentsOnce(): List<AppointmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: AppointmentEntity): Long

    @Update
    suspend fun updateAppointment(appointment: AppointmentEntity)

    @Delete
    suspend fun deleteAppointment(appointment: AppointmentEntity)

    // Emergency Incidents & Profile
    @Query("SELECT * FROM emergency_incidents ORDER BY timestampMillis DESC")
    fun observeIncidents(): Flow<List<EmergencyIncidentEntity>>

    @Insert
    suspend fun insertIncident(incident: EmergencyIncidentEntity): Long

    @Query("SELECT * FROM emergency_profile WHERE id = 1")
    fun observeEmergencyProfile(): Flow<EmergencyProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveEmergencyProfile(profile: EmergencyProfileEntity)

    // Assistant Messages
    @Query("SELECT * FROM assistant_messages ORDER BY timestampMillis ASC")
    fun observeAssistantMessages(): Flow<List<AssistantMessageEntity>>

    @Insert
    suspend fun insertAssistantMessage(msg: AssistantMessageEntity): Long

    @Query("DELETE FROM assistant_messages")
    suspend fun clearAssistantMessages()

    // Complete encrypted backup snapshot readers.
    @Query("SELECT * FROM reading_audit_logs ORDER BY timestampMillis ASC")
    suspend fun getAllAuditLogsOnce(): List<ReadingAuditEntity>

    @Query("SELECT * FROM sensor_devices ORDER BY startedAtMillis ASC")
    suspend fun getAllSensorsOnce(): List<SensorDeviceEntity>

    @Query("SELECT * FROM alert_records ORDER BY timestampMillis ASC")
    suspend fun getAllAlertsOnce(): List<AlertRecordEntity>

    @Query("SELECT * FROM emergency_incidents ORDER BY timestampMillis ASC")
    suspend fun getAllIncidentsOnce(): List<EmergencyIncidentEntity>

    @Query("SELECT * FROM emergency_profile WHERE id = 1")
    suspend fun getEmergencyProfileOnce(): EmergencyProfileEntity?

    @Query("SELECT * FROM assistant_messages ORDER BY timestampMillis ASC")
    suspend fun getAllAssistantMessagesOnce(): List<AssistantMessageEntity>

    @Query("SELECT * FROM sync_logs ORDER BY timestampMillis ASC")
    suspend fun getAllSyncLogsOnce(): List<SyncLogEntity>

    // Bulk Clear (for verified backup restore)
    @Query("DELETE FROM glucose_readings")
    suspend fun clearReadings()

    @Query("DELETE FROM reading_audit_logs")
    suspend fun clearAuditLogs()

    @Query("DELETE FROM sensor_devices")
    suspend fun clearSensors()

    @Query("DELETE FROM alert_records")
    suspend fun clearAlerts()

    @Query("DELETE FROM emergency_incidents")
    suspend fun clearIncidents()

    @Query("DELETE FROM emergency_profile")
    suspend fun clearEmergencyProfile()

    @Query("DELETE FROM assistant_messages")
    suspend fun clearAssistantMessagesForRestore()

    @Query("DELETE FROM sync_logs")
    suspend fun clearSyncLogs()


    @Query("DELETE FROM meals")
    suspend fun clearMeals()

    @Query("DELETE FROM medications")
    suspend fun clearMedications()

    @Query("DELETE FROM medication_logs")
    suspend fun clearMedicationLogs()

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivities()

    @Query("DELETE FROM symptom_logs")
    suspend fun clearSymptoms()

    @Query("DELETE FROM lab_results")
    suspend fun clearLabs()

    @Query("DELETE FROM appointments")
    suspend fun clearAppointments()

    // User Notes
    @Query("SELECT * FROM user_notes ORDER BY timestampMillis DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM user_notes ORDER BY timestampMillis DESC")
    suspend fun getAllNotesOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Delete
    suspend fun deleteNote(note: NoteEntity)

    @Query("DELETE FROM user_notes")
    suspend fun clearNotes()

    // Sleep Logs
    @Query("SELECT * FROM sleep_logs ORDER BY timestampMillis DESC")
    fun observeSleepLogs(): Flow<List<SleepLogEntity>>

    @Query("SELECT * FROM sleep_logs ORDER BY timestampMillis DESC")
    suspend fun getAllSleepLogsOnce(): List<SleepLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepLog(log: SleepLogEntity): Long

    @Delete
    suspend fun deleteSleepLog(log: SleepLogEntity)

    @Query("DELETE FROM sleep_logs")
    suspend fun clearSleepLogs()

    // Reminders
    @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC, id DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY hour ASC, minute ASC")
    suspend fun getAllRemindersOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    // Sync & Import Logs
    @Query("SELECT * FROM sync_logs ORDER BY timestampMillis DESC LIMIT 100")
    fun observeSyncLogs(): Flow<List<SyncLogEntity>>

    @Insert
    suspend fun insertSyncLog(log: SyncLogEntity): Long

    /**
     * Replaces every persisted Room table inside a single database transaction.
     * Any failure rolls back the clears and inserts, preserving the previous user data.
     */
    @Transaction
    suspend fun replaceBackupSnapshot(
        readings: List<GlucoseReadingEntity>,
        auditLogs: List<ReadingAuditEntity>,
        meals: List<MealEntity>,
        medications: List<MedicationEntity>,
        medLogs: List<MedicationLogEntity>,
        activities: List<ActivityLogEntity>,
        symptoms: List<SymptomLogEntity>,
        sensors: List<SensorDeviceEntity>,
        alerts: List<AlertRecordEntity>,
        labs: List<LabResultEntity>,
        appointments: List<AppointmentEntity>,
        incidents: List<EmergencyIncidentEntity>,
        emergencyProfile: EmergencyProfileEntity?,
        assistantMessages: List<AssistantMessageEntity>,
        notes: List<NoteEntity>,
        sleepLogs: List<SleepLogEntity>,
        reminders: List<ReminderEntity>,
        syncLogs: List<SyncLogEntity>,
    ) {
        clearReadings()
        clearAuditLogs()
        clearMeals()
        clearMedications()
        clearMedicationLogs()
        clearActivities()
        clearSymptoms()
        clearSensors()
        clearAlerts()
        clearLabs()
        clearAppointments()
        clearIncidents()
        clearEmergencyProfile()
        clearAssistantMessagesForRestore()
        clearNotes()
        clearSleepLogs()
        clearReminders()
        clearSyncLogs()

        readings.forEach { insertReading(it) }
        auditLogs.forEach { insertAuditLog(it) }
        meals.forEach { insertMeal(it) }
        medications.forEach { insertMedication(it) }
        medLogs.forEach { insertMedicationLog(it) }
        activities.forEach { insertActivity(it) }
        symptoms.forEach { insertSymptom(it) }
        sensors.forEach { insertSensor(it) }
        alerts.forEach { insertAlert(it) }
        labs.forEach { insertLab(it) }
        appointments.forEach { insertAppointment(it) }
        incidents.forEach { insertIncident(it) }
        emergencyProfile?.let { saveEmergencyProfile(it) }
        assistantMessages.forEach { insertAssistantMessage(it) }
        notes.forEach { insertNote(it) }
        sleepLogs.forEach { insertSleepLog(it) }
        reminders.forEach { insertReminder(it) }
        syncLogs.forEach { insertSyncLog(it) }
    }
}

