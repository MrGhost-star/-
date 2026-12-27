package com.example.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlertRuleType
import com.example.data.model.DateDisplayMode
import com.example.data.model.GlucoseUnit
import com.example.data.model.ScheduleSlot
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.dataStore by preferencesDataStore(name = "sukkari_prefs")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val unit: GlucoseUnit = GlucoseUnit.MG_DL,
    val targetLowMgDl: Double = 70.0,
    val targetHighMgDl: Double = 180.0,
    val preMealTargetLowMgDl: Double = 80.0,
    val preMealTargetHighMgDl: Double = 130.0,
    val postMealTargetHighMgDl: Double = 180.0,
    val lowThresholdMgDl: Double = 70.0,
    val urgentLowMgDl: Double = 54.0,
    val urgentHighMgDl: Double = 250.0,
    val use24HourFormat: Boolean = false,
    val dateDisplayMode: DateDisplayMode = DateDisplayMode.BOTH,
    val hiddenHomeCards: Set<String> = emptySet(),
    val enabledAlerts: Set<String> = AlertRuleType.entries.map { it.name }.toSet(),
    val criticalOverrideDnd: Boolean = true,
    val alertVibration: Boolean = true,
    val hideSensitiveNotifications: Boolean = false,
    val pinHash: String = "",
    val travelTimeZoneId: String = "Asia/Riyadh",
    val assistantConsentToUseLogs: Boolean = true,
    val familyShareReadings: Boolean = false,
    val familyShareAlerts: Boolean = false,
    val familyShareReports: Boolean = false,
    val ramadanModeEnabled: Boolean = false,
    // Optional doctor-defined bedtime target (0.0 = unset; do not invent a generic range)
    val bedtimeTargetLowMgDl: Double = 0.0,
    val bedtimeTargetHighMgDl: Double = 0.0,
    // SUKKARI DIRECT SENSOR CONNECT (Juggluco local bridge)
    val bridgeBroadcastEnabled: Boolean = true,
    val bridgePollingEnabled: Boolean = false,
    val jugglucoPort: Int = 17580,
    val bridgeForegroundEnabled: Boolean = false,
    val lastSensorName: String = "",
    val lastSensorAddress: String = "",
    val lastSensorReceivedMillis: Long = 0L,
    val lastSensorMeasuredMillis: Long = 0L,
    val lastSensorSourceLabel: String = "",
    // Glucose Schedule customization & reminders
    val enabledScheduleSlots: Set<String> = ScheduleSlot.entries.map { it.name }.toSet(),
    val scheduleSlotReminders: Set<String> = ScheduleSlot.entries.map { it.name }.toSet(),
    val scheduleSlotMinutesEncoded: String = "",
    val medicationRemindersEnabled: Boolean = true,
) {
    fun hasCustomBedtimeTarget(): Boolean =
        bedtimeTargetLowMgDl > 0.0 && bedtimeTargetHighMgDl > bedtimeTargetLowMgDl

    fun minutesForSlot(slot: ScheduleSlot): Int {
        if (scheduleSlotMinutesEncoded.isBlank()) return slot.defaultMinutesOfDay
        return scheduleSlotMinutesEncoded.split(",")
            .mapNotNull { part ->
                val kv = part.split("=")
                if (kv.size == 2) kv[0] to kv[1].toIntOrNull() else null
            }
            .firstOrNull { it.first == slot.name }
            ?.second
            ?.coerceIn(0, 1439)
            ?: slot.defaultMinutesOfDay
    }
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val UNIT = stringPreferencesKey("glucose_unit")
        val TARGET_LOW = doublePreferencesKey("target_low_mgdl")
        val TARGET_HIGH = doublePreferencesKey("target_high_mgdl")
        val PRE_MEAL_LOW = doublePreferencesKey("pre_meal_target_low_mgdl")
        val PRE_MEAL_HIGH = doublePreferencesKey("pre_meal_target_high_mgdl")
        val POST_MEAL_HIGH = doublePreferencesKey("post_meal_target_high_mgdl")
        val LOW_THRESHOLD = doublePreferencesKey("low_threshold_mgdl")
        val URGENT_LOW = doublePreferencesKey("urgent_low_mgdl")
        val URGENT_HIGH = doublePreferencesKey("urgent_high_mgdl")
        val USE_24H = booleanPreferencesKey("use_24h_format")
        val DATE_MODE = stringPreferencesKey("date_display_mode")
        val HIDDEN_CARDS = stringSetPreferencesKey("hidden_home_cards")
        val ENABLED_ALERTS = stringSetPreferencesKey("enabled_alerts")
        val CRITICAL_OVERRIDE_DND = booleanPreferencesKey("critical_override_dnd")
        val ALERT_VIBRATION = booleanPreferencesKey("alert_vibration")
        val HIDE_SENSITIVE_NOTIF = booleanPreferencesKey("hide_sensitive_notif")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val TIME_ZONE = stringPreferencesKey("travel_time_zone")
        val ASSISTANT_LOG_CONSENT = booleanPreferencesKey("assistant_log_consent")
        val FAMILY_SHARE_READINGS = booleanPreferencesKey("family_share_readings")
        val FAMILY_SHARE_ALERTS = booleanPreferencesKey("family_share_alerts")
        val FAMILY_SHARE_REPORTS = booleanPreferencesKey("family_share_reports")
        val RAMADAN_MODE = booleanPreferencesKey("ramadan_mode_enabled")
        val BEDTIME_LOW = doublePreferencesKey("bedtime_target_low_mgdl")
        val BEDTIME_HIGH = doublePreferencesKey("bedtime_target_high_mgdl")
        val BRIDGE_BROADCAST = booleanPreferencesKey("bridge_broadcast_enabled")
        val BRIDGE_POLLING = booleanPreferencesKey("bridge_polling_enabled")
        val JUGGLUCO_PORT = intPreferencesKey("juggluco_local_port")
        val BRIDGE_FG = booleanPreferencesKey("bridge_foreground_enabled")
        val LAST_SENSOR_NAME = stringPreferencesKey("last_sensor_name")
        val LAST_SENSOR_ADDR = stringPreferencesKey("last_sensor_address")
        val LAST_SENSOR_RECV = longPreferencesKey("last_sensor_received_millis")
        val LAST_SENSOR_MEASURED = longPreferencesKey("last_sensor_measured_millis")
        val LAST_SENSOR_SRC = stringPreferencesKey("last_sensor_source_label")
        val ENABLED_SLOTS = stringSetPreferencesKey("enabled_schedule_slots")
        val SLOT_REMINDERS = stringSetPreferencesKey("schedule_slot_reminders")
        val SLOT_TIMES = stringPreferencesKey("schedule_slot_minutes_encoded")
        val MED_REMINDERS = booleanPreferencesKey("medication_reminders_enabled")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT,
            unit = prefs[Keys.UNIT]?.let { runCatching { GlucoseUnit.valueOf(it) }.getOrNull() } ?: GlucoseUnit.MG_DL,
            targetLowMgDl = prefs[Keys.TARGET_LOW] ?: 70.0,
            targetHighMgDl = prefs[Keys.TARGET_HIGH] ?: 180.0,
            preMealTargetLowMgDl = prefs[Keys.PRE_MEAL_LOW] ?: 80.0,
            preMealTargetHighMgDl = prefs[Keys.PRE_MEAL_HIGH] ?: 130.0,
            postMealTargetHighMgDl = prefs[Keys.POST_MEAL_HIGH] ?: (prefs[Keys.TARGET_HIGH] ?: 180.0),
            lowThresholdMgDl = prefs[Keys.LOW_THRESHOLD] ?: (prefs[Keys.TARGET_LOW] ?: 70.0),
            urgentLowMgDl = prefs[Keys.URGENT_LOW] ?: 54.0,
            urgentHighMgDl = prefs[Keys.URGENT_HIGH] ?: 250.0,
            use24HourFormat = prefs[Keys.USE_24H] ?: false,
            dateDisplayMode = prefs[Keys.DATE_MODE]?.let { runCatching { DateDisplayMode.valueOf(it) }.getOrNull() } ?: DateDisplayMode.BOTH,
            hiddenHomeCards = prefs[Keys.HIDDEN_CARDS] ?: emptySet(),
            enabledAlerts = prefs[Keys.ENABLED_ALERTS] ?: AlertRuleType.entries.map { it.name }.toSet(),
            criticalOverrideDnd = prefs[Keys.CRITICAL_OVERRIDE_DND] ?: true,
            alertVibration = prefs[Keys.ALERT_VIBRATION] ?: true,
            hideSensitiveNotifications = prefs[Keys.HIDE_SENSITIVE_NOTIF] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            travelTimeZoneId = prefs[Keys.TIME_ZONE] ?: "Asia/Riyadh",
            assistantConsentToUseLogs = prefs[Keys.ASSISTANT_LOG_CONSENT] ?: true,
            familyShareReadings = prefs[Keys.FAMILY_SHARE_READINGS] ?: false,
            familyShareAlerts = prefs[Keys.FAMILY_SHARE_ALERTS] ?: false,
            familyShareReports = prefs[Keys.FAMILY_SHARE_REPORTS] ?: false,
            ramadanModeEnabled = prefs[Keys.RAMADAN_MODE] ?: false,
            bedtimeTargetLowMgDl = prefs[Keys.BEDTIME_LOW] ?: 0.0,
            bedtimeTargetHighMgDl = prefs[Keys.BEDTIME_HIGH] ?: 0.0,
            bridgeBroadcastEnabled = prefs[Keys.BRIDGE_BROADCAST] ?: true,
            bridgePollingEnabled = prefs[Keys.BRIDGE_POLLING] ?: false,
            jugglucoPort = (prefs[Keys.JUGGLUCO_PORT] ?: 17580).coerceIn(1024, 65535),
            bridgeForegroundEnabled = prefs[Keys.BRIDGE_FG] ?: false,
            lastSensorName = prefs[Keys.LAST_SENSOR_NAME] ?: "",
            lastSensorAddress = prefs[Keys.LAST_SENSOR_ADDR] ?: "",
            lastSensorReceivedMillis = prefs[Keys.LAST_SENSOR_RECV] ?: 0L,
            lastSensorMeasuredMillis = prefs[Keys.LAST_SENSOR_MEASURED] ?: 0L,
            lastSensorSourceLabel = prefs[Keys.LAST_SENSOR_SRC] ?: "",
            enabledScheduleSlots = prefs[Keys.ENABLED_SLOTS] ?: ScheduleSlot.entries.map { it.name }.toSet(),
            scheduleSlotReminders = prefs[Keys.SLOT_REMINDERS] ?: ScheduleSlot.entries.map { it.name }.toSet(),
            scheduleSlotMinutesEncoded = prefs[Keys.SLOT_TIMES] ?: "",
            medicationRemindersEnabled = prefs[Keys.MED_REMINDERS] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setUnit(unit: GlucoseUnit) {
        context.dataStore.edit { it[Keys.UNIT] = unit.name }
    }

    suspend fun setTargets(low: Double, high: Double, urgentLow: Double, urgentHigh: Double) {
        context.dataStore.edit {
            it[Keys.TARGET_LOW] = low.coerceIn(55.0, 120.0)
            it[Keys.TARGET_HIGH] = high.coerceIn(130.0, 260.0)
            it[Keys.LOW_THRESHOLD] = low.coerceIn(55.0, 100.0)
            it[Keys.POST_MEAL_HIGH] = high.coerceIn(130.0, 260.0)
            it[Keys.URGENT_LOW] = urgentLow.coerceIn(40.0, 70.0)
            it[Keys.URGENT_HIGH] = urgentHigh.coerceIn(200.0, 400.0)
        }
    }

    suspend fun setMohTimingTargets(
        preLow: Double,
        preHigh: Double,
        postHigh: Double,
        lowThreshold: Double,
    ) {
        context.dataStore.edit {
            it[Keys.PRE_MEAL_LOW] = preLow.coerceIn(60.0, 110.0)
            it[Keys.PRE_MEAL_HIGH] = preHigh.coerceIn(100.0, 180.0)
            it[Keys.POST_MEAL_HIGH] = postHigh.coerceIn(130.0, 260.0)
            it[Keys.TARGET_HIGH] = postHigh.coerceIn(130.0, 260.0)
            it[Keys.LOW_THRESHOLD] = lowThreshold.coerceIn(55.0, 90.0)
            it[Keys.TARGET_LOW] = lowThreshold.coerceIn(55.0, 90.0)
        }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        context.dataStore.edit { it[Keys.USE_24H] = use24h }
    }

    suspend fun setFamilySharing(readings: Boolean, alerts: Boolean, reports: Boolean) {
        context.dataStore.edit {
            it[Keys.FAMILY_SHARE_READINGS] = readings
            it[Keys.FAMILY_SHARE_ALERTS] = alerts
            it[Keys.FAMILY_SHARE_REPORTS] = reports
        }
    }

    suspend fun setRamadanMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.RAMADAN_MODE] = enabled }
    }

    suspend fun setDateDisplayMode(mode: DateDisplayMode) {
        context.dataStore.edit { it[Keys.DATE_MODE] = mode.name }
    }

    suspend fun toggleHomeCard(cardId: String) {
        context.dataStore.edit {
            val current = it[Keys.HIDDEN_CARDS] ?: emptySet()
            it[Keys.HIDDEN_CARDS] = if (cardId in current) current - cardId else current + cardId
        }
    }

    suspend fun toggleAlertRule(rule: AlertRuleType) {
        context.dataStore.edit {
            val current = it[Keys.ENABLED_ALERTS] ?: AlertRuleType.entries.map { r -> r.name }.toSet()
            it[Keys.ENABLED_ALERTS] = if (rule.name in current) current - rule.name else current + rule.name
        }
    }

    suspend fun setAlertPreferences(vibration: Boolean, overrideDnd: Boolean, hideSensitive: Boolean) {
        context.dataStore.edit {
            it[Keys.ALERT_VIBRATION] = vibration
            it[Keys.CRITICAL_OVERRIDE_DND] = overrideDnd
            it[Keys.HIDE_SENSITIVE_NOTIF] = hideSensitive
        }
    }

    suspend fun setAssistantLogConsent(consent: Boolean) {
        context.dataStore.edit { it[Keys.ASSISTANT_LOG_CONSENT] = consent }
    }

    suspend fun setTimeZone(tzId: String) {
        context.dataStore.edit { it[Keys.TIME_ZONE] = tzId }
    }

    suspend fun setPin(rawPin: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = if (rawPin.isBlank()) "" else hashPin(rawPin)
        }
    }

    suspend fun setBridgeSettings(
        broadcastEnabled: Boolean,
        pollingEnabled: Boolean,
        port: Int,
        foregroundEnabled: Boolean,
    ) {
        context.dataStore.edit {
            it[Keys.BRIDGE_BROADCAST] = broadcastEnabled
            it[Keys.BRIDGE_POLLING] = pollingEnabled
            it[Keys.JUGGLUCO_PORT] = port.coerceIn(1024, 65535)
            it[Keys.BRIDGE_FG] = foregroundEnabled
        }
    }

    suspend fun setLastSensorInfo(name: String, address: String, receivedMillis: Long, sourceLabel: String, measuredMillis: Long = 0L) {
        context.dataStore.edit {
            if (name.isNotBlank()) it[Keys.LAST_SENSOR_NAME] = name
            if (address.isNotBlank()) it[Keys.LAST_SENSOR_ADDR] = address
            if (receivedMillis > 0L) it[Keys.LAST_SENSOR_RECV] = receivedMillis
            if (measuredMillis > 0L) it[Keys.LAST_SENSOR_MEASURED] = measuredMillis
            if (sourceLabel.isNotBlank()) it[Keys.LAST_SENSOR_SRC] = sourceLabel
        }
    }

    suspend fun setScheduleCustomization(
        enabledSlots: Set<String>,
        reminderSlots: Set<String>,
        slotMinutesMap: Map<ScheduleSlot, Int>,
        medicationRemindersEnabled: Boolean,
        bedtimeLowMgDl: Double,
        bedtimeHighMgDl: Double,
    ) {
        val encoded = ScheduleSlot.entries.joinToString(",") { slot ->
            val mins = (slotMinutesMap[slot] ?: slot.defaultMinutesOfDay).coerceIn(0, 1439)
            "${slot.name}=$mins"
        }
        context.dataStore.edit {
            it[Keys.ENABLED_SLOTS] = enabledSlots
            it[Keys.SLOT_REMINDERS] = reminderSlots
            it[Keys.SLOT_TIMES] = encoded
            it[Keys.MED_REMINDERS] = medicationRemindersEnabled
            it[Keys.BEDTIME_LOW] = if (bedtimeLowMgDl > 0.0) bedtimeLowMgDl.coerceIn(60.0, 180.0) else 0.0
            it[Keys.BEDTIME_HIGH] = if (bedtimeHighMgDl > 0.0) bedtimeHighMgDl.coerceIn(80.0, 260.0) else 0.0
        }
    }

    suspend fun setMedicationRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MED_REMINDERS] = enabled }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean =
        PinHashing.verify(rawPin, storedHash)

    private fun hashPin(pin: String): String = PinHashing.hash(pin)

}

