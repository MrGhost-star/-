package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sick
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.ActivityIntensity
import com.example.data.model.ActivityType
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun MedicationsTabContent(
    settings: UserSettings,
    medications: List<MedicationEntity>,
    medLogs: List<MedicationLogEntity>,
    onSaveMedication: (MedicationEntity) -> Unit,
    onLogMedication: (MedicationEntity, String) -> Unit,
    onDeleteMedication: (MedicationEntity) -> Unit,
) {
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }
    val takenCount = remember(medLogs) { medLogs.count { it.action == "TAKEN" } }
    val missedCount = remember(medLogs) { medLogs.count { it.action == "MISSED" } }
    val adherencePct = remember(takenCount, missedCount) {
        val total = takenCount + missedCount
        if (total == 0) null else (takenCount * 100) / total
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                    Text(
                        "ممنوع على التطبيق تعديل الجرعات أو اقتراح جرعة جديدة أو إيقاف الدواء. اتبع وصفة طبيبك فقط.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("نسبة الالتزام المسجلة", adherencePct?.let { "$it%" } ?: "—", "$takenCount أُخذ • $missedCount فائت", ext.inRange, Modifier.weight(1f))
                MetricTile("الأدوية الفعالة", "${medications.count { it.isActive }}", "ضمن ملفك", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة دواء حسب الوصفة الطبية")
            }
        }
        if (medications.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MedicalServices,
                    title = "لا توجد أدوية مسجلة",
                    description = "أضف أدويتك الحالية لمتابعة الالتزام والمخزون والتذكيرات.",
                )
            }
        } else {
            items(medications) { med ->
                val isLowStock = med.stockCount <= med.lowStockThreshold
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isLowStock) ext.high else ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.MedicalServices, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${med.name} ${med.strength}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${med.form} • ${med.prescribedDose.ifBlank { "حسب وصفة الطبيب" }} • ${med.scheduledTimeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "المخزون: ${med.stockCount}" + if (isLowStock) " (قرب النفاد)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLowStock) ext.high else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteMedication(med) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (med.instructions.isNotBlank()) {
                            Text("تعليمات الطبيب: ${med.instructions}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLogMedication(med, "TAKEN") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تم تناوله")
                            }
                            OutlinedButton(
                                onClick = { onLogMedication(med, "MISSED") },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) { Text("تم نسيانه") }
                            OutlinedButton(
                                onClick = { onLogMedication(med, "SNOOZED") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("تأجيل") }
                        }
                    }
                }
            }
        }
        if (medLogs.isNotEmpty()) {
            item { SectionHeader("آخر سجلات الأدوية") }
            items(medLogs.take(10)) { log ->
                val actionLabel = when (log.action) {
                    "TAKEN" -> "تم تناوله"
                    "MISSED" -> "تم نسيانه"
                    else -> "تم التأجيل"
                }
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = MaterialTheme.shapes.small) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("${log.medicationName} • $actionLabel", style = MaterialTheme.typography.bodyMedium)
                        Text(DateTimeHelper.formatShortDateTime(log.timestampMillis, settings.travelTimeZoneId), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var generic by remember { mutableStateOf("") }
        var strength by remember { mutableStateOf("") }
        var form by remember { mutableStateOf("أقراص") }
        var dose by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        var timeLabel by remember { mutableStateOf("08:00 ص") }
        var stock by remember { mutableStateOf("30") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة دواء جديد") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                    item { OutlinedTextField(name, { name = it }, label = { Text("اسم الدواء") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(generic, { generic = it }, label = { Text("الاسم العلمي (اختياري)") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(strength, { strength = it }, label = { Text("التركيز") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(form, { form = it }, label = { Text("الشكل") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item { OutlinedTextField(dose, { dose = it }, label = { Text("الجرعة الموصوفة") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(timeLabel, { timeLabel = it }, label = { Text("وقت الاستخدام") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(instructions, { instructions = it }, label = { Text("تعليمات الطبيب") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        OutlinedTextField(
                            stock, { stock = it },
                            label = { Text("الكمية الحالية بالمخزون") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveMedication(
                            MedicationEntity(
                                name = name.trim(),
                                genericName = generic.trim(),
                                strength = strength.trim(),
                                form = form.trim().ifBlank { "أقراص" },
                                prescribedDose = dose.trim(),
                                instructions = instructions.trim(),
                                scheduledTimeLabel = timeLabel.trim(),
                                stockCount = DateTimeHelper.normalizeNumericInput(stock).toIntOrNull()?.coerceAtLeast(0) ?: 30,
                            )
                        )
                        showAdd = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun ActivityTabContent(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    activities: List<ActivityLogEntity>,
    onSaveActivity: (ActivityType, Int, ActivityIntensity, String) -> Unit,
    onDeleteActivity: (ActivityLogEntity) -> Unit,
) {
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }
    val comparisons = remember(readings, activities, settings) {
        GlucoseAnalyticsEngine.computeComparisons(readings, activities, settings.travelTimeZoneId)
    }
    val activeVsRest = comparisons.lastOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "تنبيه سلامة: لا يقترح سُكّري ممارسة الرياضة لمجرد ارتفاع السكر دون مراعاة الأعراض وحداثة القراءة وتوجيه الطبيب.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        if (activeVsRest != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        "متوسط أيام النشاط",
                        activeVsRest.currentAvgMgDl?.let { settings.unit.format(it) } ?: "—",
                        "${activeVsRest.currentCount} قراءة",
                        ext.inRange,
                        Modifier.weight(1f),
                    )
                    MetricTile(
                        "متوسط أيام الراحة",
                        activeVsRest.previousAvgMgDl?.let { settings.unit.format(it) } ?: "—",
                        "${activeVsRest.previousCount} قراءة",
                        MaterialTheme.colorScheme.primary,
                        Modifier.weight(1f),
                    )
                }
            }
        }
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تسجيل نشاط بدني")
            }
        }
        if (activities.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.DirectionsWalk,
                    title = "لا توجد أنشطة مسجلة",
                    description = "سجّل المشي أو التمارين لمقارنة الأنماط بين أيام النشاط والراحة.",
                )
            }
        } else {
            items(activities) { act ->
                val typeLabel = runCatching { ActivityType.valueOf(act.activityType).labelAr }.getOrDefault(act.activityType)
                val intLabel = runCatching { ActivityIntensity.valueOf(act.intensity).labelAr }.getOrDefault(act.intensity)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(ext.inRange.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DirectionsWalk, null, tint = ext.inRange, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$typeLabel • ${act.durationMinutes} دقيقة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "الشدة: $intLabel • ${DateTimeHelper.formatShortDateTime(act.startTimeMillis, settings.travelTimeZoneId)}" +
                                    (act.preGlucoseMgDl?.let { " • قبل: ${settings.unit.format(it)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (act.notes.isNotBlank()) {
                                Text(act.notes, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { onDeleteActivity(act) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var type by remember { mutableStateOf(ActivityType.WALKING) }
        var intensity by remember { mutableStateOf(ActivityIntensity.MODERATE) }
        var duration by remember { mutableStateOf("30") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("تسجيل نشاط بدني") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ActivityType.entries) { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelAr) })
                        }
                    }
                    OutlinedTextField(
                        duration, { duration = it },
                        label = { Text("المدة (دقائق)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ActivityIntensity.entries.forEach { i ->
                            FilterChip(selected = intensity == i, onClick = { intensity = i }, label = { Text(i.labelAr) })
                        }
                    }
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveActivity(type, DateTimeHelper.normalizeNumericInput(duration).toIntOrNull()?.coerceIn(1, 600) ?: 30, intensity, notes)
                    showAdd = false
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun SymptomsTabContent(
    settings: UserSettings,
    symptoms: List<SymptomLogEntity>,
    onSaveSymptom: (String, Int, Int, String) -> Unit,
    onDeleteSymptom: (SymptomLogEntity) -> Unit,
) {
    val ext = SukkariTheme.extended
    val presets = listOf("الدوخة", "التعب", "العطش", "كثرة التبول", "الصداع", "التعرق", "الرجفة", "الجوع", "التشوش")
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تسجيل عرض صحي")
            }
        }
        item {
            Text("ربط الأعراض تلقائياً:", style = MaterialTheme.typography.labelLarge)
            Text(
                "عند تسجيل أي عرض يربطه سُكّري بأقرب قراءة ووجبة ونشاط لتسهيل مراجعتك مع الطبيب دون إصدار تشخيص.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (symptoms.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Sick,
                    title = "لا توجد أعراض مسجلة",
                    description = "يمكنك توثيق الدوخة أو التعرق أو العطش أو غيرها عند حدوثها.",
                )
            }
        } else {
            items(symptoms) { s ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(ext.urgentHigh.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Sick, null, tint = ext.urgentHigh, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.symptomName} • شدة ${s.severity}/5", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${DateTimeHelper.formatShortDateTime(s.timestampMillis, settings.travelTimeZoneId)} • ${s.durationMinutes} د",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val links = buildList {
                                s.nearestGlucoseMgDl?.let { add("قراءة قريبة: ${settings.unit.format(it)}") }
                                if (s.nearestMealName.isNotBlank()) add("وجبة: ${s.nearestMealName}")
                                if (s.nearestActivityName.isNotBlank()) add("نشاط: ${s.nearestActivityName}")
                            }
                            if (links.isNotEmpty()) {
                                Text(links.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        IconButton(onClick = { onDeleteSymptom(s) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf(presets.first()) }
        var severity by remember { mutableFloatStateOf(3f) }
        var duration by remember { mutableStateOf("15") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("تسجيل عرض صحي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { p ->
                            FilterChip(selected = name == p, onClick = { name = p }, label = { Text(p) })
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("اسم العرض") }, modifier = Modifier.fillMaxWidth())
                    Text("درجة الشدة: ${severity.toInt()} / 5", style = MaterialTheme.typography.labelLarge)
                    Slider(value = severity, onValueChange = { severity = it }, valueRange = 1f..5f, steps = 3)
                    OutlinedTextField(
                        duration, { duration = it },
                        label = { Text("المدة (دقائق)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات إضافية") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveSymptom(name, severity.toInt(), DateTimeHelper.normalizeNumericInput(duration).toIntOrNull()?.coerceIn(1, 1440) ?: 15, notes)
                        showAdd = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun SleepTabContent(
    settings: UserSettings,
    sleepLogs: List<SleepLogEntity>,
    readings: List<GlucoseReadingEntity>,
    onSaveSleep: (bedTimeLabel: String, wakeTimeLabel: String, durationMinutes: Int, qualityRating: Int, notes: String) -> Unit,
    onDeleteSleep: (SleepLogEntity) -> Unit,
) {
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }
    val comparison = remember(sleepLogs, readings, settings.travelTimeZoneId) {
        GlucoseAnalyticsEngine.computeSleepMorningComparison(sleepLogs, readings, settings.travelTimeZoneId)
    }
    val avgMinutes = remember(sleepLogs) {
        sleepLogs.takeIf { it.isNotEmpty() }?.map { it.durationMinutes }?.average()?.toInt()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    "متوسط ساعات النوم",
                    avgMinutes?.let { "${it / 60}س ${it % 60}د" } ?: "—",
                    "${sleepLogs.size} سجل",
                    MaterialTheme.colorScheme.primary,
                    Modifier.weight(1f),
                )
                MetricTile(
                    "صائم بعد نوم ≥ 7س",
                    comparison.goodSleepAvgMgDl?.let { settings.unit.format(it) } ?: "—",
                    "${comparison.goodSleepDays} يوم",
                    ext.inRange,
                    Modifier.weight(1f),
                )
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "مقارنة سريعة مع سكر الصائم الصباحي: بعد نوم أقل من 7 ساعات = ${comparison.shortSleepAvgMgDl?.let { "${settings.unit.format(it)} ${settings.unit.labelAr}" } ?: "لا توجد بيانات كافية"} (${comparison.shortSleepDays} يوم). المقارنة للعرض فقط ولا تعني علاقة سببية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("تسجيل ساعات النوم")
            }
        }
        if (sleepLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Bedtime,
                    title = "لا توجد سجلات نوم بعد",
                    description = "سجّل مدة وجودة نومك لمتابعة ارتباطها الزمني بقراءات الصائم الصباحية.",
                )
            }
        } else {
            items(sleepLogs, key = { it.id }) { log ->
                val hrs = log.durationMinutes / 60
                val mins = log.durationMinutes % 60
                val qualityText = when (log.qualityRating) {
                    1 -> "متعب جداً"
                    2 -> "ضعيف"
                    3 -> "متوسط"
                    4 -> "جيد"
                    else -> "ممتاز"
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${hrs} ساعة و ${mins} دقيقة • جودة: $qualityText (${log.qualityRating}/5)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "من ${log.bedTimeLabel} إلى ${log.wakeTimeLabel} • ${DateTimeHelper.formatShortDateTime(log.timestampMillis, settings.travelTimeZoneId)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (log.notes.isNotBlank()) {
                                Text(log.notes, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { onDeleteSleep(log) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف سجل النوم", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var bedTime by remember { mutableStateOf("11:00 م") }
        var wakeTime by remember { mutableStateOf("06:30 ص") }
        var hoursText by remember { mutableStateOf("7") }
        var minutesText by remember { mutableStateOf("30") }
        var quality by remember { mutableFloatStateOf(4f) }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("تسجيل سجل نوم") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(bedTime, { bedTime = it }, label = { Text("وقت النوم") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(wakeTime, { wakeTime = it }, label = { Text("وقت الاستيقاظ") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                hoursText, { hoursText = it },
                                label = { Text("الساعات") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                minutesText, { minutesText = it },
                                label = { Text("الدقائق") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item {
                        Text("جودة النوم: ${quality.toInt()} / 5", style = MaterialTheme.typography.labelLarge)
                        Slider(value = quality, onValueChange = { quality = it }, valueRange = 1f..5f, steps = 3)
                    }
                    item {
                        OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات (اختياري)") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = DateTimeHelper.normalizeNumericInput(hoursText).toIntOrNull()?.coerceIn(0, 24) ?: 7
                    val m = DateTimeHelper.normalizeNumericInput(minutesText).toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val total = (h * 60 + m).coerceAtLeast(15)
                    onSaveSleep(bedTime.trim().ifBlank { "11:00 م" }, wakeTime.trim().ifBlank { "06:30 ص" }, total, quality.toInt(), notes.trim())
                    showAdd = false
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text("إلغاء") } },
        )
    }
}

