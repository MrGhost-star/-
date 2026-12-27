package com.example.domain.sensor

import android.content.Context
import android.content.Intent
import com.example.data.db.AlertRecordEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.SyncLogEntity
import com.example.data.model.AlertRuleType
import com.example.data.model.AlertSeverity
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.ReadingPeriod
import com.example.data.model.TrendDirection
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.SukkariRepository
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

data class DirectSensorBridgeState(
    val isServiceRunning: Boolean = false,
    val isSyncing: Boolean = false,
    val lastChannelLabel: String = "",
    val lastSensorName: String = "",
    val lastValueMgDl: Double? = null,
    val lastMeasuredAtMillis: Long = 0L,
    val lastReceivedAtMillis: Long = 0L,
    val totalImportedThisSession: Int = 0,
    val lastDuplicatesSkipped: Int = 0,
    val lastStatusMessage: String = "بانتظار إشارة من جسر Juggluco المحلي أو إضافة قراءة.",
    val lastError: String? = null,
    val protocolNote: String = "Path 2 • Juggluco Local Bridge (glucodata.Minute / 127.0.0.1)",
)

data class ParsedBridgeReading(
    val mgDl: Double,
    val measuredAtMillis: Long,
    val trend: TrendDirection,
    val rateMgDlPerMin: Double?,
    val sensorName: String,
    val sourceTag: String,
)

/**
 * SUKKARI DIRECT SENSOR CONNECT — Path 2 implementation using documented local Juggluco bridge.
 * Never fabricates readings, never uploads data externally, and strictly talks only to loopback 127.0.0.1.
 */
