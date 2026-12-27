package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.AppointmentEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.model.ChartWindow
import com.example.data.model.GlucoseSource
import com.example.data.model.HomeCardId
import com.example.data.model.SubScreen
import com.example.data.model.TrendDirection
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.sensor.SensorConnectionState
import com.example.ui.components.LibreStyleGlucoseCard
import com.example.ui.components.MetricTile
import com.example.ui.components.RangeDistributionBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SukkariGlucoseChart
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.outlined.Bedtime
import com.example.data.db.MedicationEntity
import com.example.data.db.SleepLogEntity
import com.example.data.model.MealType
import com.example.data.model.ReadingPeriod
import com.example.util.ParsedVoiceCommand
import com.example.util.VoiceCommandParser
import java.util.Calendar
import java.util.TimeZone

@Composable
fun HomeScreen(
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
    onOpenSubScreen: (SubScreen) -> Unit,
    onToggleHomeCard: (String) -> Unit,
) {
    val ext = SukkariTheme.extended
    val latest = remember(readings) { readings.maxByOrNull { it.measuredAtMillis } }
    val nowMillis = remember(readings.size) { System.currentTimeMillis() }
    val cutoff24h = nowMillis - 24L * 3600_000L
    val todayStart = DateTimeHelper.startOfDayMillis(nowMillis, settings.travelTimeZoneId)
    val last24hReadings = remember(readings, cutoff24h) { readings.filter { it.measuredAtMillis >= cutoff24h } }
    val todayMeals = remember(meals, todayStart) { meals.filter { it.timestampMillis >= todayStart } }
    val todayMedsTaken = remember(medLogs, todayStart) { medLogs.filter { it.timestampMillis >= todayStart && it.action == "TAKEN" } }
    val activeMedsCount = remember(medications) { medications.count { it.isActive } }
    val todayActivities = remember(activities, todayStart) { activities.filter { it.startTimeMillis >= todayStart } }
    val latestSleep = remember(sleepLogs) { sleepLogs.maxByOrNull { it.timestampMillis } }
    val stats24h = remember(last24hReadings, settings) { GlucoseAnalyticsEngine.computeStats(last24hReadings, settings) }
    val highs24h = remember(last24hReadings, settings) { last24hReadings.count { it.valueMgDl > settings.targetHighMgDl } }
    val lows24h = remember(last24hReadings, settings) { last24hReadings.count { it.valueMgDl < settings.lowThresholdMgDl } }
    val unreadAlerts = remember(alerts) { alerts.count { !it.isRead } }
    val latestNote = remember(userNotes) { userNotes.maxByOrNull { it.timestampMillis } }
    val nextAppointment = remember(appointments) {
        appointments.filter { !it.isCompleted && it.dateTimeMillis >= nowMillis - 3600_000L }
            .minByOrNull { it.dateTimeMillis }
    }
    var chartWindow by remember { mutableStateOf(ChartWindow.H24) }
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var pendingVoiceCommand by remember { mutableStateOf<ParsedVoiceCommand?>(null) }
    var voiceUnavailableMessage by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                pendingVoiceCommand = VoiceCommandParser.parse(spoken)
            }
        }
    }

    val greeting = remember(settings.travelTimeZoneId) {
        val hour = Calendar.getInstance(TimeZone.getTimeZone(settings.travelTimeZoneId)).get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "صباح الخير والعافية"
            in 12..16 -> "طاب يومك بالصحة"
            else -> "مساء الخير والراحة"
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Subtle organic top wash over warm ivory canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.TopCenter)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = ext.mintCard.copy(alpha = 0.72f),
                radius = w * 0.45f,
                center = Offset(w * 0.12f, h * 0.0f),
            )
            drawCircle(
                color = ext.apricotCard.copy(alpha = 0.55f),
                radius = w * 0.34f,
                center = Offset(w * 0.92f, h * 0.15f),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Branded Fresh Health Header: Logo + Greeting + Alerts + Customize
            item(key = "home_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        SukkariBrandMark()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "سُكّري",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = ext.mintCard,
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = greeting,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = DateTimeHelper.formatDisplayDate(
                                    System.currentTimeMillis(),
                                    settings.dateDisplayMode,
                                    settings.travelTimeZoneId,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (unreadAlerts > 0) ext.apricotCard else MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            shadowElevation = 1.dp,
                            border = BorderStroke(1.dp, if (unreadAlerts > 0) ext.apricotAccent.copy(alpha = 0.6f) else ext.cardBorder.copy(alpha = 0.6f)),
                        ) {
                            IconButton(
                                onClick = { onOpenSubScreen(SubScreen.ALERTS) },
                                modifier = Modifier.testTag("home_alerts_button"),
                            ) {
                                Box {
                                    Icon(
                                        imageVector = if (unreadAlerts > 0) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                                        contentDescription = "التنبيهات",
                                        tint = if (unreadAlerts > 0) ext.apricotText else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    if (unreadAlerts > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(ext.low)
                                                .align(Alignment.TopEnd)
                                        )
                                    }
                                }
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            shadowElevation = 1.dp,
                            border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.6f)),
                        ) {
                            IconButton(
                                onClick = { showCustomizeDialog = true },
                                modifier = Modifier.testTag("home_customize_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "تخصيص الرئيسية",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 2. FreeStyle Libre 3–Inspired Glucose Hero Card (Status centered on top, real trend arrow, color changes by glucose state)
            item(key = "home_glucose_hero") {
                LibreStyleGlucoseCard(
                    latest = latest,
                    allReadings = readings,
                    settings = settings,
                    onClick = { onOpenMonitorTab(0) },
                    modifier = Modifier.testTag("home_glucose_card"),
                )
            }

            // 3. Tactile Primary Action Strip (Add Reading + Voice Command + Quick Note)
            item(key = "home_primary_buttons") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onAddReading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.apricotAccent,
                            contentColor = ext.heroStart,
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1.32f)
                            .heightIn(min = 56.dp)
                            .testTag("hero_add_reading_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("تسجيل قراءة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Surface(
                        color = ext.mintCard,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.25f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .weight(0.95f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onAddNote)
                            .testTag("hero_add_note_button"),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Icon(Icons.Outlined.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ملاحظة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Surface(
                        color = ext.heroStart,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "مثال: سجل السكر 120 قبل الغداء")
                                }
                                runCatching { voiceLauncher.launch(intent) }.onFailure {
                                    voiceUnavailableMessage = "خدمة التعرف على الصوت غير متاحة على هذا الجهاز حالياً. يمكنك استخدام الإدخال اليدوي السريع."
                                }
                            }
                            .testTag("hero_voice_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "إدخال صوتي",
                                tint = ext.apricotAccent,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }

            // 3b. Compact Glucose Schedule Summary Card (links to جدول قياسات السكر + Connect Libre 3)
            item(key = "home_schedule_summary") {
                val enabledSlotsHome = remember(settings.enabledScheduleSlots) {
                    com.example.data.model.ScheduleSlot.entries.filter { it.name in settings.enabledScheduleSlots }
                }
                val todayReadingsHome = remember(readings, todayStart) {
                    readings.filter { it.measuredAtMillis >= todayStart }
                }
                val completedHome = remember(enabledSlotsHome, todayReadingsHome) {
                    enabledSlotsHome.count { s -> todayReadingsHome.any { it.period == s.period.name } }
                }
                val nextSlotHome = remember(enabledSlotsHome, todayReadingsHome) {
                    enabledSlotsHome.firstOrNull { s -> todayReadingsHome.none { it.period == s.period.name } }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = ext.mintCard.copy(alpha = 0.72f)),
                    border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenScheduleTab() }
                        .testTag("home_schedule_summary_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "جدول قياسات السكر اليوم: $completedHome من ${enabledSlotsHome.size}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (nextSlotHome != null) {
                                    "القياس القادم: ${nextSlotHome.labelAr} (${formatMinutesOfDay(settings.minutesForSlot(nextSlotHome), settings.use24HourFormat)})"
                                } else {
                                    "أحسنت! اكتملت جميع قياسات اليوم"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier
                                .clickable { onOpenSubScreen(SubScreen.CONNECT_LIBRE3) }
                                .testTag("home_connect_libre3_pill"),
                        ) {
                            Text(
                                text = "ربط Libre 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // 4. Interactive Daily Glucose Chart Card
            if (HomeCardId.MINI_CHART.name !in settings.hiddenHomeCards) {
                item(key = "home_daily_chart") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.75f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
                        shape = RoundedCornerShape(26.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "الرسم البياني التفاعلي",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = ext.sageCard,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onOpenMonitorTab(0) },
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                        Text(
                                            "التفاصيل",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(ChartWindow.H24, ChartWindow.H12, ChartWindow.H6, ChartWindow.H3)) { w ->
                                    FilterChip(
                                        selected = chartWindow == w,
                                        onClick = { chartWindow = w },
                                        shape = RoundedCornerShape(50),
                                        label = { Text(w.labelAr, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = ext.sandCard.copy(alpha = 0.6f),
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                    )
                                }
                            }
                            SukkariGlucoseChart(
                                readings = readings,
                                meals = meals,
                                medLogs = medLogs,
                                activities = activities,
                                userNotes = userNotes,
                                sleepLogs = sleepLogs,
                                window = chartWindow,
                                settings = settings,
                                heightDp = 225,
                            )
                        }
                    }
                }
            }

            // 5. Continuous Last 24 Hours Summary Bento (Avg, TIR when sufficient, Highs & Lows)
            if (HomeCardId.TIR_SUMMARY.name !in settings.hiddenHomeCards) {
                item(key = "home_today_summary") {
                    SectionHeader("ملخص آخر 24 ساعة", "التقارير") { onOpenAssistantTab(0) }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "الوقت في النطاق (TIR)",
                            value = if (stats24h.count >= 3 && stats24h.tirPercent != null) "${stats24h.tirPercent.toInt()}%" else "—",
                            subtext = if (stats24h.count < 3) "يلزم 3 قراءات على الأقل" else "${stats24h.count} قراءة آخر 24 س",
                            accentColor = ext.inRange,
                            containerColor = ext.mintCard,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "متوسط 24 ساعة",
                            value = stats24h.averageMgDl?.let { settings.unit.format(it) } ?: "—",
                            subtext = settings.unit.code,
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = ext.apricotCard.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "ارتفاعات",
                            value = if (stats24h.count > 0) "$highs24h" else "—",
                            subtext = "أعلى من الهدف",
                            accentColor = ext.apricotText,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "انخفاضات",
                            value = if (stats24h.count > 0) "$lows24h" else "—",
                            subtext = "< ${settings.unit.format(settings.lowThresholdMgDl)} ${settings.unit.code}",
                            accentColor = ext.low,
                            containerColor = if (lows24h > 0) ext.dangerContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (stats24h.count > 0 && stats24h.tirPercent != null && stats24h.abovePercent != null && stats24h.belowPercent != null) {
                        Spacer(Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(22.dp),
                        ) {
                            Box(modifier = Modifier.padding(16.dp)) {
                                RangeDistributionBar(
                                    inRangePct = stats24h.tirPercent,
                                    highPct = stats24h.abovePercent,
                                    lowPct = stats24h.belowPercent,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Quick Access Grid (Meals, Medications, Reports, AI Assistant, Daily Health)
            if (HomeCardId.QUICK_ACTIONS.name !in settings.hiddenHomeCards) {
                item(key = "home_shortcuts") {
                    SectionHeader("ملخص اليوم والوصول السريع")
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ShortcutTile(
                                label = "الوجبات اليومية",
                                meta = if (todayMeals.isEmpty()) "لم تُسجَّل وجبات" else "${todayMeals.size} وجبة • ${todayMeals.sumOf { it.carbsGrams.toInt() }} جم كارب",
                                icon = Icons.Outlined.Restaurant,
                                iconTint = ext.apricotText,
                                bgColor = ext.apricotCard,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenLogTab(0) },
                            )
                            ShortcutTile(
                                label = "تذكيرات الأدوية",
                                meta = if (activeMedsCount == 0) "${todayMedsTaken.size} جرعة مسجلة" else "${todayMedsTaken.size}/$activeMedsCount مسجلة اليوم",
                                icon = Icons.Outlined.Medication,
                                iconTint = ext.inRange,
                                bgColor = ext.mintCard,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenLogTab(1) },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ShortcutTile(
                                label = "التقارير",
                                meta = "تصدير PDF و CSV",
                                icon = Icons.Outlined.Assessment,
                                iconTint = MaterialTheme.colorScheme.primary,
                                bgColor = ext.sageCard,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenSubScreen(SubScreen.REPORTS) },
                            )
                            ShortcutTile(
                                label = "المساعد الذكي",
                                meta = "مكتبة MOH و SFDA",
                                icon = Icons.Outlined.AutoAwesome,
                                iconTint = ext.heroText,
                                bgColor = ext.heroStart,
                                contentColor = ext.heroText,
                                subContentColor = ext.heroSubText,
                                iconContainerColor = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenAssistantTab(1) },
                            )
                        }
                        // Compact Activity + Health strip
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLogTab(2) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(ext.mintCard),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.DirectionsWalk, contentDescription = "النشاط", tint = ext.inRange, modifier = Modifier.size(21.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("الحالة الصحية والنشاط اليومي", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${todayActivities.sumOf { it.durationMinutes }} د نشاط اليوم • " +
                                            (latestSleep?.let { "آخر نوم: ${DateTimeHelper.formatDurationMinutes(it.durationMinutes)}" } ?: "لم يُسجّل نوم بعد"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // 7. Sensor Status Card (Honest, distinct sage-mint card)
            item(key = "home_sensor_status") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ext.sageCard),
                    border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.22f)),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSubScreen(SubScreen.DEVICES) },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Sensors,
                                contentDescription = "حالة المستشعر",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = activeSensor?.name ?: "FreeStyle Libre 3 / 3 Plus",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${sensorState.labelAr} • بانتظار تكامل Abbott الرسمي المصرح به",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // 8. Health Notes, Alerts, Next Appointment & Safety Center
            if (HomeCardId.ALERTS_APPOINTMENT.name !in settings.hiddenHomeCards) {
                item(key = "home_notes_alerts") {
                    SectionHeader("الملاحظات والتنبيهات الصحية", "التنبيهات") { onOpenSubScreen(SubScreen.ALERTS) }
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (unreadAlerts > 0) {
                                Surface(
                                    color = ext.apricotCard,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenSubScreen(SubScreen.ALERTS) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.NotificationsActive, null, tint = ext.apricotText, modifier = Modifier.size(18.dp))
                                        Text(
                                            "لديك $unreadAlerts تنبيه صحي غير مقروء — اضغط للمراجعة",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.apricotText,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            if (latestNote != null) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ext.mintCard),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Outlined.EditNote, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("آخر ملاحظة محفوظة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(latestNote.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, fontWeight = FontWeight.Medium)
                                    }
                                }
                            } else {
                                Text(
                                    "لا توجد ملاحظات صحية مسجلة حالياً. يمكنك توثيق أي شعور أو سبب تغيّر السكر من زر «إضافة ملاحظة».",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 64.dp)
                                .clickable { onOpenSubScreen(SubScreen.APPOINTMENTS) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(ext.sandCard),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "الموعد القادم", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("الموعد القادم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = nextAppointment?.title ?: "لا توجد مواعيد",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ext.dangerContainer),
                            border = BorderStroke(1.dp, ext.low.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .heightIn(min = 64.dp)
                                .clickable { onOpenSubScreen(SubScreen.SAFETY) }
                                .testTag("hero_safety_button"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = "مركز سلامتي", tint = ext.low, modifier = Modifier.size(22.dp))
                                Column {
                                    Text("سلامتي", style = MaterialTheme.typography.labelLarge, color = ext.low, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("طوارئ 997", style = MaterialTheme.typography.labelSmall, color = ext.low.copy(alpha = 0.8f), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("تخصيص بطاقات الرئيسية") },
            text = {
                Column {
                    HomeCardId.entries.forEach { card ->
                        val visible = card.name !in settings.hiddenHomeCards
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onToggleHomeCard(card.name) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = visible,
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
                        "تم فهم النص: «${cmd.rawTranscript}»\n\nهل تريد تسجيل قراءة سكر بقيمة ${cmd.value.toInt()} ${settings.unit.code} (${cmd.period.labelAr})؟"
                    )
                    is ParsedVoiceCommand.AddMeal -> Text(
                        "تم فهم النص: «${cmd.rawTranscript}»\n\nهل تريد إضافة وجبة «${cmd.name}» (${cmd.mealType.labelAr})؟"
                    )
                    is ParsedVoiceCommand.AskAssistant -> Text(
                        "هل تريد إرسال سؤالك إلى مساعد سُكّري الطبي؟\n\n«${cmd.query}»"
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

    voiceUnavailableMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { voiceUnavailableMessage = null },
            title = { Text("الإدخال الصوتي") },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { voiceUnavailableMessage = null }) { Text("حسناً") }
            },
        )
    }
}

@Composable
private fun SukkariBrandMark() {
    val ext = SukkariTheme.extended
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.linearGradient(
                    listOf(ext.heroStart, ext.heroEnd)
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(24.dp)) {
            val w = size.width
            val h = size.height
            val drop = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                cubicTo(w * 0.86f, h * 0.44f, w * 0.88f, h * 0.90f, w * 0.5f, h * 0.90f)
                cubicTo(w * 0.12f, h * 0.90f, w * 0.14f, h * 0.44f, w * 0.5f, h * 0.08f)
                close()
            }
            drawPath(drop, ext.heroText, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            drawCircle(ext.apricotAccent, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.62f))
        }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    meta: String,
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    subContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconContainerColor: Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
    onClick: () -> Unit,
) {
    val ext = SukkariTheme.extended
    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clickable { onClick() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(21.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = contentColor, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(meta, style = MaterialTheme.typography.labelSmall, color = subContentColor, maxLines = 1)
            }
        }
    }
}
