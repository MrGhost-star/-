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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AssistantMessageEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.LabResultEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.SleepLogEntity
import com.example.data.model.ChartWindow
import com.example.data.prefs.UserSettings
import com.example.data.reference.ConnectivityTier
import com.example.data.reference.HealthArticle
import com.example.data.reference.HealthLibraryData
import com.example.data.reference.KnowledgeRepository
import com.example.data.reference.VerificationStatus
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.assistant.LocalHealthAssistant
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SukkariTheme
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.mutableStateMapOf

@Composable
fun AssistantScreen(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    sleepLogs: List<SleepLogEntity>,
    labs: List<LabResultEntity>,
    messages: List<AssistantMessageEntity>,
    onSendQuery: (String) -> Unit,
    onClearChat: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab.coerceIn(0, 2),
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("التقارير", "المساعد", "المكتبة").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    text = { Text(title, maxLines = 1, fontWeight = if (selectedSubTab == idx) FontWeight.Bold else FontWeight.Medium) },
                )
            }
        }
        when (selectedSubTab) {
            0 -> SmartAnalyticsTab(settings, readings, meals, medLogs, activities, sleepLogs, labs)
            1 -> LocalAssistantTab(messages, onSendQuery, onClearChat)
            else -> HealthLibraryTab()
        }
    }
}

