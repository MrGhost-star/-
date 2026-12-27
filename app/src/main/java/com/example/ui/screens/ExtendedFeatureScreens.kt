package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.AlertRecordEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.prefs.UserSettings
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

data class OfficialDeviceModel(
    val id: String,
    val name: String,
    val category: String,
    val manufacturer: String,
    val storageNote: String,
    val usageNote: String,
    val safetyWarning: String,
    val integrationStatus: String,
    val icon: ImageVector,
)

object OfficialDeviceCatalog {
    val models = listOf(
        OfficialDeviceModel(
            id = "libre_2",
            name = "FreeStyle Libre 2",
            category = "مستشعر جلوكوز مستمر",
            manufacturer = "Abbott",
            storageNote = "يُحفظ في درجة حرارة الغرفة وفق النشرة (4°م – 25°م)، وبعيداً عن الرطوبة والحرارة العالية.",
            usageNote = "مدة الاستخدام المعتادة حتى 14 يوماً مع فترة إحماء أولية. يتطلب مسح/تطبيق الشركة الرسمي المعتمد.",
            safetyWarning = "راجع جهاز قياس الدم المنزلي عند عدم تطابق الأعراض مع القراءة. لا توجد بيانات اتصال مباشر داخل سُكّري دون تكامل مصرح به.",
            integrationStatus = "بانتظار تكامل رسمي / يدعم الاستيراد اليدوي أو CSV",
            icon = Icons.Rounded.Sensors,
        ),
        OfficialDeviceModel(
            id = "libre_3",
            name = "FreeStyle Libre 3",
            category = "مستشعر جلوكوز مستمر",
            manufacturer = "Abbott",
            storageNote = "يُحفظ بين 4°م و25°م في عبوته الأصلية قبل التفعيل.",
            usageNote = "يرسل قراءات مستمرة لتطبيقه الرسمي المعتمد حتى 14 يوماً.",
            safetyWarning = "راجع بطاقة إنذار SFDA (SA-18-10-26-1594) في أعلى صفحة الأجهزة للتحقق الرسمي.",
            integrationStatus = "بانتظار تكامل Abbott الرسمي المصرح به / يدعم استيراد CSV",
            icon = Icons.Rounded.Sensors,
        ),
        OfficialDeviceModel(
            id = "libre_3_plus",
            name = "FreeStyle Libre 3 Plus",
            category = "مستشعر جلوكوز مستمر",
            manufacturer = "Abbott",
            storageNote = "يُحفظ في عبوته الأصلية بعيداً عن التجميد أو الحرارة المباشرة.",
            usageNote = "مصمم للاستخدام حتى 15 يوماً عبر تطبيقه الرسمي المعتمد.",
            safetyWarning = "لا تتجاهل الأعراض الجسدية عند اختلاف قراءة الحساس؛ تحقق بجهاز الدم المنزلي عند الحاجة.",
            integrationStatus = "بانتظار تكامل Abbott الرسمي المصرح به / يدعم استيراد CSV",
            icon = Icons.Rounded.Sensors,
        ),
        OfficialDeviceModel(
            id = "libre_reader",
            name = "قارئ المستشعر (Reader)",
            category = "قارئ مستشعرات",
            manufacturer = "الشركة المصنعة",
            storageNote = "يُحفظ في مكان جاف وبعيداً عن السقوط والحرارة العالية.",
            usageNote = "يستخدم لقراءة بيانات المستشعر وحفظ السجل وتصديره عند توفر كابل أو برنامج رسمي.",
            safetyWarning = "تحقق من شحن البطارية ودقة الوقت والتاريخ داخل القارئ.",
            integrationStatus = "تصدير البيانات عبر الكمبيوتر ثم الاستيراد اليدوي أو CSV",
            icon = Icons.Rounded.Info,
        ),
        OfficialDeviceModel(
            id = "glucometer",
            name = "أجهزة قياس السكر المنزلية",
            category = "جهاز قياس دم منزلي",
            manufacturer = "شركات معتمدة لدى SFDA",
            storageNote = "تحفظ في علبة نظيفة وجافة بعيداً عن الحرارة المباشرة.",
            usageNote = "يُغسل اليد جيداً قبل القياس باستخدام شرائط صالحة لنفس الطراز.",
            safetyWarning = "مرجع أساسي للتحقق من الأعراض عند الشك في قراءة المستشعر المستمر.",
            integrationStatus = "تسجيل يدوي سريع في جدول السكر أو عبر الصوت",
            icon = Icons.Rounded.WaterDrop,
        ),
        OfficialDeviceModel(
            id = "insulin_pump",
            name = "مضخات الإنسولين",
            category = "جهاز إعطاء دواء",
            manufacturer = "شركات معتمدة لدى SFDA",
            storageNote = "تحفظ وفق دليل الشركة المصنعة وحماية المضخة من الماء والصدمات حسب التصنيف.",
            usageNote = "لا يغيّر تطبيق سُكّري أي إعدادات ضخ أو جرعات قاعدية أو تصحيحية إطلاقاً.",
            safetyWarning = "أي تعديل في إعدادات المضخة يتم حصراً عبر الطبيب المعالج أو فريق التثقيف المعتمد.",
            integrationStatus = "سجل معلومات ومتابعة ملاحظات فقط (دون تحكم)",
            icon = Icons.Rounded.MedicalServices,
        ),
        OfficialDeviceModel(
            id = "insulin_pen",
            name = "أقلام الإنسولين",
            category = "أداة حقن",
            manufacturer = "شركات معتمدة لدى SFDA",
            storageNote = "الأقلام غير المفتوحة تُحفظ في الثلاجة (2–8°م) دون تجميد؛ المفتوحة وفق نشرة الدواء الرسمية.",
            usageNote = "تستخدم إبرة جديدة لكل حقنة وتُتلف بأمان في حاوية الأدوات الحادة.",
            safetyWarning = "لا تحفظ الأقلام في السيارة أو تحت الشمس المباشرة في أجواء المملكة.",
            integrationStatus = "يمكن تتبع سجل الالتزام فقط في قسم الأدوية",
            icon = Icons.Rounded.Vaccines,
        ),
        OfficialDeviceModel(
            id = "test_strips",
            name = "شرائط قياس السكر",
            category = "مستلزمات قياس",
            manufacturer = "مطابقة لنفس الجهاز",
            storageNote = "تُغلق العبوة بإحكام فور الاستخدام وتحفظ في مكان بارد وجاف دون رطوبة.",
            usageNote = "تحقق دائماً من تاريخ الصلاحية قبل القياس.",
            safetyWarning = "الشرائط المنتهية أو المعرضة للحرارة قد تعطي قراءات غير دقيقة.",
            integrationStatus = "متابعة التوفر ضمن الملاحظات والتذكيرات",
            icon = Icons.Rounded.Shield,
        ),
    )
}

