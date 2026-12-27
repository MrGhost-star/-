package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.ReadingPeriod
import com.example.data.model.ScheduleSlot
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseClassifier
import com.example.domain.sensor.SensorConnectionState
import com.example.domain.sensor.Libre3ReadingSelection
import com.example.ui.components.LibreStyleGlucoseCard
import com.example.ui.components.MetricTile
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlucoseScheduleScreen(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    selectedDateMillis: Long,
    sensorState: SensorConnectionState,
    onSelectDateMillis: (Long) -> Unit,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onSaveReading: (Double, GlucoseUnit, GlucoseSource, ReadingPeriod, Long, String, GlucoseReadingEntity?) -> Unit,
    onUpdateReadingNotes: (GlucoseReadingEntity, String) -> Unit,
    onSaveCustomization: (
        enabledSlots: Set<String>,
        reminderSlots: Set<String>,
        slotMinutesMap: Map<ScheduleSlot, Int>,
        medicationRemindersEnabled: Boolean,
        bedtimeLowMgDl: Double,
        bedtimeHighMgDl: Double,
    ) -> Unit,
    onJumpToChart24h: (Long) -> Unit,
    onOpenConnectLibre3: () -> Unit,
    onExportSchedulePdf: (periodLabel: String, sinceMillis: Long) -> Unit,
) {
    val ext = SukkariTheme.extended
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val now = remember(selectedDateMillis, readings, meals, settings.travelTimeZoneId) {
        System.currentTimeMillis()
    }
    val tzId = settings.travelTimeZoneId

    // 0 = single day (Today/Yesterday/Picked), 1 = This Week, 2 = Last Week
    var viewRange by remember { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showChoiceSheet by remember { mutableStateOf(false) }
    var showCustomize by remember { mutableStateOf(false) }
    var recordingTarget by remember { mutableStateOf<Pair<ReadingPeriod, String>?>(null) }
    var detailSlotData by remember { mutableStateOf<Pair<ScheduleSlot, GlucoseReadingEntity>?>(null) }

    val sensorReadings = remember(readings) { Libre3ReadingSelection.sensorOnly(readings) }
    val latestSensor = remember(sensorReadings) { sensorReadings.lastOrNull() }

    val isToday = DateTimeHelper.isSameDay(selectedDateMillis, now, tzId)
    val dayStart = remember(selectedDateMillis, tzId) { DateTimeHelper.startOfDayMillis(selectedDateMillis, tzId) }
    val dayEnd = remember(selectedDateMillis, tzId) { DateTimeHelper.endOfDayMillis(selectedDateMillis, tzId) }
    val prevDayStart = dayStart - 86_400_000L
    val prevDayEnd = dayStart - 1L

    val dayReadings = remember(sensorReadings, dayStart, dayEnd) {
        sensorReadings.filter { it.measuredAtMillis in dayStart..dayEnd }.sortedByDescending { it.measuredAtMillis }
    }
    val prevDayReadings = remember(sensorReadings, prevDayStart, prevDayEnd) {
        sensorReadings.filter { it.measuredAtMillis in prevDayStart..prevDayEnd }
    }
    val manualDayReadings = remember(readings, dayStart, dayEnd) {
        readings.filter {
            !it.isDeleted && it.source != GlucoseSource.SENSOR_DIRECT.name &&
                it.measuredAtMillis in dayStart..dayEnd
        }.sortedByDescending { it.measuredAtMillis }
    }
    val dayMeals = remember(meals, dayStart, dayEnd) {
        meals.filter { it.timestampMillis in dayStart..dayEnd }
    }

    val enabledSlots = remember(settings.enabledScheduleSlots) {
        ScheduleSlot.entries.filter { it.name in settings.enabledScheduleSlots }
    }

    // Dynamic expected minute-of-day (post-meal shifts +2h from logged meal on that day)
    fun expectedMinutesFor(slot: ScheduleSlot): Int {
        if (slot.isPostMeal && slot.linkedMealType != null) {
            val meal = dayMeals.filter { it.mealType == slot.linkedMealType.name }
                .minByOrNull { it.timestampMillis }
            if (meal != null) {
                val cal = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
                    timeInMillis = meal.timestampMillis + 2 * 3600_000L
                }
                return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            }
        }
        return settings.minutesForSlot(slot)
    }

    fun statusForSlot(slot: ScheduleSlot, slotReading: GlucoseReadingEntity?): ScheduleSlotStatus {
        // Libre 3 is continuous: an empty time window means no received sensor data,
        // not that the user missed a finger-stick measurement.
        return if (slotReading != null) ScheduleSlotStatus.RECORDED_SENSOR
        else ScheduleSlotStatus.NOT_RECORDED
    }

    val slotRows = remember(enabledSlots, dayReadings, dayMeals, settings, dayStart, dayEnd, isToday, now) {
        enabledSlots.map { slot ->
            val r = dayReadings.firstOrNull { it.period == slot.period.name }
            val expMin = expectedMinutesFor(slot)
            val st = statusForSlot(slot, r)
            Triple(slot, r, expMin to st)
        }
    }

    val completedCount = slotRows.count { it.second != null }
    val remainingCount = (slotRows.size - completedCount).coerceAtLeast(0)
    val nextDueSlot = slotRows.firstOrNull { it.second == null }?.first

    val extraReadings = remember(dayReadings) {
        dayReadings.filter { r ->
            ScheduleSlot.entries.none { it.period.name == r.period }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("schedule_main_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Header Title + Customize + PDF
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("جدول قراءات Libre 3", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "ملخص تلقائي لقراءات الحساس خلال 7 فترات من اليوم — دون الحاجة لوخز الإصبع",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row {
                    IconButton(onClick = { showCustomize = true }, modifier = Modifier.testTag("schedule_customize_btn")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "تخصيص الجدول والتنبيهات")
                    }
                    IconButton(
                        onClick = {
                            val label = when (viewRange) {
                                1 -> "جدول قياسات هذا الأسبوع"
                                2 -> "جدول قياسات الأسبوع الماضي"
                                else -> "جدول القياسات (${DateTimeHelper.formatFullDateNumeric(selectedDateMillis, tzId)})"
                            }
                            val since = when (viewRange) {
                                1 -> now - 7L * 86_400_000L
                                2 -> now - 14L * 86_400_000L
                                else -> dayStart
                            }
                            onExportSchedulePdf(label, since)
                        },
                        modifier = Modifier.testTag("schedule_pdf_export_btn"),
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "تصدير تقرير الجدول PDF")
                    }
                }
            }
        }

        // 2. Interactive Calendar Date Picker Bar
        item(key = "calendar_bar") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = { viewRange = 0; onShiftDate(-1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "اليوم السابق")
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).clickable { showDatePicker = true }.testTag("schedule_calendar_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    DateTimeHelper.formatDisplayDate(selectedDateMillis, settings.dateDisplayMode, tzId),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                if (!isToday) {
                                    viewRange = 0
                                    onShiftDate(1)
                                }
                            },
                            enabled = !isToday,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "اليوم التالي")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "weekly_summary") {
                            FilterChip(
                                selected = viewRange == 0 && isToday,
                                onClick = { viewRange = 0; onResetToday() },
                                leadingIcon = { Icon(Icons.Rounded.Today, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("اليوم") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = viewRange == 0 && DateTimeHelper.isSameDay(selectedDateMillis, now - 86_400_000L, tzId),
                                onClick = { viewRange = 0; onSelectDateMillis(now - 86_400_000L) },
                                label = { Text("أمس") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = viewRange == 1,
                                onClick = { viewRange = 1 },
                                label = { Text("هذا الأسبوع") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = viewRange == 2,
                                onClick = { viewRange = 2 },
                                label = { Text("الأسبوع الماضي") },
                            )
                        }
                        item {
                            FilterChip(
                                selected = false,
                                onClick = { showDatePicker = true },
                                label = { Text("تقويم...") },
                            )
                        }
                    }
                }
            }
        }

        // 3. Current Glucose Card + Libre 3 Status
        item(key = "libre_card") {
            LibreStyleGlucoseCard(
                latest = latestSensor,
                allReadings = sensorReadings,
                settings = settings,
                footerContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenConnectLibre3() }.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Sensors, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "حساس Libre 3: ${sensorState.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        // 4. Secondary manual entry: the sensor remains the default source
        item(key = "add_reading_btn") {
            Button(
                onClick = { showChoiceSheet = true },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("schedule_add_reading_btn"),
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("إضافة قراءة يدوية (اختياري)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (viewRange == 1 || viewRange == 2) {
            // Weekly Comparison Summary
            val startRange = if (viewRange == 1) now - 7L * 86_400_000L else now - 14L * 86_400_000L
            val endRange = if (viewRange == 1) now else now - 7L * 86_400_000L
            val rangeReadings = sensorReadings.filter { it.measuredAtMillis in startRange..endRange }
            val avg = if (rangeReadings.isNotEmpty()) rangeReadings.map { it.valueMgDl }.average() else null
            val lows = rangeReadings.count { it.valueMgDl < settings.lowThresholdMgDl }
            val highs = rangeReadings.count { it.valueMgDl > settings.postMealTargetHighMgDl }
            val expectedTotal = (enabledSlots.size * 7).coerceAtLeast(1)
            val scheduledDone = rangeReadings
                .map { DateTimeHelper.startOfDayMillis(it.measuredAtMillis, tzId) to it.period }
                .distinct()
                .count { pair -> enabledSlots.any { it.period.name == pair.second } }
            val completionPct = ((scheduledDone * 100.0) / expectedTotal).coerceIn(0.0, 100.0).toInt()

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (viewRange == 1) "ملخص هذا الأسبوع" else "ملخص الأسبوع الماضي",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("المتوسط", avg?.let { settings.unit.format(it) } ?: "—", settings.unit.code, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricTile("عدد القراءات", "${rangeReadings.size}", "قراءة", ext.inRange, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile("نسبة الالتزام", "$completionPct%", "$scheduledDone من $expectedTotal", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricTile("ارتفاع / هبوط", "$highs / $lows", "مرتفع / منخفض", if (lows > 0) ext.low else ext.high, Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            // 5. Daily Completion Summary Card
            item(key = "daily_summary") {
                val totalSlots = slotRows.size.coerceAtLeast(1)
                val progress = completedCount.toFloat() / totalSlots.toFloat()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "$completedCount من " + slotRows.size.toString() + " فترات فيها بيانات حساس",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("فيها بيانات: $completedCount", style = MaterialTheme.typography.labelMedium, color = ext.inRange, fontWeight = FontWeight.SemiBold)
                            Text("لا توجد بيانات: $remainingCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isToday && nextDueSlot != null) {
                            Text(
                                "الفترة التالية التي لم تصل منها بيانات: ${nextDueSlot.labelAr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // 6. The 7 Customizable Schedule Slot Cards
            items(slotRows, key = { it.first.name }) { (slot, reading, meta) ->
                val (expMin, status) = meta
                val classification = reading?.let { GlucoseClassifier.classifyReading(it, settings) }
                val cardBorder = when {
                    classification != null -> classification.border(isDark)
                    status == ScheduleSlotStatus.MISSED -> ext.low.copy(alpha = 0.55f)
                    else -> ext.cardBorder
                }
                val isHistorical = reading?.notes?.contains("[قراءة تاريخية]") == true
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_slot_${slot.name}")
                        .clickable(enabled = reading != null) {
                            if (reading != null) detailSlotData = slot to reading
                        },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    (classification?.accent(isDark)
                                        ?: if (status == ScheduleSlotStatus.MISSED) ext.low else MaterialTheme.colorScheme.primary)
                                        .copy(alpha = 0.14f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when (status) {
                                    ScheduleSlotStatus.RECORDED_SENSOR -> Icons.Rounded.Sensors
                                    ScheduleSlotStatus.RECORDED -> Icons.Rounded.CheckCircle
                                    ScheduleSlotStatus.MISSED -> Icons.Rounded.Warning
                                    ScheduleSlotStatus.NOT_RECORDED -> Icons.Rounded.Schedule
                                },
                                contentDescription = status.labelAr,
                                tint = classification?.accent(isDark)
                                    ?: if (status == ScheduleSlotStatus.MISSED) ext.low else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(slot.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "الموعد: ${formatMinutesOfDay(expMin, settings.use24HourFormat)} • ${status.labelAr}" +
                                    if (isHistorical) " • تاريخية" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status == ScheduleSlotStatus.MISSED) ext.low else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (reading != null && classification != null) {
                                Text(
                                    text = "${classification.labelAr} • ${DateTimeHelper.formatTime(reading.measuredAtMillis, tzId, settings.use24HourFormat)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = classification.accent(isDark),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (reading.valueMgDl >= 240.0) {
                                    Text(
                                        "تنبيه: يُنصح بفحص الكيتونات (≥ 240 mg/dL).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.low,
                                    )
                                }
                            }
                        }
                        if (reading != null && classification != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    settings.unit.format(reading.valueMgDl),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = classification.number(isDark),
                                )
                                Text(settings.unit.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Text(
                                "لا توجد بيانات حساس لهذه الفترة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Manual and imported values stay separate from the Libre 3 sensor view.
            if (manualDayReadings.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("إدخالات يدوية أو مستوردة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                manualDayReadings.size.toString() + " سجل — محفوظ بشكل منفصل ولا يدخل في مؤشرات Libre 3.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            manualDayReadings.take(4).forEach { manual ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(settings.unit.format(manual.valueMgDl) + " " + settings.unit.code, style = MaterialTheme.typography.bodyMedium)
                                    Text(DateTimeHelper.formatTime(manual.measuredAtMillis, tzId, settings.use24HourFormat), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // Extra sensor readings outside the seven named time windows.
            if (extraReadings.isNotEmpty()) {
                item {
                    Text(
                        "قراءات خارج الجدول (${extraReadings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(extraReadings, key = { "extra_${it.id}" }) { r ->
                    val c = GlucoseClassifier.classifyReading(r, settings)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth().clickable { onJumpToChart24h(r.measuredAtMillis) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${runCatching { ReadingPeriod.valueOf(r.period).labelAr }.getOrDefault("عشوائي")} • ${DateTimeHelper.formatTime(r.measuredAtMillis, tzId, settings.use24HourFormat)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (r.notes.isNotBlank()) {
                                    Text(r.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            Text(
                                "${settings.unit.format(r.valueMgDl)} ${settings.unit.code}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = c.accent(isDark),
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet Dialog for "+ تسجيل قراءة السكر"
    if (showChoiceSheet) {
        val dismissThenSelect: (ReadingPeriod, String) -> Unit = { targetPeriod, label ->
            showChoiceSheet = false
            recordingTarget = targetPeriod to label
        }
        Dialog(
            onDismissRequest = { showChoiceSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { showChoiceSheet = false },
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                            )
                        }
                        Text("أين تريد تسجيل القراءة؟", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("1) تسجيل في الجدول اليومي (اختر الخانة):", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState())
                                .testTag("sheet_slots_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            slotRows.forEach { (slot, existing, meta) ->
                                val (_, status) = meta
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (existing != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else ext.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sheet_slot_${slot.name}")
                                        .clickable {
                                            dismissThenSelect(slot.period, slot.labelAr)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(slot.labelAr, fontWeight = FontWeight.Bold)
                                            Text(
                                                status.labelAr + (existing?.let { " • ${settings.unit.format(it.valueMgDl)} ${settings.unit.code}" } ?: ""),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(if (existing != null) "استبدال/إضافة" else "اختيار", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = {
                                dismissThenSelect(ReadingPeriod.RANDOM, "قراءة خارج الجدول")
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("sheet_extra_reading_btn"),
                        ) {
                            Text("2) تسجيل قراءة خارج الجدول", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    // Material3 DatePicker strictly aligned to UTC calendar days to avoid timezone day-shift
    if (showDatePicker) {
        val localCal = remember(selectedDateMillis, tzId) {
            Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply { timeInMillis = selectedDateMillis }
        }
        val initialUtcMillis = remember(localCal) {
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(localCal.get(Calendar.YEAR), localCal.get(Calendar.MONTH), localCal.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val todayUtcEnd = remember(tzId) {
            val todayLocal = Calendar.getInstance(TimeZone.getTimeZone(tzId))
            Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                set(todayLocal.get(Calendar.YEAR), todayLocal.get(Calendar.MONTH), todayLocal.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcEnd
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = pickedUtc }
                        val localPicked = Calendar.getInstance(TimeZone.getTimeZone(tzId)).apply {
                            set(utcCal.get(Calendar.YEAR), utcCal.get(Calendar.MONTH), utcCal.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        viewRange = 0
                        onSelectDateMillis(localPicked)
                    }
                    showDatePicker = false
                }) { Text("اختيار") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("إلغاء") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    recordingTarget?.let { (period, title) ->
        val existingInSlot = dayReadings.firstOrNull { it.period == period.name }
        ScheduleRecordDialog(
            settings = settings,
            targetPeriod = period,
            slotTitle = title,
            selectedDateMillis = selectedDateMillis,
            latestSensorReading = latestSensor,
            existingReadingInSlot = existingInSlot,
            onDismiss = { recordingTarget = null },
            onSave = { valDisplay, unit, src, ts, notes, replace ->
                recordingTarget = null
                onSaveReading(valDisplay, unit, src, period, ts, notes, replace)
            },
        )
    }

    detailSlotData?.let { (slot, r) ->
        val prevReading = prevDayReadings.firstOrNull { it.period == slot.period.name }
        val linkedMeal = slot.linkedMealType?.let { mt ->
            dayMeals.firstOrNull { it.mealType == mt.name }
        }
        SlotDetailDialog(
            slot = slot,
            reading = r,
            expectedMinutes = expectedMinutesFor(slot),
            previousDayReading = prevReading,
            linkedMeal = linkedMeal,
            settings = settings,
            onDismiss = { detailSlotData = null },
            onJumpToChart = { onJumpToChart24h(it.measuredAtMillis) },
            onEditNotes = onUpdateReadingNotes,
            onRecordNew = { recordingTarget = slot.period to slot.labelAr },
        )
    }

    if (showCustomize) {
        CustomizeScheduleDialog(
            settings = settings,
            onDismiss = { showCustomize = false },
            onSave = onSaveCustomization,
        )
    }
}