/**
 * Pure PIN hashing utility so PIN verification can be tested without touching app-wide DataStore.
 * New hashes use PBKDF2-HMAC-SHA256 and a fresh random salt. Legacy fixed-salt SHA-256 hashes
 * remain verifiable for migration when users next change their PIN.
 */
object PinHashing {
    fun verify(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        if (rawPin.isBlank()) return false

        return runCatching {
            if (storedHash.startsWith("pbkdf2-sha256" + '$')) {
                val parts = storedHash.split('$')
                if (parts.size != 4) return@runCatching false
                val iterations = parts[1].toIntOrNull()?.takeIf { it in 100_000..500_000 }
                    ?: return@runCatching false
                val salt = Base64.decode(parts[2], Base64.NO_WRAP)
                val expected = Base64.decode(parts[3], Base64.NO_WRAP)
                MessageDigest.isEqual(expected, derive(rawPin, salt, iterations))
            } else {
                val actual = MessageDigest.getInstance("SHA-256")
                    .digest(("sukkari_local_v1_" + rawPin).toByteArray(Charsets.UTF_8))
                val expected = storedHash.chunked(2)
                    .mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray()
                MessageDigest.isEqual(expected, actual)
            }
        }.getOrDefault(false)
    }

    fun hash(pin: String): String {
        require(pin.isNotBlank()) { "PIN must not be blank" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iterations = 150_000
        val digest = derive(pin, salt, iterations)
        return "pbkdf2-sha256" + '$' + iterations + '$' +
            Base64.encodeToString(salt, Base64.NO_WRAP) + '$' +
            Base64.encodeToString(digest, Base64.NO_WRAP)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