@Composable
private fun LocalAssistantTab(
    messages: List<AssistantMessageEntity>,
    onSendQuery: (String) -> Unit,
    onClearChat: () -> Unit,
) {
    val ext = SukkariTheme.extended
    val uriHandler = LocalUriHandler.current
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = ext.mintCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ext.brandGreen.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    "مساعد محلي 100% دون إنترنت • موثّق بمكتبة MOH و SFDA • مفصول عن محرك السلامة.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "مسح المحادثة", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "أهلاً بك في مساعد سُكّري المحلي",
                        description = "اسألني بالعربية أو باللهجة السعودية عن قراءاتك، TIR وGMI، التعامل مع الهبوط أو الارتفاع، أو تجهيز أسئلة للطبيب.",
                    )
                }
            }
            items(messages) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.isUser) Alignment.Start else Alignment.End,
                ) {
                    Surface(
                        color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = if (msg.isUser) null else BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.widthIn(max = 320.dp),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                            if (!msg.isUser && msg.sourceTitle.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = msg.sourceUrl.isNotBlank()) {
                                                runCatching { uriHandler.openUri(msg.sourceUrl) }
                                            }
                                            .padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("المصدر: ${msg.sourceTitle}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            if (msg.sourceUpdated.isNotBlank()) {
                                                Text("آخر مراجعة: ${msg.sourceUpdated}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (msg.sourceUrl.isNotBlank()) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح المصدر", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick prompt chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LocalHealthAssistant.quickPrompts) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSendQuery(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("اكتب سؤالك...") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("assistant_input_field"),
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onSendQuery(input)
                        input = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                    .testTag("assistant_send_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

@Composable
private fun SmartAnalyticsTab(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    sleepLogs: List<SleepLogEntity>,
    labs: List<LabResultEntity>,
) {
    val ext = SukkariTheme.extended
    var window by remember { mutableStateOf(ChartWindow.D14) }
    val filtered = remember(readings, window) {
        val cutoff = System.currentTimeMillis() - window.millis
        readings.filter { it.measuredAtMillis >= cutoff }
    }
    val stats = remember(filtered, settings) { GlucoseAnalyticsEngine.computeStats(filtered, settings) }
    val comparisons = remember(readings, activities, settings) {
        GlucoseAnalyticsEngine.computeComparisons(readings, activities, settings.travelTimeZoneId)
    }
    val patterns = remember(filtered, meals, medLogs, settings) {
        GlucoseAnalyticsEngine.detectPatterns(filtered, meals, medLogs, settings)
    }
    val iqr = remember(filtered) { GlucoseAnalyticsEngine.computeIqr(filtered) }
    val lowEpisodes = remember(filtered, settings) { GlucoseAnalyticsEngine.detectLowEpisodes(filtered, settings) }
    val segments = remember(filtered, settings) { GlucoseAnalyticsEngine.computeDailySegments(filtered, settings) }
    val weekdays = remember(filtered, settings.travelTimeZoneId) {
        GlucoseAnalyticsEngine.computeWeekdayAverages(filtered, settings.travelTimeZoneId)
    }
    val sleepComp = remember(sleepLogs, readings, settings.travelTimeZoneId) {
        GlucoseAnalyticsEngine.computeSleepMorningComparison(sleepLogs, readings, settings.travelTimeZoneId)
    }
    val latestHbA1c = remember(labs) {
        labs.filter { it.testName.contains("HbA1c", ignoreCase = true) }
            .maxByOrNull { it.testDateMillis }
    }
    val distinctDays = remember(filtered, settings.travelTimeZoneId) {
        filtered.map { com.example.util.DateTimeHelper.startOfDayMillis(it.measuredAtMillis, settings.travelTimeZoneId) }.distinct().size
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(ChartWindow.D7, ChartWindow.D14, ChartWindow.D30, ChartWindow.D90)) { w ->
                    FilterChip(selected = window == w, onClick = { window = w }, label = { Text(w.labelAr) })
                }
            }
        }
        item {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                Text(stats.dataSufficiencyNote, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("المتوسط", stats.averageMgDl?.let { settings.unit.format(it) } ?: "—", settings.unit.labelAr, MaterialTheme.colorScheme.primary, Modifier.weight(1f), containerColor = ext.sageCard)
                MetricTile("TIR داخل النطاق", stats.tirPercent?.let { "${it.toInt()}%" } ?: "—", "الهدف العام ≥70%", ext.inRange, Modifier.weight(1f), containerColor = ext.mintCard)
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("أعلى النطاق", stats.abovePercent?.let { "${it.toInt()}%" } ?: "—", "TAR", ext.apricotText, Modifier.weight(1f), containerColor = ext.apricotCard.copy(alpha = 0.72f))
                MetricTile("أقل النطاق", stats.belowPercent?.let { "${it.toInt()}%" } ?: "—", "TBR", ext.low, Modifier.weight(1f), containerColor = ext.dangerContainer.copy(alpha = 0.75f))
                MetricTile("التباين CV", stats.cvPercent?.let { "${it.toInt()}%" } ?: "—", "≤36% مستقر", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    "مؤشر GMI",
                    stats.gmiPercent?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "—",
                    if (stats.gmiPercent == null) "يتطلب ≥14 يوماً" else "تقدير إحصائي فقط",
                    ext.apricotText,
                    Modifier.weight(1f),
                    containerColor = ext.sandCard.copy(alpha = 0.65f),
                )
                MetricTile(
                    "الأدنى / الأعلى",
                    if (stats.minMgDl != null && stats.maxMgDl != null) "${settings.unit.format(stats.minMgDl)}–${settings.unit.format(stats.maxMgDl)}" else "—",
                    "الانحراف: ${stats.stdDevMgDl?.let { settings.unit.format(it) } ?: "—"}",
                    MaterialTheme.colorScheme.primary,
                    Modifier.weight(1f),
                )
            }
        }
        // GMI vs HbA1c Lab Comparison
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مقارنة GMI مع آخر تحليل HbA1c مخبري", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("GMI التقديري: ${stats.gmiPercent?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "HbA1c المخبري: ${latestHbA1c?.let { "${it.resultValue}%" } ?: "غير مسجل"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        "ملاحظة: مؤشر GMI تقدير حسابي من متوسط القراءات ولا يغني عن فحص HbA1c المخبري.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // Estimated Time in/above/below range (Hours & Minutes) + IQR
        item {
            val totalDayMin = 24 * 60
            val inMin = stats.tirPercent?.let { (it / 100.0 * totalDayMin).toInt() }
            val highMin = stats.abovePercent?.let { (it / 100.0 * totalDayMin).toInt() }
            val lowMin = stats.belowPercent?.let { (it / 100.0 * totalDayMin).toInt() }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("تقدير الوقت اليومي والمدى الربيعي (IQR)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (inMin != null && highMin != null && lowMin != null) {
                        Text("داخل النطاق: ${inMin / 60}س ${inMin % 60}د • أعلى: ${highMin / 60}س ${highMin % 60}د • أقل: ${lowMin / 60}س ${lowMin % 60}د", style = MaterialTheme.typography.bodySmall)
                        Text("تقدير تقريبي مبني على نسب القراءات المسجلة ضمن فترة ${window.labelAr}.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text("تحتاج إلى قراءات كافية لحساب الساعات التقديرية.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (iqr != null) {
                        Text(
                            "الوسيط: ${settings.unit.format(iqr.medianMgDl)} • الربع الأول (Q1): ${settings.unit.format(iqr.q1MgDl)} • الربع الثالث (Q3): ${settings.unit.format(iqr.q3MgDl)} • IQR: ${settings.unit.format(iqr.iqrMgDl)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        // Sensor Usage & Data Quality
        item {
            val avgPerDay = if (distinctDays > 0) String.format(java.util.Locale.US, "%.1f", filtered.size.toDouble() / distinctDays) else "0"
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("جودة البيانات وتغطية الرصد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("الأيام المسجّلة: $distinctDays يوماً • متوسط القراءات يومياً: $avgPerDay • فجوات البيانات (>8 ساعات): ${stats.gapCount}", style = MaterialTheme.typography.bodySmall)
                    Text("لا تتوفر قراءات مستشعر Libre 3 المباشرة حالياً؛ التقرير مبني على السجلات الفعلية المحفوظة محلياً.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        // Low Glucose Episodes vs Isolated Lows
        item { SectionHeader("حالات الجلوكوز المنخفض (${lowEpisodes.size})") }
        if (lowEpisodes.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Text("لا توجد قراءات منخفضة ضمن فترة ${window.labelAr}.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }
        } else {
            items(lowEpisodes.take(6)) { ep ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.low.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        val kind = if (ep.isContinuousEpisode) "نوبة انخفاض متواصلة (${ep.readingCount} قراءات)" else "قراءة منخفضة منفردة"
                        Text("$kind • ${ep.timeOfDayLabel}", style = MaterialTheme.typography.titleSmall, color = ext.low, fontWeight = FontWeight.Bold)
                        Text(
                            "أدنى قيمة: ${settings.unit.format(ep.lowestMgDl)} ${settings.unit.labelAr}" +
                                if (ep.durationMinutes > 0) " • المدة المرصودة: ${ep.durationMinutes} دقيقة" else "",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(com.example.util.DateTimeHelper.formatShortDateTime(ep.startMillis, settings.travelTimeZoneId), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        // Daily Segments
        item { SectionHeader("الأنماط اليومية (صباح / ظهر / مساء / ليل)") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    segments.forEach { seg ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(seg.segmentLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (seg.averageMgDl != null) "متوسط ${settings.unit.format(seg.averageMgDl)} (${seg.count} قراءة • ↑${seg.highCount} ↓${seg.lowCount})"
                                else "لا توجد قراءات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        // Weekday Averages
        item { SectionHeader("مقارنة أيام الأسبوع") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    weekdays.forEach { w ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(w.dayLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Text(
                                if (w.averageMgDl != null) "${settings.unit.format(w.averageMgDl)} ${settings.unit.labelAr} (${w.count})" else "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (w.averageMgDl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        // Sleep vs Morning Fasting
        item { SectionHeader("النوم مقابل سكر الصائم الصباحي") }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "نوم ≥ 7 ساعات: ${sleepComp.goodSleepAvgMgDl?.let { "${settings.unit.format(it)} ${settings.unit.labelAr}" } ?: "—"} (${sleepComp.goodSleepDays} يوم)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "نوم < 7 ساعات: ${sleepComp.shortSleepAvgMgDl?.let { "${settings.unit.format(it)} ${settings.unit.labelAr}" } ?: "—"} (${sleepComp.shortSleepDays} يوم)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("ملاحظة: المقارنة ترصد التزامن فقط من سجلات النوم والصيام.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { SectionHeader("المقارنات الزمنية") }
        items(comparisons) { comp ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(comp.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "الحالي: ${comp.currentAvgMgDl?.let { settings.unit.format(it) } ?: "—"} (${comp.currentCount} قراءة)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "السابق: ${comp.previousAvgMgDl?.let { settings.unit.format(it) } ?: "—"} (${comp.previousCount} قراءة)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { SectionHeader("الأنماط المكتشفة") }
        items(patterns) { p ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(p.detail, style = MaterialTheme.typography.bodyMedium)
                    Text(p.sampleInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun HealthLibraryTab() {
    val ext = SukkariTheme.extended
    val uriHandler = LocalUriHandler.current
    var search by remember { mutableStateOf("") }
    var selectedRepo by remember { mutableStateOf<KnowledgeRepository?>(null) }
    var selectedCat by remember { mutableStateOf("الكل") }
    var openArticle by remember { mutableStateOf<HealthArticle?>(null) }
    var showDiagnosticTable by remember { mutableStateOf(false) }
    var showRoutineChecklist by remember { mutableStateOf(false) }
    val routineChecked = remember { mutableStateMapOf<String, Boolean>() }

    val filtered = remember(search, selectedRepo, selectedCat) {
        HealthLibraryData.articles.filter { a ->
            (selectedRepo == null || a.repository == selectedRepo) &&
                (selectedCat == "الكل" || a.category == selectedCat) &&
                (search.isBlank() ||
                    a.title.contains(search, true) ||
                    a.summary.contains(search, true) ||
                    a.recordId.contains(search, true) ||
                    a.questionAr.contains(search, true) ||
                    a.keywords.any { it.contains(search, true) })
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Reference date & transparency header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            "المكتبة الموثقة محليًا — تاريخ المرجعية: ${HealthLibraryData.REFERENCE_DATE_AR}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        "الجهتان المعتمدتان: وزارة الصحة السعودية (MOH) والهيئة العامة للغذاء والدواء (SFDA). تعمل المواد الأساسية دون إنترنت؛ ولا يفترض التطبيق توفر واجهة API عامة لتنزيل جميع بيانات SDI.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في مكتبة MOH / SFDA أو برقم السجل...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("library_search_field"),
            )
        }
        // Repository filter chips (MOH / SFDA / Verified QA)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedRepo == null,
                        onClick = { selectedRepo = null },
                        label = { Text("الكل (${HealthLibraryData.articles.size})") },
                        modifier = Modifier.testTag("repo_filter_all"),
                    )
                }
                items(KnowledgeRepository.entries) { repo ->
                    val count = HealthLibraryData.articles.count { it.repository == repo }
                    FilterChip(
                        selected = selectedRepo == repo,
                        onClick = { selectedRepo = if (selectedRepo == repo) null else repo },
                        label = { Text("${repo.labelAr} ($count)") },
                        modifier = Modifier.testTag("repo_filter_${repo.name.lowercase()}"),
                    )
                }
            }
        }
        // Topic category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(HealthLibraryData.categories) { cat ->
                    FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
                }
            }
        }

        // Articles list
        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = "لا توجد نتائج مطابقة",
                    description = "جرّب تغيير الفلتر أو البحث بكلمة مختلفة داخل مكتبة MOH وSFDA.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { article ->
                val statusColor = when (article.verificationStatus) {
                    VerificationStatus.VERIFIED -> ext.inRange
                    VerificationStatus.HISTORICAL -> ext.gold
                    VerificationStatus.NEEDS_REVIEW -> ext.high
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (article.verificationStatus == VerificationStatus.NEEDS_REVIEW) ext.gold.copy(alpha = 0.7f) else ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().clickable { openArticle = article },
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (article.verificationStatus == VerificationStatus.NEEDS_REVIEW) Icons.Rounded.WarningAmber else Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(article.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                LibraryBadge(article.recordId, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            item {
                                LibraryBadge(article.repository.shortLabel, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            item {
                                LibraryBadge(article.verificationStatus.labelAr, statusColor.copy(alpha = 0.16f), statusColor)
                            }
                            item {
                                val connColor = when (article.connectivityTier) {
                                    ConnectivityTier.OFFLINE_CORE -> ext.inRange
                                    ConnectivityTier.UPDATABLE -> MaterialTheme.colorScheme.primary
                                    ConnectivityTier.REQUIRES_CONNECTION -> ext.high
                                }
                                LibraryBadge(article.connectivityTier.labelAr, connColor.copy(alpha = 0.12f), connColor)
                            }
                        }
                        Text(
                            "${article.sourceName} • مصدر: ${article.sourceDate} • تحقق: ${article.lastVerified} • إ${article.version}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Diagnostic Thresholds Reference Card (clearly NOT daily targets)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth().clickable { showDiagnosticTable = !showDiagnosticTable },
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("جدول القيم التشخيصية المخبرية (MOH)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("للتشخيص المخبري فقط — وليست أهدافًا يومية أو مقارنة لوجبة منزلية", style = MaterialTheme.typography.labelSmall, color = ext.high)
                        }
                        TextButton(onClick = { showDiagnosticTable = !showDiagnosticTable }) {
                            Text(if (showDiagnosticTable) "إخفاء" else "عرض")
                        }
                    }
                    if (showDiagnosticTable) {
                        HealthLibraryData.diagnosticReferenceTable.forEach { row ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(row.testName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("طبيعي: ${row.normalValue}", style = MaterialTheme.typography.labelSmall, color = ext.inRange)
                                    Text("ما قبل السكري: ${row.prediabetesValue}", style = MaterialTheme.typography.labelSmall, color = ext.gold)
                                    Text("سكري: ${row.diabetesValue}", style = MaterialTheme.typography.labelSmall, color = ext.high)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editable Follow-up Routine Checklist (from MOH «تنبيهات سكري بلا مضاعفات»)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("روتين المتابعة الصحية (سكري بلا مضاعفات)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("قائمة إرشادية قابلة للتخصيص مع الطبيب وليست إلزامية بالوتيرة نفسها للجميع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { showRoutineChecklist = !showRoutineChecklist }) {
                            Text(if (showRoutineChecklist) "إخفاء" else "عرض")
                        }
                    }
                    if (showRoutineChecklist) {
                        HealthLibraryData.followUpRoutine.forEach { item ->
                            val key = "${item.frequencyLabel}_${item.itemTitle}"
                            val checked = routineChecked[key] == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { routineChecked[key] = !checked }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    if (checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                    contentDescription = if (checked) "مكتمل" else "غير مكتمل",
                                    tint = if (checked) ext.inRange else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${item.frequencyLabel}: ${item.itemTitle}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(item.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Transparent Pending / Unverified Sources Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, ext.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ext.gold, modifier = Modifier.size(18.dp))
                        Text("مواد قيد الجمع والمراجعة (غير معتمدة محليًا بعد)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "التزامًا بالأمانة المعرفية، لا يُدرَج المحتوى التالي كموثق حتى يُستخرج ويتحقق بالكامل:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HealthLibraryData.pendingSources.forEach { src ->
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(8.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("• ${src.title}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${src.authority} — ${src.reason}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    openArticle?.let { article ->
        AlertDialog(
            onDismissRequest = { openArticle = null },
            title = { Text(article.title, style = MaterialTheme.typography.titleLarge) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (article.questionAr.isNotBlank()) {
                        item {
                            Text("السؤال المرجعي: ${article.questionAr}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                    item { Text(article.body, style = MaterialTheme.typography.bodyMedium) }
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("المعرّف: ${article.recordId} • المستودع: ${article.repository.labelAr}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text("المصدر: ${article.sourceName}", style = MaterialTheme.typography.labelSmall)
                                Text("تاريخ المصدر: ${article.sourceDate} • آخر تحقق: ${article.lastVerified} • الإصدار: ${article.version}", style = MaterialTheme.typography.labelSmall)
                                Text("الحالة: ${article.verificationStatus.labelAr} • الاتصال: ${article.connectivityTier.labelAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { runCatching { uriHandler.openUri(article.sourceUrl) } }) {
                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("فتح المصدر")
                }
            },
            dismissButton = { TextButton(onClick = { openArticle = null }) { Text("إغلاق") } },
        )
    }
}

@Composable
private fun LibraryBadge(
    text: String,
    bgColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(color = bgColor, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}
