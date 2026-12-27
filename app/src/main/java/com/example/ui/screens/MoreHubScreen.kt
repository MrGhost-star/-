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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SubScreen
import com.example.ui.theme.SukkariTheme

private data class HubMenuEntry(
    val screen: SubScreen,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val cardBg: Color,
    val tag: String,
)

@Composable
fun MoreHubScreen(
    unreadAlertsCount: Int,
    onOpenSubScreen: (SubScreen) -> Unit,
) {
    val ext = SukkariTheme.extended
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val entries = listOf(
        HubMenuEntry(
            SubScreen.CONNECT_LIBRE3,
            "ربط حساس Libre 3 (مباشر)",
            "SUKKARI DIRECT SENSOR CONNECT • جسر Juggluco المحلي وفحص NFC والبلوتوث",
            Icons.Rounded.Sensors, primary, ext.mintCard, "hub_connect_libre3_card",
        ),
        HubMenuEntry(
            SubScreen.GLUCOSE_SCHEDULE,
            "جدول قياسات السكر (7 قياسات)",
            "تقويم يومي، إتمام القياسات، تذكيرات ذكية، ومقارنة أسبوعية",
            Icons.Rounded.CalendarMonth, ext.inRange, ext.sageCard, "hub_glucose_schedule_card",
        ),
        HubMenuEntry(
            SubScreen.ASSISTANT,
            "مساعد سُكّري الذكي (SUKKARI AI)",
            "تحليل القراءات والإجابة بالعربية واللهجة السعودية وفق مصادر MOH وSFDA",
            Icons.Rounded.Info, primary, ext.mintCard, "hub_assistant_card",
        ),
        HubMenuEntry(
            SubScreen.LIBRARY,
            "الموسوعة الطبية دون إنترنت",
            "مكتبة وزارة الصحة السعودية وهيئة الغذاء والدواء للرجوع المحلي",
            Icons.Rounded.Science, ext.inRange, ext.sageCard, "hub_library_card",
        ),
        HubMenuEntry(
            SubScreen.DEVICES,
            "أجهزتي والحساسات الطبية",
            "Libre 2 / 3 / 3 Plus، قارئ، مضخات، أقلام، شرائط وإنذار SFDA",
            Icons.Rounded.Sensors, primary, ext.mintCard, "hub_devices_card",
        ),
        HubMenuEntry(
            SubScreen.SPECIAL_MODES,
            "وضع رمضان والحج والسفر",
            "تنظيم السحور والإفطار وإرشادات الحج والمناطق الزمنية",
            Icons.Rounded.CalendarMonth, ext.apricotText, ext.apricotCard, "hub_special_modes_card",
        ),
        HubMenuEntry(
            SubScreen.FAMILY_SHARING,
            "المتابعة العائلية",
            "مشاركة القراءات والتقارير بموافقة صريحة وتحكم كامل بالصلاحيات",
            Icons.Rounded.Shield, ext.inRange, surface, "hub_family_card",
        ),
        HubMenuEntry(
            SubScreen.SAFETY,
            "مركز سلامتي والطوارئ",
            "وضع أيام المرض (MOH)، الملف الطبي، أرقام 997 / 911 / 937",
            Icons.Rounded.Emergency, ext.urgentLow, ext.dangerContainer, "hub_safety_card",
        ),
        HubMenuEntry(
            SubScreen.ALERTS,
            "التنبيهات والإشعارات",
            "إعدادات الإنذارات الحرجة، سجل التنبيهات، واختبار الإشعار",
            Icons.Rounded.NotificationsActive, ext.apricotText, ext.apricotCard, "hub_alerts_card",
        ),
        HubMenuEntry(
            SubScreen.LABS,
            "التحاليل الطبية والمخبرية",
            "سجل HbA1c ووظائف الكلى والدهون والمقارنة بالمرجع المخبري",
            Icons.Rounded.Science, ext.inRange, surface, "hub_labs_card",
        ),
        HubMenuEntry(
            SubScreen.APPOINTMENTS,
            "المواعيد الطبية",
            "مواعيد الطبيب والتحاليل وقائمة الأسئلة وتبديل الحساس",
            Icons.Rounded.CalendarMonth, ext.apricotText, ext.sandCard.copy(alpha = 0.65f), "hub_appointments_card",
        ),
        HubMenuEntry(
            SubScreen.REPORTS,
            "التقرير الطبي وتصدير PDF",
            "إنشاء ومشاركة تقرير PDF عربي وتصدير CSV محلياً",
            Icons.Rounded.Assessment, primary, ext.sageCard, "hub_reports_card",
        ),
        HubMenuEntry(
            SubScreen.REMINDERS,
            "التذكيرات اليومية",
            "قياس السكر، الوجبات، الأدوية، النشاط، النوم، التحاليل والمستشعر",
            Icons.Rounded.Alarm, primary, surface, "hub_reminders_card",
        ),
        HubMenuEntry(
            SubScreen.SETTINGS,
            "الإعدادات والخصوصية والنسخ المشفر",
            "تنسيق 12/24 ساعة، أهداف MOH، الوحدات، قفل الرمز، والنسخ AES-256",
            Icons.Rounded.Security, ext.stale, ext.sageCard, "hub_settings_card",
        ),
        HubMenuEntry(
            SubScreen.ABOUT,
            "المساعدة وحول سُكّري",
            "المصادر الرسمية (MOH / SFDA)، وعد الخصوصية، ومعلومات الإصدار",
            Icons.Rounded.Info, ext.inRange, ext.mintCard.copy(alpha = 0.65f), "hub_about_card",
        ),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                colors = CardDefaults.cardColors(containerColor = ext.heroStart),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroMid, ext.heroEnd)))
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(Color.White.copy(alpha = 0.06f), radius = size.width * 0.35f, center = Offset(size.width * 0.08f, size.height * 0.2f))
                        drawCircle(ext.apricotAccent.copy(alpha = 0.14f), radius = size.width * 0.2f, center = Offset(size.width * 0.92f, size.height * 0.85f))
                    }
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = ext.apricotAccent, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "المركز الطبي والإعدادات",
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.heroText,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "خصوصية محلية 100% — جميع بياناتك محفوظة داخل جهازك دون خادم مركزي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.heroSubText,
                            )
                        }
                    }
                }
            }
        }
        items(entries) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = entry.cardBg),
                border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.65f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSubScreen(entry.screen) }
                    .testTag(entry.tag),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(entry.icon, contentDescription = entry.title, tint = entry.badgeColor, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            if (entry.screen == SubScreen.ALERTS && unreadAlertsCount > 0) {
                                Surface(color = ext.urgentLow, shape = RoundedCornerShape(50)) {
                                    Text(
                                        "$unreadAlertsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
