package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.db.ActivityLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.NoteEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.ChartWindow
import com.example.data.model.GlucoseSource
import com.example.data.model.ReadingPeriod
import com.example.data.model.TrendDirection
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseClassifier
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import kotlin.math.abs

@Composable
fun glucoseColorFor(
    mgDl: Double,
    settings: UserSettings,
    isStale: Boolean = false,
): Color {
    val ext = SukkariTheme.extended
    if (isStale) return ext.stale
    return when {
        mgDl < settings.urgentLowMgDl -> ext.urgentLow
        mgDl < settings.targetLowMgDl -> ext.low
        mgDl > settings.urgentHighMgDl -> ext.urgentHigh
        mgDl > settings.targetHighMgDl -> ext.high
        else -> ext.inRange
    }
}

@Composable
fun glucoseStatusLabel(
    mgDl: Double,
    settings: UserSettings,
    period: ReadingPeriod? = null,
): String {
    return GlucoseClassifier.classifyValue(mgDl, period, settings).labelAr
}

/**
 * Computes the actual glucose trend direction strictly from sequential real readings.
 * Never invents an arrow from a single reading or from high/low status alone.
 */
fun computeActualTrend(
    latest: GlucoseReadingEntity?,
    allReadings: List<GlucoseReadingEntity>,
): TrendDirection {
    if (latest == null) return TrendDirection.UNKNOWN
    val explicit = runCatching { TrendDirection.valueOf(latest.trend) }.getOrNull()
    if (explicit != null && explicit != TrendDirection.UNKNOWN) return explicit

    // Require an immediately preceding real reading within 5 to 60 minutes for a valid rate-of-change arrow
    val minDeltaMs = 5L * 60_000L
    val maxDeltaMs = 60L * 60_000L
    val prev = allReadings
        .filter { it.id != latest.id && it.measuredAtMillis < latest.measuredAtMillis }
        .maxByOrNull { it.measuredAtMillis }
        ?: return TrendDirection.UNKNOWN

    val dtMs = latest.measuredAtMillis - prev.measuredAtMillis
    if (dtMs < minDeltaMs || dtMs > maxDeltaMs) return TrendDirection.UNKNOWN

    val ratePerMin = (latest.valueMgDl - prev.valueMgDl) / (dtMs.toDouble() / 60_000.0)
    return when {
        ratePerMin >= 3.0 -> TrendDirection.RISING_FAST
        ratePerMin >= 2.0 -> TrendDirection.RISING
        ratePerMin >= 1.0 -> TrendDirection.RISING_SLOW
        ratePerMin <= -3.0 -> TrendDirection.FALLING_FAST
        ratePerMin <= -2.0 -> TrendDirection.FALLING
        ratePerMin <= -1.0 -> TrendDirection.FALLING_SLOW
        else -> TrendDirection.STABLE
    }
}

/**
 * FreeStyle Libre 3–inspired hero glucose card styled with SUKKARI Fresh Health DNA.
 * Displays status centered at the very top, oversized centered reading, real sequential trend arrow
 * (omitted when data is insufficient), unit right beneath, and honest period/freshness context.
 */
