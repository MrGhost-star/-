package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.ReminderEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper
import java.util.Locale

private val ReminderCategories = listOf(
    "قياس السكر",
    "الوجبات",
    "الأدوية",
    "النشاط",
    "النوم",
    "التحاليل",
    "المواعيد",
    "المستشعر",
)

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    onSaveReminder: (ReminderEntity) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onTestNotification: (ReminderEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended
    var showAdd by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("الكل") }

    val visibleReminders = remember(reminders, selectedCategory) {
        if (selectedCategory == "الكل") reminders else reminders.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "التذكيرات اليومية",
            subtitle = "تنظيم القياسات والوجبات والأدوية والنوم والحساس",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                        Text(
                            "هذه تذكيرات تنظيمية روتينية فقط، وهي مفصولة بالكامل عن إنذارات انخفاض وارتفاع الجلوكوز الحرجة (CGM).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة تذكير جديد")
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("الكل") + ReminderCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }
            if (visibleReminders.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Alarm,
                        title = "لا توجد تذكيرات في هذا القسم",
                        description = "أضف تذكيراتك الخاصة بقياس السكر أو الأدوية أو الوجبات أو النوم أو التحاليل أو تبديل المستشعر.",
                    )
                }
            } else {
                items(visibleReminders, key = { it.id }) { rem ->
                    val timeStr = String.format(Locale.US, "%02d:%02d", rem.hour, rem.minute)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${rem.category} • $timeStr • ${rem.repeatDaysLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onTestNotification(rem) }) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = "اختبار الإشعار", modifier = Modifier.size(18.dp))
                            }
                            Switch(checked = rem.isEnabled, onCheckedChange = { onToggleReminder(rem) })
                            IconButton(onClick = { onDeleteReminder(rem) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف التذكير", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var category by remember { mutableStateOf(ReminderCategories.first()) }
        var title by remember { mutableStateOf("") }
        var hourText by remember { mutableStateOf("08") }
        var minuteText by remember { mutableStateOf("00") }
        var repeatLabel by remember { mutableStateOf("يومياً") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة تذكير جديد") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 400.dp)) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ReminderCategories) { c ->
                                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            title, { title = it },
                            label = { Text("عنوان التذكير") },
                            placeholder = { Text("مثال: قياس قبل الإفطار") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                hourText, { hourText = it },
                                label = { Text("الساعة (0–23)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                minuteText, { minuteText = it },
                                label = { Text("الدقيقة (0–59)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            repeatLabel, { repeatLabel = it },
                            label = { Text("التكرار (مثال: يومياً / الأحد والثلاثاء)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = DateTimeHelper.normalizeNumericInput(hourText).toIntOrNull()?.coerceIn(0, 23) ?: 8
                    val m = DateTimeHelper.normalizeNumericInput(minuteText).toIntOrNull()?.coerceIn(0, 59) ?: 0
                    val finalTitle = title.trim().ifBlank { "تذكير: $category" }
                    onSaveReminder(
                        ReminderEntity(
                            category = category,
                            title = finalTitle,
                            hour = h,
                            minute = m,
                            repeatDaysLabel = repeatLabel.trim().ifBlank { "يومياً" },
                            isEnabled = true,
                            vibrate = true,
                        )
                    )
                    showAdd = false
                }) { Text("حفظ") }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text("إلغاء") } },
        )
    }
}

@Composable
fun HelpAboutScreen(
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ext = SukkariTheme.extended
    val uriHandler = LocalUriHandler.current
    val sources = listOf(
        Triple("وزارة الصحة السعودية — التوعية بمرض السكري", "مراجع التوعية العامة ونمط الحياة وإدارة السكري.", "https://www.moh.gov.sa/HealthAwareness/EducationalContent/Diseases/Diabetes/Pages/default.aspx"),
        Triple("الهيئة العامة للغذاء والدواء (SFDA)", "معلومات الأجهزة الطبية وسلامة الأدوية والمستشعرات.", "https://www.sfda.gov.sa/"),
        Triple("بوابة التوعية الصحية — وزارة الصحة", "مقالات صحية رسمية محدثة باللغة العربية.", "https://www.moh.gov.sa/HealthAwareness/Pages/default.aspx"),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(
            title = "المساعدة وحول سُكّري",
            subtitle = "الخصوصية والمصادر الرسمية ومعلومات الإصدار",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("سُكّري — الإصدار 2.0", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "نظام صحي شخصي عربي (RTL) لمتابعة السكري وجدول القراءات اليومية والوجبات والأدوية والنوم والأنشطة والتحاليل.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "يعمل هذا التطبيق محلياً بالكامل بتقنية Android الأصلية (Kotlin + Jetpack Compose + Room SQLite) لضمان الأداء العالي والخصوصية التامة دون خادم سحابي.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { SectionHeader("وعد الخصوصية والأمان") }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("• جميع القراءات والملاحظات والسجلات مخزّنة محلياً داخل جهازك فقط.", style = MaterialTheme.typography.bodySmall)
                        Text("• النسخ الاحتياطي محلي ومشفر بتشفير AES-256 بكلمة مرورك.", style = MaterialTheme.typography.bodySmall)
                        Text("• لا يختلق التطبيق قراءات حية لحساس FreeStyle Libre 3 بانتظار التكامل الرسمي المصرح به من Abbott.", style = MaterialTheme.typography.bodySmall)
                        Text("• التطبيق لا يعدل الجرعات ولا يقدّم تشخيصاً طبياً بديلاً عن طبيبك.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { SectionHeader("المصادر الصحية الرسمية") }
            items(sources) { (title, desc, url) ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, ext.cardBorder)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { runCatching { uriHandler.openUri(url) } }) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "فتح الرابط", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("فتح")
                        }
                    }
                }
            }
        }
    }
}
