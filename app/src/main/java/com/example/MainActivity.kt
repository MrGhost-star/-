package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AlertSeverity
import com.example.data.model.AppTab
import com.example.data.model.SubScreen
import com.example.data.model.ThemeMode
import com.example.ui.SukkariViewModel
import com.example.ui.components.AddNoteDialog
import com.example.ui.components.PinLockScreen
import com.example.ui.components.QuickSlotReadingDialog
import com.example.ui.screens.AlertsCenterScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.ConnectLibre3Screen
import com.example.ui.screens.DevicesCenterScreen
import com.example.ui.screens.GlucoseScheduleScreen
import com.example.ui.screens.HelpAboutScreen
import com.example.ui.screens.RedesignedHomeScreen
import com.example.ui.screens.LabsScreen
import com.example.ui.screens.LogScreen
import com.example.ui.screens.MonitorScreen
import com.example.ui.screens.MedicationsTabContent
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.RemindersScreen
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.model.GlucoseSource
import com.example.ui.screens.FamilySharingScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SafetyCenterScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.screens.SpecialModesScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: SukkariViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MyApplicationTheme(darkTheme = darkTheme) {
                SukkariAppRoot(vm)
            }
        }
    }
}

@Composable
private fun SukkariAppRoot(vm: SukkariViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val readings by vm.readings.collectAsStateWithLifecycle()
    val auditLogs by vm.auditLogs.collectAsStateWithLifecycle()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val medications by vm.medications.collectAsStateWithLifecycle()
    val medLogs by vm.medicationLogs.collectAsStateWithLifecycle()
    val activities by vm.activities.collectAsStateWithLifecycle()
    val symptoms by vm.symptoms.collectAsStateWithLifecycle()
    val sensors by vm.sensors.collectAsStateWithLifecycle()
    val alerts by vm.alerts.collectAsStateWithLifecycle()
    val labs by vm.labs.collectAsStateWithLifecycle()
    val appointments by vm.appointments.collectAsStateWithLifecycle()
    val incidents by vm.incidents.collectAsStateWithLifecycle()
    val emergencyProfile by vm.emergencyProfile.collectAsStateWithLifecycle()
    val assistantMessages by vm.assistantMessages.collectAsStateWithLifecycle()
    val userNotes by vm.notes.collectAsStateWithLifecycle()
    val sleepLogs by vm.sleepLogs.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val syncLogs by vm.syncLogs.collectAsStateWithLifecycle()
    val sensorState by vm.sensorState.collectAsStateWithLifecycle()
    val bridgeState by vm.bridgeState.collectAsStateWithLifecycle()
    val compatCheck by vm.compatCheck.collectAsStateWithLifecycle()
    val isScanning by vm.isBleScanning.collectAsStateWithLifecycle()
    val bleDevices by vm.discoveredBleDevices.collectAsStateWithLifecycle()
    val bleError by vm.bleError.collectAsStateWithLifecycle()
    val uiScope = rememberCoroutineScope()

    val currentTab by vm.currentTab.collectAsStateWithLifecycle()
    val activeSubScreen by vm.activeSubScreen.collectAsStateWithLifecycle()
    val monitorSubTab by vm.selectedMonitorSubTab.collectAsStateWithLifecycle()
    val logSubTab by vm.selectedLogSubTab.collectAsStateWithLifecycle()
    val assistantSubTab by vm.selectedAssistantSubTab.collectAsStateWithLifecycle()
    val chartWindow by vm.chartWindow.collectAsStateWithLifecycle()
    val selectedDateMillis by vm.selectedDateMillis.collectAsStateWithLifecycle()
    val focusChartTimestampMillis by vm.focusChartTimestampMillis.collectAsStateWithLifecycle()
    val showQuickAddReading by vm.showQuickAddReading.collectAsStateWithLifecycle()
    val showAddNoteDialog by vm.showAddNoteDialog.collectAsStateWithLifecycle()
    val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
    val activeAlertDialog by vm.activeAlertDialog.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    fun sharePdfUri(uri: android.net.Uri, title: String) {
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, title)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(android.content.Intent.createChooser(intent, "مشاركة التقرير الطبي PDF"))
        }.onFailure {
            vm.showMessage("تم حفظ الملف لكن تعذر فتح نافذة المشاركة")
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!isUnlocked && settings.pinHash.isNotBlank()) {
        PinLockScreen(onVerify = { vm.unlockWithPin(it) })
        return
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (activeSubScreen == SubScreen.NONE) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    NavigationBar(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent,
                        tonalElevation = 0.dp,
                    ) {
                        AppTab.entries.filter { it != AppTab.MORE }.forEach { tab ->
                            val selected = currentTab == tab
                            val icon = when (tab) {
                                AppTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                                AppTab.MONITOR -> if (selected) Icons.Rounded.ShowChart else Icons.Outlined.ShowChart
                                AppTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
                                AppTab.LOG -> if (selected) Icons.Rounded.Restaurant else Icons.Outlined.Restaurant
                                AppTab.MEDICATIONS -> if (selected) Icons.Rounded.Medication else Icons.Outlined.Medication
                                AppTab.MORE -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { if (!selected) vm.selectTab(tab) },
                                icon = {
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = tab.labelAr,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 4.dp),
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        tab.labelAr,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (activeSubScreen != SubScreen.NONE) {
                when (activeSubScreen) {
                    SubScreen.CONNECT_LIBRE3 -> ConnectLibre3Screen(
                        settings = settings,
                        activeSensor = sensors.firstOrNull { it.isActive },
                        sensorState = sensorState,
                        bridgeState = bridgeState,
                        compat = compatCheck,
                        isScanning = isScanning,
                        discoveredDevices = bleDevices,
                        bleError = bleError,
                        onRefreshCompat = { vm.refreshCompatibilityCheck() },
                        onStartScan = { vm.bleScanner.startScan() },
                        onStopScan = { vm.bleScanner.stopScan() },
                        onSelectBleDevice = { vm.selectBleSensor(it) },
                        onSaveBridgeSettings = { br, po, port, fg -> vm.saveBridgeSettings(br, po, port, fg) },
                        onToggleForegroundService = { vm.toggleBridgeForegroundService(it) },
                        onPollJugglucoNow = { vm.pollJugglucoNow(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.GLUCOSE_SCHEDULE -> {
                        BackHandler { vm.closeSubScreen() }
                        Column(modifier = Modifier.fillMaxSize()) {
                            com.example.ui.components.SubScreenTopBar(
                                title = "جدول قياسات السكر",
                                subtitle = "7 قياسات يومية وتنبيهات ذكية",
                                onBack = { vm.closeSubScreen() },
                            )
                            GlucoseScheduleScreen(
                                settings = settings,
                                readings = readings,
                                meals = meals,
                                selectedDateMillis = selectedDateMillis,
                                sensorState = sensorState,
                                onSelectDateMillis = { vm.setSelectedDateMillis(it) },
                                onShiftDate = { vm.shiftSelectedDate(it) },
                                onResetToday = { vm.resetSelectedDateToToday() },
                                onSaveReading = { v, u, src, p, ts, notes, rep ->
                                    vm.saveScheduleReading(v, u, src, p, ts, notes, rep)
                                },
                                onUpdateReadingNotes = { ex, notes -> vm.updateReadingNotes(ex, notes) },
                                onSaveCustomization = { en, rem, map, medRem, bLow, bHigh ->
                                    vm.saveScheduleCustomization(en, rem, map, medRem, bLow, bHigh)
                                },
                                onJumpToChart24h = { ts -> vm.jumpToChart24hForTimestamp(ts) },
                                onOpenConnectLibre3 = { vm.openSubScreen(SubScreen.CONNECT_LIBRE3) },
                                onExportSchedulePdf = { label, since ->
                                    uiScope.launch {
                                        runCatching {
                                            vm.exportPdfReport(label, since, true, true, false, false, false)
                                        }.onSuccess { uri ->
                                            sharePdfUri(uri, label)
                                            vm.showMessage("تم إنشاء ملف PDF لجدول القياسات")
                                        }.onFailure {
                                            vm.showMessage("تعذر تصدير التقرير: ${it.localizedMessage ?: ""}")
                                        }
                                    }
                                },
                            )
                        }
                    }
                    SubScreen.DEVICES -> DevicesCenterScreen(
                        sensors = sensors,
                        syncLogs = syncLogs,
                        compat = compatCheck,
                        isScanning = isScanning,
                        discoveredDevices = bleDevices,
                        bleError = bleError,
                        statusExplanation = vm.sensorConnector.statusExplanationAr,
                        onRefreshCompat = { vm.refreshCompatibilityCheck() },
                        onStartScan = { vm.bleScanner.startScan() },
                        onStopScan = { vm.bleScanner.stopScan() },
                        onRegisterSensor = { type, model, serial ->
                            vm.registerSensor(type, model, serial, System.currentTimeMillis())
                        },
                        onArchiveSensor = { s, r -> vm.archiveSensor(s, r) },
                        onImportCsv = { csv, label -> vm.importCsvReadings(csv, label) },
                        onOpenConnectLibre3 = { vm.openSubScreen(SubScreen.CONNECT_LIBRE3) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.SAFETY -> SafetyCenterScreen(
                        settings = settings,
                        profile = emergencyProfile,
                        incidents = incidents,
                        onSaveProfile = { vm.saveEmergencyProfile(it) },
                        onAddIncident = { type, syms, act, notes -> vm.saveIncident(type, syms, act, notes) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.ALERTS -> AlertsCenterScreen(
                        settings = settings,
                        alerts = alerts,
                        onToggleRule = { vm.toggleAlertRule(it) },
                        onSetPrefs = { vib, dnd, hide -> vm.setAlertPreferences(vib, dnd, hide) },
                        onMarkRead = { vm.markAlertRead(it) },
                        onMarkAllRead = { vm.markAllAlertsRead() },
                        onTestNotification = { vm.sendTestNotification(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.LABS -> LabsScreen(
                        settings = settings,
                        labs = labs,
                        onSaveLab = { vm.saveLab(it) },
                        onDeleteLab = { vm.deleteLab(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.APPOINTMENTS -> AppointmentsScreen(
                        settings = settings,
                        appointments = appointments,
                        onSave = { vm.saveAppointment(it) },
                        onToggleDone = { vm.toggleAppointmentDone(it) },
                        onDelete = { vm.deleteAppointment(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.REPORTS -> ReportsScreen(
                        settings = settings,
                        readings = readings,
                        onExportPdf = { lbl, since, m, med, a, s, hide ->
                            vm.exportPdfReport(lbl, since, m, med, a, s, hide)
                        },
                        onExportCsv = { vm.exportCsvReadings() },
                        onMessage = { vm.showMessage(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.ASSISTANT -> {
                        BackHandler { vm.closeSubScreen() }
                        var localTab by remember { mutableIntStateOf(1) }
                        Column(modifier = Modifier.fillMaxSize()) {
                            com.example.ui.components.SubScreenTopBar(
                                title = "مساعد سُكّري الذكي",
                                subtitle = "تحليل محلي وفق MOH وSFDA",
                                onBack = { vm.closeSubScreen() },
                            )
                            AssistantScreen(
                                selectedSubTab = localTab,
                                onSelectSubTab = { localTab = it },
                                settings = settings,
                                readings = readings,
                                meals = meals,
                                medLogs = medLogs,
                                activities = activities,
                                sleepLogs = sleepLogs,
                                labs = labs,
                                messages = assistantMessages,
                                onSendQuery = { vm.sendAssistantQuery(it) },
                                onClearChat = { vm.clearAssistantChat() },
                            )
                        }
                    }
                    SubScreen.LIBRARY -> {
                        BackHandler { vm.closeSubScreen() }
                        var localTab by remember { mutableIntStateOf(2) }
                        Column(modifier = Modifier.fillMaxSize()) {
                            com.example.ui.components.SubScreenTopBar(
                                title = "الموسوعة الطبية دون إنترنت",
                                subtitle = "مكتبة MOH وSFDA المحلية",
                                onBack = { vm.closeSubScreen() },
                            )
                            AssistantScreen(
                                selectedSubTab = localTab,
                                onSelectSubTab = { localTab = it },
                                settings = settings,
                                readings = readings,
                                meals = meals,
                                medLogs = medLogs,
                                activities = activities,
                                sleepLogs = sleepLogs,
                                labs = labs,
                                messages = assistantMessages,
                                onSendQuery = { vm.sendAssistantQuery(it) },
                                onClearChat = { vm.clearAssistantChat() },
                            )
                        }
                    }
                    SubScreen.SPECIAL_MODES -> SpecialModesScreen(
                        settings = settings,
                        onSetRamadanMode = { vm.setRamadanMode(it) },
                        onSetTimeZone = { vm.setTimeZone(it) },
                        onOpenSafety = { vm.openSubScreen(SubScreen.SAFETY) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.FAMILY_SHARING -> FamilySharingScreen(
                        settings = settings,
                        readings = readings,
                        alerts = alerts,
                        onUpdateConsent = { r, a, rep -> vm.setFamilySharing(r, a, rep) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.SETTINGS -> SettingsPrivacyScreen(
                        settings = settings,
                        onSetTheme = { vm.setThemeMode(it) },
                        onSetUnit = { vm.setUnit(it) },
                        onSetUse24Hour = { vm.setUse24HourFormat(it) },
                        onSetTargets = { l, h, ul, uh -> vm.setTargets(l, h, ul, uh) },
                        onSetMohTimingTargets = { pl, ph, po, lo -> vm.setMohTimingTargets(pl, ph, po, lo) },
                        onSetDateMode = { vm.setDateDisplayMode(it) },
                        onSetTimeZone = { vm.setTimeZone(it) },
                        onSetAssistantConsent = { vm.setAssistantLogConsent(it) },
                        onSetPin = { vm.setPin(it) },
                        onLockNow = { vm.lockNow() },
                        onCreateEncryptedBackup = { pass -> vm.createEncryptedBackup(pass) },
                        onRestoreBackup = { enc, pass -> vm.restoreEncryptedBackup(enc, pass) },
                        onMessage = { vm.showMessage(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.REMINDERS -> RemindersScreen(
                        reminders = reminders,
                        onSaveReminder = { vm.saveReminder(it) },
                        onToggleReminder = { vm.toggleReminder(it) },
                        onDeleteReminder = { vm.deleteReminder(it) },
                        onTestNotification = { vm.testReminderNotification(it) },
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.ABOUT -> HelpAboutScreen(
                        onBack = { vm.closeSubScreen() },
                    )
                    SubScreen.NONE -> Unit
                }
            } else {
                // Smooth lightweight fade transition (180ms) for polished feel without lag
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                    },
                    label = "tab_transition",
                ) { activeTab ->
                when (activeTab) {
                        AppTab.HOME -> RedesignedHomeScreen(
                            settings = settings,
                            readings = readings,
                            meals = meals,
                            medications = medications,
                            medLogs = medLogs,
                            activities = activities,
                            sleepLogs = sleepLogs,
                            alerts = alerts,
                            appointments = appointments,
                            userNotes = userNotes,
                            activeSensor = sensors.firstOrNull { it.isActive },
                            sensorState = sensorState,
                            onAddReading = { vm.setShowQuickAddReading(true) },
                            onQuickVoiceReading = { value, period ->
                                vm.saveReading(value, GlucoseSource.MANUAL, period, System.currentTimeMillis(), "تسجيل صوتي مؤكّد")
                            },
                            onQuickVoiceMeal = { name, mealType ->
                                vm.saveMeal(name, mealType, "تسجيل صوتي — يرجى تعديل الكمية إن لزم", 0.0, 0.0, 0.0, 0.0, 0.0, null, "مسجّلة عبر الإدخال الصوتي")
                            },
                            onVoiceQuery = { q ->
                                vm.sendAssistantQuery(q)
                                vm.openAssistantTab(1)
                            },
                            onAddNote = { vm.setShowAddNoteDialog(true) },
                            onOpenLogTab = { vm.openLogTab(it) },
                            onOpenMonitorTab = { vm.openMonitorTab(it) },
                            onOpenAssistantTab = { vm.openAssistantTab(it) },
                            onOpenScheduleTab = { vm.openScheduleTab() },
                            onOpenMedicationsTab = { vm.selectTab(AppTab.MEDICATIONS) },
                            onOpenMoreHub = { vm.selectTab(AppTab.MORE) },
                            onOpenSubScreen = { vm.openSubScreen(it) },
                            onToggleHomeCard = { vm.toggleHomeCard(it) },
                        )
                        AppTab.MONITOR -> MonitorScreen(
                            selectedSubTab = monitorSubTab,
                            onSelectSubTab = { vm.setMonitorSubTab(it) },
                            chartWindow = chartWindow,
                            onSelectChartWindow = { vm.setChartWindow(it) },
                            selectedDateMillis = selectedDateMillis,
                            onShiftDate = { vm.shiftSelectedDate(it) },
                            onResetToday = { vm.resetSelectedDateToToday() },
                            settings = settings,
                            readings = readings,
                            auditLogs = auditLogs,
                            meals = meals,
                            medLogs = medLogs,
                            activities = activities,
                            symptoms = symptoms,
                            alerts = alerts,
                            userNotes = userNotes,
                            sleepLogs = sleepLogs,
                            activeSensor = sensors.firstOrNull { it.isActive },
                            sensorState = sensorState,
                            onOpenDevices = { vm.openSubScreen(SubScreen.DEVICES) },
                            onOpenConnectLibre3 = { vm.openSubScreen(SubScreen.CONNECT_LIBRE3) },
                            onOpenGlucoseSchedule = { vm.openScheduleTab() },
                            onOpenAlerts = { vm.openSubScreen(SubScreen.ALERTS) },
                            onOpenSafety = { vm.openSubScreen(SubScreen.SAFETY) },
                            onQuickAddReading = { vm.setShowQuickAddReading(true) },
                            onAddReading = { v, src, p, t, n -> vm.saveReading(v, src, p, t, n) },
                            onUpdateReading = { ex, v, p, n -> vm.updateReading(ex, v, p, n) },
                            onDeleteReading = { vm.deleteReading(it) },
                            focusTimestampMillis = focusChartTimestampMillis,
                            onClearFocusTimestamp = { vm.clearChartFocus() },
                        )
                        AppTab.SCHEDULE -> GlucoseScheduleScreen(
                            settings = settings,
                            readings = readings,
                            meals = meals,
                            selectedDateMillis = selectedDateMillis,
                            sensorState = sensorState,
                            onSelectDateMillis = { vm.setSelectedDateMillis(it) },
                            onShiftDate = { vm.shiftSelectedDate(it) },
                            onResetToday = { vm.resetSelectedDateToToday() },
                            onSaveReading = { v, u, src, p, ts, notes, rep ->
                                vm.saveScheduleReading(v, u, src, p, ts, notes, rep)
                            },
                            onUpdateReadingNotes = { ex, notes -> vm.updateReadingNotes(ex, notes) },
                            onSaveCustomization = { en, rem, map, medRem, bLow, bHigh ->
                                vm.saveScheduleCustomization(en, rem, map, medRem, bLow, bHigh)
                            },
                            onJumpToChart24h = { ts -> vm.jumpToChart24hForTimestamp(ts) },
                            onOpenConnectLibre3 = { vm.openSubScreen(SubScreen.CONNECT_LIBRE3) },
                            onExportSchedulePdf = { label, since ->
                                uiScope.launch {
                                    runCatching {
                                        vm.exportPdfReport(label, since, true, true, false, false, false)
                                    }.onSuccess { uri ->
                                        sharePdfUri(uri, label)
                                        vm.showMessage("تم إنشاء ملف PDF لجدول القياسات")
                                    }.onFailure {
                                        vm.showMessage("تعذر تصدير التقرير: ${it.localizedMessage ?: ""}")
                                    }
                                }
                            },
                        )
                        AppTab.LOG -> LogScreen(
                            selectedSubTab = logSubTab,
                            onSelectSubTab = { vm.setLogSubTab(it) },
                            settings = settings,
                            readings = readings,
                            meals = meals,
                            medications = medications,
                            medLogs = medLogs,
                            activities = activities,
                            symptoms = symptoms,
                            sleepLogs = sleepLogs,
                            onSaveMeal = { n, t, s, c, k, p, f, fib, ph, no ->
                                vm.saveMeal(n, t, s, c, k, p, f, fib, ph, no)
                            },
                            onToggleMealFavorite = { vm.toggleMealFavorite(it) },
                            onDeleteMeal = { vm.deleteMeal(it) },
                            onSaveMedication = { vm.saveMedication(it) },
                            onLogMedication = { m, a -> vm.logMedication(m, a) },
                            onDeleteMedication = { vm.deleteMedication(it) },
                            onSaveActivity = { t, d, i, n -> vm.saveActivity(t, d, i, n) },
                            onDeleteActivity = { vm.deleteActivity(it) },
                            onSaveSymptom = { n, s, d, no -> vm.saveSymptom(n, s, d, no) },
                            onDeleteSymptom = { vm.deleteSymptom(it) },
                            onSaveSleep = { b, w, d, q, no -> vm.saveSleepLog(b, w, d, q, no) },
                            onDeleteSleep = { vm.deleteSleepLog(it) },
                        )
                        AppTab.MEDICATIONS -> MedicationsTabContent(
                            settings = settings,
                            medications = medications,
                            medLogs = medLogs,
                            onSaveMedication = { vm.saveMedication(it) },
                            onLogMedication = { medication, action -> vm.logMedication(medication, action) },
                            onDeleteMedication = { vm.deleteMedication(it) },
                        )
                        AppTab.MORE -> MoreHubScreen(
                            unreadAlertsCount = alerts.count { !it.isRead },
                            onOpenSubScreen = { vm.openSubScreen(it) },
                        )
                }
                }
            }
        }
    }

    if (showQuickAddReading) {
        QuickSlotReadingDialog(
            settings = settings,
            latestRecentReading = readings.maxByOrNull { it.measuredAtMillis },
            existingDayReadings = readings,
            onDismiss = { vm.setShowQuickAddReading(false) },
            onSave = { value, source, period, measuredAtMillis, notes ->
                vm.saveReading(value, source, period, measuredAtMillis, notes)
            },
        )
    }

    if (showAddNoteDialog) {
        AddNoteDialog(
            onDismiss = { vm.setShowAddNoteDialog(false) },
            onSave = { text, linkedType, linkedLabel ->
                vm.saveNote(text, linkedType, linkedLabel)
            },
        )
    }

    activeAlertDialog?.let { alert ->
        val isCrit = alert.severity == AlertSeverity.CRITICAL.name
        AlertDialog(
            onDismissRequest = { vm.dismissActiveAlertDialog() },
            title = {
                Text(
                    text = alert.title,
                    color = if (isCrit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            },
            text = { Text(alert.message) },
            confirmButton = {
                Button(
                    onClick = {
                        vm.dismissActiveAlertDialog()
                        vm.openSubScreen(SubScreen.SAFETY)
                    },
                    colors = if (isCrit) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    else ButtonDefaults.buttonColors(),
                ) {
                    Text("فتح مركز سلامتي")
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.dismissActiveAlertDialog() }) {
                    Text("فهمت")
                }
            },
        )
    }
}
