package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.EmergencyIncidentEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SyncLogEntity
import com.example.data.model.SensorType
import com.example.data.prefs.UserSettings
import com.example.data.reference.HealthLibraryData
import com.example.domain.sensor.DeviceCompatibilityCheck
import com.example.domain.sensor.DiscoveredBleDevice
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun DevicesCenterScreen(
    sensors: List<SensorDeviceEntity>,
    syncLogs: List<SyncLogEntity>,
    compat: DeviceCompatibilityCheck,
    isScanning: Boolean,
    discoveredDevices: List<DiscoveredBleDevice>,
    bleError: String?,
    statusExplanation: String,
    onRefreshCompat: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onRegisterSensor: (SensorType, String, String) -> Unit,
    onArchiveSensor: (SensorDeviceEntity, String) -> Unit,
    onImportCsv: (csvText: String, sourceLabel: String) -> Unit,
    onOpenConnectLibre3: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ext = SukkariTheme.extended
    var showAddSensor by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onStopScan() }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                onImportCsv(text, uri.lastPathSegment?.substringAfterLast('/') ?: "ملف CSV محلي")
            }
        }
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        onRefreshCompat()
        if (grants.values.any { it }) {
            onStartScan()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshCompat() }

    val sensorPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_sensor_patch_1798102668432) else null
    val activeSensor = sensors.firstOrNull { it.isActive }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "مركز الحساس والأجهزة",
            subtitle = "FreeStyle Libre 3 / Plus • تشخيص Infinix Smart 10",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column {
                        AsyncImage(
                            model = R.drawable.img_sensor_patch_1798102668432,
                            contentDescription = "حساس الجلوكوز اللاسلكي",
                            placeholder = sensorPreview,
                            error = sensorPreview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SUKKARI DIRECT SENSOR CONNECT (جسر Juggluco المحلي)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(statusExplanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = onOpenConnectLibre3,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_connect_libre3_btn"),
                            ) {
                                Text("فتح شاشة ربط حساس Libre 3", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // SFDA Medical Device Alert card (SA-18-10-26-1594) — honest & non-alarmist
            item {
                val uriHandler = LocalUriHandler.current
                Card(
                    colors = CardDefaults.cardColors(containerColor = ext.gold.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("sfda_libre3_alert_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = "تنبيه جهاز طبي", tint = ext.gold, modifier = Modifier.size(22.dp))
                            Text(
                                "إنذار جهاز طبي — ${HealthLibraryData.LIBRE3_ALERT_NUMBER}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            "المنتج: ${HealthLibraryData.LIBRE3_ALERT_DEVICE} • الشركة: ${HealthLibraryData.LIBRE3_ALERT_MANUFACTURER} • الممثل المعتمد: ${HealthLibraryData.LIBRE3_ALERT_REPRESENTATIVE}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "التقرير الأسبوعي: ${HealthLibraryData.LIBRE3_ALERT_REPORT} (منشور ${HealthLibraryData.LIBRE3_ALERT_PUBLISHED} للفترة ${HealthLibraryData.LIBRE3_ALERT_PERIOD}) — الهيئة العامة للغذاء والدواء السعودية (SFDA).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "ملاحظة أمانة مهمة: تفاصيل سبب الإنذار والإصدارات المتأثرة غير متوفرة في هذا الملخص المحلي (تحتاج مراجعة عند الاتصال). لا يُفهم من هذا السجل أن جميع مستخدمي Libre 3 أو جميع الحساسات متأثرون.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri(HealthLibraryData.LIBRE3_ALERT_URL) } },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("التحقق من بوابة تحذيرات SFDA", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Infinix Smart 10 / Device Compatibility Diagnostics
            item { SectionHeader("فحص توافق الهاتف (${compat.deviceModelLabel})", "تحديث") { onRefreshCompat() } }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompatRow("النظام والطراز", compat.androidVersionLabel, true)
                        CompatRow("دعم Bluetooth LE", if (compat.hasBleHardware) "مدعوم" else "غير مدعوم", compat.hasBleHardware)
                        CompatRow("حالة البلوتوث", if (compat.isBluetoothEnabled) "مفعّل" else "مغلق", compat.isBluetoothEnabled)
                        CompatRow("إذن فحص البلوتوث", if (compat.hasScanPermission) "ممنوح" else "غير ممنوح", compat.hasScanPermission)
                        CompatRow("إذن الإشعارات", if (compat.hasNotificationPermission) "ممنوح" else "غير ممنوح", compat.hasNotificationPermission)
                        CompatRow("استثناء توفير البطارية", if (compat.isIgnoringBatteryOptimization) "مستثنى" else "مقيّد (قد يؤخر التنبيه)", compat.isIgnoringBatteryOptimization)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!compat.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OutlinedButton(
                                    onClick = { notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("إذن الإشعارات") }
                            }
                            if (!compat.isIgnoringBatteryOptimization) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) { Text("إعدادات البطارية") }
                            }
                        }
                        Text(
                            "ملاحظة Infinix Smart 10 (X6725): وجود Bluetooth LE وحده لا يضمن التوافق الرسمي مع Libre 3؛ يجب اختبار الثبات والخلفية والتنبيهات على الهاتف فعلياً.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item { OfficialDeviceCatalogSection() }

            // Real BLE Scanner
            item { SectionHeader("فحص أجهزة Bluetooth LE القريبة") }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (isScanning) {
                                onStopScan()
                            } else {
                                if (compat.hasScanPermission) {
                                    onStartScan()
                                } else {
                                    val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        arrayOf(android.Manifest.permission.BLUETOOTH_SCAN, android.Manifest.permission.BLUETOOTH_CONNECT)
                                    } else {
                                        arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION)
                                    }
                                    blePermissionLauncher.launch(perms)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(if (isScanning) Icons.Rounded.Stop else Icons.Rounded.BluetoothSearching, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isScanning) "إيقاف الفحص" else "بدء فحص البلوتوث")
                    }
                }
                if (bleError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(bleError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            if (discoveredDevices.isNotEmpty()) {
                items(discoveredDevices.take(10)) { d ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), shape = MaterialTheme.shapes.small) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(d.name, style = MaterialTheme.typography.titleSmall)
                                Text(d.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${d.rssi} dBm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Sensor Lifecycle Manager
            item {
                SectionHeader("دورة حياة الحساس", "تسجيل حساس") { showAddSensor = true }
            }
            if (activeSensor != null) {
                val elapsedHours = ((System.currentTimeMillis() - activeSensor.startedAtMillis) / 3_600_000L).coerceAtLeast(0L)
                val remainingDays = (activeSensor.expectedLifeDays - (elapsedHours / 24)).coerceAtLeast(0L)
                val inWarmup = elapsedHours < (activeSensor.warmupMinutes / 60.0)
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("الحساس النشط: ${activeSensor.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("الشركة: ${activeSensor.manufacturer} • الطراز: ${activeSensor.modelNumber}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (inWarmup) "في فترة الإحماء التقديرية (${activeSensor.warmupMinutes} دقيقة)"
                                else "العمر المتبقي التقديري: $remainingDays يوم من أصل ${activeSensor.expectedLifeDays} يوماً",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text("تاريخ البدء: ${DateTimeHelper.formatShortDateTime(activeSensor.startedAtMillis)}", style = MaterialTheme.typography.labelSmall)
                            OutlinedButton(
                                onClick = { onArchiveSensor(activeSensor, "انتهاء المدة أو إزالة يدوية") },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("أرشفة وإزالة الحساس")
                            }
                        }
                    }
                }
            }
            val archived = sensors.filter { !it.isActive }
            if (archived.isNotEmpty()) {
                item { Text("الأرشيف (${archived.size})", style = MaterialTheme.typography.labelLarge) }
                items(archived) { old ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(old.name, style = MaterialTheme.typography.titleSmall)
                            Text("السبب: ${old.removalReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Local CSV Import & Sync Log
            item { SectionHeader("استيراد ملف CSV وسجل المزامنة") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "يمكنك استيراد قراءات محلية من ملف CSV (مع فحص تلقائي لمنع تكرار القراءات المتطابقة) دون رفع بياناتك لأي خادم.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { csvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختيار ملف CSV محلي للاستيراد")
                        }
                    }
                }
            }
            if (syncLogs.isEmpty()) {
                item {
                    Text(
                        "لا توجد عمليات استيراد أو مزامنة مسجلة بعد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(syncLogs.take(20), key = { it.id }) { log ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.small) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${log.action} • ${log.sourceName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                log.details.ifBlank { "استيراد: ${log.importedCount} • مكررة متخطاة: ${log.duplicateCount}" },
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                DateTimeHelper.formatShortDateTime(log.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddSensor) {
        var selectedType by remember { mutableStateOf(SensorType.LIBRE_3) }
        var modelNote by remember { mutableStateOf("") }
        var serialNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSensor = false },
            title = { Text("تسجيل حساس جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SensorType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text("${t.displayName} (${t.expectedDays} يوم)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(modelNote, { modelNote = it }, label = { Text("رقم الطراز (اختياري)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(serialNote, { serialNote = it }, label = { Text("ملاحظة أو رقم مرجعي") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRegisterSensor(selectedType, modelNote, serialNote)
                    showAddSensor = false
                }) { Text("تسجيل") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddSensor = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
private fun CompatRow(label: String, value: String, ok: Boolean) {
    val ext = SukkariTheme.extended
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (ok) ext.inRange else ext.high,
                modifier = Modifier.size(18.dp),
            )
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        Text(value, style = MaterialTheme.typography.labelMedium, color = if (ok) ext.inRange else ext.high)
    }
}

@Composable
fun SafetyCenterScreen(
    settings: UserSettings,
    profile: EmergencyProfileEntity?,
    incidents: List<EmergencyIncidentEntity>,
    onSaveProfile: (EmergencyProfileEntity) -> Unit,
    onAddIncident: (String, String, String, String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ext = SukkariTheme.extended
    val current = profile ?: EmergencyProfileEntity()
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddIncident by remember { mutableStateOf(false) }
    var sickDayModeEnabled by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("مركز سلامتي والطوارئ", "الوصول السريع للطوارئ والملف الطبي", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("أرقام الطوارئ السعودية", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("997" to "الهلال الأحمر", "911" to "الطوارئ الموحدة", "937" to "وزارة الصحة").forEach { (num, label) ->
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.urgentLow),
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(num, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader("الملف الطبي للطوارئ", "تعديل") { showEditProfile = true }
                Spacer(Modifier.height(6.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("الاسم: ${current.patientName.ifBlank { "غير محدد" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("نوع السكري: ${current.diabetesType}", style = MaterialTheme.typography.bodyMedium)
                        Text("الحساسية: ${current.allergies.ifBlank { "غير مسجل" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("الطبيب: ${current.doctorName.ifBlank { "غير مسجل" }} ${current.doctorPhone}", style = MaterialTheme.typography.bodyMedium)
                        Text("جهة اتصال الطوارئ: ${current.emergencyContactName.ifBlank { "غير مسجل" }} ${current.emergencyContactPhone}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.low.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("خطة التعامل مع الانخفاض (وفق توجيه الطبيب)", style = MaterialTheme.typography.titleSmall, color = ext.low, fontWeight = FontWeight.Bold)
                        Text(current.hypoPlan, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.high.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("خطة التعامل مع الارتفاع (وفق توجيه الطبيب)", style = MaterialTheme.typography.titleSmall, color = ext.high, fontWeight = FontWeight.Bold)
                        Text(current.hyperPlan, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            // Dedicated Interactive Sick Days Mode (MOH)
            item {
                val uriHandler = LocalUriHandler.current
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (sickDayModeEnabled) ext.gold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    ),
                    border = BorderStroke(
                        width = if (sickDayModeEnabled) 1.5.dp else 1.dp,
                        color = if (sickDayModeEnabled) ext.gold else ext.cardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("sick_days_mode_card"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = if (sickDayModeEnabled) ext.gold else MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("وضع أيام المرض (MOH)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (sickDayModeEnabled) "مفعّل كدليل متابعة محلي لهذه الجلسة" else "تفعيل عند الحمى أو العدوى أو القيء",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = sickDayModeEnabled,
                                onCheckedChange = { sickDayModeEnabled = it },
                                modifier = Modifier.testTag("sick_days_switch"),
                            )
                        }
                        if (sickDayModeEnabled) {
                            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("• المتابعة المتقاربة: راقب السكر سياقيًا (مثل كل 4 ساعات أو حسب خطة طبيبك).", style = MaterialTheme.typography.bodySmall)
                                    Text("• الكيتونات: افحص الكيتونات حسب نوع السكري وعند استمرار الارتفاع (مثل فوق 240 ملغ/ديسيلتر) أو وجود غثيان/قيء.", style = MaterialTheme.typography.bodySmall)
                                    Text("• الترطيب: احرص على الماء والسوائل الخالية من السكر لتفادي الجفاف.", style = MaterialTheme.typography.bodySmall)
                                    Text("• الأدوية: لا توقف أو تعدّل جرعة الإنسولين أو الأدوية تلقائيًا؛ انتبه أن بعض أدوية الزكام والكورتيزون قد ترفع السكر.", style = MaterialTheme.typography.bodySmall)
                                    Text("• علامات الخطر (اتصل بـ 997/911 فورًا): قيء مستمر، ألم بطن، صعوبة تنفس، كيتونات متوسطة/عالية، جفاف شديد أو تشوش ذهني.", style = MaterialTheme.typography.bodySmall, color = ext.high)
                                }
                            }
                        } else {
                            Text(
                                "يساعدك وضع أيام المرض على استعراض قائمة متابعة وزارة الصحة السعودية عند الحمى أو العدوى أو القيء، دون تعديل تلقائي لأي جرعة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { runCatching { uriHandler.openUri("https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx") } },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مصدر وزارة الصحة السعودية (MOH)", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            item { SectionHeader("إرشادات السلامة المرجعية") }
            item {
                val uriHandler = LocalUriHandler.current
                val guides = listOf(
                    Triple(
                        "الجفاف والحرارة",
                        "في أجواء المملكة الحارة، احرص على شرب الماء بانتظام حسب توجيه طبيبك؛ الجفاف قد يرفع قراءات السكر ويؤثر على دقة المستشعر.",
                        "https://www.moh.gov.sa/HealthAwareness/Pages/default.aspx",
                    ),
                    Triple(
                        "الكيتونات والحماض الكيتوني (DKA)",
                        "عند ارتفاع السكر المتكرر أو وجود غثيان وألم في البطن، اسأل طبيبك متى يلزم فحص الكيتونات في الدم أو البول وتوجه للطوارئ عند الأعراض الشديدة.",
                        "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
                    ),
                    Triple(
                        "السلامة أثناء النشاط البدني",
                        "لا تبدأ نشاطاً بدنياً شاقاً إذا كنت تشعر بدوخة أو إعياء أو كان السكر غير مستقر. احتفظ دائماً بمصدر سريع للسكر وفق تعليمات طبيبك.",
                        "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx",
                    ),
                    Triple(
                        "متى يجب طلب المساعدة الطبية فوراً؟",
                        "فقدان الوعي، صعوبة التنفس، قيء مستمر، ألم شديد في البطن، تشوش ذهني، أو عدم تحسن الانخفاض الشديد: اتصل بالهلال الأحمر 997 أو الطوارئ 911 فوراً.",
                        "https://www.sfda.gov.sa/",
                    ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    guides.forEach { (title, body, url) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ext.cardBorder),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(
                                    onClick = { runCatching { uriHandler.openUri(url) } },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("المصدر الرسمي", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader("سجل الحوادث الصحية", "توثيق حادثة") { showAddIncident = true }
            }
            if (incidents.isEmpty()) {
                item {
                    Text("لا توجد حوادث موثقة حالياً.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(incidents) { inc ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${inc.eventType} • ${DateTimeHelper.formatShortDateTime(inc.timestampMillis, settings.travelTimeZoneId)}",
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                            )
                            inc.glucoseMgDl?.let { Text("القراءة المرتبطة: ${settings.unit.format(it)} (${inc.readingSource})", style = MaterialTheme.typography.bodySmall) }
                            if (inc.symptoms.isNotBlank()) Text("الأعراض: ${inc.symptoms}", style = MaterialTheme.typography.bodySmall)
                            if (inc.actionTaken.isNotBlank()) Text("الإجراء المسجل: ${inc.actionTaken}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(current.patientName) }
        var dType by remember { mutableStateOf(current.diabetesType) }
        var allergies by remember { mutableStateOf(current.allergies) }
        var docName by remember { mutableStateOf(current.doctorName) }
        var docPhone by remember { mutableStateOf(current.doctorPhone) }
        var emName by remember { mutableStateOf(current.emergencyContactName) }
        var emPhone by remember { mutableStateOf(current.emergencyContactPhone) }
        var hypo by remember { mutableStateOf(current.hypoPlan) }
        var hyper by remember { mutableStateOf(current.hyperPlan) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("تعديل الملف الطبي للطوارئ") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { OutlinedTextField(name, { name = it }, label = { Text("الاسم") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(dType, { dType = it }, label = { Text("نوع السكري") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(allergies, { allergies = it }, label = { Text("الحساسية") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(docName, { docName = it }, label = { Text("اسم الطبيب") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(docPhone, { docPhone = it }, label = { Text("هاتف الطبيب") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(emName, { emName = it }, label = { Text("جهة اتصال الطوارئ") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(emPhone, { emPhone = it }, label = { Text("هاتف الطوارئ الشخصي") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(hypo, { hypo = it }, label = { Text("خطة الانخفاض المعتمدة") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(hyper, { hyper = it }, label = { Text("خطة الارتفاع المعتمدة") }, modifier = Modifier.fillMaxWidth()) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(
                        current.copy(
                            patientName = name, diabetesType = dType, allergies = allergies,
                            doctorName = docName, doctorPhone = docPhone,
                            emergencyContactName = emName, emergencyContactPhone = emPhone,
                            hypoPlan = hypo, hyperPlan = hyper,
                        )
                    )
                    showEditProfile = false
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showEditProfile = false }) { Text("إلغاء") } },
        )
    }

    if (showAddIncident) {
        var eventType by remember { mutableStateOf("انخفاض سكر") }
        var syms by remember { mutableStateOf("") }
        var action by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddIncident = false },
            title = { Text("توثيق حادثة صحية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("انخفاض سكر", "ارتفاع سكر", "أخرى").forEach { t ->
                            FilterChip(selected = eventType == t, onClick = { eventType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(syms, { syms = it }, label = { Text("الأعراض") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(action, { action = it }, label = { Text("الإجراء الذي قمت به") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddIncident(eventType, syms, action, notes)
                    showAddIncident = false
                }) { Text("توثيق") }
            },
            dismissButton = { OutlinedButton(onClick = { showAddIncident = false }) { Text("إلغاء") } },
        )
    }
}
