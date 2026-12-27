package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Sick
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.ReadingAuditEntity
import com.example.data.db.SensorDeviceEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.ActivityType
import com.example.data.model.ChartWindow
import com.example.data.model.DateDisplayMode
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.model.TrendDirection
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.sensor.SensorConnectionState
import com.example.ui.components.AddOrEditReadingDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LibreStyleGlucoseCard
import com.example.ui.components.MetricTile
import com.example.ui.components.PeriodAveragesChart
import com.example.ui.components.RangeDistributionBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.SukkariGlucoseChart
import com.example.ui.components.glucoseColorFor
import com.example.ui.components.glucoseStatusLabel
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun MonitorScreen(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    chartWindow: ChartWindow,
    onSelectChartWindow: (ChartWindow) -> Unit,
    selectedDateMillis: Long,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    auditLogs: List<ReadingAuditEntity>,
    meals: List<MealEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    symptoms: List<SymptomLogEntity>,
    alerts: List<AlertRecordEntity>,
    userNotes: List<NoteEntity>,
    sleepLogs: List<SleepLogEntity>,
    activeSensor: SensorDeviceEntity?,
    sensorState: SensorConnectionState,
    onOpenDevices: () -> Unit,
    onOpenConnectLibre3: () -> Unit = onOpenDevices,
    onOpenGlucoseSchedule: () -> Unit = {},
    onOpenAlerts: () -> Unit,
    onOpenSafety: () -> Unit,
    onQuickAddReading: () -> Unit,
    onAddReading: (Double, GlucoseSource, ReadingPeriod, Long, String) -> Unit,
    onUpdateReading: (GlucoseReadingEntity, Double, ReadingPeriod, String) -> Unit,
    onDeleteReading: (GlucoseReadingEntity) -> Unit,
    focusTimestampMillis: Long? = null,
    onClearFocusTimestamp: () -> Unit = {},
) {
    var tableViewMode by remember { mutableIntStateOf(0) } // 0 = جدول 7 قياسات (الذكي), 1 = جدول كامل (8 أعمدة), 2 = تفاصيل اليوم

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("حساس Libre 3", "جدول القياسات", "الخط الزمني").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    text = { Text(title, maxLines = 1, fontWeight = if (selectedSubTab == idx) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("monitor_tab_$idx"),
                )
            }
        }
        when (selectedSubTab) {
            0 -> MonitorChartTab(
                chartWindow, onSelectChartWindow, settings, readings, meals, medLogs, activities, symptoms,
                userNotes, sleepLogs, alerts, activeSensor, sensorState, onOpenConnectLibre3, onOpenAlerts, onOpenSafety, onQuickAddReading,
                onOpenFullTable = { onSelectSubTab(1) },
                focusTimestampMillis = focusTimestampMillis,
                onClearFocusTimestamp = onClearFocusTimestamp,
            )
            1 -> Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = tableViewMode == 0,
                            onClick = { tableViewMode = 0 },
                            leadingIcon = { Icon(Icons.Rounded.Today, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("جدول اليوم (7)") },
                            modifier = Modifier.testTag("toggle_smart_schedule_mode"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = tableViewMode == 1,
                            onClick = { tableViewMode = 1 },
                            leadingIcon = { Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("الجدول الكامل (8)") },
                            modifier = Modifier.testTag("toggle_full_table_mode"),
                        )
                    }
                    item {
                        FilterChip(
                            selected = tableViewMode == 2,
                            onClick = { tableViewMode = 2 },
                            label = { Text("تفاصيل اليوم") },
                            modifier = Modifier.testTag("toggle_daily_detail_mode"),
                        )
                    }
                }
                when (tableViewMode) {
                    0 -> Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("جدول قياسات السكر التفاعلي (7 قياسات يومية)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "يعرض التقويم اليومي، بطاقة آخر قراءة، زر التسجيل الذكي، نسبة الإنجاز، التنبيهات، والمقارنة الأسبوعية.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Button(
                                    onClick = onOpenGlucoseSchedule,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_full_schedule_screen_btn"),
                                ) {
                                    Text("فتح جدول قياسات السكر الكامل", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        FullGlucoseTableSection(
                            settings = settings,
                            readings = readings,
                            onQuickAddReading = onQuickAddReading,
                            onAddReading = onAddReading,
                            onUpdateReading = onUpdateReading,
                            onDeleteReading = onDeleteReading,
                        )
                    }
                    1 -> FullGlucoseTableSection(
                        settings = settings,
                        readings = readings,
                        onQuickAddReading = onQuickAddReading,
                        onAddReading = onAddReading,
                        onUpdateReading = onUpdateReading,
                        onDeleteReading = onDeleteReading,
                    )
                    else -> DailyManualLogTab(
                        selectedDateMillis, onShiftDate, onResetToday, settings, readings, auditLogs,
                        onAddReading, onUpdateReading, onDeleteReading
                    )
                }
            }
            else -> UnifiedTimelineTab(
                settings, readings, meals, medLogs, activities, symptoms, alerts, userNotes, sleepLogs
            )
        }
    }
}

