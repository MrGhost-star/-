package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.db.ActivityLogEntity
import com.example.data.db.AlertRecordEntity
import com.example.data.db.EmergencyProfileEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import java.io.File
import java.io.FileOutputStream

object PdfReportGenerator {
    private fun csvEscape(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""

    fun generateArabicReportPdf(
        context: Context,
        periodLabel: String,
        readings: List<GlucoseReadingEntity>,
        meals: List<MealEntity>,
        medications: List<MedicationEntity>,
        activities: List<ActivityLogEntity>,
        symptoms: List<SymptomLogEntity>,
        alerts: List<AlertRecordEntity>,
        profile: EmergencyProfileEntity?,
        settings: UserSettings,
        includeMeals: Boolean,
        includeMeds: Boolean,
        includeActivity: Boolean,
        includeSymptoms: Boolean,
        hideSensitiveInfo: Boolean,
    ): Uri {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        val margin = 36f
        val contentWidth = (pageWidth - margin * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(10, 77, 76)
            textSize = 20f
            isFakeBoldText = true
        }
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 118, 110)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 36, 38)
            textSize = 11f
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 108, 110)
            textSize = 9.5f
        }

        val stats = GlucoseAnalyticsEngine.computeStats(readings, settings)
        val lines = buildList {
            add("header" to "تقرير سُكّري الطبي — $periodLabel")
            val dateLine = DateTimeHelper.formatDisplayDate(
                System.currentTimeMillis(),
                settings.dateDisplayMode,
                settings.travelTimeZoneId,
            )
            add("muted" to "تاريخ الإصدار: $dateLine")
            if (!hideSensitiveInfo && profile != null && profile.patientName.isNotBlank()) {
                add("body" to "الاسم: ${profile.patientName}   |   نوع السكري: ${profile.diabetesType}")
            } else {
                add("muted" to "البيانات الشخصية مخفية حسب اختيار الخصوصية.")
            }
            add("heading" to "1. ملخص مؤشرات السكر")
            add(
                "body" to buildString {
                    appendLine("• عدد القراءات: ${stats.count} قراءة خلال ${stats.distinctDays} يوم")
                    appendLine("• المتوسط: ${stats.averageMgDl?.let { "${settings.unit.format(it)} ${settings.unit.labelAr}" } ?: "لا يوجد"}")
                    appendLine("• الأدنى / الأعلى: ${if (stats.minMgDl != null && stats.maxMgDl != null) "${settings.unit.format(stats.minMgDl)} – ${settings.unit.format(stats.maxMgDl)}" else "لا يوجد"}")
                    appendLine("• الوقت داخل النطاق (TIR): ${stats.tirPercent?.let { "${it.toInt()}%" } ?: "—"}")
                    appendLine("• أعلى من النطاق: ${stats.abovePercent?.let { "${it.toInt()}%" } ?: "—"}   |   أقل من النطاق: ${stats.belowPercent?.let { "${it.toInt()}%" } ?: "—"}")
                    appendLine("• معامل الاختلاف (CV): ${stats.cvPercent?.let { "${it.toInt()}%" } ?: "—"}   |   GMI: ${stats.gmiPercent?.let { String.format(java.util.Locale.US, "%.1f%%", it) } ?: "يتطلب 14 يوماً على الأقل"}")
                    append("• فجوات البيانات (>8 ساعات): ${stats.gapCount}   |   التنبيهات المسجلة: ${alerts.size}")
                }
            )
            if (includeMeds && medications.isNotEmpty()) {
                add("heading" to "2. الأدوية المسجلة")
                add("body" to medications.joinToString("\n") {
                    "• ${it.name} ${it.strength} — ${it.prescribedDose.ifBlank { "حسب وصفة الطبيب" }} (${it.scheduledTimeLabel})"
                })
            }
            if (includeMeals && meals.isNotEmpty()) {
                add("heading" to "3. عينة من الوجبات المسجلة (${meals.size})")
                add("body" to meals.take(15).joinToString("\n") {
                    "• ${DateTimeHelper.formatShortDateTime(it.timestampMillis, settings.travelTimeZoneId)}: ${it.name} — ${it.carbsGrams.toInt()} جم كربوهيدرات (${it.calories.toInt()} سعرة)"
                })
            }
            if (includeActivity && activities.isNotEmpty()) {
                add("heading" to "4. النشاط البدني (${activities.size})")
                add("body" to activities.take(12).joinToString("\n") {
                    "• ${DateTimeHelper.formatShortDateTime(it.startTimeMillis, settings.travelTimeZoneId)}: ${it.durationMinutes} دقيقة"
                })
            }
            if (includeSymptoms && symptoms.isNotEmpty()) {
                add("heading" to "5. سجل الأعراض (${symptoms.size})")
                add("body" to symptoms.take(12).joinToString("\n") {
                    "• ${DateTimeHelper.formatShortDateTime(it.timestampMillis, settings.travelTimeZoneId)}: ${it.symptomName} (شدة ${it.severity}/5)"
                })
            }
            if (readings.isNotEmpty()) {
                add("heading" to "سجل القراءات التفصيلي (أحدث 25 قراءة)")
                add("body" to readings.take(25).joinToString("\n") { r ->
                    val src = runCatching { GlucoseSource.valueOf(r.source).labelAr }.getOrDefault(r.source)
                    val per = runCatching { ReadingPeriod.valueOf(r.period).labelAr }.getOrDefault(r.period)
                    "• ${DateTimeHelper.formatShortDateTime(r.measuredAtMillis, settings.travelTimeZoneId)} — ${settings.unit.format(r.valueMgDl)} ${settings.unit.code} ($per | $src)"
                })
            }
            add("muted" to "تنبيه: أُعد هذا التقرير محلياً من بياناتك المحفوظة في تطبيق سُكّري لعرضه على طبيبك المعالج. لا يُغني عن التقييم الطبي.")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = margin

        fun drawTextBlock(text: String, paint: TextPaint, extraSpace: Float) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(android.text.TextDirectionHeuristics.RTL)
                .setLineSpacing(4f, 1.15f)
                .build()
            if (y + layout.height > pageHeight - margin) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin
            }
            canvas.save()
            canvas.translate(margin, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + extraSpace
        }

        // Top accent bar
        val barPaint = Paint().apply { color = Color.rgb(10, 77, 76) }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 10f, barPaint)
        y = 32f

        for ((kind, txt) in lines) {
            when (kind) {
                "header" -> drawTextBlock(txt, titlePaint, 8f)
                "heading" -> drawTextBlock(txt, headingPaint, 6f)
                "muted" -> drawTextBlock(txt, mutedPaint, 10f)
                else -> drawTextBlock(txt, bodyPaint, 12f)
            }
        }
        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "sukkari_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun generateCsvFile(
        context: Context,
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): Uri {
        val sb = StringBuilder()
        sb.appendLine("MeasuredAtLocal,MeasuredAtEpochMillis,Value_mg_dL,Value_${settings.unit.code},Source,Period,Notes")
        readings.forEach { r ->
            val fields = listOf(
                DateTimeHelper.formatShortDateTime(r.measuredAtMillis, settings.travelTimeZoneId),
                r.measuredAtMillis.toString(),
                r.valueMgDl.toString(),
                settings.unit.format(r.valueMgDl),
                r.source,
                r.period,
                r.notes,
            )
            sb.appendLine(fields.joinToString(",") { csvEscape(it) })
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "sukkari_readings_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun generateScheduleTableCsvFile(
        context: Context,
        readings: List<GlucoseReadingEntity>,
        settings: UserSettings,
    ): Uri {
        val slots = listOf(
            ReadingPeriod.BEFORE_BREAKFAST,
            ReadingPeriod.AFTER_BREAKFAST,
            ReadingPeriod.BEFORE_LUNCH,
            ReadingPeriod.AFTER_LUNCH,
            ReadingPeriod.BEFORE_DINNER,
            ReadingPeriod.AFTER_DINNER,
            ReadingPeriod.BEFORE_SLEEP,
        )
        val tz = settings.travelTimeZoneId
        val grouped = LinkedHashMap<Long, MutableMap<ReadingPeriod, MutableList<GlucoseReadingEntity>>>()
        readings.forEach { r ->
            val period = runCatching { ReadingPeriod.valueOf(r.period) }.getOrNull() ?: return@forEach
            if (period !in slots) return@forEach
            val dayStart = DateTimeHelper.startOfDayMillis(r.measuredAtMillis, tz)
            grouped.getOrPut(dayStart) { mutableMapOf() }.getOrPut(period) { mutableListOf() }.add(r)
        }
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Arabic Excel compatibility
        sb.appendLine("التاريخ,${slots.joinToString(",") { it.labelAr }},متوسط اليوم")
        grouped.keys.sortedDescending().forEach { dayStart ->
            val dateLabel = DateTimeHelper.formatCompactGregorian(dayStart, tz)
            val cells = slots.map { slot ->
                val vals = grouped[dayStart]?.get(slot).orEmpty().sortedByDescending { it.measuredAtMillis }
                if (vals.isEmpty()) "—" else vals.joinToString(" / ") { settings.unit.format(it.valueMgDl) }
            }
            val latestSlotValues = slots.map { slot ->
                grouped[dayStart]?.get(slot).orEmpty().maxByOrNull { it.measuredAtMillis }?.valueMgDl
            }
            val average = GlucoseAnalyticsEngine.computeDailyScheduleAverageMgDl(latestSlotValues)
            val averageCell = average?.let {
                String.format(java.util.Locale.US, "%.1f", settings.unit.fromMgDl(it))
            } ?: "—"
            sb.appendLine("$dateLabel,${cells.joinToString(",")},$averageCell")
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "sukkari_schedule_table_${System.currentTimeMillis()}.csv")
        file.writeText(sb.toString(), Charsets.UTF_8)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}

