package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.db.GlucoseReadingEntity
import com.example.data.model.DateDisplayMode
import com.example.data.model.GlucoseUnit
import com.example.data.model.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import kotlinx.coroutines.launch

@Composable
fun ReportsScreen(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    onExportPdf: suspend (String, Long, Boolean, Boolean, Boolean, Boolean, Boolean) -> android.net.Uri,
    onExportCsv: suspend () -> android.net.Uri,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = SukkariTheme.extended

    val periods = listOf(
        "يومي" to 86_400_000L,
        "أسبوعي (7 أيام)" to 7L * 86_400_000L,
        "شهري (30 يوماً)" to 30L * 86_400_000L,
        "3 أشهر (90 يوماً)" to 90L * 86_400_000L,
    )
    var selectedPeriod by remember { mutableStateOf(periods[1]) }
    var includeMeals by remember { mutableStateOf(true) }
    var includeMeds by remember { mutableStateOf(true) }
    var includeActivity by remember { mutableStateOf(true) }
    var includeSymptoms by remember { mutableStateOf(true) }
    var hideSensitive by remember { mutableStateOf(false) }

    val since = System.currentTimeMillis() - selectedPeriod.second
    val previewStats = remember(readings, since, settings) {
        GlucoseAnalyticsEngine.computeStats(readings.filter { it.measuredAtMillis >= since }, settings)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar("التقرير الطبي والتصدير", "PDF عربي منظم وتصدير CSV محلي", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionHeader("فترة التقرير") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(periods) { p ->
                        FilterChip(selected = selectedPeriod == p, onClick = { selectedPeriod = p }, label = { Text(p.first) })
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("القراءات", "${previewStats.count}", "${previewStats.distinctDays} يوم", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricTile("المتوسط", previewStats.averageMgDl?.let { settings.unit.format(it) } ?: "—", settings.unit.labelAr, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    MetricTile("TIR", previewStats.tirPercent?.let { "${it.toInt()}%" } ?: "—", "داخل النطاق", ext.inRange, Modifier.weight(1f))
                }
            }
            item { SectionHeader("محتويات التقرير والخصوصية") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        CheckRow("تضمين سجل الوجبات", includeMeals) { includeMeals = it }
                        CheckRow("تضمين قائمة الأدوية", includeMeds) { includeMeds = it }
                        CheckRow("تضمين النشاط البدني", includeActivity) { includeActivity = it }
                        CheckRow("تضمين سجل الأعراض", includeSymptoms) { includeSymptoms = it }
                        CheckRow("إخفاء البيانات الشخصية الحساسة (الاسم)", hideSensitive) { hideSensitive = it }
                    }
                }
            }
            item {
                Button(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val uri = onExportPdf(
                                    selectedPeriod.first, since, includeMeals, includeMeds, includeActivity, includeSymptoms, hideSensitive
                                )
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/pdf"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "مشاركة تقرير سُكّري PDF"))
                            }.onFailure {
                                onMessage("تعذر إنشاء ملف PDF: ${it.localizedMessage}")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("إنشاء ومشاركة تقرير PDF عربي")
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            runCatching {
                                val uri = onExportCsv()
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "تصدير القراءات CSV"))
                            }.onFailure {
                                onMessage("تعذر تصدير CSV")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("تصدير جميع القراءات كملف CSV")
                }
            }
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SettingsPrivacyScreen(
    settings: UserSettings,
    onSetTheme: (ThemeMode) -> Unit,
    onSetUnit: (GlucoseUnit) -> Unit,
    onSetUse24Hour: (Boolean) -> Unit,
    onSetTargets: (Double, Double, Double, Double) -> Unit,
    onSetMohTimingTargets: (Double, Double, Double, Double) -> Unit,
    onSetDateMode: (DateDisplayMode) -> Unit,
    onSetTimeZone: (String) -> Unit,
    onSetAssistantConsent: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onLockNow: () -> Unit,
    onCreateEncryptedBackup: suspend (String) -> android.net.Uri,
    onRestoreBackup: suspend (String, String) -> Result<String>,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = SukkariTheme.extended

    var preLowText by remember(settings.preMealTargetLowMgDl) { mutableStateOf(settings.preMealTargetLowMgDl.toInt().toString()) }
    var preHighText by remember(settings.preMealTargetHighMgDl) { mutableStateOf(settings.preMealTargetHighMgDl.toInt().toString()) }
    var postHighText by remember(settings.postMealTargetHighMgDl) { mutableStateOf(settings.postMealTargetHighMgDl.toInt().toString()) }
    var lowSafeText by remember(settings.lowThresholdMgDl) { mutableStateOf(settings.lowThresholdMgDl.toInt().toString()) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingRestoreText by remember { mutableStateOf<String?>(null) }

    val openBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { pendingRestoreText = it } ?: onMessage("تعذر قراءة ملف النسخة الاحتياطية")
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar("الخصوصية والنسخ المشفر والإعدادات", "تخزين محلي بالكامل • AES-256-GCM", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "سياسة الخصوصية: لا خادم مركزي، لا إعلانات، ولا إرسال لبيانات السكر أو الوجبات إلى أي AI سحابي.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item { SectionHeader("المظهر ووحدة القياس والتقويم") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("المظهر:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { m ->
                                FilterChip(selected = settings.themeMode == m, onClick = { onSetTheme(m) }, label = { Text(m.labelAr) })
                            }
                        }
                        Text("وحدة قياس السكر:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlucoseUnit.entries.forEach { u ->
                                FilterChip(selected = settings.unit == u, onClick = { onSetUnit(u) }, label = { Text(u.labelAr) })
                            }
                        }
                        Text("تنسيق الوقت في الرسم البياني والسجلات:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !settings.use24HourFormat,
                                onClick = { onSetUse24Hour(false) },
                                label = { Text("12 ساعة (ص/م)") },
                            )
                            FilterChip(
                                selected = settings.use24HourFormat,
                                onClick = { onSetUse24Hour(true) },
                                label = { Text("24 ساعة (00:00)") },
                            )
                        }
                        Text("عرض التاريخ:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DateDisplayMode.entries) { d ->
                                FilterChip(selected = settings.dateDisplayMode == d, onClick = { onSetDateMode(d) }, label = { Text(d.labelAr) })
                            }
                        }
                        Text("وضع السفر / المنطقة الزمنية:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("Asia/Riyadh" to "الرياض", "Asia/Dubai" to "دبي", "Europe/London" to "لندن", "UTC" to "UTC")) { (id, lbl) ->
                                FilterChip(selected = settings.travelTimeZoneId == id, onClick = { onSetTimeZone(id) }, label = { Text(lbl) })
                            }
                        }
                    }
                }
            }
            item { SectionHeader("الأهداف المستهدفة — وزارة الصحة السعودية (mg/dL)") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "قيم المتابعة اليومية الافتراضية (قابلة للتخصيص حسب خطة طبيبك — وليست حدود تشخيص):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(preLowText, { preLowText = it }, label = { Text("قبل الوجبات (من)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(preHighText, { preHighText = it }, label = { Text("قبل الوجبات (إلى)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(postHighText, { postHighText = it }, label = { Text("بعد الوجبات (أقل من)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(lowSafeText, { lowSafeText = it }, label = { Text("حد الانخفاض") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        }
                        Button(onClick = {
                            val pl = DateTimeHelper.normalizeNumericInput(preLowText).toDoubleOrNull()
                            val ph = DateTimeHelper.normalizeNumericInput(preHighText).toDoubleOrNull()
                            val po = DateTimeHelper.normalizeNumericInput(postHighText).toDoubleOrNull()
                            val lo = DateTimeHelper.normalizeNumericInput(lowSafeText).toDoubleOrNull()
                            when {
                                pl == null || ph == null || po == null || lo == null -> onMessage("أدخل أرقاماً صحيحة لجميع الحقول.")
                                lo < 55.0 || lo > 90.0 -> onMessage("حد الانخفاض يجب أن يكون بين 55 و 90 ملغ/ديسيلتر.")
                                pl >= ph -> onMessage("بداية هدف قبل الوجبات يجب أن تكون أقل من نهايته.")
                                po < ph -> onMessage("هدف بعد الوجبات يجب أن يكون مساوياً أو أعلى من هدف قبل الوجبات.")
                                else -> {
                                    onSetMohTimingTargets(pl, ph, po, lo)
                                    onSetTargets(lo, po, minOf(54.0, lo - 10.0).coerceAtLeast(40.0), maxOf(250.0, po + 40.0))
                                }
                            }
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("حفظ أهداف المتابعة") }
                        TextButton(
                            onClick = {
                                preLowText = "80"
                                preHighText = "130"
                                postHighText = "180"
                                lowSafeText = "70"
                                onSetMohTimingTargets(80.0, 130.0, 180.0, 70.0)
                                onSetTargets(70.0, 180.0, 54.0, 250.0)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("إعادة الضبط لقيم وزارة الصحة السعودية (80–130 • <180 • <70)")
                        }
                    }
                }
            }
            item { SectionHeader("الأمان المحلي وقفل التطبيق") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("السماح للمساعد المحلي بقراءة سجلك", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = settings.assistantConsentToUseLogs, onCheckedChange = onSetAssistantConsent)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showPinDialog = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (settings.pinHash.isBlank()) "تفعيل رمز القفل" else "تغيير / إزالة الرمز")
                            }
                            if (settings.pinHash.isNotBlank()) {
                                Button(onClick = onLockNow, modifier = Modifier.heightIn(min = 48.dp)) { Text("قفل الآن") }
                            }
                        }
                    }
                }
            }
            item { SectionHeader("النسخ الاحتياطي المشفر (AES-256-GCM)") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "تُشفَّر النسخة الاحتياطية محلياً بكلمة مرورك ولا يمكن استعادتها دونها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = { showBackupDialog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إنشاء ومشاركة نسخة احتياطية مشفرة")
                        }
                        OutlinedButton(
                            onClick = { openBackupLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("استعادة من نسخة مشفرة (.skbak)")
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("رمز القفل المحلي") },
            text = {
                OutlinedTextField(
                    newPin, { newPin = it },
                    label = { Text("أدخل 4 أرقام أو اتركه فارغاً للإلغاء") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = { onSetPin(newPin.trim()); showPinDialog = false }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") } },
        )
    }

    if (showBackupDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("كلمة مرور تشفير النسخة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("احفظ كلمة المرور في مكان آمن؛ لا يمكن استعادة النسخة بدونها.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        pass, { pass = it },
                        label = { Text("كلمة المرور (6 أحرف على الأقل)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pass.length >= 6) {
                        showBackupDialog = false
                        scope.launch {
                            runCatching {
                                val uri = onCreateEncryptedBackup(pass)
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/octet-stream"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "حفظ النسخة المشفرة"))
                            }.onFailure { onMessage("تعذر إنشاء النسخة: ${it.localizedMessage}") }
                        }
                    }
                }) { Text("تشفير ومشاركة") }
            },
            dismissButton = { TextButton(onClick = { showBackupDialog = false }) { Text("إلغاء") } },
        )
    }

    pendingRestoreText?.let { encrypted ->
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingRestoreText = null },
            title = { Text("تأكيد استعادة النسخة المشفرة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تنبيه: ستُستبدل البيانات المحلية الحالية بمحتويات النسخة الاحتياطية بعد التحقق من كلمة المرور.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        pass, { pass = it },
                        label = { Text("كلمة مرور النسخة") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val res = onRestoreBackup(encrypted, pass)
                        res.onSuccess { onMessage(it) }
                            .onFailure { onMessage("فشلت الاستعادة: تحقق من كلمة المرور أو سلامة الملف.") }
                        pendingRestoreText = null
                    }
                }) { Text("تحقق واستعد البيانات") }
            },
            dismissButton = { TextButton(onClick = { pendingRestoreText = null }) { Text("إلغاء") } },
        )
    }
}
