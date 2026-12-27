package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.SensorDeviceEntity
import com.example.data.model.SensorType
import com.example.data.prefs.UserSettings
import com.example.domain.sensor.DeviceCompatibilityCheck
import com.example.domain.sensor.DirectSensorBridgeState
import com.example.domain.sensor.DiscoveredBleDevice
import com.example.domain.sensor.SensorConnectionState
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun ConnectLibre3Screen(
    settings: UserSettings,
    activeSensor: SensorDeviceEntity?,
    sensorState: SensorConnectionState,
    bridgeState: DirectSensorBridgeState,
    compat: DeviceCompatibilityCheck,
    isScanning: Boolean,
    discoveredDevices: List<DiscoveredBleDevice>,
    bleError: String?,
    onRefreshCompat: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectBleDevice: (DiscoveredBleDevice) -> Unit,
    onSaveBridgeSettings: (broadcast: Boolean, polling: Boolean, port: Int, foreground: Boolean) -> Unit,
    onToggleForegroundService: (Boolean) -> Unit,
    onPollJugglucoNow: (Int) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val ext = SukkariTheme.extended

    var portText by remember(settings.jugglucoPort) { mutableStateOf(settings.jugglucoPort.toString()) }
    val parsedPort = portText.toIntOrNull()?.takeIf { it in 1024..65535 } ?: 17580

    val blePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshCompat()
        onStartScan()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshCompat() }

    val ageDays = remember(activeSensor) {
        activeSensor?.let { ((System.currentTimeMillis() - it.startedAtMillis) / 86_400_000L).toInt() }
    }
    val remainingDays = activeSensor?.let { (it.expectedLifeDays - (ageDays ?: 0)).coerceAtLeast(0) }
    val lastRecv = maxOf(settings.lastSensorReceivedMillis, bridgeState.lastReceivedAtMillis)
    val effectiveSensorName = bridgeState.lastSensorName
        .ifBlank { settings.lastSensorName }
        .ifBlank { activeSensor?.name ?: "FreeStyle Libre 3" }

    val statusColor = when (sensorState) {
        SensorConnectionState.BRIDGE_CONNECTED -> ext.inRange
        SensorConnectionState.BRIDGE_LISTENING -> ext.gold
        SensorConnectionState.BRIDGE_STALE -> ext.high
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar(
            title = "ربط حساس Libre 3",
            subtitle = "SUKKARI DIRECT SENSOR CONNECT",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Live Status Summary Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(statusColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Sensors, contentDescription = null, tint = statusColor)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(effectiveSensorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = sensorState.labelAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        SensorInfoRow(
                            label = "البلوتوث (BLE)",
                            value = if (!compat.hasBleHardware) "غير مدعوم عتادياً"
                            else if (compat.isBluetoothEnabled) "مفعّل وجاهز"
                            else "متوقف حالياً",
                            isOk = compat.hasBleHardware && compat.isBluetoothEnabled,
                        )
                        SensorInfoRow(
                            label = "مستشعر NFC",
                            value = if (!compat.hasNfcHardware) "غير متوفر على هذه النسخة من الهاتف"
                            else if (compat.isNfcEnabled) "متوفر ومفعّل"
                            else "متوفر لكنه متوقف في الإعدادات",
                            isOk = compat.hasNfcHardware && compat.isNfcEnabled,
                        )
                        SensorInfoRow(
                            label = "تطبيق جسر Juggluco",
                            value = if (compat.isJugglucoInstalled) "مثبّت (tk.glucodata)" else "غير مثبّت حالياً",
                            isOk = compat.isJugglucoInstalled,
                        )
                        SensorInfoRow(
                            label = "حالة قراءة المستشعر",
                            value = bridgeState.lastValueMgDl?.let {
                                "${settings.unit.format(it)} ${settings.unit.code}"
                            } ?: "لم تصل قراءة بعد",
                            isOk = bridgeState.lastValueMgDl != null,
                        )
                        SensorInfoRow(
                            label = "آخر وقت استقبال",
                            value = if (lastRecv > 0L) {
                                DateTimeHelper.formatShortDateTime(
                                    lastRecv,
                                    settings.travelTimeZoneId,
                                    settings.use24HourFormat,
                                )
                            } else "غير متاح",
                            isOk = lastRecv > 0L,
                        )
                        SensorInfoRow(
                            label = "عمر الحساس",
                            value = if (activeSensor != null && ageDays != null && remainingDays != null) {
                                "يوم $ageDays • متبقي $remainingDays يوم"
                            } else "غير مسجل (سجّله في مركز الأجهزة)",
                            isOk = activeSensor != null,
                        )
                        Text(
                            text = "البروتوكول: ${bridgeState.protocolNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = bridgeState.lastStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 2. Honest Technical Explanation (Path 1 vs Path 2 for Infinix Smart 10)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                            Text("حقيقة تقنية مهمة لـ ${compat.deviceModelLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "المسار 1 (اتصال مشفّر مباشر بدون أي جسر): بدأنا تهيئة دمج محرك Android مفتوح المصدر مرخّص GPL-3.0-or-later من Juggluco. محرك الاتصال لم يُنقل إلى سُكّري بعد، ولذلك لا يوجد استقبال مباشر للقراءات في هذا الإصدار.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "المسار 2 (المفعّل هنا فعلياً — جسر Juggluco المحلي): يتصل تطبيق Juggluco مباشرة بحساس Libre 3 عبر البلوتوث (دون الحاجة لتطبيق Abbott الرسمي)، ثم يرسل القراءات الحقيقية محلياً داخل نفس الهاتف إلى سُكّري عبر البث glucodata.Minute أو الخادم المحلي 127.0.0.1:$parsedPort دون رفعها للإنترنت.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "ملاحظة NFC على Infinix Smart 10 (X6725): توفر شريحة NFC يختلف حسب نسخة السوق؛ إذا كانت غير متوفرة في هاتفك، فعّل الحساس مرة واحدة بهاتف داعم لـ NFC أو بقارئ Abbott ثم استمر في استقبال القراءات عبر BLE على هذا الهاتف.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 3. Juggluco Local Bridge Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("إعداد جسر Juggluco المحلي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        BridgeToggleRow(
                            title = "استقبال البث المحلي (glucodata.Minute / BgEstimate)",
                            subtitle = "فعّل إرسال البث في Juggluco ليصل مباشرة لسُكّري.",
                            checked = settings.bridgeBroadcastEnabled,
                            onCheckedChange = {
                                onSaveBridgeSettings(it, settings.bridgePollingEnabled, parsedPort, settings.bridgeForegroundEnabled)
                            },
                        )
                        BridgeToggleRow(
                            title = "مزامنة الخادم المحلي (127.0.0.1)",
                            subtitle = "فعّل خادم الويب في إعدادات Juggluco (Data exchange → Web server).",
                            checked = settings.bridgePollingEnabled,
                            onCheckedChange = {
                                onSaveBridgeSettings(settings.bridgeBroadcastEnabled, it, parsedPort, settings.bridgeForegroundEnabled)
                            },
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = portText,
                                onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) portText = it },
                                label = { Text("المنفذ المحلي") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("juggluco_port_input"),
                            )
                            Button(
                                onClick = {
                                    onSaveBridgeSettings(settings.bridgeBroadcastEnabled, settings.bridgePollingEnabled, parsedPort, settings.bridgeForegroundEnabled)
                                    onPollJugglucoNow(parsedPort)
                                },
                                enabled = !bridgeState.isSyncing,
                                modifier = Modifier.heightIn(min = 52.dp).testTag("poll_juggluco_button"),
                            ) {
                                if (bridgeState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("اختبار ومزامنة")
                            }
                        }

                        bridgeState.lastError?.let { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الخدمة الخلفية المستمرة", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "تساعد في إبقاء المزامنة نشطة على XOS 15.1 (Android 15).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!compat.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    val next = !bridgeState.isServiceRunning
                                    onSaveBridgeSettings(settings.bridgeBroadcastEnabled, settings.bridgePollingEnabled, parsedPort, next)
                                    onToggleForegroundService(next)
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_bridge_service_btn"),
                            ) {
                                Icon(
                                    if (bridgeState.isServiceRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (bridgeState.isServiceRunning) "إيقاف" else "تشغيل")
                            }
                        }

                        if (!compat.isIgnoringBatteryOptimization) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        context.startActivity(intent)
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.fromParts("package", context.packageName, null),
                                                )
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.BatteryChargingFull, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("استثناء من توفير البطارية (مهم في Infinix XOS)")
                            }
                        }
                    }
                }
            }

            // 4. BLE Nearby Sensor Scanner ("البحث عن مستشعر")
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.BluetoothSearching, null, tint = MaterialTheme.colorScheme.primary)
                                Text("البحث عن مستشعر قريب (BLE)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = onRefreshCompat, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تحديث")
                            }
                        }

                        Button(
                            onClick = {
                                if (isScanning) {
                                    onStopScan()
                                } else {
                                    if (compat.hasScanPermission) {
                                        onStartScan()
                                    } else {
                                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
                                        } else {
                                            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                                        }
                                        blePermissionLauncher.launch(perms)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isScanning) ext.high else MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("scan_libre3_sensor_button"),
                        ) {
                            Icon(if (isScanning) Icons.Rounded.Stop else Icons.Rounded.Bluetooth, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isScanning) "إيقاف البحث" else "البحث عن مستشعر", fontWeight = FontWeight.Bold)
                        }

                        bleError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        if (discoveredDevices.isEmpty()) {
                            Text(
                                text = if (isScanning) "جارٍ البحث عن إعلانات البلوتوث القريبة..." else "اضغط «البحث عن مستشعر» لفحص الأجهزة القريبة عبر BLE.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            discoveredDevices.take(10).forEach { dev ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(dev.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${dev.address} • إشارة ${dev.rssi} dBm",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        TextButton(
                                            onClick = { onSelectBleDevice(dev) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text("تحديد")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Medical Safety Disclaimer
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ext.low.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, ext.low.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.Security, null, tint = ext.low)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("تنبيهات السلامة الطبية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ext.low)
                            Text(
                                "• لا يغيّر سُكّري القيمة الأصلية الواردة من المستشعر ولا ينتج قراءات وهمية.\n" +
                                    "• لا تعامل القراءات المتأخرة أو المنقطعة على أنها قراءة حيّة.\n" +
                                    "• إذا لم تتوافق الأعراض مع القراءة المعروضة فتحقق فوراً بجهاز وخز الإصبع (BGM).\n" +
                                    "• لم يتم بعد اختبار هذا الجسر ميدانياً على Infinix Smart 10 مع حساس Libre 3 حي — يرجى التحقق قبل الاعتماد عليه.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SensorInfoRow(label: String, value: String, isOk: Boolean) {
    val ext = SukkariTheme.extended
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (isOk) ext.inRange else ext.stale,
                modifier = Modifier.size(16.dp),
            )
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BridgeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
