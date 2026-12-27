package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SukkariApplication
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.AssistantMessageEntity
import com.example.data.db.EmergencyIncidentEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.ReadingAuditEntity
import com.example.data.db.ReminderEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.db.SyncLogEntity
import com.example.data.model.ActivityIntensity
import com.example.data.model.ActivityType
import com.example.data.model.AlertRuleType
import com.example.data.model.AlertSeverity
import com.example.data.model.AppTab
import com.example.data.model.ChartWindow
import com.example.data.model.DateDisplayMode
import com.example.data.model.GlucoseSource
import com.example.data.model.GlucoseUnit
import com.example.data.model.MealType
import com.example.data.model.ReadingPeriod
import com.example.data.model.SensorType
import com.example.data.model.SubScreen
import com.example.data.model.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.assistant.LocalHealthAssistant
import com.example.domain.sensor.DeviceCompatibilityCheck
import com.example.domain.sensor.DirectSensorBridgeState
import com.example.domain.sensor.DirectSensorBridgeService
import com.example.domain.sensor.DiscoveredBleDevice
import com.example.domain.sensor.SensorConnectionState
import com.example.data.model.ScheduleSlot
import com.example.util.DateTimeHelper
import com.example.util.EncryptedBackupManager
import com.example.util.NotificationHelper
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SukkariViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as SukkariApplication
    private val repo = app.repository
    private val prefs = app.preferences
    val sensorConnector = app.sensorConnector
    val bleScanner = app.bleScanner
    val directBridge = app.directBridge
    val reminderScheduler = app.reminderScheduler

    val settings: StateFlow<UserSettings> = prefs.settings.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserSettings(),
    )
    val readings: StateFlow<List<GlucoseReadingEntity>> = repo.readings.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val auditLogs: StateFlow<List<ReadingAuditEntity>> = repo.auditLogs.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val meals: StateFlow<List<MealEntity>> = repo.meals.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val medications: StateFlow<List<MedicationEntity>> = repo.medications.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val medicationLogs: StateFlow<List<MedicationLogEntity>> = repo.medicationLogs.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val activities: StateFlow<List<ActivityLogEntity>> = repo.activities.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val symptoms: StateFlow<List<SymptomLogEntity>> = repo.symptoms.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val sensors: StateFlow<List<SensorDeviceEntity>> = repo.sensors.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val alerts: StateFlow<List<AlertRecordEntity>> = repo.alerts.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val labs: StateFlow<List<LabResultEntity>> = repo.labs.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val appointments: StateFlow<List<AppointmentEntity>> = repo.appointments.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val incidents: StateFlow<List<EmergencyIncidentEntity>> = repo.incidents.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val emergencyProfile: StateFlow<EmergencyProfileEntity?> = repo.emergencyProfile.stateIn(
        viewModelScope, SharingStarted.Lazily, null
    )
    val assistantMessages: StateFlow<List<AssistantMessageEntity>> = repo.assistantMessages.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val notes: StateFlow<List<NoteEntity>> = repo.notes.stateIn(
        viewModelScope, SharingStarted.Eagerly, emptyList()
    )
    val sleepLogs: StateFlow<List<SleepLogEntity>> = repo.sleepLogs.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val reminders: StateFlow<List<ReminderEntity>> = repo.reminders.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )
    val syncLogs: StateFlow<List<SyncLogEntity>> = repo.syncLogs.stateIn(
        viewModelScope, SharingStarted.Lazily, emptyList()
    )

    val bridgeState: StateFlow<DirectSensorBridgeState> = directBridge.state
    val sensorState: StateFlow<SensorConnectionState> = combine(
        settings,
        bridgeState,
    ) { s, b ->
        directBridge.effectiveConnectionState(
            broadcastEnabled = s.bridgeBroadcastEnabled,
            pollingEnabled = s.bridgePollingEnabled,
            lastMeasuredMillis = maxOf(s.lastSensorMeasuredMillis, b.lastMeasuredAtMillis),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SensorConnectionState.WAITING_OFFICIAL_SDK)
    val discoveredBleDevices: StateFlow<List<DiscoveredBleDevice>> = bleScanner.devices
    val isBleScanning: StateFlow<Boolean> = bleScanner.isScanning
    val bleError: StateFlow<String?> = bleScanner.scanError

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _activeSubScreen = MutableStateFlow(SubScreen.NONE)
    val activeSubScreen: StateFlow<SubScreen> = _activeSubScreen.asStateFlow()

    private val _selectedMonitorSubTab = MutableStateFlow(0)
    val selectedMonitorSubTab: StateFlow<Int> = _selectedMonitorSubTab.asStateFlow()

    private val _selectedLogSubTab = MutableStateFlow(0)
    val selectedLogSubTab: StateFlow<Int> = _selectedLogSubTab.asStateFlow()

    private val _selectedAssistantSubTab = MutableStateFlow(0)
    val selectedAssistantSubTab: StateFlow<Int> = _selectedAssistantSubTab.asStateFlow()

    private val _chartWindow = MutableStateFlow(ChartWindow.H24)
    val chartWindow: StateFlow<ChartWindow> = _chartWindow.asStateFlow()

    private val _selectedDateMillis = MutableStateFlow(System.currentTimeMillis())
    val selectedDateMillis: StateFlow<Long> = _selectedDateMillis.asStateFlow()

    private val _focusChartTimestampMillis = MutableStateFlow<Long?>(null)
    val focusChartTimestampMillis: StateFlow<Long?> = _focusChartTimestampMillis.asStateFlow()

    private val _showQuickAddReading = MutableStateFlow(false)
    val showQuickAddReading: StateFlow<Boolean> = _showQuickAddReading.asStateFlow()

    private val _showAddNoteDialog = MutableStateFlow(false)
    val showAddNoteDialog: StateFlow<Boolean> = _showAddNoteDialog.asStateFlow()

    private val _isUnlocked = MutableStateFlow(true)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _compatCheck = MutableStateFlow(bleScanner.runCompatibilityCheck())
    val compatCheck: StateFlow<DeviceCompatibilityCheck> = _compatCheck.asStateFlow()

    private val _activeAlertDialog = MutableStateFlow<AlertRecordEntity?>(null)
    val activeAlertDialog: StateFlow<AlertRecordEntity?> = _activeAlertDialog.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    fun dismissActiveAlertDialog() { _activeAlertDialog.value = null }

    private var pinCheckInitialized = false

    init {
        viewModelScope.launch {
            prefs.settings.collect { s ->
                if (!pinCheckInitialized) {
                    pinCheckInitialized = true
                    if (s.pinHash.isNotBlank()) _isUnlocked.value = false
                }
            }
        }
        // Keep local AlarmManager reminders synchronized only when scheduling inputs actually change
        viewModelScope.launch {
            combine(
                settings.distinctUntilChanged { a, b ->
                    a.enabledScheduleSlots == b.enabledScheduleSlots &&
                        a.scheduleSlotReminders == b.scheduleSlotReminders &&
                        a.scheduleSlotMinutesEncoded == b.scheduleSlotMinutesEncoded &&
                        a.medicationRemindersEnabled == b.medicationRemindersEnabled &&
                        a.travelTimeZoneId == b.travelTimeZoneId
                },
                medications,
                reminders,
            ) { s, meds, rems ->
                Triple(s, meds, rems)
            }.collect { (s, meds, rems) ->
                reminderScheduler.scheduleAll(s, meds, rems)
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _activeSubScreen.value = SubScreen.NONE
        _currentTab.value = tab
    }

    fun openSubScreen(screen: SubScreen) {
        if (screen == SubScreen.DEVICES || screen == SubScreen.CONNECT_LIBRE3) refreshCompatibilityCheck()
        _activeSubScreen.value = screen
    }

    fun closeSubScreen() {
        bleScanner.stopScan()
        _activeSubScreen.value = SubScreen.NONE
    }

    fun openLogTab(subTab: Int) {
        _selectedLogSubTab.value = subTab
        _activeSubScreen.value = SubScreen.NONE
        _currentTab.value = AppTab.LOG
    }

    fun openMonitorTab(subTab: Int) {
        _selectedMonitorSubTab.value = subTab
        _activeSubScreen.value = SubScreen.NONE
        _currentTab.value = AppTab.MONITOR
    }

    fun openScheduleTab() {
        _activeSubScreen.value = SubScreen.NONE
        _currentTab.value = AppTab.SCHEDULE
    }

    fun clearChartFocus() {
        _focusChartTimestampMillis.value = null
    }

    fun openAssistantTab(subTab: Int) {
        _selectedAssistantSubTab.value = subTab
        _activeSubScreen.value = if (subTab == 2) SubScreen.LIBRARY else SubScreen.ASSISTANT
    }

    fun setMonitorSubTab(idx: Int) { _selectedMonitorSubTab.value = idx }
    fun setLogSubTab(idx: Int) { _selectedLogSubTab.value = idx }
    fun setAssistantSubTab(idx: Int) { _selectedAssistantSubTab.value = idx }
    fun setChartWindow(window: ChartWindow) { _chartWindow.value = window }
    fun shiftSelectedDate(days: Int) {
        _selectedDateMillis.value = DateTimeHelper.shiftDays(
            _selectedDateMillis.value,
            days,
            settings.value.travelTimeZoneId,
        )
    }
    fun resetSelectedDateToToday() { _selectedDateMillis.value = System.currentTimeMillis() }
    fun setSelectedDateMillis(millis: Long) { _selectedDateMillis.value = millis }
    fun setShowQuickAddReading(show: Boolean) { _showQuickAddReading.value = show }
    fun setShowAddNoteDialog(show: Boolean) { _showAddNoteDialog.value = show }

    fun unlockWithPin(pin: String): Boolean {
        val ok = prefs.verifyPin(pin, settings.value.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun lockNow() {
        if (settings.value.pinHash.isNotBlank()) _isUnlocked.value = false
    }

    fun refreshCompatibilityCheck() {
        _compatCheck.value = bleScanner.runCompatibilityCheck()
    }

    fun showMessage(msg: String) {
        _snackbar.tryEmit(msg)
    }

    // ---- Readings ----
    fun saveReading(
        displayValue: Double,
        source: GlucoseSource,
        period: ReadingPeriod,
        measuredAtMillis: Long,
        notes: String,
    ) {
        viewModelScope.launch {
            val s = settings.value
            val alert = repo.addReading(
                displayValue = displayValue,
                unit = s.unit,
                source = source,
                period = period,
                measuredAtMillis = measuredAtMillis,
                notes = notes,
                settings = s,
            )
            _showQuickAddReading.value = false
            if (alert != null) {
                _activeAlertDialog.value = alert
                NotificationHelper.showLocalAlert(
                    context = app,
                    id = alert.id.toInt(),
                    title = alert.title,
                    body = alert.message,
                    isCritical = alert.severity == AlertSeverity.CRITICAL.name,
                    hideSensitiveContent = s.hideSensitiveNotifications,
                )
                showMessage("تم حفظ القراءة • ${alert.title}")
            } else {
                showMessage("تم حفظ القراءة بنجاح")
            }
        }
    }

    fun updateReading(
        existing: GlucoseReadingEntity,
        newDisplayValue: Double,
        newPeriod: ReadingPeriod,
        newNotes: String,
    ) {
        viewModelScope.launch {
            repo.updateReading(existing, newDisplayValue, settings.value.unit, newPeriod, newNotes)
            showMessage("تم تحديث القراءة وتسجيل التعديل")
        }
    }

    fun deleteReading(existing: GlucoseReadingEntity) {
        viewModelScope.launch {
            repo.deleteReading(existing)
            showMessage("تم حذف القراءة")
        }
    }

    // ---- Meals ----
    fun saveMeal(
        name: String,
        mealType: MealType,
        itemsSummary: String,
        carbs: Double,
        calories: Double,
        protein: Double,
        fat: Double,
        fiber: Double,
        photoUri: String?,
        notes: String,
        isFavorite: Boolean = false,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        viewModelScope.launch {
            repo.addMeal(
                MealEntity(
                    name = name.trim(),
                    mealType = mealType.name,
                    itemsSummary = itemsSummary.trim(),
                    carbsGrams = carbs,
                    calories = calories,
                    proteinGrams = protein,
                    fatGrams = fat,
                    fiberGrams = fiber,
                    photoUri = photoUri,
                    isFavorite = isFavorite,
                    timestampMillis = timestampMillis,
                    notes = notes.trim(),
                )
            )
            // Schedule automatic +2h post-meal glucose measurement reminder
            val postSlot = ScheduleSlot.entries.firstOrNull { it.isPostMeal && it.linkedMealType == mealType }
            if (postSlot != null &&
                postSlot.name in settings.value.enabledScheduleSlots &&
                postSlot.name in settings.value.scheduleSlotReminders
            ) {
                reminderScheduler.schedulePostMealTwoHourReminder(postSlot, timestampMillis, name.trim())
            }
            showMessage("تم تسجيل الوجبة وتحديث تذكير ما بعد الوجبة بساعتين")
        }
    }

    fun toggleMealFavorite(meal: MealEntity) {
        viewModelScope.launch {
            repo.updateMeal(meal.copy(isFavorite = !meal.isFavorite))
        }
    }

    fun deleteMeal(meal: MealEntity) {
        viewModelScope.launch {
            repo.deleteMeal(meal)
            showMessage("تم حذف الوجبة")
        }
    }

    // ---- Medications ----
    fun saveMedication(med: MedicationEntity) {
        viewModelScope.launch {
            repo.addMedication(med)
            showMessage("تم حفظ الدواء في قائمتك")
        }
    }

    fun logMedication(med: MedicationEntity, action: String) {
        viewModelScope.launch {
            repo.logMedicationAction(med, action)
            val label = when (action) {
                "TAKEN" -> "تم تسجيل تناول ${med.name}"
                "MISSED" -> "تم تسجيل نسيان ${med.name}"
                else -> "تم تأجيل تذكير ${med.name}"
            }
            if (action == "TAKEN" && med.stockCount > 0 && med.stockCount - 1 <= med.lowStockThreshold) {
                repo.addCustomAlert(
                    AlertRecordEntity(
                        ruleType = AlertRuleType.SENSOR_EXPIRING.name,
                        severity = AlertSeverity.INFO.name,
                        title = "قرب نفاد الدواء: ${med.name}",
                        message = "المتبقي في المخزون حوالي ${(med.stockCount - 1).coerceAtLeast(0)} وحدة.",
                        source = "سجل الأدوية",
                    )
                )
            }
            showMessage(label)
        }
    }

    fun deleteMedication(med: MedicationEntity) {
        viewModelScope.launch {
            repo.deleteMedication(med)
            showMessage("تم حذف الدواء")
        }
    }

    // ---- Activity ----
    fun saveActivity(
        type: ActivityType,
        durationMinutes: Int,
        intensity: ActivityIntensity,
        notes: String,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val preReading = readings.value
                .filter { it.measuredAtMillis in (now - 120 * 60_000L)..now }
                .maxByOrNull { it.measuredAtMillis }
            repo.addActivity(
                ActivityLogEntity(
                    activityType = type.name,
                    durationMinutes = durationMinutes,
                    intensity = intensity.name,
                    startTimeMillis = now,
                    preGlucoseMgDl = preReading?.valueMgDl,
                    notes = notes.trim(),
                )
            )
            showMessage("تم تسجيل النشاط البدني")
        }
    }

    fun deleteActivity(activity: ActivityLogEntity) {
        viewModelScope.launch {
            repo.deleteActivity(activity)
            showMessage("تم حذف النشاط")
        }
    }

    // ---- Symptoms ----
    fun saveSymptom(
        symptomName: String,
        severity: Int,
        durationMinutes: Int,
        notes: String,
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val nearestReading = readings.value.minByOrNull { kotlin.math.abs(it.measuredAtMillis - now) }
                ?.takeIf { kotlin.math.abs(it.measuredAtMillis - now) <= 3 * 3600_000L }
            val nearestMeal = meals.value.filter { it.timestampMillis <= now }.maxByOrNull { it.timestampMillis }
                ?.takeIf { now - it.timestampMillis <= 4 * 3600_000L }
            val nearestActivity = activities.value.filter { it.startTimeMillis <= now }.maxByOrNull { it.startTimeMillis }
                ?.takeIf { now - it.startTimeMillis <= 4 * 3600_000L }

            repo.addSymptom(
                SymptomLogEntity(
                    symptomName = symptomName,
                    severity = severity,
                    durationMinutes = durationMinutes,
                    timestampMillis = now,
                    nearestGlucoseMgDl = nearestReading?.valueMgDl,
                    nearestMealName = nearestMeal?.name ?: "",
                    nearestActivityName = nearestActivity?.let {
                        runCatching { ActivityType.valueOf(it.activityType).labelAr }.getOrDefault("")
                    } ?: "",
                    notes = notes.trim(),
                )
            )
            showMessage("تم تسجيل العرض")
        }
    }

    fun deleteSymptom(symptom: SymptomLogEntity) {
        viewModelScope.launch {
            repo.deleteSymptom(symptom)
            showMessage("تم حذف العرض")
        }
    }

    // ---- Sensors ----
    fun registerSensor(type: SensorType, modelNote: String, serialNote: String, startedAtMillis: Long) {
        viewModelScope.launch {
            // Archive any previous active sensors
            sensors.value.filter { it.isActive }.forEach { old ->
                repo.updateSensor(
                    old.copy(
                        isActive = false,
                        removedAtMillis = System.currentTimeMillis(),
                        removalReason = "تم استبداله بحساس جديد",
                    )
                )
            }
            repo.addSensor(
                SensorDeviceEntity(
                    name = type.displayName,
                    manufacturer = if (type == SensorType.OTHER) "مصنّع خارجي" else "Abbott",
                    sensorType = type.name,
                    modelNumber = modelNote.ifBlank { type.displayName },
                    serialNote = serialNote.trim(),
                    startedAtMillis = startedAtMillis,
                    warmupMinutes = type.warmupMinutes,
                    expectedLifeDays = type.expectedDays,
                    isActive = true,
                )
            )
            showMessage("تم تسجيل الحساس في سجل الأجهزة")
        }
    }

    fun archiveSensor(sensor: SensorDeviceEntity, reason: String) {
        viewModelScope.launch {
            repo.updateSensor(
                sensor.copy(
                    isActive = false,
                    removedAtMillis = System.currentTimeMillis(),
                    removalReason = reason.ifBlank { "إزالة يدوية" },
                )
            )
            showMessage("تم أرشفة الحساس")
        }
    }

    // ---- Alerts ----
    fun markAlertRead(id: Long) { viewModelScope.launch { repo.markAlertRead(id) } }
    fun markAllAlertsRead() { viewModelScope.launch { repo.markAllAlertsRead() } }
    fun sendTestNotification(isCritical: Boolean) {
        val sent = NotificationHelper.showLocalAlert(
            context = app,
            id = if (isCritical) 9901 else 9902,
            title = if (isCritical) "اختبار تنبيه حرج — سُكّري" else "اختبار تنبيه قياسي — سُكّري",
            body = if (isCritical) "هذا اختبار محلي للتحقق من وصول تنبيهات السكر الحرجة على هاتفك." else "تم وصول الإشعار المحلي بنجاح.",
            isCritical = isCritical,
            hideSensitiveContent = settings.value.hideSensitiveNotifications,
        )
        viewModelScope.launch {
            repo.addCustomAlert(
                AlertRecordEntity(
                    ruleType = if (isCritical) AlertRuleType.URGENT_LOW.name else AlertRuleType.DATA_STALE.name,
                    severity = if (isCritical) AlertSeverity.CRITICAL.name else AlertSeverity.INFO.name,
                    title = if (isCritical) "اختبار تنبيه حرج" else "اختبار تنبيه قياسي",
                    message = if (sent) "أُرسل الإشعار المحلي بنجاح عبر النظام." else "يرجى تفعيل إذن الإشعارات لاختبار الوصول.",
                    source = "اختبار الهاتف",
                )
            )
        }
        showMessage(if (sent) "تم إرسال الإشعار التجريبي" else "يرجى منح إذن الإشعارات أولاً")
    }

    // ---- Labs ----
    fun saveLab(lab: LabResultEntity) {
        viewModelScope.launch {
            repo.addLab(lab)
            showMessage("تم حفظ نتيجة التحليل")
        }
    }

    fun deleteLab(lab: LabResultEntity) {
        viewModelScope.launch {
            repo.deleteLab(lab)
            showMessage("تم حذف نتيجة التحليل")
        }
    }

    // ---- Appointments ----
    fun saveAppointment(ap: AppointmentEntity) {
        viewModelScope.launch {
            repo.addAppointment(ap)
            showMessage("تم حفظ الموعد")
        }
    }

    fun toggleAppointmentDone(ap: AppointmentEntity) {
        viewModelScope.launch {
            repo.updateAppointment(ap.copy(isCompleted = !ap.isCompleted))
        }
    }

    fun deleteAppointment(ap: AppointmentEntity) {
        viewModelScope.launch {
            repo.deleteAppointment(ap)
            showMessage("تم حذف الموعد")
        }
    }

    // ---- Emergency ----
    fun saveEmergencyProfile(profile: EmergencyProfileEntity) {
        viewModelScope.launch {
            repo.saveEmergencyProfile(profile)
            showMessage("تم حفظ الملف الطبي للطوارئ")
        }
    }

    fun saveIncident(eventType: String, symptomsText: String, actionTaken: String, notes: String) {
        viewModelScope.launch {
            val latest = readings.value.maxByOrNull { it.measuredAtMillis }
            repo.addIncident(
                EmergencyIncidentEntity(
                    timestampMillis = System.currentTimeMillis(),
                    eventType = eventType,
                    glucoseMgDl = latest?.valueMgDl,
                    readingSource = latest?.let {
                        runCatching { GlucoseSource.valueOf(it.source).labelAr }.getOrDefault(it.source)
                    } ?: "غير متوفر",
                    symptoms = symptomsText.trim(),
                    actionTaken = actionTaken.trim(),
                    notes = notes.trim(),
                )
            )
            showMessage("تم توثيق الحادثة في السجل")
        }
    }

    // ---- Assistant ----
    fun sendAssistantQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.addAssistantMessage(
                AssistantMessageEntity(isUser = true, content = clean)
            )
            val reply = LocalHealthAssistant.answer(
                rawQuery = clean,
                readings = readings.value,
                meals = meals.value,
                labs = labs.value,
                settings = settings.value,
            )
            repo.addAssistantMessage(
                AssistantMessageEntity(
                    isUser = false,
                    content = reply.content,
                    sourceTitle = reply.sourceTitle,
                    sourceUrl = reply.sourceUrl,
                    sourceUpdated = reply.sourceUpdated,
                    safetyNote = reply.safetyNote,
                )
            )
        }
    }

    fun clearAssistantChat() {
        viewModelScope.launch { repo.clearAssistantMessages() }
    }

    // ---- Notes ----
    fun saveNote(text: String, linkedType: String = "NONE", linkedLabel: String = "") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.addNote(
                NoteEntity(
                    text = clean,
                    linkedType = linkedType,
                    linkedLabel = linkedLabel.trim(),
                )
            )
            _showAddNoteDialog.value = false
            showMessage("تم حفظ الملاحظة على المنحنى والخط الزمني")
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.deleteNote(note)
            showMessage("تم حذف الملاحظة")
        }
    }

    // ---- Sleep Logs ----
    fun saveSleepLog(bedTimeLabel: String, wakeTimeLabel: String, durationMinutes: Int, qualityRating: Int, notesText: String) {
        viewModelScope.launch {
            repo.addSleepLog(
                SleepLogEntity(
                    bedTimeLabel = bedTimeLabel,
                    wakeTimeLabel = wakeTimeLabel,
                    durationMinutes = durationMinutes,
                    qualityRating = qualityRating.coerceIn(1, 5),
                    notes = notesText,
                )
            )
            showMessage("تم تسجيل سجل النوم")
        }
    }

    fun deleteSleepLog(log: SleepLogEntity) {
        viewModelScope.launch {
            repo.deleteSleepLog(log)
            showMessage("تم حذف سجل النوم")
        }
    }

    // ---- Reminders ----
    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.addReminder(reminder)
            showMessage("تم حفظ التذكير")
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.updateReminder(reminder.copy(isEnabled = !reminder.isEnabled))
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repo.deleteReminder(reminder)
            showMessage("تم حذف التذكير")
        }
    }

    fun testReminderNotification(reminder: ReminderEntity) {
        val sent = NotificationHelper.showLocalAlert(
            context = app,
            id = (9500 + (reminder.id % 400)).toInt(),
            title = "تذكير (${reminder.category}): ${reminder.title}",
            body = "اختبار محلي للتذكير اليومي — منفصل عن إنذارات CGM الحرجة.",
            isCritical = false,
            hideSensitiveContent = settings.value.hideSensitiveNotifications,
        )
        showMessage(if (sent) "تم إرسال إشعار اختبار التذكير" else "يرجى منح إذن الإشعارات أولاً")
    }

    // ---- Local CSV Import ----
    fun importCsvReadings(csvText: String, sourceLabel: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val (imported, duplicates) = repo.importReadingsFromCsv(csvText, sourceLabel)
            showMessage("استيراد CSV: $imported قراءة جديدة، $duplicates مكررة متخطاة")
        }
    }

    // ---- Preferences ----
    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { prefs.setThemeMode(mode) } }
    fun setUnit(unit: GlucoseUnit) { viewModelScope.launch { prefs.setUnit(unit) } }
    fun setTargets(low: Double, high: Double, urgentLow: Double, urgentHigh: Double) {
        viewModelScope.launch {
            prefs.setTargets(low, high, urgentLow, urgentHigh)
            showMessage("تم تحديث الحدود المستهدفة")
        }
    }
    fun setMohTimingTargets(preLow: Double, preHigh: Double, postHigh: Double, lowThreshold: Double) {
        viewModelScope.launch {
            prefs.setMohTimingTargets(preLow, preHigh, postHigh, lowThreshold)
            showMessage("تم تحديث أهداف وزارة الصحة السعودية بنجاح")
        }
    }
    fun setUse24HourFormat(use24h: Boolean) {
        viewModelScope.launch {
            prefs.setUse24HourFormat(use24h)
            showMessage(if (use24h) "تم تفعيل تنسيق 24 ساعة" else "تم تفعيل تنسيق 12 ساعة (ص/م)")
        }
    }
    fun setFamilySharing(readings: Boolean, alerts: Boolean, reports: Boolean) {
        viewModelScope.launch {
            prefs.setFamilySharing(readings, alerts, reports)
            showMessage("تم تحديث صلاحيات المشاركة العائلية المحلية")
        }
    }
    fun setRamadanMode(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setRamadanMode(enabled)
            showMessage(if (enabled) "تم تفعيل وضع رمضان (تابع السحور والإفطار مع طبيبك)" else "تم إيقاف وضع رمضان")
        }
    }
    fun setDateDisplayMode(mode: DateDisplayMode) { viewModelScope.launch { prefs.setDateDisplayMode(mode) } }
    fun toggleHomeCard(cardId: String) { viewModelScope.launch { prefs.toggleHomeCard(cardId) } }
    fun toggleAlertRule(rule: AlertRuleType) { viewModelScope.launch { prefs.toggleAlertRule(rule) } }
    fun setAlertPreferences(vibration: Boolean, overrideDnd: Boolean, hideSensitive: Boolean) {
        viewModelScope.launch { prefs.setAlertPreferences(vibration, overrideDnd, hideSensitive) }
    }
    fun setAssistantLogConsent(consent: Boolean) { viewModelScope.launch { prefs.setAssistantLogConsent(consent) } }
    fun setTimeZone(tzId: String) {
        viewModelScope.launch {
            prefs.setTimeZone(tzId)
            showMessage("تم تحديث المنطقة الزمنية")
        }
    }
    fun setPin(pin: String) {
        viewModelScope.launch {
            prefs.setPin(pin)
            _isUnlocked.value = true
            showMessage(if (pin.isBlank()) "تم إيقاف قفل الرمز" else "تم تفعيل قفل الرمز المحلي")
        }
    }

    // ---- Direct Sensor Connect (Juggluco Local Bridge) ----
    fun saveBridgeSettings(broadcast: Boolean, polling: Boolean, port: Int, foreground: Boolean) {
        viewModelScope.launch {
            prefs.setBridgeSettings(broadcast, polling, port, foreground)
        }
    }

    fun toggleBridgeForegroundService(enable: Boolean) {
        if (enable) {
            DirectSensorBridgeService.start(app)
            showMessage("تم تشغيل خدمة مراقبة جسر Juggluco المحلي")
        } else {
            DirectSensorBridgeService.stop(app)
            showMessage("تم إيقاف الخدمة الخلفية")
        }
    }

    fun pollJugglucoNow(port: Int) {
        viewModelScope.launch {
            val res = directBridge.pollLocalHttpServerNow(port)
            res.onSuccess { (imported, dup) ->
                showMessage("مزامنة Juggluco: $imported قراءة جديدة، $dup مكررة متخطاة")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "تعذر الاتصال بخادم Juggluco المحلي")
            }
        }
    }

    fun selectBleSensor(device: DiscoveredBleDevice) {
        viewModelScope.launch {
            prefs.setLastSensorInfo(device.name, device.address, 0L, "BLE Discovery")
            showMessage("تم تحديد الجهاز: ${device.name} (${device.address})")
        }
    }

    // ---- Glucose Schedule & Reminders ----
    fun saveScheduleReading(
        displayValue: Double,
        unit: GlucoseUnit,
        source: GlucoseSource,
        period: ReadingPeriod,
        measuredAtMillis: Long,
        notes: String,
        replaceExisting: GlucoseReadingEntity?,
    ) {
        viewModelScope.launch {
            val s = settings.value
            if (replaceExisting != null) {
                repo.deleteReading(replaceExisting)
            }
            val alert = repo.addReading(
                displayValue = displayValue,
                unit = unit,
                source = source,
                period = period,
                measuredAtMillis = measuredAtMillis,
                notes = notes,
                settings = s,
            )
            if (alert != null) {
                _activeAlertDialog.value = alert
                NotificationHelper.showLocalAlert(
                    context = app,
                    id = alert.id.toInt(),
                    title = alert.title,
                    body = alert.message,
                    isCritical = alert.severity == AlertSeverity.CRITICAL.name,
                    hideSensitiveContent = s.hideSensitiveNotifications,
                )
            }
            showMessage(if (replaceExisting != null) "تم استبدال القراءة في الجدول" else "تم تسجيل القراءة في الجدول")
        }
    }

    fun updateReadingNotes(existing: GlucoseReadingEntity, newNotes: String) {
        viewModelScope.launch {
            val s = settings.value
            repo.updateReading(
                existing = existing,
                newDisplayValue = s.unit.fromMgDl(existing.valueMgDl),
                unit = s.unit,
                newPeriod = runCatching { ReadingPeriod.valueOf(existing.period) }.getOrDefault(ReadingPeriod.RANDOM),
                newNotes = newNotes,
            )
            showMessage("تم تحديث الملاحظة وحفظها في سجل التعديلات")
        }
    }

    fun saveScheduleCustomization(
        enabledSlots: Set<String>,
        reminderSlots: Set<String>,
        slotMinutesMap: Map<ScheduleSlot, Int>,
        medicationRemindersEnabled: Boolean,
        bedtimeLowMgDl: Double,
        bedtimeHighMgDl: Double,
    ) {
        viewModelScope.launch {
            prefs.setScheduleCustomization(
                enabledSlots = enabledSlots,
                reminderSlots = reminderSlots,
                slotMinutesMap = slotMinutesMap,
                medicationRemindersEnabled = medicationRemindersEnabled,
                bedtimeLowMgDl = bedtimeLowMgDl,
                bedtimeHighMgDl = bedtimeHighMgDl,
            )
            showMessage("تم حفظ تخصيص الجدول وإعادة جدولة الإشعارات")
        }
    }

    fun jumpToChart24hForTimestamp(timestampMillis: Long) {
        _chartWindow.value = ChartWindow.H24
        _selectedDateMillis.value = timestampMillis
        _focusChartTimestampMillis.value = timestampMillis
        _selectedMonitorSubTab.value = 0
        _activeSubScreen.value = SubScreen.NONE
        _currentTab.value = AppTab.MONITOR
    }

    // ---- Export & Encrypted Backup ----
    suspend fun exportPdfReport(
        periodLabel: String,
        sinceMillis: Long,
        includeMeals: Boolean,
        includeMeds: Boolean,
        includeActivity: Boolean,
        includeSymptoms: Boolean,
        hideSensitiveInfo: Boolean,
    ): Uri = withContext(Dispatchers.IO) {
        PdfReportGenerator.generateArabicReportPdf(
            context = app,
            periodLabel = periodLabel,
            readings = readings.value.filter { it.measuredAtMillis >= sinceMillis },
            meals = meals.value.filter { it.timestampMillis >= sinceMillis },
            medications = medications.value,
            activities = activities.value.filter { it.startTimeMillis >= sinceMillis },
            symptoms = symptoms.value.filter { it.timestampMillis >= sinceMillis },
            alerts = alerts.value.filter { it.timestampMillis >= sinceMillis },
            profile = emergencyProfile.value,
            settings = settings.value,
            includeMeals = includeMeals,
            includeMeds = includeMeds,
            includeActivity = includeActivity,
            includeSymptoms = includeSymptoms,
            hideSensitiveInfo = hideSensitiveInfo,
        )
    }

    suspend fun exportCsvReadings(): Uri = withContext(Dispatchers.IO) {
        PdfReportGenerator.generateCsvFile(app, readings.value, settings.value)
    }

    suspend fun createEncryptedBackup(password: String): Uri = withContext(Dispatchers.IO) {
        EncryptedBackupManager.createEncryptedBackupFile(
            context = app,
            password = password,
            readings = repo.getAllReadingsForBackup(),
            meals = repo.getAllMealsOnce(),
            medications = repo.getAllMedicationsOnce(),
            medLogs = repo.getAllMedicationLogsOnce(),
            activities = repo.getAllActivitiesOnce(),
            symptoms = repo.getAllSymptomsOnce(),
            labs = repo.getAllLabsOnce(),
            appointments = repo.getAllAppointmentsOnce(),
            notes = repo.getAllNotesOnce(),
            sleepLogs = repo.getAllSleepLogsOnce(),
            reminders = repo.getAllRemindersOnce(),
            auditLogs = repo.getAllAuditLogsOnce(),
            sensors = repo.getAllSensorsOnce(),
            alerts = repo.getAllAlertsOnce(),
            incidents = repo.getAllIncidentsOnce(),
            emergencyProfile = repo.getEmergencyProfileOnce(),
            assistantMessages = repo.getAllAssistantMessagesOnce(),
            syncLogs = repo.getAllSyncLogsOnce(),
        )
    }

    suspend fun restoreEncryptedBackup(encryptedText: String, password: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val backup = EncryptedBackupManager.decryptBackup(encryptedText, password)
                repo.restoreSnapshot(
                    readings = backup.readings,
                    meals = backup.meals,
                    medications = backup.medications,
                    medLogs = backup.medLogs,
                    activities = backup.activities,
                    symptoms = backup.symptoms,
                    labs = backup.labs,
                    appointments = backup.appointments,
                    notes = backup.notes,
                    sleepLogs = backup.sleepLogs,
                    reminders = backup.reminders,
                    auditLogs = backup.auditLogs,
                    sensors = backup.sensors,
                    alerts = backup.alerts,
                    incidents = backup.incidents,
                    emergencyProfile = backup.emergencyProfile,
                    assistantMessages = backup.assistantMessages,
                    syncLogs = backup.syncLogs,
                )
                "تمت الاستعادة بنجاح: ${backup.readings.size} قراءة، ${backup.meals.size} وجبة، ${backup.medications.size} دواء، ${backup.notes.size} ملاحظة."
            }
        }

    fun computeStatsForWindow(window: ChartWindow) = GlucoseAnalyticsEngine.computeStats(
        readings = readings.value.filter {
            it.measuredAtMillis >= System.currentTimeMillis() - window.millis
        },
        settings = settings.value,
    )
}