@Composable
fun LibreStyleGlucoseCard(
    latest: GlucoseReadingEntity?,
    allReadings: List<GlucoseReadingEntity>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    footerContent: (@Composable () -> Unit)? = null,
) {
    val ext = SukkariTheme.extended
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isStale = latest?.let { DateTimeHelper.relativeFreshness(it.measuredAtMillis).second } ?: false
    val freshLabel = latest?.let { DateTimeHelper.relativeFreshness(it.measuredAtMillis).first } ?: ""
    val trend = remember(latest, allReadings) { computeActualTrend(latest, allReadings) }
    val period = latest?.let { runCatching { ReadingPeriod.valueOf(it.period) }.getOrNull() }
    val hasValidContext = latest != null &&
        latest.measuredAtMillis > 0L &&
        period != null &&
        settings.targetLowMgDl > 0.0 &&
        settings.targetHighMgDl > settings.targetLowMgDl

    val classification = remember(latest, settings) {
        latest?.let { GlucoseClassifier.classifyReading(it, settings) }
    }

    // Status classification + Libre 3–style soft pastel background & deep readable foreground
    val (bgStart, bgEnd, accentColor, numberColor, borderColor, statusTitle, statusBadgeText) = when {
        latest == null -> StatusVisual(
            bgStart = ext.mintCard,
            bgEnd = MaterialTheme.colorScheme.surface,
            accent = ext.brandGreen,
            number = MaterialTheme.colorScheme.primary,
            border = ext.brandGreen.copy(alpha = 0.25f),
            title = "بانتظار أول قراءة حقيقية",
            badge = null,
        )
        !hasValidContext -> StatusVisual(
            bgStart = ext.sageCard,
            bgEnd = MaterialTheme.colorScheme.surface,
            accent = ext.stale,
            number = MaterialTheme.colorScheme.onSurface,
            border = ext.cardBorder,
            title = "قراءة مسجلة (حدد التوقيت والهدف)",
            badge = null,
        )
        isStale && classification != null -> StatusVisual(
            bgStart = ext.sandCard.copy(alpha = 0.85f),
            bgEnd = MaterialTheme.colorScheme.surface,
            accent = ext.stale,
            number = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
            border = ext.cardBorder,
            title = "قراءة سابقة محفوظة",
            badge = classification.labelAr,
        )
        classification != null -> StatusVisual(
            bgStart = classification.bgStart(isDark),
            bgEnd = classification.bgEnd(isDark),
            accent = classification.accent(isDark),
            number = classification.number(isDark),
            border = classification.border(isDark),
            title = classification.labelAr,
            badge = classification.badgeAr,
        )
        else -> StatusVisual(
            bgStart = ext.mintCard,
            bgEnd = MaterialTheme.colorScheme.surface,
            accent = ext.brandGreen,
            number = MaterialTheme.colorScheme.primary,
            border = ext.brandGreen.copy(alpha = 0.25f),
            title = "بانتظار أول قراءة حقيقية",
            badge = null,
        )
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.5.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = bgEnd),
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(bgStart, bgEnd)))
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = accentColor.copy(alpha = 0.08f),
                        radius = w * 0.36f,
                        center = Offset(w * 0.08f, h * 0.14f),
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = 0.06f),
                        radius = w * 0.25f,
                        center = Offset(w * 0.94f, h * 0.88f),
                    )
                }
        ) {

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 1. Centered Status Title right at the top of the card (Libre 3 signature!)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }

                // Secondary subtle pill when low-alert or stale classification needs distinction
                if (statusBadgeText != null) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
                        )
                    }
                }

                // 2. Oversized Centered Glucose Number + Real Trend Arrow (only if valid trend exists)
                if (latest == null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = "— —",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(54f, androidx.compose.ui.unit.TextUnitType.Sp),
                        ),
                        color = numberColor.copy(alpha = 0.45f),
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = settings.unit.code,
                        style = MaterialTheme.typography.titleSmall,
                        color = accentColor.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "لا يعرض سُكّري أي قراءات أو أسهم تجريبية. اضغط «تسجيل في جدول السكر» لإضافة أول قراءة حقيقية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = settings.unit.format(latest.valueMgDl),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = androidx.compose.ui.unit.TextUnit(66f, androidx.compose.ui.unit.TextUnitType.Sp),
                                lineHeight = androidx.compose.ui.unit.TextUnit(70f, androidx.compose.ui.unit.TextUnitType.Sp),
                            ),
                            color = numberColor,
                            fontWeight = FontWeight.Bold,
                        )
                        // Strictly show arrow ONLY when derived from actual sequential readings
                        if (trend != TrendDirection.UNKNOWN) {
                            Surface(
                                color = accentColor.copy(alpha = 0.14f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = trend.symbol,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // 3. Unit right beneath the oversized reading
                    Text(
                        text = settings.unit.code,
                        style = MaterialTheme.typography.titleSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold,
                    )

                    // 4. Honest period, trend explanation, freshness & user target context
                    val srcLabel = runCatching { GlucoseSource.valueOf(latest.source).labelAr }.getOrDefault(latest.source)
                    val periodLabel = period?.labelAr ?: "بدون توقيت"
                    val trendNote = if (trend != TrendDirection.UNKNOWN) trend.labelAr else "الاتجاه غير متاح (لا توجد قراءة متتابعة قريبة)"
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "$periodLabel • $freshLabel • $srcLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "$trendNote • ${classification?.appliedRangeLabel ?: ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            if (classification?.safetyGuidance != null && !isStale &&
                                (latest.valueMgDl < settings.lowThresholdMgDl || latest.valueMgDl > settings.urgentHighMgDl)
                            ) {
                                Text(
                                    text = classification.safetyGuidance,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                        }
                    }
                }

                if (footerContent != null) {
                    Spacer(Modifier.height(4.dp))
                    footerContent()
                }
            }
        }
    }
}

private data class StatusVisual(
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val number: Color,
    val border: Color,
    val title: String,
    val badge: String?,
)

