package com.fitpulse.ai.ui.screens.nutrition

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.data.model.FoodItemEntity
import com.fitpulse.ai.data.model.FoodLogEntity
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.domain.HealthCalculators
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.*
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun NutritionScreen(
    viewModel: FitPulseViewModel,
    initialTab: Int = 0
) {
    val colors = FitPulseColors.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Diary", "AI Scan", "Hydration", "BMI")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Nutrition & Health", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text("Food diary, Pakistani & global database, AI photo scan, hydration & calculators", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.card)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) colors.accent else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = if (active) colors.onAccent else colors.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> FoodDiaryTab(viewModel)
                1 -> AiFoodCaptureTab(viewModel)
                2 -> HydrationTrackerTab(viewModel)
                else -> BmiAndEnergyTab(viewModel)
            }
        }
    }
}

@Composable
private fun FoodDiaryTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val uid by viewModel.activeUid.collectAsState()
    val user by viewModel.currentUser.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val dateKey by viewModel.selectedNutritionDate.collectAsState()
    val todayLogs by viewModel.foodLogsForSelectedDate.collectAsState()
    val foodDb by viewModel.foodItems.collectAsState()
    val nutritionRecords by viewModel.nutritionRecords.collectAsState()

    var showFoodPickerForMeal by remember { mutableStateOf<String?>(null) }
    var showCreateCustomFood by remember { mutableStateOf(false) }
    var foodLogToDelete by remember { mutableStateOf<FoodLogEntity?>(null) }

    val totalCal = todayLogs.sumOf { it.calories }
    val totalP = todayLogs.sumOf { it.proteinG }
    val totalC = todayLogs.sumOf { it.carbsG }
    val totalF = todayLogs.sumOf { it.fatG }
    val totalFiber = todayLogs.sumOf { it.fiberG }
    val totalSugar = todayLogs.sumOf { it.sugarG }
    val isMinor = (user?.age ?: 24) in 1..17
    val calTarget = if (isMinor) 0 else (prefs?.dailyCalorieTarget ?: 0).let { if (it > 0) it else 2200 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DisclaimerBanner(
                text = if (isMinor) {
                    "Under-18 Balanced Nutrition Mode: Showing nourishing meal & macro estimates without restrictive calorie targets."
                } else {
                    "Nutrition values are estimates based on standard serving databases and homemade meal approximations, not exact laboratory measurements."
                }
            )
        }

        // Daily Calorie & Macro Summary Card
        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Daily Summary • ${DateUtils.shortLabelForDateKey(dateKey)}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    TextButton(onClick = { showCreateCustomFood = true }) {
                        Text("+ Custom Food", color = colors.accent)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AnimatedCircularRing(
                        progress = if (calTarget > 0) totalCal / calTarget.toFloat() else (totalCal / 2000f),
                        centerLabel = "$totalCal",
                        centerSubLabel = if (calTarget > 0) "/ $calTarget kcal" else "kcal est.",
                        size = 104.dp
                    )
                    MacroDonutChart(
                        proteinG = totalP.toFloat(),
                        carbsG = totalC.toFloat(),
                        fatG = totalF.toFloat(),
                        size = 96.dp,
                        showLegend = false
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MacroLegendRow("Protein", "${totalP.toInt()} g", MacroProteinColor)
                    MacroLegendRow("Carbs", "${totalC.toInt()} g", MacroCarbsColor)
                    MacroLegendRow("Fat", "${totalF.toInt()} g", MacroFatColor)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Fiber: ${totalFiber.toInt()} g", style = MaterialTheme.typography.labelMedium, color = MacroFiberColor)
                    Text("Sugar: ${totalSugar.toInt()} g", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Text("${todayLogs.size} entries", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                }
            }
        }

        // Meal Sections (Breakfast, Lunch, Dinner, Snacks)
        listOf("Breakfast", "Lunch", "Dinner", "Snacks").forEach { mealType ->
            item {
                val mealLogs = todayLogs.filter { it.mealType.equals(mealType, true) }
                val mealKcal = mealLogs.sumOf { it.calories }
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(mealType, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("$mealKcal kcal est.", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        }
                        FilledTonalButton(onClick = { showFoodPickerForMeal = mealType }) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                    if (mealLogs.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No items logged for $mealType yet.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        mealLogs.forEach { log ->
                            HorizontalDivider(color = colors.border.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.foodName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(
                                        "${log.servingDescription} • ${log.calories} kcal • P ${log.proteinG.toInt()}g C ${log.carbsG.toInt()}g F ${log.fatG.toInt()}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                IconButton(onClick = { foodLogToDelete = log }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Nutrition Trend Chart
        item {
            val last7 = (6 downTo 0).map { offset ->
                val dk = DateUtils.daysAgoKey(offset)
                val rec = nutritionRecords.firstOrNull { it.dateKey == dk }
                ChartBarPoint(DateUtils.dayShortForDateKey(dk), (rec?.totalCalories ?: 0).toFloat())
            }
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("7-Day Estimated Calorie Trend", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                InteractiveBarChart(points = last7, height = 130.dp)
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    // Searchable Pakistani & Global Food Database Picker Dialog
    showFoodPickerForMeal?.let { meal ->
        FoodDatabasePickerDialog(
            mealType = meal,
            foodItems = foodDb,
            onDismiss = { showFoodPickerForMeal = null },
            onSelectFood = { item, multiplier ->
                viewModel.logFoodEntry(
                    FoodLogEntity(
                        userId = uid ?: "guest_demo_user",
                        dateKey = dateKey,
                        mealType = meal,
                        foodName = item.name,
                        servingDescription = "${multiplier}× ${item.servingSize}",
                        servingsMultiplier = multiplier,
                        calories = (item.calories * multiplier).toInt(),
                        proteinG = item.proteinG * multiplier,
                        carbsG = item.carbsG * multiplier,
                        fatG = item.fatG * multiplier,
                        fiberG = item.fiberG * multiplier,
                        sugarG = item.sugarG * multiplier,
                        source = "database",
                        isEstimate = item.isEstimate
                    )
                )
                showFoodPickerForMeal = null
            }
        )
    }

    if (showCreateCustomFood) {
        CreateCustomFoodDialog(
            userId = uid ?: "guest_demo_user",
            onDismiss = { showCreateCustomFood = false },
            onSave = { item ->
                viewModel.saveCustomFood(item)
                showCreateCustomFood = false
            }
        )
    }

    foodLogToDelete?.let { entry ->
        ConfirmDeleteDialog(
            title = "Remove Food Entry?",
            message = "Delete \"${entry.foodName}\" from ${entry.mealType}?",
            onConfirm = { viewModel.deleteFoodEntry(entry); foodLogToDelete = null },
            onDismiss = { foodLogToDelete = null }
        )
    }
}

@Composable
private fun FoodDatabasePickerDialog(
    mealType: String,
    foodItems: List<FoodItemEntity>,
    onDismiss: () -> Unit,
    onSelectFood: (FoodItemEntity, Double) -> Unit
) {
    val colors = FitPulseColors.current
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var chosenItem by remember { mutableStateOf<FoodItemEntity?>(null) }
    var servingsStr by remember { mutableStateOf("1.0") }

    val filtered = remember(foodItems, search, category) {
        foodItems.filter { item ->
            val matchesQuery = search.isBlank() || item.name.contains(search, true) || item.brand.contains(search, true) || item.category.contains(search, true)
            val matchesCat = when (category) {
                "All" -> true
                "Pakistani" -> item.isRegionalPakistani
                else -> item.category.equals(category, true)
            }
            matchesQuery && matchesCat
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Add to $mealType", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (chosenItem != null) {
                    val item = chosenItem!!
                    val mult = servingsStr.toDoubleOrNull()?.coerceIn(0.25, 10.0) ?: 1.0
                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = colors.accent)
                    Text("Base serving: ${item.servingSize}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    OutlinedTextField(
                        value = servingsStr,
                        onValueChange = { servingsStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Servings Multiplier (e.g. 1, 1.5, 2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Estimated: ${(item.calories * mult).toInt()} kcal • P ${(item.proteinG * mult).toInt()}g • C ${(item.carbsG * mult).toInt()}g • F ${(item.fatG * mult).toInt()}g",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = { chosenItem = null }) { Text("← Pick Another Food", color = colors.textSecondary) }
                } else {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search Roti, Daal, Biryani, Chicken, Eggs...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SeedData.foodCategories) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 290.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.bgSecondary)
                                    .clickable { chosenItem = item; servingsStr = "1.0" }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(
                                        "${item.servingSize} • P ${item.proteinG.toInt()}g C ${item.carbsG.toInt()}g F ${item.fatG.toInt()}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Text("${item.calories} kcal", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (chosenItem != null) {
                TextButton(onClick = {
                    val mult = servingsStr.toDoubleOrNull()?.coerceIn(0.25, 10.0) ?: 1.0
                    onSelectFood(chosenItem!!, mult)
                }) { Text("Save to $mealType", color = colors.accent, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = colors.textSecondary) } }
    )
}

@Composable
private fun CreateCustomFoodDialog(
    userId: String,
    onDismiss: () -> Unit,
    onSave: (FoodItemEntity) -> Unit
) {
    val colors = FitPulseColors.current
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Prepared meals") }
    var serving by remember { mutableStateOf("1 serving") }
    var cal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text("Create Custom Food", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Food Name *") }, singleLine = true)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand / Homemade") }, singleLine = true)
                OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving Size *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cal, onValueChange = { cal = it.filter { c -> c.isDigit() } }, label = { Text("kcal *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = protein, onValueChange = { protein = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Protein g") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Carbs g") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fat, onValueChange = { fat = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fat g") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = fiber, onValueChange = { fiber = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fiber g (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (cal.toIntOrNull() ?: 0) > 0,
                onClick = {
                    onSave(
                        FoodItemEntity(
                            userId = userId,
                            name = name.trim(),
                            brand = brand.trim(),
                            category = category,
                            servingSize = serving.trim(),
                            calories = cal.toIntOrNull() ?: 0,
                            proteinG = protein.toDoubleOrNull() ?: 0.0,
                            carbsG = carbs.toDoubleOrNull() ?: 0.0,
                            fatG = fat.toDoubleOrNull() ?: 0.0,
                            fiberG = fiber.toDoubleOrNull() ?: 0.0,
                            isCustom = true
                        )
                    )
                }
            ) { Text("Add Food", color = colors.accent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } }
    )
}

/**
 * AI Food Image Recognition Workflow:
 * Capture / Upload meal photo -> Secure Gemini Vision request (when API key set) ->
 * Review & Editable Nutrition Verification -> NEVER auto-saves until user taps Confirm & Save!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiFoodCaptureTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val uid by viewModel.activeUid.collectAsState()
    val dateKey by viewModel.selectedNutritionDate.collectAsState()
    val candidates by viewModel.foodVisionCandidates.collectAsState()
    val visionStatus by viewModel.foodVisionStatus.collectAsState()
    val isAnalyzing by viewModel.isAnalyzingFood.collectAsState()

    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedMealType by remember { mutableStateOf("Lunch") }

    // Editable review form (pre-filled when AI returns candidate, or manual entry)
    var editName by remember { mutableStateOf("") }
    var editServing by remember { mutableStateOf("1 estimated serving") }
    var editCalories by remember { mutableStateOf("") }
    var editProtein by remember { mutableStateOf("") }
    var editCarbs by remember { mutableStateOf("") }
    var editFat by remember { mutableStateOf("") }
    var editFiber by remember { mutableStateOf("") }

    LaunchedEffect(candidates) {
        candidates.firstOrNull()?.let { c ->
            editName = c.name
            editServing = c.servingSize
            editCalories = c.calories.toString()
            editProtein = c.proteinG.toString()
            editCarbs = c.carbsG.toString()
            editFat = c.fatG.toString()
            editFiber = c.fiberG.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            capturedBitmap = bmp
            viewModel.analyzeFoodPhoto(bmp)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                capturedBitmap = bmp
                viewModel.analyzeFoodPhoto(bmp)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DisclaimerBanner(
                text = "Privacy & Accuracy: Meal photos are only analyzed when you explicitly capture or choose one. AI nutrition estimates are approximate and NEVER auto-saved—always review and adjust before confirming."
            )
        }

        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Text("Capture or Select Meal Photo", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (viewModel.repository.aiService.isGeminiConfigured)
                        "Gemini Vision AI ready for automatic dish & portion estimation."
                    else
                        "Gemini API key not configured yet — you can still photograph your meal and enter/adjust macros below, or add GEMINI_API_KEY in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonPrimaryButton(
                        text = "Capture Food",
                        icon = Icons.Rounded.CameraAlt,
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "From Gallery",
                        icon = Icons.Rounded.PhotoLibrary,
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    )
                }

                capturedBitmap?.let { bmp ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured meal",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                if (isAnalyzing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.accent, strokeWidth = 2.dp)
                        Text("Analyzing meal ingredients & portion sizes...", style = MaterialTheme.typography.bodySmall, color = colors.accent)
                    }
                }

                visionStatus?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    DisclaimerBanner(text = msg, isWarning = candidates.isEmpty())
                }
            }
        }

        // Review & Confirm Form (Never Auto-Saved!)
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Review & Confirm Meal Estimate", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Breakfast", "Lunch", "Dinner", "Snacks").forEach { mt ->
                        val active = selectedMealType == mt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { selectedMealType = mt }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mt,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (active) colors.onAccent else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Identified Food Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = editServing, onValueChange = { editServing = it }, label = { Text("Estimated Serving Size") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editCalories, onValueChange = { editCalories = it.filter { c -> c.isDigit() } }, label = { Text("Calories *") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = editProtein, onValueChange = { editProtein = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Protein (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editCarbs, onValueChange = { editCarbs = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Carbs (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = editFat, onValueChange = { editFat = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fat (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = editFiber, onValueChange = { editFiber = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Fiber (g)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(14.dp))
                NeonPrimaryButton(
                    text = "Confirm & Save to $selectedMealType",
                    icon = Icons.Rounded.CheckCircle,
                    enabled = editName.isNotBlank() && (editCalories.toIntOrNull() ?: 0) > 0,
                    onClick = {
                        viewModel.logFoodEntry(
                            FoodLogEntity(
                                userId = uid ?: "guest_demo_user",
                                dateKey = dateKey,
                                mealType = selectedMealType,
                                foodName = editName.trim(),
                                servingDescription = editServing.trim(),
                                calories = editCalories.toIntOrNull() ?: 0,
                                proteinG = editProtein.toDoubleOrNull() ?: 0.0,
                                carbsG = editCarbs.toDoubleOrNull() ?: 0.0,
                                fatG = editFat.toDoubleOrNull() ?: 0.0,
                                fiberG = editFiber.toDoubleOrNull() ?: 0.0,
                                source = if (candidates.isNotEmpty()) "ai_vision" else "manual",
                                isEstimate = true
                            )
                        )
                        viewModel.clearFoodVisionState()
                        editName = ""; editCalories = ""; editProtein = ""; editCarbs = ""; editFat = ""; editFiber = ""
                        capturedBitmap = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HydrationTrackerTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val prefs by viewModel.preferences.collectAsState()
    val notif by viewModel.notificationSettings.collectAsState()
    val nutritionRecords by viewModel.nutritionRecords.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val dateKey by viewModel.selectedNutritionDate.collectAsState()

    val todayWater = nutritionRecords.firstOrNull { it.dateKey == dateKey }?.waterMl ?: 0
    val targetMl = (prefs?.dailyWaterTargetMl ?: 2500).coerceAtLeast(500)
    var customMl by remember { mutableStateOf("") }
    var customTargetStr by remember(targetMl) { mutableStateOf(targetMl.toString()) }

    val todayWaterLogs = habits.filter { it.habitType == "water" && it.dateKey == dateKey }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DisclaimerBanner(
                text = "Hydration needs vary by body size, climate, sweat rate, and activity level. Customize your personal daily water goal below."
            )
        }

        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                val pct = ((todayWater * 100) / targetMl).coerceIn(0, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = HydrationBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daily Hydration", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    }
                    TagBadge(text = "$pct% GOAL", color = HydrationBlue)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    AnimatedCircularRing(
                        progress = (todayWater / targetMl.toFloat()).coerceIn(0f, 1f),
                        centerLabel = "${todayWater} ml",
                        centerSubLabel = "of ${targetMl} ml",
                        ringColor = HydrationBlue,
                        size = 132.dp
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Quick Add Water", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.textSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(150, 250, 500, 750).forEach { ml ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(HydrationBlue.copy(alpha = 0.14f))
                                .border(1.dp, HydrationBlue.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable { viewModel.logWater(ml) }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "+$ml",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = HydrationBlue,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "ml",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customMl,
                        onValueChange = { customMl = it.filter { c -> c.isDigit() } },
                        label = { Text("Custom quantity (ml)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    NeonPrimaryButton(
                        text = "Add",
                        enabled = (customMl.toIntOrNull() ?: 0) > 0,
                        onClick = {
                            viewModel.logWater(customMl.toInt())
                            customMl = ""
                        }
                    )
                }
            }
        }

        // 7-Day Hydration Chart
        item {
            val points = (6 downTo 0).map { offset ->
                val dk = DateUtils.daysAgoKey(offset)
                val ml = nutritionRecords.firstOrNull { it.dateKey == dk }?.waterMl ?: 0
                ChartBarPoint(DateUtils.dayShortForDateKey(dk), ml.toFloat())
            }
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("7-Day Hydration History (ml)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                InteractiveBarChart(points = points, barColor = HydrationBlue, height = 130.dp)
            }
        }

        // Custom Goal & Optional Reminders
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Personal Goal & Hydration Reminders", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customTargetStr,
                        onValueChange = { customTargetStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Personal Target (ml)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "Update",
                        onClick = {
                            val newTarget = customTargetStr.toIntOrNull()?.coerceIn(800, 6000) ?: 2500
                            viewModel.updatePreferences { it.copy(dailyWaterTargetMl = newTarget) }
                            viewModel.postStatus("Daily hydration goal updated to $newTarget ml.")
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Hydration reminders (every ${notif?.hydrationIntervalHours ?: 2} hrs)", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    Switch(
                        checked = notif?.hydrationRemindersEnabled ?: true,
                        onCheckedChange = { enabled ->
                            viewModel.updateNotificationSettings { it.copy(hydrationRemindersEnabled = enabled) }
                        }
                    )
                }
            }
        }

        if (todayWaterLogs.isNotEmpty()) {
            item {
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Today's Water Entries (${todayWaterLogs.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    todayWaterLogs.take(8).forEach { h ->
                        Text("• +${h.amount} ml logged", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BmiAndEnergyTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val user by viewModel.currentUser.collectAsState()
    val progressRecords by viewModel.progressRecords.collectAsState()

    var heightStr by remember(user) { mutableStateOf(if ((user?.heightCm ?: 0.0) > 0) user!!.heightCm.toInt().toString() else "175") }
    var weightStr by remember(user) { mutableStateOf(if ((user?.weightKg ?: 0.0) > 0) user!!.weightKg.toInt().toString() else "72") }
    var ageStr by remember(user) { mutableStateOf(if ((user?.age ?: 0) > 0) user!!.age.toString() else "24") }
    var sex by remember(user) { mutableStateOf(user?.biologicalSex ?: "Prefer not to say") }
    var activityLevel by remember { mutableStateOf("Moderately Active (3–5 workouts/week)") }

    val heightCm = heightStr.toDoubleOrNull() ?: 0.0
    val weightKg = weightStr.toDoubleOrNull() ?: 0.0
    val ageYears = ageStr.toIntOrNull() ?: 0

    val bmiResult = remember(weightKg, heightCm, ageYears) {
        if (weightKg in 20.0..300.0 && heightCm in 90.0..250.0 && ageYears in 5..110) {
            HealthCalculators.calculateBmi(weightKg, heightCm, ageYears)
        } else null
    }

    val energyResult = remember(weightKg, heightCm, ageYears, sex, activityLevel) {
        if (weightKg in 20.0..300.0 && heightCm in 90.0..250.0 && ageYears in 5..110) {
            HealthCalculators.estimateEnergy(weightKg, heightCm, ageYears, sex, activityLevel)
        } else null
    }

    val bmiHistory = progressRecords.filter { it.recordType == "bmi" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Shared Inputs
        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.accent,
                    unfocusedLabelColor = colors.textSecondary,
                    focusedContainerColor = colors.bgSecondary,
                    unfocusedContainerColor = colors.bgSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Body Metrics", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                    }
                    TagBadge(text = "LIVE CALC")
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Height (cm)", maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightStr,
                        onValueChange = { weightStr = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Weight (kg)", maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Age", maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.78f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Male" to "Male", "Female" to "Female", "Prefer not to say" to "Neutral").forEach { (value, display) ->
                        val active = sex == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { sex = value }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = display,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (active) colors.onAccent else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // BMI Calculator Card
        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Text("BMI Calculator", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Text("Formula: BMI = Weight (kg) / Height (m)²", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(10.dp))
                if (bmiResult == null) {
                    Text("Enter valid height (90–250 cm), weight (20–300 kg), and age to calculate.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${bmiResult.bmi}", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black), color = colors.accent)
                        TagBadge(bmiResult.categoryLabel, color = if (bmiResult.isMinor) FitPulseInfo else colors.accent)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(bmiResult.explanation, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    DisclaimerBanner(text = bmiResult.referenceInfo, isWarning = bmiResult.isMinor)
                    Spacer(modifier = Modifier.height(10.dp))
                    SecondaryOutlineButton(
                        text = "Save BMI Record to History",
                        icon = Icons.Rounded.BookmarkAdd,
                        onClick = { viewModel.saveBmiRecord(bmiResult.bmi, weightKg, bmiResult.categoryLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // BMR & TDEE Energy Estimator Card
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Calorie & Energy Estimator (BMR / TDEE)", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val levels = listOf(
                        "Sedentary (Desk / Minimal exercise)",
                        "Lightly Active (1–3 workouts/week)",
                        "Moderately Active (3–5 workouts/week)",
                        "Very Active (6–7 workouts/week)",
                        "Extra Active (Athlete / Physical job)"
                    )
                    items(levels) { lvl ->
                        FilterChip(selected = activityLevel == lvl, onClick = { activityLevel = lvl }, label = { Text(lvl.substringBefore(" (")) })
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (energyResult != null) {
                    if (energyResult.isMinor) {
                        DisclaimerBanner(text = energyResult.guidanceText, isWarning = true)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricPill("Estimated BMR", "${energyResult.bmrKcal} kcal", icon = Icons.Rounded.Bedtime, modifier = Modifier.weight(1f))
                            MetricPill("Estimated TDEE", "${energyResult.tdeeKcal} kcal", icon = Icons.Rounded.Bolt, accentColor = FitPulseWarning, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        DisclaimerBanner(text = energyResult.guidanceText)
                    }
                }
            }
        }

        if (bmiHistory.isNotEmpty()) {
            item {
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Saved BMI History", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    bmiHistory.take(6).forEach { rec ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${rec.dateKey} • ${rec.notes}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Text("BMI ${rec.numericValue} (${rec.secondaryValue.toInt()} kg)", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                        }
                    }
                }
            }
        }
    }
}