package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AssistantMessageEntity
import com.example.data.db.EmergencyIncidentEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.ReadingAuditEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SyncLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class DecryptedBackup(
    val exportedAtMillis: Long,
    val readings: List<GlucoseReadingEntity>,
    val meals: List<MealEntity>,
    val medications: List<MedicationEntity>,
    val medLogs: List<MedicationLogEntity>,
    val activities: List<ActivityLogEntity>,
    val symptoms: List<SymptomLogEntity>,
    val labs: List<LabResultEntity>,
    val appointments: List<AppointmentEntity>,
    val notes: List<NoteEntity> = emptyList(),
    val sleepLogs: List<SleepLogEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val auditLogs: List<ReadingAuditEntity> = emptyList(),
    val sensors: List<SensorDeviceEntity> = emptyList(),
    val alerts: List<AlertRecordEntity> = emptyList(),
    val incidents: List<EmergencyIncidentEntity> = emptyList(),
    val emergencyProfile: EmergencyProfileEntity? = null,
    val assistantMessages: List<AssistantMessageEntity> = emptyList(),
    val syncLogs: List<SyncLogEntity> = emptyList(),
)

/**
 * Local password-encrypted backup using PBKDF2WithHmacSHA256 + AES-256-GCM.
 */
object EncryptedBackupManager {
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val bytes = factory.generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun createEncryptedBackupFile(
        context: Context,
        password: String,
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
        auditLogs: List<ReadingAuditEntity> = emptyList(),
        sensors: List<SensorDeviceEntity> = emptyList(),
        alerts: List<AlertRecordEntity> = emptyList(),
        incidents: List<EmergencyIncidentEntity> = emptyList(),
        emergencyProfile: EmergencyProfileEntity? = null,
        assistantMessages: List<AssistantMessageEntity> = emptyList(),
        syncLogs: List<SyncLogEntity> = emptyList(),
    ): Uri {
        val root = JSONObject().apply {
            put("app", "SUKKARI")
            put("version", 2)
            put("exportedAtMillis", System.currentTimeMillis())
            put("readings", JSONArray().apply {
                readings.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("valueMgDl", r.valueMgDl)
                        put("originalValue", r.originalValue)
                        put("originalUnitCode", r.originalUnitCode)
                        put("source", r.source)
                        put("period", r.period)
                        put("trend", r.trend)
                        put("measuredAtMillis", r.measuredAtMillis)
                        put("receivedAtMillis", r.receivedAtMillis)
                        put("rateMgDlPerMin", r.rateMgDlPerMin ?: JSONObject.NULL)
                        put("isDeleted", r.isDeleted)
                        put("notes", r.notes)
                    })
                }
            })
            put("meals", JSONArray().apply {
                meals.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("mealType", m.mealType)
                        put("itemsSummary", m.itemsSummary)
                        put("carbsGrams", m.carbsGrams)
                        put("calories", m.calories)
                        put("proteinGrams", m.proteinGrams)
                        put("fatGrams", m.fatGrams)
                        put("fiberGrams", m.fiberGrams)
                        put("photoUri", m.photoUri ?: JSONObject.NULL)
                        put("isFavorite", m.isFavorite)
                        put("timestampMillis", m.timestampMillis)
                        put("notes", m.notes)
                    })
                }
            })
            put("medications", JSONArray().apply {
                medications.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("genericName", m.genericName)
                        put("strength", m.strength)
                        put("form", m.form)
                        put("prescribedDose", m.prescribedDose)
                        put("instructions", m.instructions)
                        put("scheduledTimeLabel", m.scheduledTimeLabel)
                        put("startDateMillis", m.startDateMillis)
                        put("endDateMillis", m.endDateMillis ?: JSONObject.NULL)
                        put("notes", m.notes)
                        put("stockCount", m.stockCount)
                        put("lowStockThreshold", m.lowStockThreshold)
                        put("isActive", m.isActive)
                    })
                }
            })
            put("medLogs", JSONArray().apply {
                medLogs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("medicationId", l.medicationId)
                        put("medicationName", l.medicationName)
                        put("action", l.action)
                        put("timestampMillis", l.timestampMillis)
                        put("notes", l.notes)
                    })
                }
            })
            put("activities", JSONArray().apply {
                activities.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("activityType", a.activityType)
                        put("durationMinutes", a.durationMinutes)
                        put("intensity", a.intensity)
                        put("startTimeMillis", a.startTimeMillis)
                        put("preGlucoseMgDl", a.preGlucoseMgDl ?: JSONObject.NULL)
                        put("postGlucoseMgDl", a.postGlucoseMgDl ?: JSONObject.NULL)
                        put("notes", a.notes)
                    })
                }
            })
            put("symptoms", JSONArray().apply {
                symptoms.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("symptomName", s.symptomName)
                        put("severity", s.severity)
                        put("durationMinutes", s.durationMinutes)
                        put("timestampMillis", s.timestampMillis)
                        put("nearestGlucoseMgDl", s.nearestGlucoseMgDl ?: JSONObject.NULL)
                        put("nearestMealName", s.nearestMealName)
                        put("nearestActivityName", s.nearestActivityName)
                        put("notes", s.notes)
                    })
                }
            })
            put("labs", JSONArray().apply {
                labs.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("testName", l.testName)
                        put("category", l.category)
                        put("resultValue", l.resultValue)
                        put("unit", l.unit)
                        put("refLow", l.refLow ?: JSONObject.NULL)
                        put("refHigh", l.refHigh ?: JSONObject.NULL)
                        put("testDateMillis", l.testDateMillis)
                        put("labName", l.labName)
                        put("attachmentUri", l.attachmentUri ?: JSONObject.NULL)
                        put("notes", l.notes)
                    })
                }
            })
            put("appointments", JSONArray().apply {
                appointments.forEach { ap ->
                    put(JSONObject().apply {
                        put("id", ap.id)
                        put("title", ap.title)
                        put("category", ap.category)
                        put("dateTimeMillis", ap.dateTimeMillis)
                        put("doctorOrLocation", ap.doctorOrLocation)
                        put("notes", ap.notes)
                        put("doctorQuestions", ap.doctorQuestions)
                        put("isCompleted", ap.isCompleted)
                    })
                }
            })
            put("notes", JSONArray().apply {
                notes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("text", n.text)
                        put("timestampMillis", n.timestampMillis)
                        put("linkedType", n.linkedType)
                        put("linkedLabel", n.linkedLabel)
                    })
                }
            })
            put("sleepLogs", JSONArray().apply {
                sleepLogs.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("bedTimeLabel", s.bedTimeLabel)
                        put("wakeTimeLabel", s.wakeTimeLabel)
                        put("durationMinutes", s.durationMinutes)
                        put("qualityRating", s.qualityRating)
                        put("timestampMillis", s.timestampMillis)
                        put("notes", s.notes)
                    })
                }
            })
            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("category", r.category)
                        put("title", r.title)
                        put("hour", r.hour)
                        put("minute", r.minute)
                        put("repeatDaysLabel", r.repeatDaysLabel)
                        put("isEnabled", r.isEnabled)
                        put("vibrate", r.vibrate)
                    })
                }
            })
            put("auditLogs", JSONArray().apply {
                auditLogs.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("readingId", a.readingId)
                        put("action", a.action)
                        put("previousValueMgDl", a.previousValueMgDl ?: JSONObject.NULL)
                        put("newValueMgDl", a.newValueMgDl ?: JSONObject.NULL)
                        put("note", a.note)
                        put("timestampMillis", a.timestampMillis)
                    })
                }
            })
            put("sensors", JSONArray().apply {
                sensors.forEach { sensor ->
                    put(JSONObject().apply {
                        put("id", sensor.id)
                        put("name", sensor.name)
                        put("manufacturer", sensor.manufacturer)
                        put("sensorType", sensor.sensorType)
                        put("modelNumber", sensor.modelNumber)
                        put("serialNote", sensor.serialNote)
                        put("startedAtMillis", sensor.startedAtMillis)
                        put("warmupMinutes", sensor.warmupMinutes)
                        put("expectedLifeDays", sensor.expectedLifeDays)
                        put("removedAtMillis", sensor.removedAtMillis ?: JSONObject.NULL)
                        put("removalReason", sensor.removalReason)
                        put("isActive", sensor.isActive)
                        put("notes", sensor.notes)
                    })
                }
            })
            put("alerts", JSONArray().apply {
                alerts.forEach { alert ->
                    put(JSONObject().apply {
                        put("id", alert.id)
                        put("ruleType", alert.ruleType)
                        put("severity", alert.severity)
                        put("title", alert.title)
                        put("message", alert.message)
                        put("glucoseMgDl", alert.glucoseMgDl ?: JSONObject.NULL)
                        put("source", alert.source)
                        put("timestampMillis", alert.timestampMillis)
                        put("isRead", alert.isRead)
                    })
                }
            })
            put("incidents", JSONArray().apply {
                incidents.forEach { incident ->
                    put(JSONObject().apply {
                        put("id", incident.id)
                        put("timestampMillis", incident.timestampMillis)
                        put("eventType", incident.eventType)
                        put("glucoseMgDl", incident.glucoseMgDl ?: JSONObject.NULL)
                        put("readingSource", incident.readingSource)
                        put("symptoms", incident.symptoms)
                        put("actionTaken", incident.actionTaken)
                        put("notes", incident.notes)
                    })
                }
            })
            put("emergencyProfile", emergencyProfile?.let { profile ->
                JSONObject().apply {
                    put("id", profile.id)
                    put("patientName", profile.patientName)
                    put("diabetesType", profile.diabetesType)
                    put("allergies", profile.allergies)
                    put("currentMedsSummary", profile.currentMedsSummary)
                    put("doctorName", profile.doctorName)
                    put("doctorPhone", profile.doctorPhone)
                    put("emergencyContactName", profile.emergencyContactName)
                    put("emergencyContactPhone", profile.emergencyContactPhone)
                    put("hypoPlan", profile.hypoPlan)
                    put("hyperPlan", profile.hyperPlan)
                    put("generalNotes", profile.generalNotes)
                }
            } ?: JSONObject.NULL)
            put("assistantMessages", JSONArray().apply {
                assistantMessages.forEach { msg ->
                    put(JSONObject().apply {
                        put("id", msg.id)
                        put("isUser", msg.isUser)
                        put("content", msg.content)
                        put("sourceTitle", msg.sourceTitle)
                        put("sourceUrl", msg.sourceUrl)
                        put("sourceUpdated", msg.sourceUpdated)
                        put("safetyNote", msg.safetyNote)
                        put("timestampMillis", msg.timestampMillis)
                    })
                }
            })
            put("syncLogs", JSONArray().apply {
                syncLogs.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("sourceName", log.sourceName)
                        put("action", log.action)
                        put("importedCount", log.importedCount)
                        put("duplicateCount", log.duplicateCount)
                        put("status", log.status)
                        put("details", log.details)
                        put("timestampMillis", log.timestampMillis)
                    })
                }
            })
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(root.toString().toByteArray(Charsets.UTF_8))

        val envelope = JSONObject().apply {
            put("format", "SUKKARI_AES256GCM_V2")
            put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            put("payload", Base64.encodeToString(cipherText, Base64.NO_WRAP))
        }

        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val outFile = File(dir, "sukkari_backup_${System.currentTimeMillis()}.skbak")
        outFile.writeText(envelope.toString(), Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun decryptBackup(encryptedText: String, password: String): DecryptedBackup {
        val env = JSONObject(encryptedText)
        val format = env.optString("format")
        require(format == "SUKKARI_AES256GCM_V1" || format == "SUKKARI_AES256GCM_V2") {
            "صيغة النسخة الاحتياطية غير مدعومة"
        }
        val salt = Base64.decode(env.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(env.getString("iv"), Base64.NO_WRAP)
        val payload = Base64.decode(env.getString("payload"), Base64.NO_WRAP)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plain = String(cipher.doFinal(payload), Charsets.UTF_8)
        val root = JSONObject(plain)
        require(root.optString("app") == "SUKKARI") { "ملف غير صالح" }

        val readings = buildList {
            val arr = root.optJSONArray("readings") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    GlucoseReadingEntity(
                        id = o.optLong("id", 0L),
                        valueMgDl = o.getDouble("valueMgDl"),
                        originalValue = o.getDouble("originalValue"),
                        originalUnitCode = o.getString("originalUnitCode"),
                        source = o.getString("source"),
                        period = o.getString("period"),
                        trend = o.optString("trend", "UNKNOWN"),
                        measuredAtMillis = o.getLong("measuredAtMillis"),
                        receivedAtMillis = o.optLong("receivedAtMillis", o.getLong("measuredAtMillis")),
                        rateMgDlPerMin = if (o.isNull("rateMgDlPerMin")) null else o.getDouble("rateMgDlPerMin"),
                        isDeleted = o.optBoolean("isDeleted", false),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val meals = buildList {
            val arr = root.optJSONArray("meals") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    MealEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        mealType = o.getString("mealType"),
                        itemsSummary = o.optString("itemsSummary", ""),
                        carbsGrams = o.getDouble("carbsGrams"),
                        calories = o.getDouble("calories"),
                        proteinGrams = o.getDouble("proteinGrams"),
                        fatGrams = o.getDouble("fatGrams"),
                        fiberGrams = o.getDouble("fiberGrams"),
                        photoUri = if (o.isNull("photoUri")) null else o.getString("photoUri"),
                        isFavorite = o.optBoolean("isFavorite", false),
                        timestampMillis = o.getLong("timestampMillis"),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val meds = buildList {
            val arr = root.optJSONArray("medications") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    MedicationEntity(
                        id = o.optLong("id", 0L),
                        name = o.getString("name"),
                        genericName = o.optString("genericName", ""),
                        strength = o.optString("strength", ""),
                        form = o.optString("form", "أقراص"),
                        prescribedDose = o.optString("prescribedDose", ""),
                        instructions = o.optString("instructions", ""),
                        scheduledTimeLabel = o.optString("scheduledTimeLabel", ""),
                        startDateMillis = o.optLong("startDateMillis", System.currentTimeMillis()),
                        endDateMillis = if (o.isNull("endDateMillis")) null else o.getLong("endDateMillis"),
                        notes = o.optString("notes", ""),
                        stockCount = o.optInt("stockCount", 30),
                        lowStockThreshold = o.optInt("lowStockThreshold", 7),
                        isActive = o.optBoolean("isActive", true),
                    )
                )
            }
        }
        val medLogs = buildList {
            val arr = root.optJSONArray("medLogs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    MedicationLogEntity(
                        id = o.optLong("id", 0L),
                        medicationId = o.optLong("medicationId", 0),
                        medicationName = o.getString("medicationName"),
                        action = o.getString("action"),
                        timestampMillis = o.getLong("timestampMillis"),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val activities = buildList {
            val arr = root.optJSONArray("activities") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ActivityLogEntity(
                        id = o.optLong("id", 0L),
                        activityType = o.getString("activityType"),
                        durationMinutes = o.getInt("durationMinutes"),
                        intensity = o.getString("intensity"),
                        startTimeMillis = o.getLong("startTimeMillis"),
                        preGlucoseMgDl = if (o.isNull("preGlucoseMgDl")) null else o.getDouble("preGlucoseMgDl"),
                        postGlucoseMgDl = if (o.isNull("postGlucoseMgDl")) null else o.getDouble("postGlucoseMgDl"),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val symptoms = buildList {
            val arr = root.optJSONArray("symptoms") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SymptomLogEntity(
                        id = o.optLong("id", 0L),
                        symptomName = o.getString("symptomName"),
                        severity = o.getInt("severity"),
                        durationMinutes = o.getInt("durationMinutes"),
                        timestampMillis = o.getLong("timestampMillis"),
                        nearestGlucoseMgDl = if (o.isNull("nearestGlucoseMgDl")) null else o.getDouble("nearestGlucoseMgDl"),
                        nearestMealName = o.optString("nearestMealName", ""),
                        nearestActivityName = o.optString("nearestActivityName", ""),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val labs = buildList {
            val arr = root.optJSONArray("labs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    LabResultEntity(
                        id = o.optLong("id", 0L),
                        testName = o.getString("testName"),
                        category = o.getString("category"),
                        resultValue = o.getDouble("resultValue"),
                        unit = o.getString("unit"),
                        refLow = if (o.isNull("refLow")) null else o.getDouble("refLow"),
                        refHigh = if (o.isNull("refHigh")) null else o.getDouble("refHigh"),
                        testDateMillis = o.getLong("testDateMillis"),
                        labName = o.optString("labName", ""),
                        attachmentUri = if (o.isNull("attachmentUri")) null else o.getString("attachmentUri"),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val appointments = buildList {
            val arr = root.optJSONArray("appointments") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    AppointmentEntity(
                        id = o.optLong("id", 0L),
                        title = o.getString("title"),
                        category = o.getString("category"),
                        dateTimeMillis = o.getLong("dateTimeMillis"),
                        doctorOrLocation = o.optString("doctorOrLocation", ""),
                        notes = o.optString("notes", ""),
                        doctorQuestions = o.optString("doctorQuestions", ""),
                        isCompleted = o.optBoolean("isCompleted", false),
                    )
                )
            }
        }
        val notes = buildList {
            val arr = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    NoteEntity(
                        id = o.optLong("id", 0L),
                        text = o.getString("text"),
                        timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        linkedType = o.optString("linkedType", "NONE"),
                        linkedLabel = o.optString("linkedLabel", ""),
                    )
                )
            }
        }
        val sleepLogs = buildList {
            val arr = root.optJSONArray("sleepLogs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SleepLogEntity(
                        id = o.optLong("id", 0L),
                        bedTimeLabel = o.optString("bedTimeLabel", "11:00 م"),
                        wakeTimeLabel = o.optString("wakeTimeLabel", "06:30 ص"),
                        durationMinutes = o.optInt("durationMinutes", 420),
                        qualityRating = o.optInt("qualityRating", 3),
                        timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                        notes = o.optString("notes", ""),
                    )
                )
            }
        }
        val reminders = buildList {
            val arr = root.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ReminderEntity(
                        id = o.optLong("id", 0L),
                        category = o.optString("category", "قياس السكر"),
                        title = o.getString("title"),
                        hour = o.optInt("hour", 8),
                        minute = o.optInt("minute", 0),
                        repeatDaysLabel = o.optString("repeatDaysLabel", "يومياً"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        vibrate = o.optBoolean("vibrate", true),
                    )
                )
            }
        }
        val auditLogs = buildList {
            val arr = root.optJSONArray("auditLogs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(ReadingAuditEntity(
                    id = o.optLong("id", 0L),
                    readingId = o.getLong("readingId"),
                    action = o.getString("action"),
                    previousValueMgDl = if (o.isNull("previousValueMgDl")) null else o.getDouble("previousValueMgDl"),
                    newValueMgDl = if (o.isNull("newValueMgDl")) null else o.getDouble("newValueMgDl"),
                    note = o.optString("note", ""),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                ))
            }
        }
        val sensors = buildList {
            val arr = root.optJSONArray("sensors") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(SensorDeviceEntity(
                    id = o.optLong("id", 0L),
                    name = o.getString("name"),
                    manufacturer = o.getString("manufacturer"),
                    sensorType = o.getString("sensorType"),
                    modelNumber = o.optString("modelNumber", ""),
                    serialNote = o.optString("serialNote", ""),
                    startedAtMillis = o.getLong("startedAtMillis"),
                    warmupMinutes = o.optInt("warmupMinutes", 60),
                    expectedLifeDays = o.optInt("expectedLifeDays", 14),
                    removedAtMillis = if (o.isNull("removedAtMillis")) null else o.getLong("removedAtMillis"),
                    removalReason = o.optString("removalReason", ""),
                    isActive = o.optBoolean("isActive", true),
                    notes = o.optString("notes", ""),
                ))
            }
        }
        val alerts = buildList {
            val arr = root.optJSONArray("alerts") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(AlertRecordEntity(
                    id = o.optLong("id", 0L),
                    ruleType = o.getString("ruleType"),
                    severity = o.getString("severity"),
                    title = o.getString("title"),
                    message = o.getString("message"),
                    glucoseMgDl = if (o.isNull("glucoseMgDl")) null else o.getDouble("glucoseMgDl"),
                    source = o.optString("source", "SYSTEM"),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                    isRead = o.optBoolean("isRead", false),
                ))
            }
        }
        val incidents = buildList {
            val arr = root.optJSONArray("incidents") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(EmergencyIncidentEntity(
                    id = o.optLong("id", 0L),
                    timestampMillis = o.getLong("timestampMillis"),
                    eventType = o.getString("eventType"),
                    glucoseMgDl = if (o.isNull("glucoseMgDl")) null else o.getDouble("glucoseMgDl"),
                    readingSource = o.optString("readingSource", ""),
                    symptoms = o.optString("symptoms", ""),
                    actionTaken = o.optString("actionTaken", ""),
                    notes = o.optString("notes", ""),
                ))
            }
        }
        val emergencyProfile = root.optJSONObject("emergencyProfile")?.let { o ->
            EmergencyProfileEntity(
                id = o.optInt("id", 1),
                patientName = o.optString("patientName", ""),
                diabetesType = o.optString("diabetesType", "غير محدد"),
                allergies = o.optString("allergies", ""),
                currentMedsSummary = o.optString("currentMedsSummary", ""),
                doctorName = o.optString("doctorName", ""),
                doctorPhone = o.optString("doctorPhone", ""),
                emergencyContactName = o.optString("emergencyContactName", ""),
                emergencyContactPhone = o.optString("emergencyContactPhone", ""),
                hypoPlan = o.optString("hypoPlan", ""),
                hyperPlan = o.optString("hyperPlan", ""),
                generalNotes = o.optString("generalNotes", ""),
            )
        }
        val assistantMessages = buildList {
            val arr = root.optJSONArray("assistantMessages") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(AssistantMessageEntity(
                    id = o.optLong("id", 0L),
                    isUser = o.getBoolean("isUser"),
                    content = o.getString("content"),
                    sourceTitle = o.optString("sourceTitle", ""),
                    sourceUrl = o.optString("sourceUrl", ""),
                    sourceUpdated = o.optString("sourceUpdated", ""),
                    safetyNote = o.optString("safetyNote", ""),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                ))
            }
        }
        val syncLogs = buildList {
            val arr = root.optJSONArray("syncLogs") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(SyncLogEntity(
                    id = o.optLong("id", 0L),
                    sourceName = o.getString("sourceName"),
                    action = o.getString("action"),
                    importedCount = o.optInt("importedCount", 0),
                    duplicateCount = o.optInt("duplicateCount", 0),
                    status = o.getString("status"),
                    details = o.optString("details", ""),
                    timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                ))
            }
        }

        return DecryptedBackup(
            exportedAtMillis = root.optLong("exportedAtMillis", 0),
            readings = readings,
            meals = meals,
            medications = meds,
            medLogs = medLogs,
            activities = activities,
            symptoms = symptoms,
            labs = labs,
            appointments = appointments,
            notes = notes,
            sleepLogs = sleepLogs,
            reminders = reminders,
            auditLogs = auditLogs,
            sensors = sensors,
            alerts = alerts,
            incidents = incidents,
            emergencyProfile = emergencyProfile,
            assistantMessages = assistantMessages,
            syncLogs = syncLogs,
        )
    }
}
