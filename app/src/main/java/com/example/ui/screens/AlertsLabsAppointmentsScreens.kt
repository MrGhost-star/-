package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.LabResultEntity
import com.example.data.model.AlertRuleType
import com.example.data.model.AlertSeverity
import com.example.data.prefs.UserSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun AlertsCenterScreen(
    settings: UserSettings,
    alerts: List<AlertRecordEntity>,
    onToggleRule: (AlertRuleType) -> Unit,
    onSetPrefs: (vibration: Boolean, overrideDnd: Boolean, hideSensitive: Boolean) -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onTestNotification: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "التنبيهات والإشعارات",
            subtitle = "تحكم كامل بالتنبيهات الحرجة وسجل الإنذارات",
            onBack = onBack,
            actions = {
                if (alerts.any { !it.isRead }) {
                    IconButton(onClick = onMarkAllRead) {
                        Icon(Icons.Rounded.DoneAll, contentDescription = "تمييز الكل كمقروء")
                    }
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختبار وصول التنبيهات على الهاتف", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "تحقق من وصول الإشعارات والصوت والاهتزاز أثناء قفل الشاشة وتوفير البطارية (مهم على Infinix Smart 10).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onTestNotification(true) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("اختبار حرج")
                            }
                            OutlinedButton(onClick = { onTestNotification(false) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text("اختبار قياسي")
                            }
                        }
                    }
                }
            }
            item { SectionHeader("سلوك الإشعارات والخصوصية") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        SwitchRow("الاهتزاز مع التنبيهات", settings.alertVibration) {
                            onSetPrefs(it, settings.criticalOverrideDnd, settings.hideSensitiveNotifications)
                        }
                        SwitchRow("تجاوز عدم الإزعاج للتنبيهات الحرجة", settings.criticalOverrideDnd) {
                            onSetPrefs(settings.alertVibration, it, settings.hideSensitiveNotifications)
                        }
                        SwitchRow("إخفاء القيم الصحية في شاشة القفل", settings.hideSensitiveNotifications) {
                            onSetPrefs(settings.alertVibration, settings.criticalOverrideDnd, it)
                        }
                    }
                }
            }
            item { SectionHeader("أنواع التنبيهات المستقلة") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        AlertRuleType.entries.forEach { rule ->
                            SwitchRow(
                                label = rule.labelAr + if (rule.isMedicalCritical) " (حرج)" else "",
                                checked = rule.name in settings.enabledAlerts,
                                onToggle = { onToggleRule(rule) },
                            )
                        }
                    }
                }
            }
            item { SectionHeader("سجل التنبيهات (${alerts.size})") }
            if (alerts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "لا توجد تنبيهات مسجلة",
                        description = "ستظهر هنا تنبيهات الانخفاض والارتفاع والاختبارات.",
                    )
                }
            } else {
                items(alerts) { alert ->
                    val isCrit = alert.severity == AlertSeverity.CRITICAL.name
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (alert.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isCrit) 0.45f else 0.25f)
                        ),
                        border = BorderStroke(1.dp, if (isCrit) ext.urgentLow.copy(alpha = 0.5f) else ext.cardBorder),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(alert.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "${DateTimeHelper.formatShortDateTime(alert.timestampMillis, settings.travelTimeZoneId)} • ${alert.source}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!alert.isRead) {
                                TextButton(onClick = { onMarkRead(alert.id) }) { Text("مقروء") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
fun LabsScreen(
    settings: UserSettings,
    labs: List<LabResultEntity>,
    onSaveLab: (LabResultEntity) -> Unit,
    onDeleteLab: (LabResultEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar("التحاليل الطبية والمخبرية", "HbA1c • وظائف الكلى • الدهون", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                    Text(
                        "تنبيه: تُعرض النتائج مقارنةً بالمجال المرجعي المطبوع من المختبر فقط، ولا يستنتج سُكّري تشخيصاً من نتيجة منفردة.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة نتيجة تحليل مخبري")
                }
            }
            if (labs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Science,
                        title = "سجل التحاليل فارغ",
                        description = "سجّل نتائج HbA1c والكلى والدهون لمقارنتها مع المرجع المخبري وتجهيز ملخص للطبيب.",
                    )
                }
            } else {
                items(labs) { lab ->
                    val previousSame = remember(labs, lab) {
                        labs.filter { it.testName == lab.testName && it.id != lab.id && it.testDateMillis <= lab.testDateMillis }
                            .maxByOrNull { it.testDateMillis }
                    }
                    val delta = previousSame?.let { lab.resultValue - it.resultValue }
                    val status = when {
                        lab.refLow != null && lab.resultValue < lab.refLow -> "أقل من المرجع" to ext.low
                        lab.refHigh != null && lab.resultValue > lab.refHigh -> "أعلى من المرجع" to ext.high
                        lab.refLow != null || lab.refHigh != null -> "ضمن المرجع" to ext.inRange
                        else -> "غير محدد المرجع" to ext.stale
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(CircleShape).background(status.second.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Science, null, tint = status.second, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${lab.testName}: ${lab.resultValue} ${lab.unit}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    buildString {
                                        append(status.first)
                                        if (delta != null) {
                                            val sign = if (delta >= 0) "+" else ""
                                            append(" • الفرق عن السابق: $sign${String.format(java.util.Locale.US, "%.1f", delta)} ${lab.unit}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = status.second,
                                )
                                Text(
                                    "${lab.category} • ${DateTimeHelper.formatCompactGregorian(lab.testDateMillis, settings.travelTimeZoneId)}" +
                                        if (lab.labName.isNotBlank()) " • ${lab.labName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (lab.refLow != null || lab.refHigh != null) {
                                    Text("المجال المرجعي: ${lab.refLow ?: "—"} – ${lab.refHigh ?: "—"} ${lab.unit}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = { onDeleteLab(lab) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        val presets = listOf(
            "HbA1c",
            "وظائف الكلى (eGFR)",
            "الكرياتينين",
            "نسبة الألبومين/الكرياتينين ACR",
            "الكوليسترول LDL",
            "الدهون الثلاثية",
            "سكر صائم مخبري",
            "ضغط الدم (انقباضي)",
            "الوزن",
        )
        var name by remember { mutableStateOf("HbA1c") }
        var category by remember { mutableStateOf("السكري") }
        var valueText by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("%") }
        var refLow by remember { mutableStateOf("4.0") }
        var refHigh by remember { mutableStateOf("5.6") }
        var labName by remember { mutableStateOf("") }
        var attachUri by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { attachUri = it?.toString() }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة تحليل أو قياس حيوي") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(presets) { p ->
                                FilterChip(selected = name == p, onClick = {
                                    name = p
                                    when {
                                        p == "HbA1c" -> { unit = "%"; refLow = "4.0"; refHigh = "5.6"; category = "السكري" }
                                        p.contains("الكلى") -> { unit = "mL/min"; refLow = "60"; refHigh = "120"; category = "وظائف الكلى" }
                                        p.contains("ACR") -> { unit = "mg/g"; refLow = "0"; refHigh = "30"; category = "وظائف الكلى" }
                                        p.contains("LDL") || p.contains("الدهون") -> { unit = "mg/dL"; refLow = ""; refHigh = "100"; category = "الدهون" }
                                        p.contains("ضغط الدم") -> { unit = "mmHg"; refLow = "90"; refHigh = "120"; category = "القياسات الحيوية" }
                                        p == "الوزن" -> { unit = "kg"; refLow = ""; refHigh = ""; category = "القياسات الحيوية" }
                                    }
                                }, label = { Text(p) })
                            }
                        }
                    }
                    item { OutlinedTextField(name, { name = it }, label = { Text("اسم التحليل / القياس") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(valueText, { valueText = it }, label = { Text("النتيجة") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(unit, { unit = it }, label = { Text("الوحدة") }, modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(refLow, { refLow = it }, label = { Text("المرجع الأدنى") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                            OutlinedTextField(refHigh, { refHigh = it }, label = { Text("المرجع الأعلى") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }
                    }
                    item { OutlinedTextField(labName, { labName = it }, label = { Text("اسم المختبر (اختياري)") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (attachUri == null) "إرفاق صورة التقرير" else "تم إرفاق الصورة")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = DateTimeHelper.normalizeNumericInput(valueText).toDoubleOrNull()
                    if (name.isNotBlank() && v != null) {
                        onSaveLab(
                            LabResultEntity(
                                testName = name.trim(),
                                category = category,
                                resultValue = v,
                                unit = unit.trim(),
                                refLow = DateTimeHelper.normalizeNumericInput(refLow).toDoubleOrNull(),
                                refHigh = DateTimeHelper.normalizeNumericInput(refHigh).toDoubleOrNull(),
                                testDateMillis = System.currentTimeMillis(),
                                labName = labName.trim(),
                                attachmentUri = attachUri,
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
fun AppointmentsScreen(
    settings: UserSettings,
    appointments: List<AppointmentEntity>,
    onSave: (AppointmentEntity) -> Unit,
    onToggleDone: (AppointmentEntity) -> Unit,
    onDelete: (AppointmentEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar("المواعيد والتذكيرات", "الطبيب • التحاليل • تبديل الحساس", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة موعد أو تذكير")
                }
            }
            if (appointments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "لا توجد مواعيد مجدولة",
                        description = "أضف مواعيد الطبيب أو التحاليل أو تجديد الوصفات مع قائمة أسئلتك الخاصة.",
                    )
                }
            } else {
                items(appointments) { ap ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
                            Checkbox(checked = ap.isCompleted, onCheckedChange = { onToggleDone(ap) })
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ap.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${ap.category} • ${DateTimeHelper.formatDisplayDate(ap.dateTimeMillis, settings.dateDisplayMode, settings.travelTimeZoneId)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (ap.doctorOrLocation.isNotBlank()) Text("الموقع / الطبيب: ${ap.doctorOrLocation}", style = MaterialTheme.typography.labelSmall)
                                if (ap.doctorQuestions.isNotBlank()) Text("أسئلة للطبيب: ${ap.doctorQuestions}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDelete(ap) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        val cats = listOf("موعد طبيب", "تحاليل", "متابعة", "تجديد وصفة", "تغيير الحساس")
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(cats.first()) }
        var daysAhead by remember { mutableStateOf("7") }
        var doctor by remember { mutableStateOf("") }
        var questions by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("موعد جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(cats) { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("عنوان الموعد") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        daysAhead, { daysAhead = it },
                        label = { Text("بعد كم يوم من اليوم؟") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(doctor, { doctor = it }, label = { Text("الطبيب / العيادة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(questions, { questions = it }, label = { Text("أسئلة تجهزها للطبيب") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val d = DateTimeHelper.normalizeNumericInput(daysAhead).toIntOrNull()?.coerceIn(0, 365) ?: 7
                        val ts = DateTimeHelper.shiftDays(System.currentTimeMillis(), d, settings.travelTimeZoneId)
                        onSave(
                            AppointmentEntity(
                                title = title.trim(),
                                category = category,
                                dateTimeMillis = ts,
                                doctorOrLocation = doctor.trim(),
                                doctorQuestions = questions.trim(),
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
