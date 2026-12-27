package com.example.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SleepLogEntity
import com.example.data.model.ChartWindow
import com.example.data.model.HomeCardId
import com.example.data.model.MealType
import com.example.data.model.ReadingPeriod
import com.example.data.model.SubScreen
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.sensor.SensorConnectionState
import com.example.domain.sensor.Libre3ReadingSelection
import com.example.ui.components.LibreStyleGlucoseCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SukkariGlucoseChart
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import com.example.util.ParsedVoiceCommand
import com.example.util.VoiceCommandParser
import java.util.Calendar
import java.util.TimeZone

/**
 * New Android-first dashboard. Existing data and feature modules remain unchanged.
 */
@Composable
fun RedesignedHomeScreen(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medications: List<MedicationEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    sleepLogs: List<SleepLogEntity>,
    alerts: List<AlertRecordEntity>,
    appointments: List<AppointmentEntity>,
    userNotes: List<NoteEntity>,
    activeSensor: SensorDeviceEntity?,
    sensorState: SensorConnectionState,
    onAddReading: () -> Unit,
    onQuickVoiceReading: (Double, ReadingPeriod) -> Unit,
    onQuickVoiceMeal: (String, MealType) -> Unit,
    onVoiceQuery: (String) -> Unit,
    onAddNote: () -> Unit,
    onOpenLogTab: (Int) -> Unit,
    onOpenMonitorTab: (Int) -> Unit,
    onOpenAssistantTab: (Int) -> Unit,
    onOpenScheduleTab: () -> Unit = {},
    onOpenMedicationsTab: () -> Unit,
    onOpenMoreHub: () -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onToggleHomeCard: (String) -> Unit,
) {
    val ext = SukkariTheme.extended
    val now = remember(readings, meals, medLogs, appointments) { System.currentTimeMillis() }
    val sensorReadings = remember(readings) { Libre3ReadingSelection.sensorOnly(readings) }
    val latest = remember(sensorReadings) { sensorReadings.lastOrNull() }
    val todayStart = remember(now, settings.travelTimeZoneId) {
        DateTimeHelper.startOfDayMillis(now, settings.travelTimeZoneId)
    }
    val readings24h = remember(sensorReadings, now) {
        sensorReadings.filter { it.measuredAtMillis in (now - 24L * 60L * 60L * 1000L)..now }
    }
    val stats24h = remember(readings24h, settings) {
        GlucoseAnalyticsEngine.computeStats(readings24h, settings)
    }
    val highs24h = remember(readings24h, settings) {
        readings24h.count { it.valueMgDl > settings.targetHighMgDl }
    }
    val lows24h = remember(readings24h, settings) {
        readings24h.count { it.valueMgDl < settings.lowThresholdMgDl }
    }
    val todayMeals = remember(meals, todayStart) { meals.filter { it.timestampMillis >= todayStart } }
    val activeMeds = remember(medications) { medications.filter { it.isActive } }
    val takenToday = remember(medLogs, todayStart) {
        medLogs.count { it.timestampMillis >= todayStart && it.action == "TAKEN" }
    }
    val unreadAlerts = remember(alerts) { alerts.filterNot { it.isRead } }
    val nextAppointment = remember(appointments, now) {
        appointments.filter { !it.isCompleted && it.dateTimeMillis >= now - 60L * 60L * 1000L }
            .minByOrNull { it.dateTimeMillis }
    }
    val latestNote = remember(userNotes) { userNotes.maxByOrNull { it.timestampMillis } }
    val greeting = remember(settings.travelTimeZoneId) {
        val hour = Calendar.getInstance(TimeZone.getTimeZone(settings.travelTimeZoneId))
            .get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "صباح الخير"
            in 12..16 -> "طاب يومك"
            else -> "مساء الخير"
        }
    }

    var chartWindow by remember { mutableStateOf(ChartWindow.H24) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var pendingVoiceCommand by remember { mutableStateOf<ParsedVoiceCommand?>(null) }
    var voiceUnavailableMessage by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) pendingVoiceCommand = VoiceCommandParser.parse(spoken)
        }
    }

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "قل القراءة أو الوجبة أو سؤالك")
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure { voiceUnavailableMessage = "الإدخال الصوتي غير متاح على هذا الجهاز حاليًا." }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(190.dp).align(Alignment.TopCenter)) {
            drawCircle(
                color = ext.mintCard.copy(alpha = 0.68f),
                radius = size.width * 0.43f,
                center = Offset(size.width * 0.08f, 0f),
            )
            drawCircle(
                color = ext.apricotCard.copy(alpha = 0.52f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.96f, size.height * 0.12f),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("redesigned_home_screen"),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp),
        ) {
            item(key = "redesign_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        SukkariRedesignMark()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "سُكّري",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                greeting + " · " + DateTimeHelper.formatDisplayDate(now, settings.dateDisplayMode, settings.travelTimeZoneId),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        HeaderIconButton(
                            icon = Icons.Outlined.Notifications,
                            description = "التنبيهات",
                            badgeCount = unreadAlerts.size,
                            onClick = { onOpenSubScreen(SubScreen.ALERTS) },
                        )
                        HeaderIconButton(
                            icon = Icons.Rounded.GridView,
                            description = "بقية الخدمات",
                            testTag = "home_more_hub_button",
                            onClick = onOpenMoreHub,
                        )
                        HeaderIconButton(
                            icon = Icons.Outlined.Tune,
                            description = "تخصيص الرئيسية",
                            onClick = { showCustomizeDialog = true },
                        )
                    }
                }
            }

            item(key = "redesign_glucose") {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("نظرة عامة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                "ملخص قراءات حساس FreeStyle Libre 3",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                onOpenSubScreen(SubScreen.DEVICES)
                            },
                            color = ext.mintCard,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.20f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Outlined.Sensors, null, tint = ext.brandGreen, modifier = Modifier.size(14.dp))
                                Text(sensorState.labelAr, style = MaterialTheme.typography.labelSmall, color = ext.brandGreen)
                            }
                        }
                    }
                    LibreStyleGlucoseCard(
                        latest = latest,
                        allReadings = sensorReadings,
                        settings = settings,
                        onClick = { onOpenMonitorTab(0) },
                        modifier = Modifier.fillMaxWidth().testTag("home_glucose_card"),
                    )
                }
            }

            item(key = "redesign_primary_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { onOpenSubScreen(SubScreen.DEVICES) },
                        modifier = Modifier.weight(1.25f).heightIn(min = 54.dp).testTag("home_manage_sensor_button"),
                        shape = RoundedCornerShape(17.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.heroStart,
                            contentColor = ext.heroText,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                    ) {
                        Icon(Icons.Outlined.Sensors, null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إدارة الحساس", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    Surface(
                        modifier = Modifier.weight(0.9f).heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .clickable(onClick = onAddNote)
                            .testTag("hero_add_note_button"),
                        color = ext.mintCard,
                        border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.18f)),
                        shape = RoundedCornerShape(17.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.EditNote, null, tint = ext.brandGreen, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ملاحظة", color = ext.brandGreen, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    Surface(
                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(17.dp))
                            .clickable(onClick = ::launchVoiceInput)
                            .testTag("hero_voice_button"),
                        color = ext.apricotCard,
                        shape = RoundedCornerShape(17.dp),
                        border = BorderStroke(1.dp, ext.apricotAccent.copy(alpha = 0.30f)),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Mic, contentDescription = "إدخال صوتي", tint = ext.apricotText)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TextButton(
                        onClick = onAddReading,
                        modifier = Modifier.testTag("hero_add_reading_button"),
                    ) {
                        Text("إضافة قراءة يدوية (اختياري)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (HomeCardId.QUICK_ACTIONS.name !in settings.hiddenHomeCards) {
            item(key = "redesign_shortcuts") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RedesignSectionTitle("الوصول السريع", "كل ما تحتاجه يوميًا")
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        RedesignActionTile(
                            title = "جدول القياسات",
                            subtitle = "7 خانات ومتوسط يومي",
                            icon = Icons.Outlined.CalendarMonth,
                            tint = ext.brandGreen,
                            container = ext.mintCard,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenScheduleTab,
                        )
                        RedesignActionTile(
                            title = "الوجبات",
                            subtitle = "سجل التغذية",
                            icon = Icons.Outlined.Restaurant,
                            tint = ext.apricotText,
                            container = ext.apricotCard,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenLogTab(0) },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        RedesignActionTile(
                            title = "الأدوية",
                            subtitle = if (activeMeds.isEmpty()) "أضف أدويتك" else activeMeds.size.toString() + " أدوية نشطة",
                            icon = Icons.Outlined.Medication,
                            tint = ext.brandGreen,
                            container = ext.sageCard,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenMedicationsTab,
                        )
                        RedesignActionTile(
                            title = "التقارير",
                            subtitle = "PDF وملخصاتك",
                            icon = Icons.Outlined.Assessment,
                            tint = ext.apricotText,
                            container = ext.apricotCard,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenSubScreen(SubScreen.REPORTS) },
                        )
                    }
                }
            }

            }

            if (HomeCardId.TIR_SUMMARY.name !in settings.hiddenHomeCards) {
                item(key = "redesign_summary") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RedesignSectionTitle("ملخص آخر 24 ساعة", "مؤشرات من قراءاتك المسجلة")
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            MetricTile(
                                label = "الوقت في النطاق",
                                value = if (stats24h.count >= 3 && stats24h.tirPercent != null) stats24h.tirPercent.toInt().toString() + "%" else "—",
                                subtext = if (stats24h.count < 3) "بيانات غير كافية" else stats24h.count.toString() + " قراءة",
                                accentColor = ext.inRange,
                                containerColor = ext.mintCard,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "متوسط القراءات",
                                value = stats24h.averageMgDl?.let { settings.unit.format(it) } ?: "—",
                                subtext = settings.unit.code,
                                accentColor = MaterialTheme.colorScheme.primary,
                                containerColor = ext.sageCard,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            MetricTile(
                                label = "ارتفاعات مسجلة",
                                value = if (stats24h.count > 0) highs24h.toString() else "—",
                                subtext = "فوق النطاق المستهدف",
                                accentColor = ext.apricotText,
                                containerColor = ext.apricotCard,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "انخفاضات مسجلة",
                                value = if (stats24h.count > 0) lows24h.toString() else "—",
                                subtext = "تحت الحد المحدد",
                                accentColor = ext.low,
                                containerColor = ext.dangerContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (HomeCardId.MINI_CHART.name !in settings.hiddenHomeCards) {
            item(key = "redesign_chart") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.65f)),
                ) {
                    Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RedesignSectionTitle("منحنى الجلوكوز", "اختر الفترة لعرض القراءات المتوفرة")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(ChartWindow.H6, ChartWindow.H24, ChartWindow.D7).forEach { window ->
                                FilterChip(
                                    selected = chartWindow == window,
                                    onClick = { chartWindow = window },
                                    label = { Text(window.labelAr, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        SukkariGlucoseChart(
                            readings = sensorReadings,
                            meals = meals,
                            medLogs = medLogs,
                            activities = activities,
                            userNotes = userNotes,
                            sleepLogs = sleepLogs,
                            window = chartWindow,
                            settings = settings,
                            heightDp = 205,
                        )
                    }
                }
            }

            }

            if (HomeCardId.TODAY_LOGS.name !in settings.hiddenHomeCards) {
            item(key = "redesign_day_overview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RedesignSectionTitle("يومك باختصار", "سجلات اليوم من جهازك")
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SimpleCountCard(
                            label = "قراءات السكر",
                            value = readings24h.size.toString(),
                            detail = "آخر 24 ساعة",
                            icon = Icons.Rounded.WaterDrop,
                            color = ext.brandGreen,
                            modifier = Modifier.weight(1f),
                        )
                        SimpleCountCard(
                            label = "الوجبات",
                            value = todayMeals.size.toString(),
                            detail = "اليوم",
                            icon = Icons.Outlined.Restaurant,
                            color = ext.apricotText,
                            modifier = Modifier.weight(1f),
                        )
                        SimpleCountCard(
                            label = "جرعات مسجلة",
                            value = takenToday.toString(),
                            detail = "من " + activeMeds.size + " أدوية نشطة",
                            icon = Icons.Outlined.Medication,
                            color = ext.brandGreen,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            }

            if (HomeCardId.ALERTS_APPOINTMENT.name !in settings.hiddenHomeCards && unreadAlerts.isNotEmpty()) {
                item(key = "redesign_alerts") {
                    val latestAlert = unreadAlerts.maxByOrNull { it.timestampMillis }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenSubScreen(SubScreen.ALERTS) },
                        color = ext.apricotCard,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, ext.apricotAccent.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape).background(ext.apricotAccent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Notifications, null, tint = ext.apricotText)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "لديك " + unreadAlerts.size + " تنبيه غير مقروء",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    latestAlert?.title ?: "راجع مركز التنبيهات",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("عرض", color = ext.apricotText, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (nextAppointment != null || latestNote != null || activeSensor != null) {
                item(key = "redesign_personal_items") {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        RedesignSectionTitle("متابعتك", "تفاصيل تساعدك على التنظيم")
                        if (HomeCardId.ALERTS_APPOINTMENT.name !in settings.hiddenHomeCards) {
                        nextAppointment?.let { appointment ->
                            InfoRowCard(
                                title = "موعدك القادم",
                                value = appointment.title,
                                detail = DateTimeHelper.formatDisplayDate(
                                    appointment.dateTimeMillis,
                                    settings.dateDisplayMode,
                                    settings.travelTimeZoneId,
                                ),
                                icon = Icons.Outlined.CalendarMonth,
                                onClick = { onOpenSubScreen(SubScreen.APPOINTMENTS) },
                            )
                        }
                        }
                        if (latestNote != null) {
                            InfoRowCard(
                                title = "آخر ملاحظة",
                                value = latestNote.linkedLabel.ifBlank { "ملاحظة شخصية" },
                                detail = latestNote.text.take(72),
                                icon = Icons.Outlined.EditNote,
                                onClick = onAddNote,
                            )
                        }
                        if (activeSensor != null) {
                            InfoRowCard(
                                title = "الأجهزة",
                                value = "لديك حساس مسجل",
                                detail = "افتح مركز الأجهزة لمراجعة حالة الاتصال ومصدر البيانات",
                                icon = Icons.Outlined.Sensors,
                                onClick = { onOpenSubScreen(SubScreen.DEVICES) },
                            )
                        }
                    }
                }
            }

            item(key = "redesign_more_hub") {
                Surface(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenMoreHub)
                        .testTag("home_more_hub_card"),
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.70f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(ext.sageCard),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.GridView, null, tint = ext.brandGreen)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("بقية الخدمات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("الإعدادات والخصوصية، المواعيد، التحاليل، المساعدة والنسخ الاحتياطي",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("فتح", color = ext.brandGreen, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item(key = "redesign_assistant") {
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .clickable { onOpenAssistantTab(0) },
                    color = ext.heroStart,
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(ext.heroText.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = ext.heroText)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("مساعد سُكّري", color = ext.heroText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("اسأل عن السجلات والمعلومات الصحية", color = ext.heroSubText, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("فتح", color = ext.heroText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("تخصيص الرئيسية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HomeCardId.entries.forEach { card ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggleHomeCard(card.name) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = card.name !in settings.hiddenHomeCards,
                                onCheckedChange = { onToggleHomeCard(card.name) },
                            )
                            Text(card.labelAr, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomizeDialog = false }) { Text("تم") }
            },
        )
    }

    pendingVoiceCommand?.let { cmd ->
        AlertDialog(
            onDismissRequest = { pendingVoiceCommand = null },
            title = { Text("تأكيد الأمر الصوتي") },
            text = {
                when (cmd) {
                    is ParsedVoiceCommand.AddReading -> Text(
                        "هل تريد تسجيل قراءة بقيمة " + cmd.value.toInt() + " " + settings.unit.code + " (" + cmd.period.labelAr + ")؟"
                    )
                    is ParsedVoiceCommand.AddMeal -> Text(
                        "هل تريد إضافة وجبة «" + cmd.name + "» (" + cmd.mealType.labelAr + ")؟"
                    )
                    is ParsedVoiceCommand.AskAssistant -> Text(
                        "هل تريد إرسال سؤالك إلى مساعد سُكّري؟\n\n«" + cmd.query + "»"
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (cmd) {
                        is ParsedVoiceCommand.AddReading -> onQuickVoiceReading(cmd.value, cmd.period)
                        is ParsedVoiceCommand.AddMeal -> onQuickVoiceMeal(cmd.name, cmd.mealType)
                        is ParsedVoiceCommand.AskAssistant -> onVoiceQuery(cmd.query)
                    }
                    pendingVoiceCommand = null
                }) { Text("تأكيد وتنفيذ") }
            },
            dismissButton = {
                TextButton(onClick = { pendingVoiceCommand = null }) { Text("إلغاء") }
            },
        )
    }

    voiceUnavailableMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { voiceUnavailableMessage = null },
            title = { Text("الإدخال الصوتي") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { voiceUnavailableMessage = null }) { Text("حسنًا") }
            },
        )
    }
}

@Composable
private fun SukkariRedesignMark() {
    val ext = SukkariTheme.extended
    Box(
        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = ext.heroText, modifier = Modifier.size(27.dp))
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    description: String,
    badgeCount: Int = 0,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val ext = SukkariTheme.extended
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.65f)),
    ) {
        Box {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(43.dp).then(
                    if (testTag != null) Modifier.testTag(testTag) else Modifier
                ),
            ) {
                Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurface)
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                        .size(8.dp).clip(CircleShape).background(ext.low),
                )
            }
        }
    }
}

@Composable
private fun RedesignSectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RedesignActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ext = SukkariTheme.extended
    Surface(
        modifier = modifier.heightIn(min = 104.dp).clip(RoundedCornerShape(19.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.62f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SimpleCountCard(
    label: String,
    value: String,
    detail: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.62f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(detail, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun InfoRowCard(
    title: String,
    value: String,
    detail: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val ext = SukkariTheme.extended
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.62f)),
    ) {
        Row(
            modifier = Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(ext.sageCard),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = ext.brandGreen)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