@Composable
fun OfficialDeviceCatalogSection() {
    val ext = SukkariTheme.extended
    var selectedDevice by remember { mutableStateOf<OfficialDeviceModel?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("دليل الأجهزة والمستلزمات الطبية")
        Text(
            "اضغط على أي جهاز لعرض ملاحظات الاستخدام والتخزين والتحذيرات وحالة التكامل الفعلية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OfficialDeviceCatalog.models.forEach { device ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedDevice = device },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.mintCard),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(device.icon, contentDescription = device.name, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${device.category} • ${device.manufacturer}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    selectedDevice?.let { d ->
        AlertDialog(
            onDismissRequest = { selectedDevice = null },
            title = { Text(d.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("التصنيف: ${d.category} (${d.manufacturer})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Text("الاستخدام: ${d.usageNote}", style = MaterialTheme.typography.bodySmall)
                    Text("التخزين: ${d.storageNote}", style = MaterialTheme.typography.bodySmall)
                    Surface(color = ext.apricotCard, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            "تحذير السلامة: ${d.safetyWarning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.apricotText,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    Text(
                        "حالة التكامل داخل سُكّري: ${d.integrationStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDevice = null }) { Text("إغلاق") }
            },
        )
    }
}

@Composable
fun SpecialModesScreen(
    settings: UserSettings,
    onSetRamadanMode: (Boolean) -> Unit,
    onSetTimeZone: (String) -> Unit,
    onOpenSafety: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("وضع رمضان والحج والسفر", "تنظيم المتابعة دون قرارات طبية منفردة", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(color = ext.apricotCard, shape = RoundedCornerShape(16.dp)) {
                    Text(
                        "تنبيه طبي مهم: قرار صلاحية الصيام أو تعديل الأدوية خلال رمضان أو السفر أو الحج يحدده طبيبك المعالج فقط بناءً على حالتك الصحية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.apricotText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (settings.ramadanModeEnabled) ext.mintCard else MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (settings.ramadanModeEnabled) ext.brandGreen else ext.cardBorder),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Bedtime, null, tint = MaterialTheme.colorScheme.primary)
                                Text("وضع رمضان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Switch(
                                checked = settings.ramadanModeEnabled,
                                onCheckedChange = onSetRamadanMode,
                                modifier = Modifier.testTag("ramadan_mode_switch"),
                            )
                        }
                        Text(
                            "• متابعة قراءات السحور وقبل الإفطار وبعده بساعتين.\n• تذكير بأوقات القياس المعتمدة مع طبيبك.\n• الانتباه لأعراض الهبوط أو الجفاف الشديد كسبب لمراجعة الطبيب فوراً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DirectionsWalk, null, tint = ext.inRange)
                            Text("إرشادات الحج والعمرة والمشي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "• احرص على شرب الماء بانتظام وحمل وجبة سريعة للهبوط حسب خطة طبيبك.\n• افحص القدمين يومياً واستخدم حذاءً مريحاً ومغلقاً.\n• احفظ الإنسولين في حافظة تبريد مناسبة بعيداً عن الشمس المباشرة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Flight, null, tint = MaterialTheme.colorScheme.primary)
                            Text("وضع السفر وتغيّر التوقيت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("اختر المنطقة الزمنية الحالية لمحاذاة منحنى 24 ساعة وتوقيت القياسات:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Asia/Riyadh" to "الرياض", "Asia/Dubai" to "دبي", "Europe/London" to "لندن").forEach { (id, lbl) ->
                                FilterChip(
                                    selected = settings.travelTimeZoneId == id,
                                    onClick = { onSetTimeZone(id) },
                                    label = { Text(lbl) },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = onOpenSafety,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Icon(Icons.Rounded.Shield, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("فتح إرشادات أيام المرض والطوارئ (997 / 937)")
                }
            }
        }
    }
}

@Composable
fun FamilySharingScreen(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    alerts: List<AlertRecordEntity>,
    onUpdateConsent: (Boolean, Boolean, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val ext = SukkariTheme.extended

    val last24h = remember(readings) {
        val cutoff = System.currentTimeMillis() - 24L * 3600_000L
        readings.filter { it.measuredAtMillis >= cutoff }
    }
    val stats = remember(last24h, settings) { GlucoseAnalyticsEngine.computeStats(last24h, settings) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubScreenTopBar("المتابعة العائلية والمشاركة", "تحكم كامل وموافقة صريحة", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = ext.mintCard), shape = RoundedCornerShape(20.dp)) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "المشاركة السحابية الفورية تتطلب خادماً صحياً مصرحاً به غير متصل حالياً. يمكنك هنا التحكم بالصلاحيات وإرسال ملخص فوري عبر تطبيقات المشاركة بموافقتك.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ShareToggleRow("مشاركة ملخص القراءات الأخيرة", settings.familyShareReadings) {
                            onUpdateConsent(it, settings.familyShareAlerts, settings.familyShareReports)
                        }
                        ShareToggleRow("تضمين تنبيهات الهبوط/الارتفاع", settings.familyShareAlerts) {
                            onUpdateConsent(settings.familyShareReadings, it, settings.familyShareReports)
                        }
                        ShareToggleRow("تضمين مؤشرات التقارير (TIR والمتوسط)", settings.familyShareReports) {
                            onUpdateConsent(settings.familyShareReadings, settings.familyShareAlerts, it)
                        }
                    }
                }
            }
            item {
                val canShare = settings.familyShareReadings || settings.familyShareAlerts || settings.familyShareReports
                Button(
                    enabled = canShare,
                    onClick = {
                        val sb = StringBuilder("ملخص متابعة سُكّري (بموافقة المستخدم)\n")
                        sb.append("التاريخ: ${DateTimeHelper.formatShortDateTime(System.currentTimeMillis(), settings.travelTimeZoneId, settings.use24HourFormat)}\n")
                        if (settings.familyShareReadings) {
                            val latest = readings.maxByOrNull { it.measuredAtMillis }
                            if (latest != null) {
                                sb.append("آخر قراءة: ${settings.unit.format(latest.valueMgDl)} ${settings.unit.code} (${DateTimeHelper.formatTime(latest.measuredAtMillis, settings.travelTimeZoneId, settings.use24HourFormat)})\n")
                            } else {
                                sb.append("لا توجد قراءات مسجلة حالياً.\n")
                            }
                        }
                        if (settings.familyShareReports) {
                            sb.append("عدد قراءات آخر 24 س: ${stats.count}\n")
                            stats.averageMgDl?.let { sb.append("متوسط 24 س: ${settings.unit.format(it)} ${settings.unit.code}\n") }
                            stats.tirPercent?.let { sb.append("الوقت في النطاق TIR: ${it.toInt()}%\n") }
                        }
                        if (settings.familyShareAlerts) {
                            val recentUnread = alerts.filter { !it.isRead }.take(3)
                            sb.append("التنبيهات غير المقروءة: ${recentUnread.size}\n")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, sb.toString())
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة ملخص سُكّري"))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("family_share_summary_button"),
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مشاركة ملخص الآن مع من تثق به")
                }
            }
            if (settings.familyShareReadings || settings.familyShareAlerts || settings.familyShareReports) {
                item {
                    TextButton(
                        onClick = { onUpdateConsent(false, false, false) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("إلغاء جميع صلاحيات المشاركة فوراً", color = ext.low)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
