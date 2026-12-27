package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.db.ActivityLogEntity
import com.example.data.db.GlucoseReadingEntity
import com.example.data.db.MealEntity
import com.example.data.db.MedicationEntity
import com.example.data.db.MedicationLogEntity
import com.example.data.db.SleepLogEntity
import com.example.data.db.SymptomLogEntity
import com.example.data.model.ActivityIntensity
import com.example.data.model.ActivityType
import com.example.data.model.MealType
import com.example.data.prefs.UserSettings
import com.example.data.reference.FoodReferenceItem
import com.example.data.reference.SaudiFoodDatabase
import com.example.domain.analytics.GlucoseAnalyticsEngine
import com.example.domain.sensor.Libre3ReadingSelection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SukkariTheme
import com.example.util.DateTimeHelper

@Composable
fun LogScreen(
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    medications: List<MedicationEntity>,
    medLogs: List<MedicationLogEntity>,
    activities: List<ActivityLogEntity>,
    symptoms: List<SymptomLogEntity>,
    sleepLogs: List<SleepLogEntity>,
    onSaveMeal: (String, MealType, String, Double, Double, Double, Double, Double, String?, String) -> Unit,
    onToggleMealFavorite: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit,
    onSaveMedication: (MedicationEntity) -> Unit,
    onLogMedication: (MedicationEntity, String) -> Unit,
    onDeleteMedication: (MedicationEntity) -> Unit,
    onSaveActivity: (ActivityType, Int, ActivityIntensity, String) -> Unit,
    onDeleteActivity: (ActivityLogEntity) -> Unit,
    onSaveSymptom: (String, Int, Int, String) -> Unit,
    onDeleteSymptom: (SymptomLogEntity) -> Unit,
    onSaveSleep: (String, String, Int, Int, String) -> Unit,
    onDeleteSleep: (SleepLogEntity) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PrimaryTabRow(
            selectedTabIndex = selectedSubTab.coerceIn(0, 4),
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("الوجبات", "الأدوية", "النشاط", "الأعراض", "النوم").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { onSelectSubTab(idx) },
                    text = {
                        Text(
                            title,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selectedSubTab == idx) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    modifier = Modifier.testTag("log_tab_$idx"),
                )
            }
        }
        when (selectedSubTab) {
            0 -> MealsTabContent(settings, readings, meals, onSaveMeal, onToggleMealFavorite, onDeleteMeal)
            1 -> MedicationsTabContent(settings, medications, medLogs, onSaveMedication, onLogMedication, onDeleteMedication)
            2 -> ActivityTabContent(settings, readings, activities, onSaveActivity, onDeleteActivity)
            3 -> SymptomsTabContent(settings, symptoms, onSaveSymptom, onDeleteSymptom)
            else -> SleepTabContent(settings, sleepLogs, readings, onSaveSleep, onDeleteSleep)
        }
    }
}