@Composable
private fun MonitorChartTab(
    chartWindow: ChartWindow,
    onSelectChartWindow: (ChartWindow) -> Unit,
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    symptoms: List<SymptomLogEntity>,
    userNotes: List<NoteEntity>,
    sleepLogs: List<SleepLogEntity>,
    alerts: List<AlertRecordEntity>,
    activeSensor: SensorDeviceEntity?,
    sensorState: SensorConnectionState,
    onOpenDevices: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenSafety: () -> Unit,
    onQuickAddReading: () -> Unit,
    onOpenFullTable: () -> Unit,
    focusTimestampMillis: Long? = null,
    onClearFocusTimestamp: () -> Unit = {},
) {
    val ext = SukkariTheme.extended
    val sensorReadings = remember(readings) {
        readings.filter {
            !it.isDeleted && it.source == GlucoseSource.SENSOR_DIRECT.name
        }.sortedBy { it.measuredAtMillis }
    }
    val windowReadings = remember(sensorReadings, chartWindow) {
        val cutoff = System.currentTimeMillis() - chartWindow.millis
        sensorReadings.filter { it.measuredAtMillis in cutoff..System.currentTimeMillis() }
    }
    val stats = remember(windowReadings, settings) {
        GlucoseAnalyticsEngine.computeStats(windowReadings, settings)
    }
    val latest = remember(sensorReadings) { sensorReadings.lastOrNull() }
    val latestIsStale = latest?.let {
        DateTimeHelper.relativeFreshness(it.measuredAtMillis).second
    } ?: true
    val unreadAlerts = remember(alerts) { alerts.count { !it.isRead } }
    var showMarkers by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // CGM Sensor Monitoring Status Card (FreeStyle Libre 3–inspired)
        item(key = "cgm_status_card") {
            LibreStyleGlucoseCard(
                latest = latest,
                allReadings = sensorReadings,
                settings = settings,
                footerContent = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${activeSensor?.name ?: "FreeStyle Libre 3"} • ${sensorState.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        Text(
                            "المصدر: قراءات حساس Libre 3 المسجلة داخل التطبيق",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                        Button(
                            onClick = onOpenDevices,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("cgm_manage_sensor_button"),
                        ) {
                            Icon(Icons.Rounded.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("إدارة اتصال حساس Libre 3", fontWeight = FontWeight.Bold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onOpenFullTable, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Icon(Icons.Rounded.TableChart, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("جدول القياسات")
                            }
                            OutlinedButton(onClick = onOpenAlerts, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                Text(if (unreadAlerts > 0) "التنبيهات ($unreadAlerts)" else "التنبيهات")
                            }
                        }
                        TextButton(
                            onClick = onQuickAddReading,
                            modifier = Modifier.align(Alignment.CenterHorizontally).testTag("cgm_manual_entry_secondary"),
                        ) {
                            Text("إضافة قراءة يدوية بشكل اختياري")
                        }
                    }
                },
            )
        }

        // Inline High / Low Alert Banner when latest reading is out of range
        if (latest != null && !latestIsStale && (latest.valueMgDl < settings.targetLowMgDl || latest.valueMgDl > settings.targetHighMgDl)) {
            val isLow = latest.valueMgDl < settings.targetLowMgDl
            val alertColor = if (isLow) ext.low else ext.high
            item(key = "inline_glucose_alert") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = alertColor.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = alertColor)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيه: آخر قراءة ${glucoseStatusLabel(latest.valueMgDl, settings)} (${settings.unit.format(latest.valueMgDl)} ${settings.unit.labelAr})",
                                style = MaterialTheme.typography.titleSmall,
                                color = alertColor,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isLow) "اتبع خطة الطبيب للتعامل مع انخفاض السكر فوراً." else "تحقق من الأعراض والتزم بخطة الطبيب للارتفاع.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Button(
                            onClick = onOpenSafety,
                            colors = ButtonDefaults.buttonColors(containerColor = alertColor),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) { Text("سلامتي") }
                    }
                }
            }
        }

        item(key = "window_chips") {
            val orderedWindows = listOf(
                ChartWindow.H24, ChartWindow.H12, ChartWindow.H6, ChartWindow.H3,
                ChartWindow.D7, ChartWindow.D14, ChartWindow.D30, ChartWindow.D90,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(orderedWindows, key = { it.name }) { w ->
                    FilterChip(
                        selected = chartWindow == w,
                        onClick = { onSelectChartWindow(w) },
                        label = { Text(w.labelAr, fontWeight = if (w == ChartWindow.H24) FontWeight.Bold else FontWeight.Medium) },
                    )
                }
            }
        }
        item(key = "main_glucose_chart") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("منحنى الجلوكوز (${chartWindow.labelAr})", style = MaterialTheme.typography.titleMedium)
                        FilterChip(
                            selected = showMarkers,
                            onClick = { showMarkers = !showMarkers },
                            label = { Text("الأحداث") },
                        )
                    }
                    if (focusTimestampMillis != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("chart_focus_banner"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "عرض يوم: ${DateTimeHelper.formatFullDateNumeric(focusTimestampMillis, settings.travelTimeZoneId)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(onClick = onClearFocusTimestamp) { Text("العودة للآن") }
                            }
                        }
                    }
                    SukkariGlucoseChart(
                        readings = sensorReadings,
                        meals = meals,
                        medLogs = medLogs,
                        activities = activities,
                        symptoms = symptoms,
                        userNotes = userNotes,
                        sleepLogs = sleepLogs,
                        window = chartWindow,
                        settings = settings,
                        showEventMarkers = showMarkers,
                        heightDp = 248,
                        focusTimestampMillis = focusTimestampMillis,
                    )
                    if (showMarkers) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            item { LegendDot(Color(0xFFD98200), "وجبة") }
                            item { LegendDot(Color(0xFF153F35), "دواء") }
                            item { LegendDot(Color(0xFF22A06B), "نشاط") }
                            item { LegendDot(Color(0xFF3B82A6), "نوم") }
                            item { LegendDot(Color(0xFFE5484D), "عرض") }
                            item { LegendDot(Color(0xFF6B5B95), "ملاحظة") }
                            item { LegendDot(ext.stale, "فجوة بيانات") }
                        }
                    }
                    Text(
                        text = "يعرض المنحنى قراءات Libre 3 الواردة من مصدر الحساس فقط. قد تظهر فجوات عند توقف وصول البيانات؛ لا تُستكمل الفجوات بقراءات يدوية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (sensorReadings.isNotEmpty() && stats.tirPercent != null && stats.abovePercent != null && stats.belowPercent != null) {
            item(key = "range_distribution") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("توزيع قراءات Libre 3 داخل النطاق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        RangeDistributionBar(stats.tirPercent, stats.abovePercent, stats.belowPercent)
                    }
                }
            }
        }
        item(key = "period_averages_chart") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("متوسطات قراءات الحساس حسب الوقت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    PeriodAveragesChart(readings = windowReadings, settings = settings)
                }
            }
        }
        item(key = "metrics_row_1") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("متوسط الحساس", stats.averageMgDl?.let { settings.unit.format(it) } ?: "—", settings.unit.labelAr, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MetricTile("الوقت داخل النطاق", stats.tirPercent?.let { "${it.toInt()}%" } ?: "—", "${stats.count} قراءة حساس", ext.inRange, Modifier.weight(1f))
            }
        }
        item(key = "metrics_row_2") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("أعلى النطاق", stats.abovePercent?.let { "${it.toInt()}%" } ?: "—", "> ${settings.unit.format(settings.targetHighMgDl)}", ext.high, Modifier.weight(1f))
                MetricTile("أقل النطاق", stats.belowPercent?.let { "${it.toInt()}%" } ?: "—", "< ${settings.unit.format(settings.targetLowMgDl)}", ext.low, Modifier.weight(1f))
                MetricTile("فجوات البيانات", "${stats.gapCount}", "بين قراءات الحساس", ext.stale, Modifier.weight(1f))
            }
        }
        item(key = "sufficiency_note") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stats.dataSufficiencyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DailyManualLogTab(
    selectedDateMillis: Long,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    auditLogs: List<ReadingAuditEntity>,
    onAddReading: (Double, GlucoseSource, ReadingPeriod, Long, String) -> Unit,
    onUpdateReading: (GlucoseReadingEntity, Double, ReadingPeriod, String) -> Unit,
    onDeleteReading: (GlucoseReadingEntity) -> Unit,
) {
    var dateMode by remember { mutableStateOf(settings.dateDisplayMode) }
    var dialogPeriod by remember { mutableStateOf<ReadingPeriod?>(null) }
    var editingReading by remember { mutableStateOf<GlucoseReadingEntity?>(null) }
    var deletingReading by remember { mutableStateOf<GlucoseReadingEntity?>(null) }
    var showAudit by remember { mutableStateOf(false) }

    val dayStart = DateTimeHelper.startOfDayMillis(selectedDateMillis, settings.travelTimeZoneId)
    val dayEnd = DateTimeHelper.endOfDayMillis(selectedDateMillis, settings.travelTimeZoneId)
    val dayReadings = remember(readings, dayStart, dayEnd) {
        readings.filter { it.measuredAtMillis in dayStart..dayEnd }.sortedBy { it.measuredAtMillis }
    }
    val isToday = DateTimeHelper.isSameDay(selectedDateMillis, System.currentTimeMillis(), settings.travelTimeZoneId)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Date Navigation Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SukkariTheme.extended.cardBorder),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = { onShiftDate(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "اليوم التالي")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = DateTimeHelper.formatDisplayDate(selectedDateMillis, dateMode, settings.travelTimeZoneId),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "توقيت السعودية (${settings.travelTimeZoneId}) • ${dayReadings.size} قراءات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onShiftDate(-1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "اليوم السابق")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        if (!isToday) {
                            FilterChip(
                                selected = false,
                                onClick = onResetToday,
                                label = { Text("العودة لليوم") },
                                leadingIcon = { Icon(Icons.Rounded.Today, null, modifier = Modifier.size(16.dp)) },
                            )
                        }
                        FilterChip(
                            selected = dateMode == DateDisplayMode.HIJRI,
                            onClick = {
                                dateMode = when (dateMode) {
                                    DateDisplayMode.BOTH -> DateDisplayMode.HIJRI
                                    DateDisplayMode.HIJRI -> DateDisplayMode.GREGORIAN
                                    DateDisplayMode.GREGORIAN -> DateDisplayMode.BOTH
                                }
                            },
                            label = { Text(dateMode.labelAr) },
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showAudit = true },
                            label = { Text("سجل التعديلات") },
                            leadingIcon = { Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp)) },
                        )
                    }
                }
            }
        }

        // 10 Period Groups (Fasting / Post-meal / Random highlighted first)
        items(ReadingPeriod.entries, key = { it.name }) { period ->
            val itemsInPeriod = dayReadings.filter { it.period == period.name }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SukkariTheme.extended.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(period.labelAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = { dialogPeriod = period },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة")
                        }
                    }
                    if (itemsInPeriod.isEmpty()) {
                        Text(
                            "لا توجد قراءة مسجلة في هذه الفترة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        itemsInPeriod.forEach { r ->
                            val srcLabel = runCatching { GlucoseSource.valueOf(r.source).labelAr }.getOrDefault(r.source)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${settings.unit.format(r.valueMgDl)} ${settings.unit.labelAr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glucoseColorFor(r.valueMgDl, settings),
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "${DateTimeHelper.formatTime(r.measuredAtMillis, settings.travelTimeZoneId)} • $srcLabel" +
                                            if (r.notes.isNotBlank()) " • ${r.notes}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { editingReading = r }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deletingReading = r }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    dialogPeriod?.let { p ->
        AddOrEditReadingDialog(
            settings = settings,
            initialPeriod = p,
            onDismiss = { dialogPeriod = null },
            onSave = { value, src, period, notes ->
                val saveTime = if (isToday) System.currentTimeMillis() else selectedDateMillis
                onAddReading(value, src, period, saveTime, notes)
                dialogPeriod = null
            },
        )
    }
    editingReading?.let { existing ->
        AddOrEditReadingDialog(
            settings = settings,
            existing = existing,
            onDismiss = { editingReading = null },
            onSave = { value, _, period, notes ->
                onUpdateReading(existing, value, period, notes)
                editingReading = null
            },
        )
    }
    deletingReading?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingReading = null },
            title = { Text("تأكيد حذف القراءة") },
            text = { Text("هل تريد حذف قراءة ${settings.unit.format(target.valueMgDl)} ${settings.unit.labelAr}؟ سيُحفظ سجل الحذف في سجل التعديلات.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteReading(target)
                    deletingReading = null
                }) { Text("نعم، احذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingReading = null }) { Text("إلغاء") }
            },
        )
    }
    if (showAudit) {
        AlertDialog(
            onDismissRequest = { showAudit = false },
            title = { Text("سجل تعديلات القراءات") },
            text = {
                if (auditLogs.isEmpty()) {
                    Text("لا توجد تعديلات مسجلة بعد.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(auditLogs) { log ->
                            Column {
                                Text(
                                    text = when (log.action) {
                                        "CREATED" -> "إضافة قراءة"
                                        "UPDATED" -> "تعديل قراءة"
                                        else -> "حذف قراءة"
                                    } + " • ${DateTimeHelper.formatShortDateTime(log.timestampMillis, settings.travelTimeZoneId)}",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Text(log.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudit = false }) { Text("إغلاق") } },
        )
    }
}

private data class TimelineItem(
    val timestamp: Long,
    val type: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
)

@Composable
private fun UnifiedTimelineTab(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    symptoms: List<SymptomLogEntity>,
    alerts: List<AlertRecordEntity>,
    userNotes: List<NoteEntity>,
    sleepLogs: List<SleepLogEntity>,
) {
    val ext = SukkariTheme.extended
    val primary = MaterialTheme.colorScheme.primary
    var search by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("الكل") }

    val allEvents = remember(readings, meals, medLogs, activities, symptoms, alerts, userNotes, sleepLogs, settings, primary, ext) {
        buildList {
            readings.forEach { r ->
                val p = runCatching { ReadingPeriod.valueOf(r.period).labelAr }.getOrDefault("")
                val s = runCatching { GlucoseSource.valueOf(r.source).labelAr }.getOrDefault(r.source)
                add(
                    TimelineItem(
                        r.measuredAtMillis, "القراءات",
                        "قراءة سكر: ${settings.unit.format(r.valueMgDl)} ${settings.unit.labelAr}",
                        "$p • $s" + if (r.notes.isNotBlank()) " • ${r.notes}" else "",
                        Icons.Rounded.WaterDrop, primary,
                    )
                )
            }
            meals.forEach { m ->
                add(
                    TimelineItem(
                        m.timestampMillis, "الوجبات",
                        "وجبة: ${m.name}",
                        "${m.carbsGrams.toInt()} جم كارب • ${m.calories.toInt()} سعرة",
                        Icons.Rounded.Restaurant, ext.gold,
                    )
                )
            }
            medLogs.forEach { ml ->
                val label = when (ml.action) { "TAKEN" -> "تم تناوله"; "MISSED" -> "تم نسيانه"; else -> "مؤجل" }
                add(
                    TimelineItem(
                        ml.timestampMillis, "الأدوية",
                        "دواء: ${ml.medicationName}",
                        label, Icons.Rounded.MedicalServices, ext.inRange,
                    )
                )
            }
            activities.forEach { a ->
                val actName = runCatching { ActivityType.valueOf(a.activityType).labelAr }.getOrDefault(a.activityType)
                add(
                    TimelineItem(
                        a.startTimeMillis, "النشاط",
                        "نشاط: $actName",
                        "${a.durationMinutes} دقيقة" + (a.preGlucoseMgDl?.let { " • قبل: ${settings.unit.format(it)}" } ?: ""),
                        Icons.Rounded.DirectionsWalk, ext.inRange,
                    )
                )
            }
            symptoms.forEach { s ->
                add(
                    TimelineItem(
                        s.timestampMillis, "الأعراض",
                        "عرض: ${s.symptomName}",
                        "الشدة ${s.severity}/5" + (s.nearestGlucoseMgDl?.let { " • سكر قريب: ${settings.unit.format(it)}" } ?: ""),
                        Icons.Rounded.Sick, ext.urgentHigh,
                    )
                )
            }
            alerts.forEach { al ->
                add(
                    TimelineItem(
                        al.timestampMillis, "التنبيهات",
                        al.title, al.message,
                        Icons.Rounded.NotificationsActive, ext.high,
                    )
                )
            }
            userNotes.forEach { n ->
                add(
                    TimelineItem(
                        n.timestampMillis, "الملاحظات",
                        "ملاحظة شخصية",
                        n.text + if (n.linkedLabel.isNotBlank()) " • ${n.linkedLabel}" else "",
                        Icons.Rounded.EditNote, Color(0xFF6366F1),
                    )
                )
            }
            sleepLogs.forEach { s ->
                add(
                    TimelineItem(
                        s.timestampMillis, "النوم",
                        "نوم: ${s.durationMinutes / 60}س ${s.durationMinutes % 60}د",
                        "جودة ${s.qualityRating}/5 • من ${s.bedTimeLabel} إلى ${s.wakeTimeLabel}" + if (s.notes.isNotBlank()) " • ${s.notes}" else "",
                        Icons.Rounded.Bedtime, Color(0xFF0EA5E9),
                    )
                )
            }
        }.sortedByDescending { it.timestamp }
    }

    val filtered = remember(allEvents, search, filterType) {
        allEvents.filter { ev ->
            (filterType == "الكل" || ev.type == filterType) &&
                (search.isBlank() || ev.title.contains(search, true) || ev.subtitle.contains(search, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في الخط الزمني الصحي...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("timeline_search_input"),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("الكل", "القراءات", "الوجبات", "الأدوية", "النشاط", "الأعراض", "الملاحظات", "النوم", "التنبيهات")) { f ->
                    FilterChip(
                        selected = filterType == f,
                        onClick = { filterType = f },
                        label = { Text(f) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.ShowChart,
                    title = "الخط الزمني فارغ حالياً",
                    description = "عند تسجيل القراءات والوجبات والأدوية والنشاط والأعراض، ستظهر مرتبة زمنياً هنا.",
                )
            }
        } else {
            items(filtered) { ev ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(ev.color.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(ev.icon, contentDescription = ev.type, tint = ev.color, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                DateTimeHelper.formatShortDateTime(ev.timestamp, settings.travelTimeZoneId),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
