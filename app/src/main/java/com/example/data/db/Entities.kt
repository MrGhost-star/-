package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "glucose_readings")
data class GlucoseReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val valueMgDl: Double,
    val originalValue: Double,
    val originalUnitCode: String,
    val source: String, // GlucoseSource.name
    val period: String, // ReadingPeriod.name
    val trend: String = "UNKNOWN", // TrendDirection.name
    val rateMgDlPerMin: Double? = null,
    val measuredAtMillis: Long,
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
    val isDeleted: Boolean = false,
)

@Entity(tableName = "reading_audit_logs")
data class ReadingAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val readingId: Long,
    val action: String, // CREATED, UPDATED, DELETED
    val previousValueMgDl: Double?,
    val newValueMgDl: Double?,
    val note: String,
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mealType: String, // MealType.name
    val itemsSummary: String,
    val carbsGrams: Double,
    val calories: Double,
    val proteinGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val photoUri: String? = null,
    val isFavorite: Boolean = false,
    val timestampMillis: Long,
    val notes: String = "",
)

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val genericName: String = "",
    val strength: String = "",
    val form: String = "أقراص",
    val prescribedDose: String = "",
    val instructions: String = "",
    val scheduledTimeLabel: String = "08:00 ص",
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long? = null,
    val stockCount: Int = 30,
    val lowStockThreshold: Int = 7,
    val isActive: Boolean = true,
    val notes: String = "",
)

@Entity(tableName = "medication_logs")
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicationId: Long,
    val medicationName: String,
    val action: String, // TAKEN, MISSED, SNOOZED
    val timestampMillis: Long,
    val notes: String = "",
)

@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityType: String, // ActivityType.name
    val durationMinutes: Int,
    val intensity: String, // ActivityIntensity.name
    val startTimeMillis: Long,
    val preGlucoseMgDl: Double? = null,
    val postGlucoseMgDl: Double? = null,
    val notes: String = "",
)

@Entity(tableName = "symptom_logs")
data class SymptomLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symptomName: String,
    val severity: Int, // 1..5
    val durationMinutes: Int,
    val timestampMillis: Long,
    val nearestGlucoseMgDl: Double? = null,
    val nearestMealName: String = "",
    val nearestActivityName: String = "",
    val notes: String = "",
)

@Entity(tableName = "sensor_devices")
data class SensorDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val manufacturer: String,
    val sensorType: String, // SensorType.name
    val modelNumber: String,
    val serialNote: String = "",
    val startedAtMillis: Long,
    val warmupMinutes: Int = 60,
    val expectedLifeDays: Int = 14,
    val removedAtMillis: Long? = null,
    val removalReason: String = "",
    val isActive: Boolean = true,
    val notes: String = "",
)

@Entity(tableName = "alert_records")
data class AlertRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // AlertRuleType.name
    val severity: String, // AlertSeverity.name
    val title: String,
    val message: String,
    val glucoseMgDl: Double? = null,
    val source: String = "SYSTEM",
    val timestampMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
)

@Entity(tableName = "lab_results")
data class LabResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val testName: String,
    val category: String,
    val resultValue: Double,
    val unit: String,
    val refLow: Double? = null,
    val refHigh: Double? = null,
    val testDateMillis: Long,
    val labName: String = "",
    val attachmentUri: String? = null,
    val notes: String = "",
)

@Entity(tableName = "appointments")
data class AppointmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val dateTimeMillis: Long,
    val doctorOrLocation: String = "",
    val notes: String = "",
    val doctorQuestions: String = "",
    val isCompleted: Boolean = false,
)

@Entity(tableName = "emergency_incidents")
data class EmergencyIncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val eventType: String, // HYPO, HYPER, OTHER
    val glucoseMgDl: Double? = null,
    val readingSource: String = "",
    val symptoms: String = "",
    val actionTaken: String = "",
    val notes: String = "",
)

@Entity(tableName = "emergency_profile")
data class EmergencyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val patientName: String = "",
    val diabetesType: String = "غير محدد",
    val allergies: String = "",
    val currentMedsSummary: String = "",
    val doctorName: String = "",
    val doctorPhone: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val hypoPlan: String = "التزم بخطة الطبيب المعالج المعتمدة لحالات انخفاض السكر، وتواصل مع الطوارئ 997 عند فقدان الوعي أو عدم التحسن.",
    val hyperPlan: String = "راجع تعليمات طبيبك المعتمدة لحالات ارتفاع السكر، وتحقق من حداثة القراءة والأعراض المصاحبة قبل أي إجراء.",
    val generalNotes: String = "",
)

@Entity(tableName = "assistant_messages")
data class AssistantMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val content: String,
    val sourceTitle: String = "",
    val sourceUrl: String = "",
    val sourceUpdated: String = "",
    val safetyNote: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val linkedType: String = "NONE", // NONE, READING, MEAL, ACTIVITY, MEDICATION
    val linkedLabel: String = "",
)

@Entity(tableName = "sleep_logs")
data class SleepLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bedTimeLabel: String = "11:00 م",
    val wakeTimeLabel: String = "06:30 ص",
    val durationMinutes: Int,
    val qualityRating: Int, // 1..5
    val timestampMillis: Long = System.currentTimeMillis(),
    val notes: String = "",
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // قياس السكر، الوجبات، الأدوية، النشاط، النوم، التحاليل، المواعيد، المستشعر
    val title: String,
    val hour: Int,
    val minute: Int,
    val repeatDaysLabel: String = "يومياً",
    val isEnabled: Boolean = true,
    val vibrate: Boolean = true,
)

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceName: String,
    val action: String,
    val importedCount: Int = 0,
    val duplicateCount: Int = 0,
    val status: String, // SUCCESS, INFO, ERROR
    val details: String = "",
    val timestampMillis: Long = System.currentTimeMillis(),
)