@Composable
private fun MealsTabContent(
    settings: UserSettings,
    readings: List<GlucoseReadingEntity>,
    meals: List<MealEntity>,
    onSaveMeal: (String, MealType, String, Double, Double, Double, Double, Double, String?, String) -> Unit,
    onToggleMealFavorite: (MealEntity) -> Unit,
    onDeleteMeal: (MealEntity) -> Unit,
) {
    val ext = SukkariTheme.extended
    var showAddDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var prefillItem by remember { mutableStateOf<FoodReferenceItem?>(null) }

    val sensorReadings = remember(readings) { Libre3ReadingSelection.sensorOnly(readings) }
    val impacts = remember(meals, sensorReadings) {
        GlucoseAnalyticsEngine.computeMealImpact(meals, sensorReadings)
    }
    val todayStart = remember(settings.travelTimeZoneId) {
        DateTimeHelper.startOfDayMillis(System.currentTimeMillis(), settings.travelTimeZoneId)
    }
    val todayMeals = remember(meals, todayStart) {
        meals.filter { it.timestampMillis >= todayStart }
    }
    val todayCarbs = remember(todayMeals) { todayMeals.sumOf { it.carbsGrams } }
    val todayCalories = remember(todayMeals) { todayMeals.sumOf { it.calories } }
    val todaySensorLinkedMeals = remember(impacts, todayStart) {
        impacts.count {
            it.meal.timestampMillis >= todayStart &&
                (it.preReading != null || it.postReading != null)
        }
    }
    val filteredCatalog = remember(search, selectedCategory) {
        SaudiFoodDatabase.items.filter {
            (selectedCategory == "الكل" || it.categoryAr == selectedCategory) &&
                (search.isBlank() || it.nameAr.contains(search, true))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("nutrition_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "nutrition_hero") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = ext.heroStart),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                                .background(ext.heroText.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Restaurant, null, tint = ext.apricotAccent, modifier = Modifier.size(23.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("تغذيتك اليوم", style = MaterialTheme.typography.titleLarge, color = ext.heroText, fontWeight = FontWeight.Bold)
                            Text(
                                "وجباتك مع سجل قراءات حساس Libre 3",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.heroSubText,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        NutritionHeroMetric("الوجبات", todayMeals.size.toString(), ext.heroText)
                        NutritionHeroMetric("الكربوهيدرات", todayCarbs.toInt().toString() + " جم", ext.apricotAccent)
                        NutritionHeroMetric("السعرات", todayCalories.toInt().toString(), ext.heroText)
                        NutritionHeroMetric("قراءات مرتبطة", todaySensorLinkedMeals.toString(), ext.heroSubText)
                    }
                    Text(
                        "الارتباط بقراءات الحساس يظهر عند توفر قراءة قبل الوجبة أو بعدها. التزامن الزمني لا يثبت السببية.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.heroSubText,
                    )
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { prefillItem = null; showAddDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("add_meal_manual_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إضافة وجبة")
                }
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("ابحث في الأطعمة السعودية والخليجية...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("nutrition_food_search"),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SaudiFoodDatabase.categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                    )
                }
            }
        }
        if (search.isNotBlank() || selectedCategory != "الكل") {
            item { SectionHeader("نتائج قاعدة الطعام (${filteredCatalog.size})") }
            items(filteredCatalog.take(15)) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().clickable {
                        prefillItem = item
                        showAddDialog = true
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${item.servingLabel} • ${item.carbsGrams.toInt()} جم كارب • ${item.calories.toInt()} سعرة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            item { SectionHeader("أطعمة سعودية وخليجية سريعة") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(SaudiFoodDatabase.items.take(10)) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ext.sageCard.copy(alpha = 0.90f)),
                            border = BorderStroke(1.dp, ext.cardBorder.copy(alpha = 0.65f)),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                            modifier = Modifier.width(154.dp).clickable {
                                prefillItem = item
                                showAddDialog = true
                            },
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.nameAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text("${item.carbsGrams.toInt()} جم كارب", style = MaterialTheme.typography.labelMedium, color = ext.apricotText, fontWeight = FontWeight.Bold)
                                Text("${item.calories.toInt()} سعرة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("وجباتك المسجلة (${meals.size})") }
        if (meals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Restaurant,
                    title = "لا توجد وجبات مسجلة بعد",
                    description = "اختر طعاماً من القائمة السعودية أعلاه أو أضف وجبتك يدوياً مع خيار إرفاق صورة.",
                )
            }
        } else {
            items(impacts) { impact ->
                val m = impact.meal
                val typeLabel = runCatching { MealType.valueOf(m.mealType).labelAr }.getOrDefault(m.mealType)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!m.photoUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = m.photoUri,
                                    contentDescription = m.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.small),
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(ext.goldContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Restaurant, null, tint = ext.gold, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "$typeLabel • ${DateTimeHelper.formatShortDateTime(m.timestampMillis, settings.travelTimeZoneId)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onToggleMealFavorite(m) }) {
                                Icon(
                                    if (m.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "مفضلة",
                                    tint = if (m.isFavorite) ext.urgentLow else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = {
                                onSaveMeal(
                                    m.name,
                                    runCatching { MealType.valueOf(m.mealType) }.getOrDefault(MealType.SNACK),
                                    m.itemsSummary, m.carbsGrams, m.calories, m.proteinGrams, m.fatGrams, m.fiberGrams,
                                    m.photoUri, "تكرار وجبة سابقة"
                                )
                            }) {
                                Icon(Icons.Rounded.Replay, contentDescription = "تكرار الوجبة", modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteMeal(m) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "كربوهيدرات: ${m.carbsGrams.toInt()} جم • سعرات: ${m.calories.toInt()} • بروتين: ${m.proteinGrams.toInt()} جم • دهون: ${m.fatGrams.toInt()} جم • ألياف: ${m.fiberGrams.toInt()} جم",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (impact.preReading != null || impact.postReading != null) {
                            Surface(color = ext.mintCard.copy(alpha = 0.72f), shape = MaterialTheme.shapes.small) {
                                Text(
                                    text = buildString {
                                        append("ارتباط زمني بقراءات Libre 3: ")
                                        impact.preReading?.let { append("قبل الوجبة ${settings.unit.format(it.valueMgDl)} ") }
                                        impact.postReading?.let { append("• بعدها ${settings.unit.format(it.valueMgDl)} ") }
                                        impact.deltaMgDl?.let {
                                            val sign = if (it >= 0) "+" else ""
                                            append("• التغير ${sign}${settings.unit.format(it)} ")
                                        }
                                        append("— تزامن فقط وليس إثباتًا لسببية الوجبة.")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    "لا تتوفر قراءة Libre 3 مناسبة حول وقت هذه الوجبة.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMealDialog(
            prefill = prefillItem,
            onDismiss = { showAddDialog = false },
            onSave = { name, type, summary, carbs, kcal, pro, fat, fib, photo, notes ->
                onSaveMeal(name, type, summary, carbs, kcal, pro, fat, fib, photo, notes)
                showAddDialog = false
            },
        )
    }
}


@Composable
private fun NutritionHeroMetric(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.82f), maxLines = 1)
    }
}

@Composable
private fun AddMealDialog(
    prefill: FoodReferenceItem?,
    onDismiss: () -> Unit,
    onSave: (String, MealType, String, Double, Double, Double, Double, Double, String?, String) -> Unit,
) {
    var name by remember { mutableStateOf(prefill?.nameAr ?: "") }
    var mealType by remember { mutableStateOf(MealType.LUNCH) }
    var multiplier by remember { mutableDoubleStateOf(1.0) }
    var carbs by remember { mutableStateOf(prefill?.carbsGrams?.toInt()?.toString() ?: "0") }
    var calories by remember { mutableStateOf(prefill?.calories?.toInt()?.toString() ?: "0") }
    var protein by remember { mutableStateOf(prefill?.proteinGrams?.toInt()?.toString() ?: "0") }
    var fat by remember { mutableStateOf(prefill?.fatGrams?.toInt()?.toString() ?: "0") }
    var fiber by remember { mutableStateOf(prefill?.fiberGrams?.toInt()?.toString() ?: "0") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> photoUri = uri?.toString() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل وجبة") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم الوجبة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MealType.entries) { mt ->
                            FilterChip(selected = mealType == mt, onClick = { mealType = mt }, label = { Text(mt.labelAr) })
                        }
                    }
                }
                if (prefill != null) {
                    item {
                        Text("الحصة: ${prefill.servingLabel}", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5, 1.0, 1.5, 2.0).forEach { m ->
                                FilterChip(
                                    selected = multiplier == m,
                                    onClick = {
                                        multiplier = m
                                        carbs = (prefill.carbsGrams * m).toInt().toString()
                                        calories = (prefill.calories * m).toInt().toString()
                                        protein = (prefill.proteinGrams * m).toInt().toString()
                                        fat = (prefill.fatGrams * m).toInt().toString()
                                        fiber = (prefill.fiberGrams * m).toInt().toString()
                                    },
                                    label = { Text("${m}x") },
                                )
                            }
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = carbs, onValueChange = { carbs = it },
                            label = { Text("كارب (جم)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = calories, onValueChange = { calories = it },
                            label = { Text("سعرات") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = protein, onValueChange = { protein = it },
                            label = { Text("بروتين") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = fat, onValueChange = { fat = it },
                            label = { Text("دهون") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = fiber, onValueChange = { fiber = it },
                            label = { Text("ألياف") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri == null) "إرفاق صورة للوجبة (اختياري)" else "تم إرفاق الصورة — اضغط للتغيير")
                    }
                    if (photoUri != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "ملاحظة خصوصية: تعمل الصور محلياً دون رفعها للسحابة. يرجى تأكيد الكميات والقيم الغذائية يدوياً.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name, mealType, prefill?.servingLabel ?: "إدخال يدوي",
                            DateTimeHelper.normalizeNumericInput(carbs).toDoubleOrNull() ?: 0.0,
                            DateTimeHelper.normalizeNumericInput(calories).toDoubleOrNull() ?: 0.0,
                            DateTimeHelper.normalizeNumericInput(protein).toDoubleOrNull() ?: 0.0,
                            DateTimeHelper.normalizeNumericInput(fat).toDoubleOrNull() ?: 0.0,
                            DateTimeHelper.normalizeNumericInput(fiber).toDoubleOrNull() ?: 0.0,
                            photoUri, notes,
                        )
                    }
                },
            ) { Text("حفظ الوجبة") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("إلغاء") } },
    )
}