@Composable
fun SubScreenTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    val ext = SukkariTheme.extended
    Surface(
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = ext.mintCard,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.6f)),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("subscreen_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                actions()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ext.cardBorder.copy(alpha = 0.7f))
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null,
) {
    val ext = SukkariTheme.extended
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ext.brandGreen)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
        }
        if (actionLabel != null && onAction != null) {
            Surface(
                color = ext.mintCard,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    subtext: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
) {
    val ext = SukkariTheme.extended
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold,
            )
            if (!subtext.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtext,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft organic botanical background accent (purely decorative)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
            ) {
                val w = size.width
                val h = size.height
                drawCircle(
                    color = ext.mintCard.copy(alpha = 0.75f),
                    radius = w * 0.28f,
                    center = Offset(w * 0.14f, h * 0.15f),
                )
                drawCircle(
                    color = ext.apricotCard.copy(alpha = 0.65f),
                    radius = w * 0.20f,
                    center = Offset(w * 0.88f, h * 0.10f),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ext.mintCard.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(actionLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SukkariGlucoseChart(
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity> = emptyList(),
    medLogs: List<MedicationLogEntity> = emptyList(),
    activities: List<ActivityLogEntity> = emptyList(),
    symptoms: List<SymptomLogEntity> = emptyList(),
    userNotes: List<NoteEntity> = emptyList(),
    sleepLogs: List<SleepLogEntity> = emptyList(),
    window: ChartWindow = ChartWindow.H24,
    settings: UserSettings,
    showEventMarkers: Boolean = true,
    heightDp: Int = 230,
    focusTimestampMillis: Long? = null,
    modifier: Modifier = Modifier,
) {
    InteractiveGlucoseChart24h(
        readings = readings,
        meals = meals,
        medLogs = medLogs,
        activities = activities,
        symptoms = symptoms,
        userNotes = userNotes,
        sleepLogs = sleepLogs,
        window = window,
        settings = settings,
        showEventMarkers = showEventMarkers,
        heightDp = heightDp,
        focusTimestampMillis = focusTimestampMillis,
        modifier = modifier,
    )
}

@Composable
@Suppress("unused")
private fun LegacySukkariGlucoseChartUnused(
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity> = emptyList(),
    medLogs: List<MedicationLogEntity> = emptyList(),
    activities: List<ActivityLogEntity> = emptyList(),
    symptoms: List<SymptomLogEntity> = emptyList(),
    userNotes: List<NoteEntity> = emptyList(),
    window: ChartWindow,
    settings: UserSettings,
    showEventMarkers: Boolean = true,
    heightDp: Int = 210,
    modifier: Modifier = Modifier,
) {
    val (startMillis, filtered) = remember(readings, window) {
        val cutoff = System.currentTimeMillis() - window.millis
        cutoff to readings.filter { it.measuredAtMillis >= cutoff }.sortedBy { it.measuredAtMillis }
    }
    var selectedReading by remember(filtered) { mutableStateOf<GlucoseReadingEntity?>(null) }
    var zoomLevel by remember(window) { mutableStateOf(1f) }
    val chartScroll = rememberScrollState()
    val ext = SukkariTheme.extended
    val lineColor = ext.brandGreen
    val deepLineColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val outlineColor = MaterialTheme.colorScheme.outline

    Column(modifier = modifier.fillMaxWidth()) {
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(ext.mintCard.copy(alpha = 0.65f), ext.sandCard.copy(alpha = 0.45f))
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Soft dashed target-zone guide lines (decorative empty frame — zero fake data points)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    drawLine(ext.brandGreen.copy(alpha = 0.25f), Offset(24f, h * 0.30f), Offset(w - 24f, h * 0.30f), 2f, pathEffect = dash)
                    drawLine(ext.brandGreen.copy(alpha = 0.25f), Offset(24f, h * 0.72f), Offset(w - 24f, h * 0.72f), 2f, pathEffect = dash)
                    drawCircle(ext.apricotAccent.copy(alpha = 0.18f), radius = h * 0.38f, center = Offset(w * 0.88f, h * 0.18f))
                    drawCircle(ext.mintCard.copy(alpha = 0.9f), radius = h * 0.28f, center = Offset(w * 0.10f, h * 0.82f))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = ext.brandGreen,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = "لا توجد قراءات ضمن مدة ${window.labelAr}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "سيُرسم المنحنى تلقائياً من قراءاتك الحقيقية المسجلة دون أي بيانات تجريبية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return
        }

        val minY = remember(filtered, settings) {
            minOf(45.0, settings.urgentLowMgDl - 5, filtered.minOf { it.valueMgDl } - 15)
        }
        val maxY = remember(filtered, settings) {
            maxOf(260.0, settings.urgentHighMgDl + 15, filtered.maxOf { it.valueMgDl } + 20)
        }
        val ySpan = (maxY - minY).coerceAtLeast(100.0)
        val xSpan = window.millis.toFloat().coerceAtLeast(1f)
        val dateRangeLabel = remember(filtered, settings.travelTimeZoneId) {
            val first = DateTimeHelper.formatCompactGregorian(filtered.first().measuredAtMillis, settings.travelTimeZoneId)
            val last = DateTimeHelper.formatCompactGregorian(filtered.last().measuredAtMillis, settings.travelTimeZoneId)
            if (first == last) "تاريخ البيانات: $first" else "البيانات: $first – $last"
        }
        val trendDeltaMgDl = remember(filtered) {
            if (filtered.size >= 2) filtered.last().valueMgDl - filtered.first().valueMgDl else null
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = dateRangeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (trendDeltaMgDl != null) {
                    val sign = if (trendDeltaMgDl > 0) "+" else ""
                    val deltaColor = when {
                        abs(trendDeltaMgDl) < 10.0 -> ext.inRange
                        trendDeltaMgDl > 0 -> ext.apricotText
                        else -> ext.low
                    }
                    Surface(
                        color = deltaColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "التغير خلال المدة: $sign${settings.unit.format(trendDeltaMgDl)} ${settings.unit.labelAr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = deltaColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { zoomLevel = (zoomLevel - 0.5f).coerceAtLeast(1f) },
                    enabled = zoomLevel > 1f,
                ) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "تصغير المنحنى", modifier = Modifier.size(18.dp))
                }
                Text("${zoomLevel.toInt()}x", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(
                    onClick = { zoomLevel = (zoomLevel + 0.5f).coerceAtMost(3f) },
                    enabled = zoomLevel < 3f,
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "تكبير المنحنى", modifier = Modifier.size(18.dp))
                }
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(surfaceColor, ext.mintCard.copy(alpha = 0.25f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
        ) {
            val canvasWidthDp = (maxWidth * zoomLevel)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(chartScroll, enabled = zoomLevel > 1f)
            ) {
            Canvas(
                modifier = Modifier
                    .width(canvasWidthDp)
                    .height((heightDp - 20).dp)
                    .pointerInput(filtered, startMillis, xSpan) {
                        detectTapGestures { offset ->
                            if (filtered.isEmpty()) return@detectTapGestures
                            val tapped = filtered.minByOrNull { r ->
                                val px = ((r.measuredAtMillis - startMillis).toFloat() / xSpan) * size.width
                                abs(px - offset.x)
                            }
                            selectedReading = tapped
                        }
                    }
            ) {
                val w = size.width
                val h = size.height

                fun mapX(t: Long): Float = ((t - startMillis).toFloat() / xSpan).coerceIn(0f, 1f) * w
                fun mapY(v: Double): Float = (1f - ((v - minY) / ySpan).toFloat()).coerceIn(0f, 1f) * h

                // Target shaded band
                val highY = mapY(settings.targetHighMgDl)
                val lowY = mapY(settings.targetLowMgDl)
                drawRect(
                    color = ext.brandGreen.copy(alpha = 0.11f),
                    topLeft = Offset(0f, highY),
                    size = androidx.compose.ui.geometry.Size(w, (lowY - highY).coerceAtLeast(2f)),
                )

                // Dashed target threshold lines
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                drawLine(ext.warningBanner.copy(alpha = 0.7f), Offset(0f, highY), Offset(w, highY), 2f, pathEffect = dash)
                drawLine(ext.low.copy(alpha = 0.65f), Offset(0f, lowY), Offset(w, lowY), 2f, pathEffect = dash)

                // Subtle horizontal reference grid
                listOf(0.25f, 0.5f, 0.75f).forEach { frac ->
                    drawLine(outlineColor.copy(alpha = 0.25f), Offset(0f, h * frac), Offset(w, h * frac), 1f)
                }

                // Event markers
                if (showEventMarkers) {
                    meals.filter { it.timestampMillis >= startMillis }.forEach { m ->
                        val mx = mapX(m.timestampMillis)
                        drawCircle(ext.warningBanner, radius = 6f, center = Offset(mx, h - 8f))
                    }
                    medLogs.filter { it.timestampMillis >= startMillis }.forEach { ml ->
                        val mx = mapX(ml.timestampMillis)
                        drawCircle(deepLineColor, radius = 5f, center = Offset(mx, h - 20f))
                    }
                    activities.filter { it.startTimeMillis >= startMillis }.forEach { act ->
                        val mx = mapX(act.startTimeMillis)
                        drawCircle(ext.inRange, radius = 5f, center = Offset(mx, 10f))
                    }
                    symptoms.filter { it.timestampMillis >= startMillis }.forEach { sym ->
                        val mx = mapX(sym.timestampMillis)
                        drawCircle(ext.low, radius = 5f, center = Offset(mx, 22f))
                    }
                    userNotes.filter { it.timestampMillis >= startMillis }.forEach { n ->
                        val mx = mapX(n.timestampMillis)
                        drawCircle(ext.navy, radius = 5.5f, center = Offset(mx, 34f))
                    }
                }

                // Split readings into continuous non-gap segments (never inventing data across gaps)
                val gapThresholdMs = if (window.millis <= 24 * 3600_000L) 4 * 3600_000L else 18 * 3600_000L
                val segments = mutableListOf<MutableList<GlucoseReadingEntity>>()
                filtered.forEach { r ->
                    if (segments.isEmpty() || r.measuredAtMillis - segments.last().last().measuredAtMillis > gapThresholdMs) {
                        segments.add(mutableListOf(r))
                    } else {
                        segments.last().add(r)
                    }
                }

                // Draw dotted gap bridges between disconnected segments
                for (s in 1 until segments.size) {
                    val prevPt = segments[s - 1].last()
                    val nextPt = segments[s].first()
                    drawLine(
                        color = ext.stale.copy(alpha = 0.45f),
                        start = Offset(mapX(prevPt.measuredAtMillis), mapY(prevPt.valueMgDl)),
                        end = Offset(mapX(nextPt.measuredAtMillis), mapY(nextPt.valueMgDl)),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f),
                    )
                }

                // Draw smooth cubic segment curves passing strictly through recorded points + gentle area tint
                segments.forEach { seg ->
                    if (seg.size >= 2) {
                        val pts = seg.map { Offset(mapX(it.measuredAtMillis), mapY(it.valueMgDl)) }
                        val curvePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 0 until pts.lastIndex) {
                                val p0 = pts[i]
                                val p1 = pts[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(curvePath)
                            lineTo(pts.last().x, h)
                            lineTo(pts.first().x, h)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.01f))
                            ),
                        )
                        drawPath(
                            path = curvePath,
                            color = deepLineColor,
                            style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }

                // Crisp status-colored dots at every real measurement
                filtered.forEach { r ->
                    val x = mapX(r.measuredAtMillis)
                    val y = mapY(r.valueMgDl)
                    val dotColor = when {
                        r.valueMgDl < settings.urgentLowMgDl -> ext.urgentLow
                        r.valueMgDl < settings.targetLowMgDl -> ext.low
                        r.valueMgDl > settings.urgentHighMgDl -> ext.urgentHigh
                        r.valueMgDl > settings.targetHighMgDl -> ext.warningBanner
                        else -> ext.inRange
                    }
                    val isSelected = selectedReading?.id == r.id
                    drawCircle(surfaceColor, radius = if (isSelected) 13f else 9f, center = Offset(x, y))
                    drawCircle(dotColor, radius = if (isSelected) 9f else 5.8f, center = Offset(x, y))
                }
            }

            // Y-axis limits
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = settings.unit.format(maxY),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = settings.unit.format(minY),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }
        }

        if (selectedReading != null) {
            val r = selectedReading!!
            val sourceLabel = runCatching { GlucoseSource.valueOf(r.source).labelAr }.getOrDefault(r.source)
            val periodLabel = runCatching { ReadingPeriod.valueOf(r.period).labelAr }.getOrDefault(r.period)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${settings.unit.format(r.valueMgDl)} ${settings.unit.labelAr} • $periodLabel",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "${DateTimeHelper.formatShortDateTime(r.measuredAtMillis, settings.travelTimeZoneId)} • $sourceLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    IconButton(onClick = { selectedReading = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق التفاصيل", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun RangeDistributionBar(
    inRangePct: Double,
    highPct: Double,
    lowPct: Double,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    val total = (inRangePct + highPct + lowPct).coerceAtLeast(1.0)
    val inFrac = (inRangePct / total).toFloat()
    val highFrac = (highPct / total).toFloat()
    val lowFrac = (lowPct / total).toFloat()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val w = size.width
            val h = size.height
            drawRect(ext.sandCard, topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w, h))
            var x = 0f
            if (inFrac > 0f) {
                drawRect(ext.inRange, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w * inFrac, h))
                x += w * inFrac
            }
            if (highFrac > 0f) {
                drawRect(ext.apricotAccent, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w * highFrac, h))
                x += w * highFrac
            }
            if (lowFrac > 0f) {
                drawRect(ext.low, topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size((w - x).coerceAtLeast(0f), h))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ext.inRange))
                Text("داخل النطاق ${inRangePct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.inRange, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ext.apricotAccent))
                Text("مرتفع ${highPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.apricotText, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ext.low))
                Text("منخفض ${lowPct.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ext.low, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PeriodAveragesChart(
    readings: List<GlucoseReadingEntity>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val ext = SukkariTheme.extended
    val fastingVals = remember(readings) {
        readings.filter { it.period == "FASTING" || it.period == "BEFORE_BREAKFAST" }.map { it.valueMgDl }
    }
    val postMealVals = remember(readings) {
        readings.filter {
            it.period == "POST_MEAL" || it.period == "AFTER_BREAKFAST" ||
                it.period == "AFTER_LUNCH" || it.period == "AFTER_DINNER"
        }.map { it.valueMgDl }
    }
    val randomVals = remember(readings) {
        readings.filter {
            it.period == "RANDOM" || it.period == "BEFORE_LUNCH" ||
                it.period == "BEFORE_DINNER" || it.period == "BEFORE_SLEEP"
        }.map { it.valueMgDl }
    }

    val bars = listOf(
        Triple("صائم", fastingVals, ext.inRange),
        Triple("فاطر", postMealVals, ext.apricotAccent),
        Triple("عشوائي", randomVals, MaterialTheme.colorScheme.primary),
    )
    val maxVal = remember(bars) {
        bars.mapNotNull { it.second.takeIf { l -> l.isNotEmpty() }?.average() }
            .maxOrNull()?.coerceAtLeast(180.0) ?: 180.0
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(ext.mintCard.copy(alpha = 0.5f), ext.sandCard.copy(alpha = 0.6f))
                )
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { (label, values, color) ->
            val avg = values.takeIf { it.isNotEmpty() }?.average()
            val heightFrac = if (avg != null) (avg / (maxVal * 1.15)).toFloat().coerceIn(0.14f, 1f) else 0.08f
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = avg?.let { settings.unit.format(it) } ?: "—",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (avg != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height((66 * heightFrac).dp)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            if (avg != null) Brush.verticalGradient(listOf(color, color.copy(alpha = 0.72f)))
                            else Brush.verticalGradient(listOf(ext.cardBorder, ext.cardBorder.copy(alpha = 0.5f)))
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("${values.size} قراءة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddOrEditReadingDialog(
    settings: UserSettings,
    existing: GlucoseReadingEntity? = null,
    initialPeriod: ReadingPeriod = ReadingPeriod.FASTING,
    onDismiss: () -> Unit,
    onSave: (value: Double, source: GlucoseSource, period: ReadingPeriod, notes: String) -> Unit,
) {
    var valueText by remember {
        mutableStateOf(existing?.let { settings.unit.format(it.valueMgDl) } ?: "")
    }
    var selectedPeriod by remember {
        mutableStateOf(
            existing?.let { runCatching { ReadingPeriod.valueOf(it.period) }.getOrNull() } ?: initialPeriod
        )
    }
    var selectedSource by remember {
        mutableStateOf(
            existing?.let { runCatching { GlucoseSource.valueOf(it.source) }.getOrNull() } ?: GlucoseSource.MANUAL
        )
    }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val mainPeriods = listOf(ReadingPeriod.FASTING, ReadingPeriod.POST_MEAL, ReadingPeriod.RANDOM)
    val extraPeriods = ReadingPeriod.entries.filter { it !in mainPeriods }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "تسجيل قراءة السكر في الدم" else "تعديل قراءة السكر",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("نوع القياس:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mainPeriods.forEach { p ->
                        val active = selectedPeriod == p
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { selectedPeriod = p }
                                .testTag("period_${p.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = p.labelAr,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        errorMsg = null
                    },
                    label = { Text("القيمة (${settings.unit.labelAr})") },
                    placeholder = { Text(if (settings.unit.code == "mg/dL") "مثال: 110" else "مثال: 6.1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("reading_value_input"),
                )

                Text("أو اختر توقيتاً أدق (اختياري):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(extraPeriods, key = { it.name }) { p ->
                        FilterChip(
                            selected = selectedPeriod == p,
                            onClick = { selectedPeriod = p },
                            label = { Text(p.labelAr) },
                        )
                    }
                }

                if (existing == null) {
                    Text("مصدر القراءة:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(GlucoseSource.MANUAL, GlucoseSource.IMPORTED).forEach { src ->
                            FilterChip(
                                selected = selectedSource == src,
                                onClick = { selectedSource = src },
                                label = { Text(src.labelAr) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظة اختيارية") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = DateTimeHelper.normalizeNumericInput(valueText).toDoubleOrNull()
                    val mgDl = parsed?.let { settings.unit.toMgDl(it) }
                    if (parsed == null || mgDl == null || mgDl < 20.0 || mgDl > 650.0) {
                        errorMsg = "أدخل قيمة صحيحة بين ${settings.unit.format(20.0)} و ${settings.unit.format(650.0)}"
                    } else {
                        onSave(parsed, selectedSource, selectedPeriod, notes)
                    }
                },
                modifier = Modifier.testTag("save_reading_confirm_button"),
            ) {
                Text("حفظ محلياً")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

/**
 * The exact 7 daily tracking columns shown in the Full Glucose Schedule Table (RTL order after Date).
 */
val DAILY_TABLE_SLOTS: List<ReadingPeriod> = listOf(
    ReadingPeriod.BEFORE_BREAKFAST,
    ReadingPeriod.AFTER_BREAKFAST,
    ReadingPeriod.BEFORE_LUNCH,
    ReadingPeriod.AFTER_LUNCH,
    ReadingPeriod.BEFORE_DINNER,
    ReadingPeriod.AFTER_DINNER,
    ReadingPeriod.BEFORE_SLEEP,
)

@Composable
fun QuickSlotReadingDialog(
    settings: UserSettings,
    targetDateMillis: Long? = null,
    preselectedPeriod: ReadingPeriod? = null,
    latestRecentReading: GlucoseReadingEntity? = null,
    existingDayReadings: List<GlucoseReadingEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (value: Double, source: GlucoseSource, period: ReadingPeriod, measuredAtMillis: Long, notes: String) -> Unit,
) {
    val isRecentAutoFill = remember(latestRecentReading) {
        latestRecentReading != null &&
            (System.currentTimeMillis() - latestRecentReading.measuredAtMillis) in 0L..(15 * 60_000L)
    }
    var valueText by remember(latestRecentReading, isRecentAutoFill) {
        mutableStateOf(
            if (isRecentAutoFill && latestRecentReading != null) settings.unit.format(latestRecentReading.valueMgDl) else ""
        )
    }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedPreview = remember(valueText) {
        DateTimeHelper.normalizeNumericInput(valueText).toDoubleOrNull()
    }
    val previewMgDl = remember(parsedPreview, settings.unit) {
        parsedPreview?.let { settings.unit.toMgDl(it) }?.takeIf { it in 20.0..650.0 }
    }
    val saveTimeMillis = remember(targetDateMillis, settings.travelTimeZoneId) {
        val now = System.currentTimeMillis()
        if (targetDateMillis == null || DateTimeHelper.isSameDay(targetDateMillis, now, settings.travelTimeZoneId)) {
            now
        } else {
            DateTimeHelper.startOfDayMillis(targetDateMillis, settings.travelTimeZoneId) + 12 * 3600_000L
        }
    }
    val isCustomDate = targetDateMillis != null &&
        !DateTimeHelper.isSameDay(targetDateMillis, System.currentTimeMillis(), settings.travelTimeZoneId)

    val existingCounts = remember(existingDayReadings, saveTimeMillis, settings.travelTimeZoneId) {
        val start = DateTimeHelper.startOfDayMillis(saveTimeMillis, settings.travelTimeZoneId)
        val end = DateTimeHelper.endOfDayMillis(saveTimeMillis, settings.travelTimeZoneId)
        existingDayReadings
            .filter { it.measuredAtMillis in start..end }
            .groupingBy { it.period }
            .eachCount()
    }

    fun commitToSlot(period: ReadingPeriod) {
        val parsed = DateTimeHelper.normalizeNumericInput(valueText).toDoubleOrNull()
        val mgDl = parsed?.let { settings.unit.toMgDl(it) }
        if (parsed == null || mgDl == null || mgDl < 20.0 || mgDl > 650.0) {
            errorMsg = "أدخل قيمة صحيحة بين ${settings.unit.format(20.0)} و ${settings.unit.format(650.0)}"
        } else {
            val source = if (isRecentAutoFill && latestRecentReading != null &&
                kotlin.math.abs(mgDl - latestRecentReading.valueMgDl) < 1.0
            ) {
                runCatching { GlucoseSource.valueOf(latestRecentReading.source) }.getOrDefault(GlucoseSource.MANUAL)
            } else {
                GlucoseSource.MANUAL
            }
            onSave(parsed, source, period, saveTimeMillis, notes)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = "تسجيل في جدول السكر",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isCustomDate) {
                            DateTimeHelper.formatCompactGregorian(saveTimeMillis, settings.travelTimeZoneId) +
                                " • " + DateTimeHelper.formatCompactHijri(saveTimeMillis, settings.travelTimeZoneId)
                        } else {
                            "الخيارات السبعة المعتمدة • لن تُستبدل القراءات السابقة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isRecentAutoFill && latestRecentReading != null) {
                    Surface(
                        color = SukkariTheme.extended.inRange.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "تم جلب آخر قراءة حديثة تلقائياً (${DateTimeHelper.relativeFreshness(latestRecentReading.measuredAtMillis).first}) • يمكنك تعديلها أو حفظها مباشرة.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SukkariTheme.extended.inRange,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = valueText,
                    onValueChange = {
                        valueText = it
                        errorMsg = null
                    },
                    label = { Text("قراءة السكر (${settings.unit.labelAr})") },
                    placeholder = { Text(if (settings.unit.code == "mg/dL") "مثال: 115" else "مثال: 6.4") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    trailingIcon = {
                        if (previewMgDl != null) {
                            val badgeColor = glucoseColorFor(previewMgDl, settings)
                            Surface(
                                color = badgeColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.padding(end = 8.dp),
                            ) {
                                Text(
                                    text = glucoseStatusLabel(previewMgDl, settings),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_slot_value_input"),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "اضغط على خانة القياس للحفظ الفوري:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // STRICTLY the 7 approved table slots — no extra options
                DAILY_TABLE_SLOTS.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { slot ->
                            val highlighted = preselectedPeriod == slot
                            val countInSlot = existingCounts[slot.name] ?: 0
                            Surface(
                                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (highlighted) 2.dp else 1.dp,
                                    color = if (highlighted) MaterialTheme.colorScheme.primary else SukkariTheme.extended.cardBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .clickable { commitToSlot(slot) }
                                    .testTag("quick_slot_${slot.name.lowercase()}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = slot.labelAr,
                                        color = if (highlighted) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (countInSlot > 0) {
                                        Text(
                                            text = "مسجّل ($countInSlot) • سيُضاف",
                                            color = if (highlighted) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.primary,
                                            style = MaterialTheme.typography.labelSmall,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظة اختيارية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("إغلاق")
            }
        },
    )
}

@Composable
fun AddNoteDialog(
    onDismiss: () -> Unit,
    onSave: (text: String, linkedType: String, linkedLabel: String) -> Unit,
) {
    val linkOptions = listOf(
        "NONE" to "ملاحظة عامة",
        "READING" to "مرتبطة بقراءة",
        "MEAL" to "مرتبطة بوجبة",
        "ACTIVITY" to "مرتبطة بنشاط",
        "MEDICATION" to "مرتبطة بدواء",
    )
    var noteText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("NONE") }
    var linkedLabel by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("إضافة ملاحظة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it; errorMsg = null },
                    label = { Text("اكتب ملاحظتك") },
                    placeholder = { Text("مثال: توتر بسيط، أو تغيير موقع الحساس...") },
                    minLines = 3,
                    maxLines = 5,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("add_note_text_input"),
                )
                Text("ربط الملاحظة بحدث:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(linkOptions, key = { it.first }) { (code, label) ->
                        FilterChip(
                            selected = selectedType == code,
                            onClick = { selectedType = code },
                            label = { Text(label) },
                        )
                    }
                }
                if (selectedType != "NONE") {
                    OutlinedTextField(
                        value = linkedLabel,
                        onValueChange = { linkedLabel = it },
                        label = { Text("وصف مختصر للحدث المرتبط (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (noteText.isBlank()) {
                        errorMsg = "يرجى كتابة نص الملاحظة أولاً"
                    } else {
                        onSave(noteText.trim(), selectedType, linkedLabel.trim())
                    }
                },
                modifier = Modifier.testTag("save_note_confirm_button"),
            ) { Text("حفظ الملاحظة") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("إلغاء") }
        },
    )
}

@Composable
fun PinLockScreen(
    onVerify: (String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SukkariTheme.extended.heroStart, SukkariTheme.extended.heroEnd)
                )
            )
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "قفل الخصوصية", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
                Text("سُكّري مقفل للخصوصية", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "أدخل رمز الحماية المحلي للوصول إلى بياناتك الصحية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it; error = false },
                    label = { Text("رمز القفل") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = error,
                    supportingText = if (error) { { Text("الرمز غير صحيح") } } else null,
                    modifier = Modifier.fillMaxWidth().testTag("pin_lock_input"),
                )
                Button(
                    onClick = {
                        if (!onVerify(pin)) {
                            error = true
                            pin = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pin_unlock_button"),
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("فتح التطبيق")
                }
            }
        }
    }
}
