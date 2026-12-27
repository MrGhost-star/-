package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.ActivityType
import com.example.data.model.ChartWindow
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.model.TrendDirection
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseClassifier
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

private data class ChartEventMarker(
    val timestampMillis: Long,
    val type: String,
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val color: Color,
    val trackRow: Int, // 0 = bottom meal/med, 1 = top activity/sleep/symptom/note
)

private data class ChartGapInterval(
    val startMillis: Long,
    val endMillis: Long,
)

/**
 * Flagship FreeStyle Libre–inspired 24-hour continuous interactive glucose chart.
 *
 * Guarantees:
 * - Default continuous 24h rolling window (crosses midnight seamlessly with date rollover marker).
 * - Never invents fake data points or draws misleading lines across sensor gaps.
 * - Sparse manual readings are shown strictly as discrete points.
 * - Line segments are colored strictly by their actual glucose status (green / yellow / red).
 * - Full tap + horizontal drag scrubbing with vertical crosshair and live value/time pill.
 * - Interactive tappable event markers (meals, meds, activity, sleep, symptoms, notes).
 */
@Composable
fun InteractiveGlucoseChart24h(
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity> = emptyList(),
    medLogs: List<MedicationLogEntity> = emptyList(),
    activities: List<ActivityLogEntity> = emptyList(),
    symptoms: List<SymptomLogEntity> = emptyList(),
    userNotes: List<NoteEntity> = emptyList(),
    sleepLogs: List<SleepLogEntity> = emptyList(),
    window: ChartWindow = ChartWindow.H24,
    settings: UserSettings,
    showEventMarkers: Boolean = true,
    heightDp: Int = 240,
    focusTimestampMillis: Long? = null,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    val nowMillis = remember(readings.size, window, focusTimestampMillis) { System.currentTimeMillis() }
    val endMillis = remember(readings, nowMillis, focusTimestampMillis, window, settings.travelTimeZoneId) {
        if (focusTimestampMillis != null && window == ChartWindow.H24) {
            DateTimeHelper.endOfDayMillis(focusTimestampMillis, settings.travelTimeZoneId)
        } else {
            val maxReading = readings.maxOfOrNull { it.measuredAtMillis } ?: nowMillis
            maxOf(nowMillis, maxReading)
        }
    }
    val startMillis = remember(endMillis, window) { endMillis - window.millis }
    val xSpan = window.millis.toFloat().coerceAtLeast(1f)

    val filtered = remember(readings, startMillis, endMillis) {
        readings
            .filter { it.measuredAtMillis in startMillis..endMillis }
            .sortedBy { it.measuredAtMillis }
    }

    val eventMarkers = remember(meals, medLogs, activities, symptoms, userNotes, sleepLogs, startMillis, endMillis, ext) {
        buildList {
            meals.filter { it.timestampMillis in startMillis..endMillis }.forEach { m ->
                add(
                    ChartEventMarker(
                        timestampMillis = m.timestampMillis,
                        type = "وجبة",
                        title = m.name,
                        detail = "${m.carbsGrams.toInt()} جم كربوهيدرات • ${m.calories.toInt()} سعرة",
                        icon = Icons.Rounded.Restaurant,
                        color = Color(0xFFD98200),
                        trackRow = 0,
                    )
                )
            }
            medLogs.filter { it.timestampMillis in startMillis..endMillis }.forEach { ml ->
                val actionAr = when (ml.action) {
                    "TAKEN" -> "تم تناول الجرعة"
                    "MISSED" -> "جرعة فائتة"
                    else -> "تذكير مؤجل"
                }
                add(
                    ChartEventMarker(
                        timestampMillis = ml.timestampMillis,
                        type = "دواء",
                        title = ml.medicationName,
                        detail = actionAr,
                        icon = Icons.Rounded.Medication,
                        color = Color(0xFF153F35),
                        trackRow = 0,
                    )
                )
            }
            activities.filter { it.startTimeMillis in startMillis..endMillis }.forEach { act ->
                val name = runCatching { ActivityType.valueOf(act.activityType).labelAr }.getOrDefault(act.activityType)
                add(
                    ChartEventMarker(
                        timestampMillis = act.startTimeMillis,
                        type = "نشاط",
                        title = name,
                        detail = "${act.durationMinutes} دقيقة",
                        icon = Icons.Rounded.DirectionsWalk,
                        color = Color(0xFF22A06B),
                        trackRow = 1,
                    )
                )
            }
            sleepLogs.filter { it.timestampMillis in startMillis..endMillis }.forEach { sl ->
                add(
                    ChartEventMarker(
                        timestampMillis = sl.timestampMillis,
                        type = "نوم",
                        title = "فترة نوم",
                        detail = "${DateTimeHelper.formatDurationMinutes(sl.durationMinutes)} • جودة ${sl.qualityRating}/5 (${sl.bedTimeLabel}–${sl.wakeTimeLabel})",
                        icon = Icons.Rounded.Bedtime,
                        color = Color(0xFF3B82A6),
                        trackRow = 1,
                    )
                )
            }
            symptoms.filter { it.timestampMillis in startMillis..endMillis }.forEach { sym ->
                add(
                    ChartEventMarker(
                        timestampMillis = sym.timestampMillis,
                        type = "عرض",
                        title = sym.symptomName,
                        detail = "الشدة ${sym.severity}/5 • ${sym.durationMinutes} د",
                        icon = Icons.Rounded.Warning,
                        color = Color(0xFFE5484D),
                        trackRow = 1,
                    )
                )
            }
            userNotes.filter { it.timestampMillis in startMillis..endMillis }.forEach { n ->
                add(
                    ChartEventMarker(
                        timestampMillis = n.timestampMillis,
                        type = "ملاحظة",
                        title = "ملاحظة صحية",
                        detail = n.text,
                        icon = Icons.Rounded.EditNote,
                        color = Color(0xFF6B5B95),
                        trackRow = 1,
                    )
                )
            }
        }.sortedBy { it.timestampMillis }
    }

    var selectedReading by remember(filtered, focusTimestampMillis) {
        mutableStateOf(
            if (focusTimestampMillis != null) {
                filtered.minByOrNull { abs(it.measuredAtMillis - focusTimestampMillis) }
                    ?.takeIf { abs(it.measuredAtMillis - focusTimestampMillis) <= 10 * 60_000L }
            } else null
        )
    }
    var selectedEvent by remember(eventMarkers) { mutableStateOf<ChartEventMarker?>(null) }
    var scrubMillis by remember(window, focusTimestampMillis) { mutableStateOf(focusTimestampMillis) }
    var zoomLevel by remember(window) { mutableFloatStateOf(1f) }
    val chartScroll = rememberScrollState()

    val midnightMillis = remember(startMillis, endMillis, settings.travelTimeZoneId) {
        if (window.millis > 48L * 3600_000L) null
        else {
            val endDayStart = DateTimeHelper.startOfDayMillis(endMillis, settings.travelTimeZoneId)
            if (endDayStart in (startMillis + 60_000L) until (endMillis - 60_000L)) endDayStart else null
        }
    }

    val xTicks = remember(startMillis, endMillis, window, settings.travelTimeZoneId) {
        buildTimeTicks(startMillis, endMillis, window, settings.travelTimeZoneId)
    }

    // Continuous curve gap threshold:
    // - Within <= 24h windows: connect points strictly within 90 min (true CGM / close readings).
    //   Sparse manual readings (>90 min apart) appear as clear discrete points, NEVER implying continuity!
    // - Longer multi-day windows: connect readings within 12 hours, break for larger gaps.
    val continuousThresholdMs = when {
        window.millis <= 24L * 3600_000L -> 90L * 60_000L
        window.millis <= 7L * 86_400_000L -> 8L * 3600_000L
        else -> 24L * 3600_000L
    }
    val gapNoticeThresholdMs = when {
        window.millis <= 24L * 3600_000L -> 3L * 3600_000L
        else -> 18L * 3600_000L
    }

    val segments = remember(filtered, continuousThresholdMs) {
        val result = mutableListOf<MutableList<GlucoseReadingEntity>>()
        filtered.forEach { r ->
            if (result.isEmpty() || r.measuredAtMillis - result.last().last().measuredAtMillis > continuousThresholdMs) {
                result.add(mutableListOf(r))
            } else {
                result.last().add(r)
            }
        }
        result
    }

    val gaps = remember(filtered, gapNoticeThresholdMs) {
        val list = mutableListOf<ChartGapInterval>()
        for (i in 1 until filtered.size) {
            val prev = filtered[i - 1].measuredAtMillis
            val curr = filtered[i].measuredAtMillis
            if (curr - prev >= gapNoticeThresholdMs) {
                list.add(ChartGapInterval(prev, curr))
            }
        }
        list
    }

    val crossesMidnight = midnightMillis != null
    val rangeDateLabel = remember(startMillis, endMillis, settings.travelTimeZoneId, settings.use24HourFormat) {
        val sDay = DateTimeHelper.formatDayMonthShort(startMillis, settings.travelTimeZoneId)
        val eDay = DateTimeHelper.formatDayMonthShort(endMillis, settings.travelTimeZoneId)
        val sTime = DateTimeHelper.formatTime(startMillis, settings.travelTimeZoneId, settings.use24HourFormat)
        val eTime = DateTimeHelper.formatTime(endMillis, settings.travelTimeZoneId, settings.use24HourFormat)
        if (sDay == eDay) "$sDay • $sTime – $eTime" else "$sDay ($sTime) ← $eDay ($eTime)"
    }

    val hasAnyContent = filtered.isNotEmpty() || eventMarkers.isNotEmpty()

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasAnyContent) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(ext.mintCard.copy(alpha = 0.72f), ext.sandCard.copy(alpha = 0.45f))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    drawRect(
                        color = Color(0xFF22A06B).copy(alpha = 0.08f),
                        topLeft = Offset(0f, h * 0.28f),
                        size = Size(w, h * 0.44f),
                    )
                    drawLine(Color(0xFFF2C94C).copy(alpha = 0.5f), Offset(20f, h * 0.28f), Offset(w - 20f, h * 0.28f), 2f, pathEffect = dash)
                    drawLine(Color(0xFFE5484D).copy(alpha = 0.45f), Offset(20f, h * 0.72f), Offset(w - 20f, h * 0.72f), 2f, pathEffect = dash)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.WaterDrop, null, tint = Color(0xFF22A06B), modifier = Modifier.size(24.dp))
                    }
                    Text(
                        text = "لا توجد قراءات ضمن ${window.labelAr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "النافذة جاهزة لعرض $rangeDateLabel دون أي بيانات وهمية. سجّل قراءة ليظهر المنحنى فورًا.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return
        }

        val minY = remember(filtered, settings) {
            val lowest = filtered.minOfOrNull { it.valueMgDl } ?: 70.0
            minOf(40.0, settings.urgentLowMgDl - 8.0, lowest - 15.0)
        }
        val maxY = remember(filtered, settings) {
            val highest = filtered.maxOfOrNull { it.valueMgDl } ?: 220.0
            maxOf(260.0, settings.urgentHighMgDl + 15.0, highest + 20.0)
        }
        val ySpan = (maxY - minY).coerceAtLeast(100.0)

        // Header strip: window range, midnight badge, sparse-manual note & zoom controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = rangeDateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (crossesMidnight) {
                        Surface(color = ext.mintCard, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "يمتد عبر منتصف الليل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    val allManual = filtered.isNotEmpty() && filtered.all { it.source == GlucoseSource.MANUAL.name }
                    val isSparse = filtered.size >= 2 && segments.all { it.size == 1 }
                    if (allManual && isSparse) {
                        Surface(color = ext.sandCard, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "قراءات يدوية متفرقة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { zoomLevel = (zoomLevel - 0.5f).coerceAtLeast(1f) },
                    enabled = zoomLevel > 1f,
                ) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "تصغير المنحنى", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = if (zoomLevel == zoomLevel.toInt().toFloat()) "${zoomLevel.toInt()}x" else "${zoomLevel}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(
                    onClick = { zoomLevel = (zoomLevel + 0.5f).coerceAtMost(3f) },
                    enabled = zoomLevel < 3f,
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "تكبير المنحنى", modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Main chronological plot forced LTR so past=left -> now=right (standard medical chart convention)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(surfaceColor)
                    .padding(top = 10.dp, bottom = 8.dp, start = 6.dp, end = 8.dp),
            ) {
                // Dedicated Y-Axis Gutter (prevents overlap with readings)
                Column(
                    modifier = Modifier
                        .width(38.dp)
                        .height(heightDp.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val yLabels = listOf(
                            maxY to MaterialTheme.colorScheme.onSurfaceVariant,
                            settings.urgentHighMgDl to Color(0xFFE5484D),
                            settings.targetHighMgDl to Color(0xFFB57C00),
                            settings.lowThresholdMgDl to Color(0xFFE5484D),
                            minY to MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        yLabels.forEach { (value, color) ->
                            val frac = (1f - ((value - minY) / ySpan).toFloat()).coerceIn(0f, 1f)
                            val yOffset = ((heightDp - 16) * frac).dp
                            Text(
                                text = settings.unit.format(value),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = color,
                                fontWeight = if (value == settings.targetHighMgDl || value == settings.lowThresholdMgDl) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = yOffset),
                            )
                        }
                    }
                }

                Spacer(Modifier.width(4.dp))

                // Scrollable Plot + X-Axis ticks
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val canvasWidthDp = maxWidth * zoomLevel
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(chartScroll, enabled = zoomLevel > 1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(canvasWidthDp)
                                .height(heightDp.dp),
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(filtered, eventMarkers, startMillis, xSpan, showEventMarkers) {
                                        detectTapGestures { offset ->
                                            val tapXMillis = startMillis + ((offset.x / size.width.toFloat().coerceAtLeast(1f)) * xSpan).toLong()
                                            // Check event marker tap first if near top/bottom event tracks
                                            if (showEventMarkers && eventMarkers.isNotEmpty()) {
                                                val nearBottom = offset.y >= size.height - 46f
                                                val nearTop = offset.y <= 46f
                                                if (nearBottom || nearTop) {
                                                    val targetTrack = if (nearBottom) 0 else 1
                                                    val hitEvent = eventMarkers
                                                        .filter { it.trackRow == targetTrack }
                                                        .minByOrNull { abs(it.timestampMillis - tapXMillis) }
                                                    if (hitEvent != null) {
                                                        val px = ((hitEvent.timestampMillis - startMillis).toFloat() / xSpan) * size.width
                                                        if (abs(px - offset.x) <= 44f) {
                                                            selectedEvent = hitEvent
                                                            selectedReading = null
                                                            scrubMillis = hitEvent.timestampMillis
                                                            return@detectTapGestures
                                                        }
                                                    }
                                                }
                                            }
                                            // Nearest reading within generous touch distance; otherwise dismiss card!
                                            val hitReading = filtered.minByOrNull { r ->
                                                val px = ((r.measuredAtMillis - startMillis).toFloat() / xSpan) * size.width
                                                abs(px - offset.x)
                                            }
                                            if (hitReading != null) {
                                                val px = ((hitReading.measuredAtMillis - startMillis).toFloat() / xSpan) * size.width
                                                if (abs(px - offset.x) <= 56f) {
                                                    selectedReading = hitReading
                                                    selectedEvent = null
                                                    scrubMillis = hitReading.measuredAtMillis
                                                } else {
                                                    selectedReading = null
                                                    selectedEvent = null
                                                    scrubMillis = null
                                                }
                                            } else {
                                                selectedReading = null
                                                selectedEvent = null
                                                scrubMillis = null
                                            }
                                        }
                                    }
                                    .pointerInput(filtered, startMillis, xSpan) {
                                        detectHorizontalDragGestures(
                                            onDragStart = { offset ->
                                                if (filtered.isEmpty()) return@detectHorizontalDragGestures
                                                val t = startMillis + ((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) * xSpan).toLong()
                                                scrubMillis = t
                                                selectedEvent = null
                                                selectedReading = filtered.minByOrNull { abs(it.measuredAtMillis - t) }
                                            },
                                            onHorizontalDrag = { change, _ ->
                                                if (filtered.isEmpty()) return@detectHorizontalDragGestures
                                                change.consume()
                                                val t = startMillis + ((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) * xSpan).toLong()
                                                scrubMillis = t
                                                selectedEvent = null
                                                selectedReading = filtered.minByOrNull { abs(it.measuredAtMillis - t) }
                                            },
                                        )
                                    }
                                    .testTag("glucose_chart_24h_canvas"),
                            ) {
                                val w = size.width
                                val h = size.height
                                fun mapX(t: Long): Float = ((t - startMillis).toFloat() / xSpan).coerceIn(0f, 1f) * w
                                fun mapY(v: Double): Float = (1f - ((v - minY) / ySpan).toFloat()).coerceIn(0f, 1f) * h

                                val targetHighY = mapY(settings.targetHighMgDl)
                                val lowSafeY = mapY(settings.lowThresholdMgDl)
                                val urgentHighY = mapY(settings.urgentHighMgDl)

                                // Shaded reference zones: yellow above target, green target, red below low
                                drawRect(
                                    color = Color(0xFFF2C94C).copy(alpha = if (isDark) 0.08f else 0.14f),
                                    topLeft = Offset(0f, urgentHighY),
                                    size = Size(w, (targetHighY - urgentHighY).coerceAtLeast(1f)),
                                )
                                drawRect(
                                    color = Color(0xFF22A06B).copy(alpha = if (isDark) 0.14f else 0.13f),
                                    topLeft = Offset(0f, targetHighY),
                                    size = Size(w, (lowSafeY - targetHighY).coerceAtLeast(2f)),
                                )
                                drawRect(
                                    color = Color(0xFFE5484D).copy(alpha = if (isDark) 0.11f else 0.08f),
                                    topLeft = Offset(0f, lowSafeY),
                                    size = Size(w, (h - lowSafeY).coerceAtLeast(1f)),
                                )

                                // True sensor/data gap highlights (NO misleading bridge lines!)
                                gaps.forEach { gap ->
                                    val gx1 = mapX(gap.startMillis)
                                    val gx2 = mapX(gap.endMillis)
                                    if (gx2 > gx1 + 4f) {
                                        drawRect(
                                            color = ext.stale.copy(alpha = 0.07f),
                                            topLeft = Offset(gx1, 0f),
                                            size = Size(gx2 - gx1, h),
                                        )
                                    }
                                }

                                // Vertical grid ticks
                                xTicks.forEach { tick ->
                                    val tx = mapX(tick)
                                    drawLine(
                                        color = outlineColor.copy(alpha = 0.25f),
                                        start = Offset(tx, 0f),
                                        end = Offset(tx, h),
                                        strokeWidth = 1f,
                                    )
                                }

                                // Midnight divider highlighting day crossover
                                midnightMillis?.let { mid ->
                                    val mx = mapX(mid)
                                    drawLine(
                                        color = Color(0xFF153F35).copy(alpha = 0.55f),
                                        start = Offset(mx, 0f),
                                        end = Offset(mx, h),
                                        strokeWidth = 2.5f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                    )
                                }

                                // Dashed threshold lines
                                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                drawLine(Color(0xFFE5484D).copy(alpha = 0.45f), Offset(0f, urgentHighY), Offset(w, urgentHighY), 1.5f, pathEffect = dash)
                                drawLine(Color(0xFFE6B422).copy(alpha = 0.85f), Offset(0f, targetHighY), Offset(w, targetHighY), 2f, pathEffect = dash)
                                drawLine(Color(0xFFE5484D).copy(alpha = 0.78f), Offset(0f, lowSafeY), Offset(w, lowSafeY), 2f, pathEffect = dash)

                                // Segment-by-segment status-colored lines (ONLY for continuous readings within threshold)
                                segments.forEach { seg ->
                                    if (seg.size >= 2) {
                                        for (i in 0 until seg.lastIndex) {
                                            val r0 = seg[i]
                                            val r1 = seg[i + 1]
                                            val p0 = Offset(mapX(r0.measuredAtMillis), mapY(r0.valueMgDl))
                                            val p1 = Offset(mapX(r1.measuredAtMillis), mapY(r1.valueMgDl))
                                            val per0 = runCatching { ReadingPeriod.valueOf(r0.period) }.getOrNull()
                                            val per1 = runCatching { ReadingPeriod.valueOf(r1.period) }.getOrNull()
                                            val c0 = GlucoseClassifier.dotColorForValue(r0.valueMgDl, per0, settings)
                                            val c1 = GlucoseClassifier.dotColorForValue(r1.valueMgDl, per1, settings)
                                            drawLine(
                                                brush = Brush.linearGradient(listOf(c0, c1), start = p0, end = p1),
                                                start = p0,
                                                end = p1,
                                                strokeWidth = 6f,
                                                cap = StrokeCap.Round,
                                            )
                                        }
                                    }
                                }

                                // Crosshair indicator for active scrub / selected reading
                                val cursorTime = selectedReading?.measuredAtMillis ?: selectedEvent?.timestampMillis ?: scrubMillis
                                cursorTime?.let { ct ->
                                    val cx = mapX(ct)
                                    drawLine(
                                        color = Color(0xFF153F35).copy(alpha = 0.72f),
                                        start = Offset(cx, 0f),
                                        end = Offset(cx, h),
                                        strokeWidth = 2.5f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f),
                                    )
                                }

                                // Event marker circles (bottom track = meals/meds, top track = activity/sleep/symptoms/notes)
                                if (showEventMarkers) {
                                    eventMarkers.forEach { ev ->
                                        val ex = mapX(ev.timestampMillis)
                                        val ey = if (ev.trackRow == 0) h - 14f else 14f
                                        val isHit = selectedEvent == ev
                                        drawCircle(surfaceColor, radius = if (isHit) 12f else 9.5f, center = Offset(ex, ey))
                                        drawCircle(ev.color, radius = if (isHit) 9f else 6.8f, center = Offset(ex, ey))
                                    }
                                }

                                // Real measurement dots (status colored)
                                filtered.forEach { r ->
                                    val x = mapX(r.measuredAtMillis)
                                    val y = mapY(r.valueMgDl)
                                    val period = runCatching { ReadingPeriod.valueOf(r.period) }.getOrNull()
                                    val dotColor = GlucoseClassifier.dotColorForValue(r.valueMgDl, period, settings)
                                    val isSelected = selectedReading?.id == r.id
                                    val isManual = r.source == GlucoseSource.MANUAL.name
                                    val outerR = when {
                                        isSelected -> 15f
                                        isManual -> 11f
                                        else -> 8.5f
                                    }
                                    val innerR = when {
                                        isSelected -> 10.5f
                                        isManual -> 7.2f
                                        else -> 5.5f
                                    }
                                    drawCircle(surfaceColor, radius = outerR, center = Offset(x, y))
                                    drawCircle(dotColor, radius = innerR, center = Offset(x, y))
                                }
                            }

                            // Floating pill beside crosshair showing exact value & minute time while scrubbing/selecting
                            selectedReading?.let { sr ->
                                val frac = ((sr.measuredAtMillis - startMillis).toFloat() / xSpan).coerceIn(0.08f, 0.92f)
                                val pillColor = GlucoseClassifier.dotColorForValue(
                                    sr.valueMgDl,
                                    runCatching { ReadingPeriod.valueOf(sr.period) }.getOrNull(),
                                    settings,
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(
                                            start = (canvasWidthDp * frac - 44.dp).coerceAtLeast(2.dp),
                                            top = 4.dp,
                                        )
                                ) {
                                    Surface(
                                        color = pillColor,
                                        shape = RoundedCornerShape(50),
                                        shadowElevation = 2.dp,
                                    ) {
                                        Text(
                                            text = "${settings.unit.format(sr.valueMgDl)} • ${DateTimeHelper.formatTime(sr.measuredAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            // Subtle midnight date label right at day rollover line
                            midnightMillis?.let { mid ->
                                val frac = ((mid - startMillis).toFloat() / xSpan).coerceIn(0.08f, 0.92f)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(
                                            start = (canvasWidthDp * frac - 26.dp).coerceAtLeast(2.dp),
                                            bottom = 26.dp,
                                        )
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = DateTimeHelper.formatDayMonthShort(mid, settings.travelTimeZoneId),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // X-Axis Time Labels Row (regular 3h ticks for 24h view)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(canvasWidthDp)
                                .height(20.dp),
                        ) {
                            xTicks.forEachIndexed { idx, tick ->
                                val frac = ((tick - startMillis).toFloat() / xSpan).coerceIn(0f, 1f)
                                if (frac in 0.04f..0.96f || idx == 0 || idx == xTicks.lastIndex) {
                                    val label = if (window.millis > 36L * 3600_000L) {
                                        DateTimeHelper.formatDayMonthShort(tick, settings.travelTimeZoneId)
                                    } else {
                                        DateTimeHelper.formatChartTick(tick, settings.travelTimeZoneId, settings.use24HourFormat)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(start = (canvasWidthDp * frac - 20.dp).coerceAtLeast(0.dp)),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Reading Inspection Card (full MOH status, date, minute time, real trend, source, nearby events)
        selectedReading?.let { r ->
            Spacer(Modifier.height(10.dp))
            val classification = remember(r, settings) { GlucoseClassifier.classifyReading(r, settings) }
            val trend = remember(r, readings) { computeActualTrend(r, readings) }
            val sourceLabel = when (runCatching { GlucoseSource.valueOf(r.source) }.getOrNull()) {
                GlucoseSource.SENSOR_DIRECT -> "مستشعر جلوكوز مستمر"
                GlucoseSource.IMPORTED -> "بيانات مستوردة"
                else -> "إدخال يدوي"
            }
            val periodLabel = runCatching { ReadingPeriod.valueOf(r.period).labelAr }.getOrDefault("غير محدد")
            val nearbyEvents = remember(r, eventMarkers) {
                eventMarkers.filter { abs(it.timestampMillis - r.measuredAtMillis) <= 90L * 60_000L }.take(3)
            }

            Surface(
                color = classification.bgStart(isDark),
                border = BorderStroke(1.5.dp, classification.border(isDark)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chart_reading_tooltip_card"),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "الجلوكوز: ${settings.unit.format(r.valueMgDl)} ${settings.unit.code}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = classification.number(isDark),
                                    fontWeight = FontWeight.Bold,
                                )
                                if (trend != TrendDirection.UNKNOWN) {
                                    Surface(color = classification.accent(isDark).copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                                        Text(
                                            text = "${trend.symbol} ${trend.labelAr}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = classification.accent(isDark),
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "الحالة: ${classification.labelAr} • $periodLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = classification.accent(isDark),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(onClick = {
                            selectedReading = null
                            scrubMillis = null
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق البطاقة", modifier = Modifier.size(18.dp))
                        }
                    }
                    val scheduleSlot = com.example.data.model.ScheduleSlot.entries.firstOrNull { it.period.name == r.period }
                    val slotBadgeText = scheduleSlot?.let { "ضمن الجدول: ${it.labelAr}" } ?: "قراءة إضافية خارج الجدول"
                    Text(
                        text = "الوقت: ${DateTimeHelper.formatTime(r.measuredAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)}  •  التاريخ: ${DateTimeHelper.formatFullDateNumeric(r.measuredAtMillis, settings.travelTimeZoneId)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "نوع التسجيل: $sourceLabel  •  $slotBadgeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (nearbyEvents.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp),
                        ) {
                            nearbyEvents.forEach { ev ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(ev.icon, null, tint = ev.color, modifier = Modifier.size(12.dp))
                                        Text("${ev.type}: ${ev.title}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Event Detail Card (when tapping meal, med, activity, sleep, symptom, note marker)
        selectedEvent?.let { ev ->
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, ev.color.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedEvent = null
                        scrubMillis = null
                    },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ev.color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ev.icon, contentDescription = ev.type, tint = ev.color, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${ev.type}: ${ev.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${DateTimeHelper.formatTime(ev.timestampMillis, settings.travelTimeZoneId, settings.use24HourFormat)} • ${DateTimeHelper.formatFullDateNumeric(ev.timestampMillis, settings.travelTimeZoneId)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = {
                        selectedEvent = null
                        scrubMillis = null
                    }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق الحدث", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

private fun buildTimeTicks(
    startMillis: Long,
    endMillis: Long,
    window: ChartWindow,
    tzId: String,
): List<Long> {
    val stepHours = when (window) {
        ChartWindow.H3 -> 1
        ChartWindow.H6 -> 1
        ChartWindow.H12 -> 2
        ChartWindow.H24 -> 3
        ChartWindow.D7 -> 24
        ChartWindow.D14 -> 48
        ChartWindow.D30 -> 120
        ChartWindow.D90 -> 360
    }
    val stepMs = stepHours * 3_600_000L
    val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
        timeInMillis = startMillis
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (stepHours in 2..23) {
            val h = get(Calendar.HOUR_OF_DAY)
            val rem = h % stepHours
            if (rem != 0) add(Calendar.HOUR_OF_DAY, stepHours - rem)
        } else if (stepHours >= 24) {
            set(Calendar.HOUR_OF_DAY, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        } else {
            add(Calendar.HOUR_OF_DAY, 1)
        }
    }
    val ticks = mutableListOf<Long>()
    var t = cal.timeInMillis
    while (t <= endMillis) {
        if (t >= startMillis) ticks.add(t)
        t += stepMs
    }
    return ticks
}
