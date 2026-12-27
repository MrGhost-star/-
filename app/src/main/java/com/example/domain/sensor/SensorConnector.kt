package com.example.domain.sensor

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.data.model.SensorType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SensorConnectionState(val labelAr: String) {
    WAITING_OFFICIAL_SDK("محرك Libre 3 المباشر قيد الدمج"),
    BRIDGE_LISTENING("جسر Juggluco المحلي يستمع"),
    BRIDGE_CONNECTED("متصل عبر جسر Juggluco المحلي"),
    BRIDGE_STALE("توقف استقبال بيانات الجسر"),
    BLUETOOTH_DISABLED("البلوتوث متوقف"),
    PERMISSION_REQUIRED("مطلوب إذن البلوتوث"),
    SCANNING("جارٍ البحث عن أجهزة قريبة..."),
    READY_DIAGNOSTIC("جاهز للفحص والتشخيص"),
    DISCONNECTED("غير متصل"),
}

data class DiscoveredBleDevice(
    val address: String,
    val name: String,
    val rssi: Int,
    val lastSeenMillis: Long,
)

data class DeviceCompatibilityCheck(
    val hasBleHardware: Boolean,
    val isBluetoothEnabled: Boolean,
    val hasScanPermission: Boolean,
    val hasNotificationPermission: Boolean,
    val isIgnoringBatteryOptimization: Boolean,
    val hasNfcHardware: Boolean,
    val isNfcEnabled: Boolean,
    val isJugglucoInstalled: Boolean,
    val androidVersionLabel: String,
    val deviceModelLabel: String,
)

interface GlucoseSensorConnector {
    val supportedType: SensorType
    val connectionState: StateFlow<SensorConnectionState>
    val statusExplanationAr: String
    fun isOfficialProtocolAvailable(): Boolean
}

/**
 * Extensible connector contract for FreeStyle Libre 3 / Libre 3 Plus.
 * The direct BLE engine is not integrated yet. Nearby-device discovery must never be treated as a sensor connection.
 */
class Libre3OfficialConnector(
    override val supportedType: SensorType = SensorType.LIBRE_3,
) : GlucoseSensorConnector {
    private val _state = MutableStateFlow(SensorConnectionState.WAITING_OFFICIAL_SDK)
    override val connectionState: StateFlow<SensorConnectionState> = _state.asStateFlow()

    override val statusExplanationAr: String
        get() = "محرك الاتصال المباشر بحساس ${supportedType.displayName} قيد الفصل والدمج داخل سُكّري؛ لم يبدأ استقبال القراءات المستقل عبر Bluetooth بعد. " +
            "المسار المتاح حاليًا هو جسر Juggluco المحلي على الهاتف (بث محلي أو خادم 127.0.0.1:17580)، إلى أن يكتمل المحرك ويُختبر على حساس فعلي."

    override fun isOfficialProtocolAvailable(): Boolean = false
}

class BleScannerHelper(private val context: Context) {
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _devices = MutableStateFlow<List<DiscoveredBleDevice>>(emptyList())
    val devices: StateFlow<List<DiscoveredBleDevice>> = _devices.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    private val callback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val address = device.address ?: return
            val rawName = try {
                device.name ?: result.scanRecord?.deviceName
            } catch (_: SecurityException) {
                null
            }
            val displayName = rawName?.takeIf { it.isNotBlank() } ?: "جهاز BLE غير مسمى"
            val entry = DiscoveredBleDevice(
                address = address,
                name = displayName,
                rssi = result.rssi,
                lastSeenMillis = System.currentTimeMillis(),
            )
            val updated = _devices.value.toMutableList()
            val idx = updated.indexOfFirst { it.address == address }
            if (idx >= 0) updated[idx] = entry else updated.add(entry)
            _devices.value = updated.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            _isScanning.value = false
            _scanError.value = "تعذر بدء فحص البلوتوث (رمز الخطأ: $errorCode)"
        }
    }

    fun hasBleScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun runCompatibilityCheck(): DeviceCompatibilityCheck {
        val pmPkg = context.packageManager
        val hasBle = pmPkg.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val btEnabled = try {
            bluetoothAdapter?.isEnabled == true
        } catch (_: SecurityException) {
            false
        }
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringOpt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        } else {
            true
        }
        val nfcAdapter = try {
            NfcAdapter.getDefaultAdapter(context)
        } catch (_: Throwable) {
            null
        }
        val hasNfc = pmPkg.hasSystemFeature(PackageManager.FEATURE_NFC) && nfcAdapter != null
        val nfcEnabled = try {
            nfcAdapter?.isEnabled == true
        } catch (_: Throwable) {
            false
        }
        val jugglucoInstalled = try {
            pmPkg.getPackageInfo("tk.glucodata", 0)
            true
        } catch (_: Exception) {
            false
        }
        return DeviceCompatibilityCheck(
            hasBleHardware = hasBle,
            isBluetoothEnabled = btEnabled,
            hasScanPermission = hasBleScanPermission(),
            hasNotificationPermission = notifGranted,
            isIgnoringBatteryOptimization = ignoringOpt,
            hasNfcHardware = hasNfc,
            isNfcEnabled = nfcEnabled,
            isJugglucoInstalled = jugglucoInstalled,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModelLabel = "${Build.MANUFACTURER} ${Build.MODEL}",
        )
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        _scanError.value = null
        if (!hasBleScanPermission()) {
            _scanError.value = "يرجى منح أذونات البلوتوث أولاً للبحث عن الأجهزة القريبة."
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _scanError.value = "البلوتوث متوقف حالياً. فعّل البلوتوث ثم أعد المحاولة."
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _scanError.value = "ماسح Bluetooth LE غير متوفر على هذا الجهاز."
            return
        }
        _devices.value = emptyList()
        return try {
            scanner.startScan(callback)
            _isScanning.value = true
        } catch (e: Exception) {
            _isScanning.value = false
            _scanError.value = "تعذر تشغيل الفحص: ${e.localizedMessage ?: "خطأ غير معروف"}"
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!_isScanning.value) return
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(callback)
        } catch (_: Exception) {
        } finally {
            _isScanning.value = false
        }
    }
}