class JugglucoLocalBridge(
    private val context: Context,
    private val repository: SukkariRepository,
    private val preferences: PreferencesManager,
) {
    private val _state = MutableStateFlow(DirectSensorBridgeState())
    val state: StateFlow<DirectSensorBridgeState> = _state.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _state.value = _state.value.copy(
            isServiceRunning = running,
            lastStatusMessage = if (running) {
                "الخدمة الخلفية نشطة وتراقب المنفذ المحلي لجسر Juggluco."
            } else {
                "تم إيقاف الخدمة الخلفية. ما زال استقبال البث المحلي ممكناً عند تفعيله."
            },
        )
    }

    fun effectiveConnectionState(
        broadcastEnabled: Boolean,
        pollingEnabled: Boolean,
        lastMeasuredMillis: Long,
    ): SensorConnectionState {
        val now = System.currentTimeMillis()
        val effectiveMeasured = maxOf(lastMeasuredMillis, _state.value.lastMeasuredAtMillis)
        return when {
            effectiveMeasured > 0L && effectiveMeasured <= now + 5 * 60_000L &&
                (now - effectiveMeasured) <= 10 * 60_000L ->
                SensorConnectionState.BRIDGE_CONNECTED
            effectiveMeasured > 0L ->
                SensorConnectionState.BRIDGE_STALE
            _state.value.isServiceRunning || broadcastEnabled || pollingEnabled ->
                SensorConnectionState.BRIDGE_LISTENING
            else ->
                SensorConnectionState.WAITING_OFFICIAL_SDK
        }
    }

    suspend fun ingestFromBroadcast(intent: Intent): Int = withContext(Dispatchers.IO) {
        val settings = preferences.settings.first()
        if (!settings.bridgeBroadcastEnabled) return@withContext 0

        val parsed = parseBroadcastIntent(intent) ?: return@withContext 0
        val inserted = saveReadingsWithDedup(listOf(parsed), parsed.sourceTag)
        if (inserted.first > 0) {
            preferences.setLastSensorInfo(
                name = parsed.sensorName,
                address = "",
                receivedMillis = System.currentTimeMillis(),
                sourceLabel = parsed.sourceTag,
                measuredMillis = parsed.measuredAtMillis,
            )
            _state.value = _state.value.copy(
                lastChannelLabel = parsed.sourceTag,
                lastSensorName = parsed.sensorName,
                lastValueMgDl = parsed.mgDl,
                lastMeasuredAtMillis = parsed.measuredAtMillis,
                lastReceivedAtMillis = System.currentTimeMillis(),
                totalImportedThisSession = _state.value.totalImportedThisSession + inserted.first,
                lastDuplicatesSkipped = inserted.second,
                lastStatusMessage = "تم استقبال قراءة حقيقية من ${parsed.sourceTag}",
                lastError = null,
            )
        }
        inserted.first
    }

    suspend fun pollLocalHttpServerNow(portOverride: Int? = null): Result<Pair<Int, Int>> =
        withContext(Dispatchers.IO) {
            val settings = preferences.settings.first()
            val port = (portOverride ?: settings.jugglucoPort).coerceIn(1024, 65535)
            _state.value = _state.value.copy(isSyncing = true, lastError = null)

            val candidatePaths = listOf(
                "/sgv.json?count=288",
                "/api/v1/entries.json?count=288",
            )
            var lastFailure: String? = null
            for (path in candidatePaths) {
                val urlString = "http://127.0.0.1:$port$path"
                try {
                    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 3000
                        readTimeout = 4000
                        setRequestProperty("Accept", "application/json")
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        lastFailure = "الخادم المحلي أرجع رمز HTTP $code على $path"
                        conn.disconnect()
                        continue
                    }
                    val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                    conn.disconnect()

                    val parsed = parseEntriesJson(body, "Juggluco HTTP (127.0.0.1:$port)")
                    if (parsed.isEmpty()) {
                        _state.value = _state.value.copy(
                            isSyncing = false,
                            lastChannelLabel = "127.0.0.1:$port",
                            lastStatusMessage = "تم الاتصال بخادم Juggluco المحلي، ولا توجد قراءات جديدة حالياً.",
                            lastError = null,
                        )
                        return@withContext Result.success(0 to 0)
                    }

                    val (imported, duplicates) = saveReadingsWithDedup(
                        parsed,
                        "Juggluco HTTP (127.0.0.1:$port)",
                    )
                    val newest = parsed.maxByOrNull { it.measuredAtMillis }
                    if (newest != null) {
                        preferences.setLastSensorInfo(
                            name = newest.sensorName,
                            address = "127.0.0.1:$port",
                            receivedMillis = System.currentTimeMillis(),
                            sourceLabel = newest.sourceTag,
                            measuredMillis = newest.measuredAtMillis,
                        )
                    }
                    repository.addSyncLog(
                        SyncLogEntity(
                            sourceName = "Juggluco Local Bridge",
                            action = "مزامنة خادم محلي 127.0.0.1:$port",
                            importedCount = imported,
                            duplicateCount = duplicates,
                            status = if (imported > 0) "SUCCESS" else "INFO",
                            details = "جُلبت ${parsed.size} نقطة • حُفظت $imported جديدة • تخطي $duplicates مكررة.",
                        )
                    )
                    _state.value = _state.value.copy(
                        isSyncing = false,
                        lastChannelLabel = "127.0.0.1:$port",
                        lastSensorName = newest?.sensorName ?: _state.value.lastSensorName,
                        lastValueMgDl = newest?.mgDl ?: _state.value.lastValueMgDl,
                        lastMeasuredAtMillis = newest?.measuredAtMillis ?: _state.value.lastMeasuredAtMillis,
                        lastReceivedAtMillis = System.currentTimeMillis(),
                        totalImportedThisSession = _state.value.totalImportedThisSession + imported,
                        lastDuplicatesSkipped = duplicates,
                        lastStatusMessage = "تمت المزامنة: $imported قراءة جديدة، $duplicates مكررة متخطاة.",
                        lastError = null,
                    )
                    return@withContext Result.success(imported to duplicates)
                } catch (e: Exception) {
                    lastFailure = "تعذر الاتصال بـ 127.0.0.1:$port — تأكد من تشغيل خادم الويب المحلي داخل تطبيق Juggluco (${e.localizedMessage ?: "Connection refused"})."
                }
            }

            val err = lastFailure ?: "تعذر الوصول إلى خادم Juggluco المحلي."
            _state.value = _state.value.copy(
                isSyncing = false,
                lastError = err,
                lastStatusMessage = "لم تنجح المزامنة المحلية.",
            )
            Result.failure(IllegalStateException(err))
        }

    private suspend fun saveReadingsWithDedup(
        incoming: List<ParsedBridgeReading>,
        sourceLabel: String,
    ): Pair<Int, Int> {
        val settings = preferences.settings.first()
        val existing = repository.getAllReadingsOnce().toMutableList()
        var imported = 0
        var duplicates = 0
        var newestInserted: ParsedBridgeReading? = null

        incoming.sortedBy { it.measuredAtMillis }.forEach { item ->
            if (item.mgDl !in 20.0..650.0) return@forEach
            val isDup = existing.any {
                it.source == GlucoseSource.SENSOR_DIRECT.name &&
                    abs(it.measuredAtMillis - item.measuredAtMillis) < 55_000L &&
                    abs(it.valueMgDl - item.mgDl) < 0.8
            }
            if (isDup) {
                duplicates++
            } else {
                val period = inferPeriodForLiveReading(item.measuredAtMillis, settings.travelTimeZoneId)
                repository.addReading(
                    displayValue = item.mgDl,
                    unit = GlucoseUnit.MG_DL,
                    source = GlucoseSource.SENSOR_DIRECT,
                    period = period,
                    measuredAtMillis = item.measuredAtMillis,
                    notes = "$sourceLabel • ${item.sensorName}",
                    settings = settings,
                    trend = item.trend,
                )
                imported++
                existing.add(
                    GlucoseReadingEntity(
                        valueMgDl = item.mgDl,
                        originalValue = item.mgDl,
                        originalUnitCode = GlucoseUnit.MG_DL.code,
                        source = GlucoseSource.SENSOR_DIRECT.name,
                        period = period.name,
                        measuredAtMillis = item.measuredAtMillis,
                    )
                )
                newestInserted = item
            }
        }

        // Notify if the freshest live reading is critically low/high
        newestInserted?.let { fresh ->
            val ageMs = abs(System.currentTimeMillis() - fresh.measuredAtMillis)
            if (ageMs <= 15 * 60_000L) {
                when {
                    fresh.mgDl < settings.urgentLowMgDl &&
                        AlertRuleType.URGENT_LOW.name in settings.enabledAlerts -> {
                        NotificationHelper.showLocalAlert(
                            context = context,
                            id = 8801,
                            title = "هبوط حرج من المستشعر",
                            body = "القراءة الحقيقية: ${settings.unit.format(fresh.mgDl)} ${settings.unit.code}. تحقّق فوراً بقياس إصبع عند وجود أعراض.",
                            isCritical = true,
                            hideSensitiveContent = settings.hideSensitiveNotifications,
                        )
                    }
                    fresh.mgDl < settings.lowThresholdMgDl &&
                        AlertRuleType.LOW.name in settings.enabledAlerts -> {
                        NotificationHelper.showLocalAlert(
                            context = context,
                            id = 8802,
                            title = "انخفاض السكر (من المستشعر)",
                            body = "القراءة: ${settings.unit.format(fresh.mgDl)} ${settings.unit.code}. راقب الأعراض وخطة طبيبك.",
                            isCritical = true,
                            hideSensitiveContent = settings.hideSensitiveNotifications,
                        )
                    }
                    fresh.mgDl > settings.urgentHighMgDl &&
                        AlertRuleType.URGENT_HIGH.name in settings.enabledAlerts -> {
                        NotificationHelper.showLocalAlert(
                            context = context,
                            id = 8803,
                            title = "ارتفاع شديد (من المستشعر)",
                            body = "القراءة: ${settings.unit.format(fresh.mgDl)} ${settings.unit.code}. يُنصح بفحص الكيتونات والتأكد من الأعراض.",
                            isCritical = true,
                            hideSensitiveContent = settings.hideSensitiveNotifications,
                        )
                    }
                }
            }
        }
        return imported to duplicates
    }

    private fun parseBroadcastIntent(intent: Intent): ParsedBridgeReading? {
        return when (intent.action) {
            ACTION_GLUCODATA_MINUTE -> {
                val mgDl = when {
                    intent.hasExtra("glucodata.Minute.mgdl") ->
                        intent.getIntExtra("glucodata.Minute.mgdl", -1).toDouble()
                    intent.hasExtra("mgdl") ->
                        intent.getIntExtra("mgdl", -1).toDouble()
                    intent.hasExtra("glucodata.Minute.mmol") -> {
                        val mmol = intent.getFloatExtra("glucodata.Minute.mmol", Float.NaN)
                        if (mmol.isFinite() && mmol > 0f) mmol.toDouble() * 18.0182 else -1.0
                    }
                    else -> -1.0
                }
                if (mgDl !in 20.0..650.0) return null
                val rawTime = when {
                    intent.hasExtra("glucodata.Minute.Time") -> intent.getLongExtra("glucodata.Minute.Time", 0L)
                    intent.hasExtra("time") -> intent.getLongExtra("time", 0L)
                    else -> return null
                }
                val timeMillis = normalizeTimestampMillis(rawTime) ?: return null
                val rate = if (intent.hasExtra("glucodata.Minute.Rate")) {
                    intent.getFloatExtra("glucodata.Minute.Rate", Float.NaN).takeIf { it.isFinite() }?.toDouble()
                } else null
                val name = intent.getStringExtra("glucodata.Minute.SensorName")
                    ?.takeIf { it.isNotBlank() }
                    ?: "FreeStyle Libre 3 (Juggluco)"
                ParsedBridgeReading(
                    mgDl = mgDl,
                    measuredAtMillis = timeMillis,
                    trend = rateToTrend(rate),
                    rateMgDlPerMin = rate,
                    sensorName = name,
                    sourceTag = "بث Juggluco (glucodata.Minute)",
                )
            }
            ACTION_XDRIP_BG_ESTIMATE -> {
                val mgDl = intent.getDoubleExtra("com.eveningoutpost.dexdrip.Extras.BgEstimate", -1.0)
                if (mgDl !in 20.0..650.0) return null
                if (!intent.hasExtra("com.eveningoutpost.dexdrip.Extras.Time")) return null
                val timeMillis = normalizeTimestampMillis(
                    intent.getLongExtra("com.eveningoutpost.dexdrip.Extras.Time", 0L)
                ) ?: return null
                val slope = if (intent.hasExtra("com.eveningoutpost.dexdrip.Extras.BgSlope")) {
                    intent.getDoubleExtra("com.eveningoutpost.dexdrip.Extras.BgSlope", Double.NaN).takeIf { it.isFinite() }
                } else null
                val slopeName = intent.getStringExtra("com.eveningoutpost.dexdrip.Extras.BgSlopeName")
                val trend = directionStringToTrend(slopeName) ?: rateToTrend(slope)
                val src = intent.getStringExtra("com.eveningoutpost.dexdrip.Extras.SourceInfo")
                    ?.takeIf { it.isNotBlank() } ?: "Libre 3 (xDrip Broadcast)"
                ParsedBridgeReading(
                    mgDl = mgDl,
                    measuredAtMillis = timeMillis,
                    trend = trend,
                    rateMgDlPerMin = slope,
                    sensorName = src,
                    sourceTag = "بث محلي (BgEstimate)",
                )
            }
            else -> null
        }
    }

    private fun parseEntriesJson(jsonText: String, sourceTag: String): List<ParsedBridgeReading> {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val arr = JSONArray(trimmed)
        val result = mutableListOf<ParsedBridgeReading>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val sgv = obj.optDouble("sgv", Double.NaN)
            if (!sgv.isFinite() || sgv !in 20.0..650.0) continue
            if (!obj.has("date")) continue
            val rawDate = obj.optLong("date", 0L)
            val ts = normalizeTimestampMillis(rawDate) ?: continue
            val dir = obj.optString("direction", "")
            val device = obj.optString("device", "").ifBlank { "FreeStyle Libre 3 (Juggluco)" }
            result.add(
                ParsedBridgeReading(
                    mgDl = sgv,
                    measuredAtMillis = ts,
                    trend = directionStringToTrend(dir) ?: TrendDirection.UNKNOWN,
                    rateMgDlPerMin = null,
                    sensorName = device,
                    sourceTag = sourceTag,
                )
            )
        }
        return result
    }

    private fun normalizeTimestampMillis(raw: Long): Long? {
        if (raw <= 0L) return null
        // Convert seconds epoch to milliseconds if needed.
        val millis = if (raw < 10_000_000_000L) raw * 1000L else raw
        val now = System.currentTimeMillis()
        return millis.takeIf { it >= 1_262_304_000_000L && it <= now + 5 * 60_000L }
    }

    private fun rateToTrend(rate: Double?): TrendDirection {
        if (rate == null || !rate.isFinite()) return TrendDirection.UNKNOWN
        return when {
            rate <= -3.0 -> TrendDirection.FALLING_FAST
            rate <= -2.0 -> TrendDirection.FALLING
            rate <= -1.0 -> TrendDirection.FALLING_SLOW
            rate >= 3.0 -> TrendDirection.RISING_FAST
            rate >= 2.0 -> TrendDirection.RISING
            rate >= 1.0 -> TrendDirection.RISING_SLOW
            else -> TrendDirection.STABLE
        }
    }

    private fun directionStringToTrend(dir: String?): TrendDirection? {
        if (dir.isNullOrBlank()) return null
        return when (dir.lowercase()) {
            "doubledown" -> TrendDirection.FALLING_FAST
            "singledown", "down" -> TrendDirection.FALLING
            "fortyfivedown", "downslow" -> TrendDirection.FALLING_SLOW
            "flat", "stable" -> TrendDirection.STABLE
            "fortyfiveup", "upslow" -> TrendDirection.RISING_SLOW
            "singleup", "up" -> TrendDirection.RISING
            "doubleup" -> TrendDirection.RISING_FAST
            else -> null
        }
    }

    private fun inferPeriodForLiveReading(timeMillis: Long, tzId: String): ReadingPeriod {
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tzId)).apply {
            this.timeInMillis = timeMillis
        }
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..7 -> ReadingPeriod.BEFORE_BREAKFAST
            in 8..10 -> ReadingPeriod.AFTER_BREAKFAST
            in 11..13 -> ReadingPeriod.BEFORE_LUNCH
            in 14..16 -> ReadingPeriod.AFTER_LUNCH
            in 17..19 -> ReadingPeriod.BEFORE_DINNER
            in 20..21 -> ReadingPeriod.AFTER_DINNER
            in 22..23 -> ReadingPeriod.BEFORE_SLEEP
            else -> ReadingPeriod.RANDOM
        }
    }

    companion object {
        const val ACTION_GLUCODATA_MINUTE = "glucodata.Minute"
        const val ACTION_XDRIP_BG_ESTIMATE = "com.eveningoutpost.dexdrip.BgEstimate"
    }
}
