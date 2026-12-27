package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.GlucoseReadingEntity
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.ui.components.AddOrEditReadingDialog
import com.example.ui.components.DAILY_TABLE_SLOTS
import com.example.ui.components.QuickSlotReadingDialog
import com.example.ui.components.glucoseColorFor
import com.example.ui.components.glucoseStatusLabel
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import com.example.util.PdfReportGenerator
import java.util.Locale

private data class TableRangeOption(val label: String, val days: Int?)

private data class TableCellSelection(
    val dayStartMillis: Long,
    val slot: ReadingPeriod,
    val readings: List<GlucoseReadingEntity>,
)

/**
 * Full daily glucose tracking schedule with a live average column in RTL order:
 * التاريخ | 7 measurement slots | متوسط اليوم (populated slots only)
 */
@Composable
fun FullGlucoseTableSection(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    onQuickAddReading: () -> Unit,
    onAddReading: (Double, GlucoseSource, ReadingPeriod, Long, String) -> Unit,
    onUpdateReading: (GlucoseReadingEntity, Double, ReadingPeriod, String) -> Unit,
    onDeleteReading: (GlucoseReadingEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    val context = LocalContext.current
    val rangeOptions = remember {
        listOf(
            TableRangeOption("آخر 7 أيام", 7),
            TableRangeOption("آخر 14 يوماً", 14),
            TableRangeOption("آخر 30 يوماً", 30),
            TableRangeOption("الكل", null),
        )
    }
    var selectedRangeIndex by remember { mutableIntStateOf(0) }
    val selectedRange = rangeOptions[selectedRangeIndex]
    var searchQuery by remember { mutableStateOf("") }

    var selectedCell by remember { mutableStateOf<TableCellSelection?>(null) }
    var quickAddTarget by remember { mutableStateOf<Pair<Long, ReadingPeriod>?>(null) }
    var editingReading by remember { mutableStateOf<GlucoseReadingEntity?>(null) }
    var deletingReading by remember { mutableStateOf<GlucoseReadingEntity?>(null) }

    val tz = settings.travelTimeZoneId
    val todayStart = remember(tz) { DateTimeHelper.startOfDayMillis(System.currentTimeMillis(), tz) }

    // Group readings by dayStartMillis -> ReadingPeriod -> sorted readings (newest first)
    val groupedByDay = remember(readings, tz) {
        val map = LinkedHashMap<Long, MutableMap<ReadingPeriod, MutableList<GlucoseReadingEntity>>>()
        readings.forEach { r ->
            val period = runCatching { ReadingPeriod.valueOf(r.period) }.getOrNull() ?: return@forEach
            if (period !in DAILY_TABLE_SLOTS) return@forEach
            val dStart = DateTimeHelper.startOfDayMillis(r.measuredAtMillis, tz)
            map.getOrPut(dStart) { mutableMapOf() }
                .getOrPut(period) { mutableListOf() }
                .add(r)
        }
        map.values.forEach { perDay ->
            perDay.values.forEach { list -> list.sortByDescending { it.measuredAtMillis } }
        }
        map
    }

    val dayRows = remember(groupedByDay, selectedRange, todayStart, tz, searchQuery, settings.unit) {
        val set = LinkedHashSet<Long>()
        if (selectedRange.days != null) {
            for (offset in 0 until selectedRange.days) {
                set.add(DateTimeHelper.startOfDayMillis(DateTimeHelper.shiftDays(todayStart, -offset, tz), tz))
            }
        } else {
            set.add(todayStart)
            set.addAll(groupedByDay.keys)
        }
        val base = set.sortedDescending()
        val q = searchQuery.trim()
        if (q.isBlank()) base else base.filter { dayStart ->
            val dateMatch = DateTimeHelper.formatTableDayLabel(dayStart, tz).contains(q, true) ||
                DateTimeHelper.formatCompactGregorian(dayStart, tz).contains(q, true) ||
                DateTimeHelper.formatCompactHijri(dayStart, tz).contains(q, true)
            val readingMatch = groupedByDay[dayStart]?.values?.flatten()?.any { r ->
                settings.unit.format(r.valueMgDl).contains(q) || r.notes.contains(q, true)
            } == true
            dateMatch || readingMatch
        }
    }

    // Count readings that were logged with FASTING/POST_MEAL/RANDOM (outside the 7 table columns)
    val generalCount = remember(readings) {
        readings.count {
            it.period == ReadingPeriod.FASTING.name ||
                it.period == ReadingPeriod.POST_MEAL.name ||
                it.period == ReadingPeriod.RANDOM.name
        }
    }

    val hScroll = rememberScrollState()
    val dateColWidth = 112.dp
    val slotColWidth = 96.dp
    val averageColWidth = 104.dp

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Intro & quick-log strip
        item(key = "table_header_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TableChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "جدول متابعة السكر اليومي الكامل",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "اضغط على أي خانة لإضافة قراءة أو تعديلها مباشرة (${settings.unit.labelAr})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onQuickAddReading,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = ext.apricotAccent,
                                contentColor = ext.heroStart,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("table_quick_add_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تسجيل في الجدول", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val uri = PdfReportGenerator.generateScheduleTableCsvFile(context, readings, settings)
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/csv"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(share, "تصدير جدول السكر CSV"))
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "تصدير الجدول", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("تصدير")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث بتاريخ أو قيمة أو ملاحظة...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("table_search_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(rangeOptions.size) { idx ->
                            val opt = rangeOptions[idx]
                            FilterChip(
                                selected = selectedRangeIndex == idx,
                                onClick = { selectedRangeIndex = idx },
                                label = { Text(opt.label) },
                                modifier = Modifier.testTag("table_range_$idx"),
                            )
                        }
                    }
                }
            }
        }

        // Scroll hint + legend
        item(key = "table_legend") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Swipe,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "اسحب أفقياً لعرض جميع الأعمدة الـ 8",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TableLegendChip("ضمن النطاق", ext.inRange)
                    TableLegendChip("مرتفع", ext.warningBanner)
                    TableLegendChip("منخفض", ext.low)
                }
            }
        }

        // The 8-Column Horizontally Scrollable Table
        item(key = "full_glucose_table") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_glucose_table_card"),
            ) {
                Column(modifier = Modifier.horizontalScroll(hScroll)) {
                    // Header Row (Green with bold white text)
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary)
                            .heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(dateColWidth)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "التاريخ",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                        }
                        DAILY_TABLE_SLOTS.forEach { slot ->
                            Box(
                                modifier = Modifier
                                    .width(slotColWidth)
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = slot.labelAr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.width(averageColWidth).padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "متوسط اليوم",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }

                    // Data Rows
                    dayRows.forEachIndexed { rowIdx, dayStart ->
                        val isToday = dayStart == todayStart
                        val rowBg = when {
                            isToday -> ext.mintCard.copy(alpha = 0.72f)
                            rowIdx % 2 == 1 -> ext.sandCard.copy(alpha = 0.42f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val dayMap = groupedByDay[dayStart].orEmpty()

                        Row(
                            modifier = Modifier
                                .background(rowBg)
                                .heightIn(min = 60.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Column 1: Date (Gregorian + compact Hijri)
                            Column(
                                modifier = Modifier
                                    .width(dateColWidth)
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (isToday) {
                                    Surface(
                                        color = ext.apricotAccent,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = "اليوم",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.heroStart,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = DateTimeHelper.formatTableDayLabel(dayStart, tz),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = DateTimeHelper.formatCompactHijri(dayStart, tz),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                )
                            }

                            // Columns 2..8: Exact 7 Daily Slots
                            DAILY_TABLE_SLOTS.forEach { slot ->
                                val cellReadings = dayMap[slot].orEmpty()
                                val latest = cellReadings.firstOrNull()
                                Box(
                                    modifier = Modifier
                                        .width(slotColWidth)
                                        .heightIn(min = 56.dp)
                                        .border(
                                            width = 0.5.dp,
                                            color = ext.cardBorder.copy(alpha = 0.7f),
                                        )
                                        .clickable {
                                            if (cellReadings.isEmpty()) {
                                                quickAddTarget = dayStart to slot
                                            } else {
                                                selectedCell = TableCellSelection(dayStart, slot, cellReadings)
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                        .testTag("table_cell_${rowIdx}_${slot.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (latest == null) {
                                        Text(
                                            text = "—",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                            fontWeight = FontWeight.Medium,
                                        )
                                    } else {
                                        val valColor = glucoseColorFor(latest.valueMgDl, settings)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Surface(
                                                color = valColor.copy(alpha = 0.13f),
                                                shape = RoundedCornerShape(8.dp),
                                            ) {
                                                Text(
                                                    text = settings.unit.format(latest.valueMgDl),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = valColor,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                            if (cellReadings.size > 1) {
                                                Text(
                                                    text = "+${cellReadings.size - 1} قراءة",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            } else {
                                                Text(
                                                    text = DateTimeHelper.formatTime(latest.measuredAtMillis, tz),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val dailySlotValues = DAILY_TABLE_SLOTS.map { slot ->
                                dayMap[slot].orEmpty().firstOrNull()?.valueMgDl
                            }
                            val dailyAverage = GlucoseAnalyticsEngine.computeDailyScheduleAverageMgDl(dailySlotValues)
                            val filledSlots = dailySlotValues.count { it != null && it.isFinite() }
                            Box(
                                modifier = Modifier
                                    .width(averageColWidth)
                                    .heightIn(min = 56.dp)
                                    .border(width = 0.5.dp, color = ext.cardBorder.copy(alpha = 0.7f))
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (dailyAverage == null) {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = String.format(Locale.getDefault(), "%.1f", settings.unit.fromMgDl(dailyAverage)),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "من $filledSlots قياسات",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        if (rowIdx < dayRows.lastIndex) {
                            HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.8f))
                        }
                    }
                }
            }
        }

        if (generalCount > 0) {
            item(key = "general_note") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "لديك أيضاً $generalCount قراءة مصنّفة كـ (صائم / فاطر / عشوائي). يمكنك مشاهدتها أو تعديلها من تبويب «تفاصيل اليوم» بالأعلى.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    // Quick add for a specific empty cell
    quickAddTarget?.let { (dayStart, slot) ->
        QuickSlotReadingDialog(
            settings = settings,
            targetDateMillis = dayStart,
            preselectedPeriod = slot,
            existingDayReadings = readings,
            onDismiss = { quickAddTarget = null },
            onSave = { value, src, period, ts, notes ->
                onAddReading(value, src, period, ts, notes)
                quickAddTarget = null
            },
        )
    }

    // Cell detail dialog (for cells with 1+ existing readings)
    selectedCell?.let { cell ->
        AlertDialog(
            onDismissRequest = { selectedCell = null },
            title = {
                Column {
                    Text(cell.slot.labelAr, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${DateTimeHelper.formatCompactGregorian(cell.dayStartMillis, tz)} • ${DateTimeHelper.formatCompactHijri(cell.dayStartMillis, tz)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cell.readings.forEach { r ->
                        val color = glucoseColorFor(r.valueMgDl, settings)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(color.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${settings.unit.format(r.valueMgDl)} ${settings.unit.labelAr} (${glucoseStatusLabel(r.valueMgDl, settings)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = color,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = DateTimeHelper.formatTime(r.measuredAtMillis, tz) +
                                        if (r.notes.isNotBlank()) " • ${r.notes}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                selectedCell = null
                                editingReading = r
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "تعديل", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                selectedCell = null
                                deletingReading = r
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val target = cell.dayStartMillis to cell.slot
                            selectedCell = null
                            quickAddTarget = target
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة قراءة أخرى لهذه الخانة")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCell = null }) { Text("إغلاق") }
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
            text = { Text("هل تريد حذف قراءة ${settings.unit.format(target.valueMgDl)} ${settings.unit.labelAr}؟") },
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
}

@Composable
private fun TableLegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
