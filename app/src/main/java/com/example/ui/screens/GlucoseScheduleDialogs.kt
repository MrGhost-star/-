package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.ReadingPeriod
import com.example.data.model.ScheduleSlot
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseClassifier
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import java.util.Calendar
import java.util.TimeZone

internal enum class ScheduleSlotStatus(val labelAr: String) {
    RECORDED_SENSOR("تم تسجيله من المستشعر"),
    RECORDED("مسجل"),
    MISSED("فات موعده"),
    NOT_RECORDED("لم تسجل بعد"),
}

internal fun formatMinutesOfDay(mins: Int, use24Hour: Boolean): String {
    val h24 = (mins / 60).coerceIn(0, 23)
    val m = (mins % 60).coerceIn(0, 59)
    return if (use24Hour) {
        String.format(java.util.Locale.US, "%02d:%02d", h24, m)
    } else {
        val period = if (h24 < 12) "ص" else "م"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        String.format(java.util.Locale.US, "%02d:%02d %s", h12, m, period)
    }
}

@Composable
internal fun ScheduleRecordDialog(
    settings: UserSettings,
    targetPeriod: ReadingPeriod,
    slotTitle: String,
    selectedDateMillis: Long,
    latestSensorReading: GlucoseReadingEntity?,
    existingReadingInSlot: GlucoseReadingEntity?,
    onDismiss: () -> Unit,
    onSave: (displayValue: Double, unit: GlucoseUnit, source: GlucoseSource, measuredAtMillis: Long, notes: String, replaceExisting: GlucoseReadingEntity?) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ext = SukkariTheme.extended
    val isPastDate = !DateTimeHelper.isSameDay(selectedDateMillis, System.currentTimeMillis(), settings.travelTimeZoneId) &&
        selectedDateMillis < System.currentTimeMillis()
    val tz = remember(settings.travelTimeZoneId) { TimeZone.getTimeZone(settings.travelTimeZoneId) }
    val initialCal = remember(selectedDateMillis) {
        Calendar.getInstance(tz).apply {
            val now = Calendar.getInstance(tz)
            timeInMillis = selectedDateMillis
            if (!isPastDate) {
                set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, now.get(Calendar.MINUTE))
            }
        }
    }

    var inputMode by remember { mutableIntStateOf(if (latestSensorReading != null && !isPastDate) 0 else 1) } // 0 = sensor, 1 = manual
    var chosenUnit by remember { mutableStateOf(settings.unit) }
    var valueText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var replaceOld by remember { mutableStateOf(existingReadingInSlot != null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val buildTimestamp = {
        Calendar.getInstance(tz).apply {
            timeInMillis = selectedDateMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("تسجيل: $slotTitle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = DateTimeHelper.formatFullDateNumeric(selectedDateMillis, settings.travelTimeZoneId) +
                        if (isPastDate) " • قراءة تاريخية" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPastDate) ext.high else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (existingReadingInSlot != null) {
                    Surface(
                        color = ext.high.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ext.high.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Warning, null, tint = ext.high, modifier = Modifier.size(18.dp))
                                Text(
                                    "توجد قراءة مسجلة في هذه الخانة (${settings.unit.format(existingReadingInSlot.valueMgDl)} ${settings.unit.code})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = replaceOld,
                                    onClick = { replaceOld = true },
                                    label = { Text("استبدال القديمة") },
                                )
                                FilterChip(
                                    selected = !replaceOld,
                                    onClick = { replaceOld = false },
                                    label = { Text("إضافة كقراءة ثانية") },
                                )
                            }
                        }
                    }
                }

                // Sensor vs Manual selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = inputMode == 0,
                        onClick = { inputMode = 0 },
                        enabled = latestSensorReading != null,
                        leadingIcon = { Icon(Icons.Rounded.Sensors, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("من Libre 3") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = inputMode == 1,
                        onClick = { inputMode = 1 },
                        leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("إدخال يدوي") },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (inputMode == 0 && latestSensorReading != null) {
                    val c = GlucoseClassifier.classifyReading(latestSensorReading, settings)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = c.bgStart(isDark)),
                        border = BorderStroke(1.dp, c.border(isDark)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(c.labelAr, style = MaterialTheme.typography.labelMedium, color = c.accent(isDark), fontWeight = FontWeight.Bold)
                            Text(
                                "${settings.unit.format(latestSensorReading.valueMgDl)} ${settings.unit.code}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = c.number(isDark),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "وقت القياس الأصلي: ${DateTimeHelper.formatShortDateTime(latestSensorReading.measuredAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                "وقت الاستقبال: ${DateTimeHelper.formatShortDateTime(latestSensorReading.receivedAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val ageMin = ((System.currentTimeMillis() - latestSensorReading.measuredAtMillis) / 60_000L).coerceAtLeast(0)
                            if (ageMin > 20L) {
                                Text(
                                    "تنبيه: هذه القراءة أقدم من $ageMin دقيقة — تأكد أنها مناسبة للخانة المختارة.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.high,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlucoseUnit.entries.forEach { u ->
                            FilterChip(
                                selected = chosenUnit == u,
                                onClick = { chosenUnit = u },
                                label = { Text(u.code) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { valueText = DateTimeHelper.normalizeNumericInput(it) },
                        label = { Text("قراءة السكر (${chosenUnit.code})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("schedule_value_input"),
                    )
                    // Editable hour/minute steppers
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.AccessTime, null, modifier = Modifier.size(16.dp))
                                Text("الوقت: ${formatMinutesOfDay(hour * 60 + minute, settings.use24HourFormat)}", fontWeight = FontWeight.SemiBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    val total = (hour * 60 + minute - 15 + 1440) % 1440
                                    hour = total / 60; minute = total % 60
                                }) { Text("-15د") }
                                TextButton(onClick = {
                                    val total = (hour * 60 + minute + 15) % 1440
                                    hour = total / 60; minute = total % 60
                                }) { Text("+15د") }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("ملاحظة (اختياري)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (inputMode == 0 && latestSensorReading != null) {
                        val valDisplay = settings.unit.fromMgDl(latestSensorReading.valueMgDl)
                        val noteFinal = buildString {
                            if (notesText.isNotBlank()) append(notesText.trim())
                            if (notesText.isNotBlank()) append(" • ")
                            append("اعتماد قراءة Libre 3")
                        }
                        onSave(
                            valDisplay,
                            settings.unit,
                            GlucoseSource.SENSOR_DIRECT,
                            latestSensorReading.measuredAtMillis,
                            noteFinal,
                            if (replaceOld) existingReadingInSlot else null,
                        )
                    } else {
                        val num = DateTimeHelper.normalizeNumericInput(valueText).toDoubleOrNull()
                        val mgDl = num?.let { chosenUnit.toMgDl(it) } ?: -1.0
                        if (num == null || mgDl !in 20.0..650.0) {
                            errorMsg = "أدخل قيمة سكر صالحة (بين 20 و650 mg/dL)."
                            return@Button
                        }
                        val ts = buildTimestamp()
                        if (ts > System.currentTimeMillis() + 5 * 60_000L) {
                            errorMsg = "لا يمكن تسجيل قراءة حقيقية في المستقبل."
                            return@Button
                        }
                        val noteFinal = buildString {
                            if (isPastDate) append("[قراءة تاريخية] ")
                            append(notesText.trim())
                        }.trim()
                        onSave(
                            num,
                            chosenUnit,
                            GlucoseSource.MANUAL,
                            ts,
                            noteFinal,
                            if (replaceOld) existingReadingInSlot else null,
                        )
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("schedule_confirm_save"),
            ) {
                Text("حفظ القراءة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}

@Composable
internal fun SlotDetailDialog(
    slot: ScheduleSlot,
    reading: GlucoseReadingEntity,
    expectedMinutes: Int,
    previousDayReading: GlucoseReadingEntity?,
    linkedMeal: MealEntity?,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onJumpToChart: (GlucoseReadingEntity) -> Unit,
    onEditNotes: (GlucoseReadingEntity, String) -> Unit,
    onRecordNew: () -> Unit,
) {
    val c = GlucoseClassifier.classifyReading(reading, settings)
    var noteEdit by remember(reading.id) { mutableStateOf(reading.notes) }
    val srcLabel = runCatching { GlucoseSource.valueOf(reading.source).labelAr }.getOrDefault(reading.source)
    val isSensor = reading.source == GlucoseSource.SENSOR_DIRECT.name

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تفاصيل: ${slot.labelAr}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "${settings.unit.format(reading.valueMgDl)} ${settings.unit.code} — ${c.labelAr}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.accent(false),
                )
                Text("الوقت المتوقع: ${formatMinutesOfDay(expectedMinutes, settings.use24HourFormat)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "الوقت الفعلي: ${DateTimeHelper.formatShortDateTime(reading.measuredAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text("المصدر: $srcLabel", style = MaterialTheme.typography.bodySmall)
                if (isSensor) {
                    Text(
                        "ملاحظة الحفظ: القيمة الأصلية للمستشعر محفوظة كما وردت ولا تُعدَّل.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(c.appliedRangeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                c.safetyGuidance?.let { guide ->
                    Surface(color = Color(0xFFFFF3CD), shape = RoundedCornerShape(8.dp)) {
                        Text(guide, style = MaterialTheme.typography.bodySmall, color = Color(0xFF6A4400), modifier = Modifier.padding(8.dp))
                    }
                }
                if (linkedMeal != null) {
                    Text("الوجبة المرتبطة: ${linkedMeal.name} (${linkedMeal.carbsGrams.toInt()} جم كارب)", style = MaterialTheme.typography.bodySmall)
                }
                if (previousDayReading != null) {
                    val diff = reading.valueMgDl - previousDayReading.valueMgDl
                    val sign = if (diff > 0) "+" else ""
                    Text(
                        "مقارنة باليوم السابق: ${settings.unit.format(previousDayReading.valueMgDl)} ${settings.unit.code} (${sign}${settings.unit.format(diff)})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = noteEdit,
                    onValueChange = { noteEdit = it },
                    label = { Text("تعديل الملاحظة (يُحفظ في سجل التعديلات)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onJumpToChart(reading); onDismiss() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.ShowChart, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("عرض على منحنى 24 ساعة")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onEditNotes(reading, noteEdit)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("حفظ الملاحظة") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onDismiss(); onRecordNew() }) { Text("تحديث/إضافة") }
                TextButton(onClick = onDismiss) { Text("إغلاق") }
            }
        },
    )
}

@Composable
internal fun CustomizeScheduleDialog(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSave: (
        enabledSlots: Set<String>,
        reminderSlots: Set<String>,
        slotMinutesMap: Map<ScheduleSlot, Int>,
        medicationRemindersEnabled: Boolean,
        bedtimeLowMgDl: Double,
        bedtimeHighMgDl: Double,
    ) -> Unit,
) {
    var enabledSlots by remember { mutableStateOf(settings.enabledScheduleSlots) }
    var reminderSlots by remember { mutableStateOf(settings.scheduleSlotReminders) }
    var medReminders by remember { mutableStateOf(settings.medicationRemindersEnabled) }
    val slotMinutes = remember {
        mutableStateMapOf<ScheduleSlot, Int>().apply {
            ScheduleSlot.entries.forEach { put(it, settings.minutesForSlot(it)) }
        }
    }
    var bedtimeLowText by remember {
        mutableStateOf(if (settings.bedtimeTargetLowMgDl > 0) settings.bedtimeTargetLowMgDl.toInt().toString() else "")
    }
    var bedtimeHighText by remember {
        mutableStateOf(if (settings.bedtimeTargetHighMgDl > 0) settings.bedtimeTargetHighMgDl.toInt().toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تخصيص الجدول والتنبيهات", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إشعارات تذكير أكل الدواء", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text("جدولة إشعارات تلقائية لكل دواء نشط مسجل.", style = MaterialTheme.typography.labelSmall)
                            }
                            Switch(checked = medReminders, onCheckedChange = { medReminders = it })
                        }
                    }
                }
                items(ScheduleSlot.entries) { slot ->
                    val isEnabled = slot.name in enabledSlots
                    val isRemOn = slot.name in reminderSlots
                    val mins = slotMinutes[slot] ?: slot.defaultMinutesOfDay
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(slot.labelAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { on ->
                                        enabledSlots = if (on) enabledSlots + slot.name else enabledSlots - slot.name
                                    },
                                )
                            }
                            if (isEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("الوقت: ${formatMinutesOfDay(mins, settings.use24HourFormat)}", style = MaterialTheme.typography.bodySmall)
                                    Row {
                                        TextButton(onClick = { slotMinutes[slot] = (mins - 30 + 1440) % 1440 }) { Text("-30د") }
                                        TextButton(onClick = { slotMinutes[slot] = (mins + 30) % 1440 }) { Text("+30د") }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.NotificationsActive, null, modifier = Modifier.size(16.dp))
                                        Text("تذكير القياس", style = MaterialTheme.typography.labelMedium)
                                    }
                                    Switch(
                                        checked = isRemOn,
                                        onCheckedChange = { on ->
                                            reminderSlots = if (on) reminderSlots + slot.name else reminderSlots - slot.name
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("هدف قبل النوم (اختياري — من طبيبك)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "اتركه فارغاً لعدم فرض نطاق عام غير مخصص لقبل النوم.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bedtimeLowText,
                            onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) bedtimeLowText = it },
                            label = { Text("الحد الأدنى (mg/dL)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = bedtimeHighText,
                            onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) bedtimeHighText = it },
                            label = { Text("الحد الأعلى (mg/dL)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bLow = bedtimeLowText.toDoubleOrNull() ?: 0.0
                    val bHigh = bedtimeHighText.toDoubleOrNull() ?: 0.0
                    val validBed = bLow > 0 && bHigh > bLow
                    onSave(
                        enabledSlots,
                        reminderSlots,
                        slotMinutes.toMap(),
                        medReminders,
                        if (validBed) bLow else 0.0,
                        if (validBed) bHigh else 0.0,
                    )
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("حفظ التخصيص") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("إلغاء") }
        },
    )
}
