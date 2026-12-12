package com.fitpulse.ai.ui.screens.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.data.model.RoutineExerciseItem
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.domain.HealthCalculators
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.navigation.AppRoute
import com.fitpulse.ai.ui.theme.*
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: FitPulseViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = FitPulseColors.current
    val user by viewModel.currentUser.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val workoutLogs by viewModel.workoutLogs.collectAsState()
    val nutritionRecords by viewModel.nutritionRecords.collectAsState()
    val recoveryLogs by viewModel.recoveryLogs.collectAsState()
    val achievements by viewModel.achievements.collectAsState()

    val todayKey = DateUtils.todayKey()
    val todayWorkouts = workoutLogs.filter { it.dateKey == todayKey }
    val weeklyWorkouts = workoutLogs.filter { it.dateKey >= DateUtils.daysAgoKey(6) }
    val todayNutrition = nutritionRecords.firstOrNull { it.dateKey == todayKey }
    val latestRecovery = recoveryLogs.firstOrNull()
    val featuredRoutine = routines.firstOrNull()
    val featuredRoutineExercises = remember(featuredRoutine) {
        featuredRoutine?.let { viewModel.repository.parseRoutineExercises(it.exercisesJson) } ?: emptyList()
    }

    var showStartWorkoutWizard by remember { mutableStateOf(false) }
    var showStepsDialog by remember { mutableStateOf(false) }

    val waterTarget = (prefs?.dailyWaterTargetMl ?: 2500).coerceAtLeast(500)
    val waterCurrent = todayNutrition?.waterMl ?: 0
    val caloriesToday = todayNutrition?.totalCalories ?: 0
    val calorieGoal = if ((user?.age ?: 24) in 1..17) 0 else (prefs?.dailyCalorieTarget ?: 0).let { if (it > 0) it else 2200 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Welcome Header
        item {
            StaggeredEntrance(index = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.todayDisplay(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Hello, ${user?.displayName?.substringBefore(" ") ?: "Athlete"}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Train Smarter. Recover Better. Stay Consistent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f))
                            .border(1.5.dp, colors.accent, CircleShape)
                            .clickable { onNavigate(AppRoute.PROFILE) },
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = (user?.displayName ?: "FP").split(" ").take(2)
                            .mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
                        Text(
                            text = initials.ifBlank { "FP" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                }
            }
        }

        // 2. Today's Workout Card (with Readiness -> Body Parts -> Exercise List flow!)
        item {
            StaggeredEntrance(index = 1) {
                FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagBadge(text = if (featuredRoutine?.isAiGenerated == true) "AI WORKOUT PLAN" else "TODAY'S WORKOUT")
                        Text(
                            text = featuredRoutine?.difficulty ?: (prefs?.experienceLevel ?: "Adaptive"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = featuredRoutine?.title ?: "Adaptive Guided Session",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = featuredRoutine?.description?.ifBlank {
                            "Check your readiness, choose single or multiple body parts, and launch with tailored exercises."
                        } ?: "Tap Start Workout to check readiness, select single or multiple body parts, and preview every matching exercise.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill(
                            label = "Duration",
                            value = "${featuredRoutine?.estimatedDurationMin ?: (prefs?.preferredDurationMin ?: 45)} min",
                            icon = Icons.Rounded.Timer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Exercises",
                            value = if (featuredRoutineExercises.isNotEmpty()) "${featuredRoutineExercises.size} moves" else "Custom",
                            icon = Icons.Rounded.FitnessCenter,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeonPrimaryButton(
                            text = "Start Workout",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { showStartWorkoutWizard = true },
                            modifier = Modifier.weight(1.25f)
                        )
                        SecondaryOutlineButton(
                            text = "View Plan",
                            icon = Icons.Rounded.ListAlt,
                            onClick = { onNavigate(AppRoute.WORKOUTS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Quick Actions Row
        item {
            StaggeredEntrance(index = 2) {
                SectionHeader(title = "Quick Actions")
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val actions = listOf(
                        Triple("AI Workout", Icons.Rounded.AutoAwesome, AppRoute.AI_WORKOUT_GEN),
                        Triple("Start Session", Icons.Rounded.PlayCircle, "START_WIZARD"),
                        Triple("Capture Food", Icons.Rounded.CameraAlt, AppRoute.FOOD_CAPTURE),
                        Triple("Form Checker", Icons.Rounded.AccessibilityNew, AppRoute.FORM_CHECKER),
                        Triple("Ask GymGPT", Icons.Rounded.SmartToy, AppRoute.AI_COACH),
                        Triple("+250ml Water", Icons.Rounded.WaterDrop, "LOG_WATER"),
                        Triple("Analytics", Icons.Rounded.BarChart, AppRoute.PROGRESS)
                    )
                    items(actions) { (label, icon, target) ->
                        QuickActionChip(
                            label = label,
                            icon = icon,
                            onClick = {
                                when (target) {
                                    "START_WIZARD" -> showStartWorkoutWizard = true
                                    "LOG_WATER" -> viewModel.logWater(250)
                                    else -> onNavigate(target)
                                }
                            }
                        )
                    }
                }
            }
        }

        // 4. Daily Activity Overview (Live Database Data)
        item {
            StaggeredEntrance(index = 3) {
                SectionHeader(title = "Daily Activity", subtitle = "Computed live from your logged sessions")
                Spacer(modifier = Modifier.height(10.dp))
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    val activeMinutes = todayWorkouts.sumOf { it.durationMinutes }
                    val todaySteps = todayNutrition?.stepsCount ?: 0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricPill(
                            label = "Workouts",
                            value = "${todayWorkouts.size}",
                            icon = Icons.Rounded.CheckCircle,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "Active Min",
                            value = "$activeMinutes m",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = FitPulseWarning,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricPill(
                            label = "Steps Today",
                            value = if (todaySteps > 0) "$todaySteps" else "Not linked",
                            icon = Icons.Rounded.DirectionsRun,
                            accentColor = FitPulseInfo,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryOutlineButton(
                            text = "Log Steps",
                            onClick = { showStepsDialog = true }
                        )
                    }
                }
            }
        }

        // 5. Nutrition & Hydration Overview
        item {
            StaggeredEntrance(index = 4) {
                SectionHeader(
                    title = "Nutrition & Hydration",
                    actionText = "Open Diary",
                    onActionClick = { onNavigate(AppRoute.NUTRITION) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedCircularRing(
                            progress = if (calorieGoal > 0) caloriesToday / calorieGoal.toFloat() else (caloriesToday / 2000f),
                            centerLabel = "$caloriesToday",
                            centerSubLabel = "kcal est.",
                            size = 96.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val p = todayNutrition?.totalProteinG?.toInt() ?: 0
                            val c = todayNutrition?.totalCarbsG?.toInt() ?: 0
                            val f = todayNutrition?.totalFatG?.toInt() ?: 0
                            Text("Estimated Macros Today", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text("Protein: ${p}g • Carbs: ${c}g • Fat: ${f}g", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Water: $waterCurrent / $waterTarget ml", style = MaterialTheme.typography.labelMedium, color = HydrationBlue)
                                Text("${((waterCurrent * 100) / waterTarget).coerceIn(0, 100)}%", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                            LinearProgressIndicator(
                                progress = { (waterCurrent / waterTarget.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = HydrationBlue,
                                trackColor = colors.border
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeonPrimaryButton(
                            text = "Add Food",
                            icon = Icons.Rounded.Add,
                            onClick = { onNavigate(AppRoute.NUTRITION) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryOutlineButton(
                            text = "+250 ml",
                            icon = Icons.Rounded.WaterDrop,
                            onClick = { viewModel.logWater(250) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 6. Recovery Status Card
        item {
            StaggeredEntrance(index = 5) {
                SectionHeader(
                    title = "Recovery Status",
                    actionText = "Check-In",
                    onActionClick = { onNavigate(AppRoute.RECOVERY) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                FitPulseCard(
                    onClick = { onNavigate(AppRoute.RECOVERY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (latestRecovery == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.accent, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("No readiness check-in yet", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Log energy, fatigue & muscle soreness to get smart daily training adjustments.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Readiness Score", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Text(
                                    "${latestRecovery.readinessScore}/100",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = if (latestRecovery.readinessScore >= 70) FitPulseSuccess else if (latestRecovery.readinessScore >= 45) FitPulseWarning else FitPulseError
                                )
                                Text(
                                    "Energy ${latestRecovery.energyLevel}/10 • Fatigue ${latestRecovery.fatigueLevel}/10 • Soreness ${latestRecovery.muscleSoreness}/10",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            TagBadge(text = latestRecovery.dateKey)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(latestRecovery.recommendation, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    }
                }
            }
        }

        // 7. Progress Overview Card
        item {
            StaggeredEntrance(index = 6) {
                SectionHeader(
                    title = "Progress Overview",
                    actionText = "Full Analytics",
                    onActionClick = { onNavigate(AppRoute.PROGRESS) }
                )
                Spacer(modifier = Modifier.height(10.dp))
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    val unlockedCount = achievements.count { it.isUnlocked }
                    val targetWeekly = prefs?.availableDaysCsv?.split(",")?.count { it.isNotBlank() }?.coerceIn(1, 7) ?: 3
                    val distinctDays = weeklyWorkouts.map { it.dateKey }.distinct().size
                    val consistency = ((distinctDays * 100) / targetWeekly).coerceIn(0, 100)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill("7D Workouts", "${weeklyWorkouts.size}", icon = Icons.Rounded.EventAvailable, modifier = Modifier.weight(1f))
                        MetricPill("Consistency", "$consistency%", icon = Icons.Rounded.TrendingUp, accentColor = FitPulseSuccess, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Achievements unlocked: $unlockedCount / ${achievements.size}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        TextButton(onClick = { onNavigate(AppRoute.ACHIEVEMENTS) }) {
                            Text("View Badges", color = colors.accent)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    // Interactive Start Workout Wizard (Readiness -> Single/Multiple Body Parts -> Matching Exercise List -> Active Workout!)
    if (showStartWorkoutWizard) {
        StartWorkoutGuidedWizardDialog(
            exercises = exercises,
            defaultEquipment = prefs?.equipmentCategory ?: "Full Commercial Gym",
            onDismiss = { showStartWorkoutWizard = false },
            onStartSession = { title, bodyParts, readinessScore, chosenExercises ->
                showStartWorkoutWizard = false
                viewModel.startWorkoutFromExercises(
                    title = title,
                    bodyParts = bodyParts,
                    readinessScore = readinessScore,
                    selectedExercises = chosenExercises
                )
                onNavigate(AppRoute.ACTIVE_WORKOUT)
            }
        )
    }

    if (showStepsDialog) {
        var stepsText by remember { mutableStateOf((todayNutrition?.stepsCount ?: 0).takeIf { it > 0 }?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { showStepsDialog = false },
            containerColor = colors.card,
            title = { Text("Log Today's Steps", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Connect a supported health provider or manually record today's step count.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    OutlinedTextField(
                        value = stepsText,
                        onValueChange = { stepsText = it.filter { c -> c.isDigit() } },
                        label = { Text("Steps") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = stepsText.toIntOrNull() ?: 0
                    viewModel.logDailySteps(s)
                    showStepsDialog = false
                }) {
                    Text("Save", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStepsDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            }
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val colors = FitPulseColors.current
    FitPulseCard(
        onClick = onClick,
        contentPadding = 12.dp,
        modifier = Modifier.width(106.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3-Step Start Workout Wizard per user specification:
 * Step 1: Ask for Readiness (energy, fatigue, soreness, pain flag)
 * Step 2: Ask for Single or Multiple Body Parts
 * Step 3: Show a complete selectable list of all exercises matching the selected body part(s)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StartWorkoutGuidedWizardDialog(
    exercises: List<ExerciseEntity>,
    defaultEquipment: String,
    onDismiss: () -> Unit,
    onStartSession: (String, List<String>, Int, List<RoutineExerciseItem>) -> Unit
) {
    val colors = FitPulseColors.current
    var step by remember { mutableIntStateOf(1) }

    // Step 1: Readiness
    var energy by remember { mutableFloatStateOf(7f) }
    var fatigue by remember { mutableFloatStateOf(3f) }
    var soreness by remember { mutableFloatStateOf(3f) }
    var hasPain by remember { mutableStateOf(false) }
    val (readinessScore, readinessAdvice) = HealthCalculators.evaluateReadiness(
        energy = energy.toInt(),
        fatigue = fatigue.toInt(),
        soreness = soreness.toInt(),
        sleepQuality = 7,
        hasPainOrInjury = hasPain
    )

    // Step 2: Single vs Multiple Body Parts
    var selectionMode by remember { mutableStateOf("Multiple") } // "Single" or "Multiple"
    val selectedParts = remember { mutableStateListOf("Chest") }

    // Step 3: Filtered Exercises
    val matchingExercises = remember(selectedParts.toList(), exercises) {
        exercises.filter { ex -> selectedParts.any { it.equals(ex.muscleGroup, ignoreCase = true) } }
    }
    val chosenIds = remember(matchingExercises) {
        mutableStateListOf<String>().apply { addAll(matchingExercises.take(5).map { it.id }) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Column {
                Text(
                    when (step) {
                        1 -> "Step 1/3 • Readiness Check"
                        2 -> "Step 2/3 • Target Body Parts"
                        else -> "Step 3/3 • Select Exercises"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { step / 3f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = colors.accent,
                    trackColor = colors.border
                )
            }
        },
        text = {
            AnimatedContent(targetState = step, label = "startWizard") { s ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (s) {
                        1 -> {
                            Text("How is your body feeling right now?", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Text("Energy Level: ${energy.toInt()}/10", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)

                            Text("Fatigue Level: ${fatigue.toInt()}/10", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Slider(value = fatigue, onValueChange = { fatigue = it }, valueRange = 1f..10f, steps = 8)

                            Text("Muscle Soreness: ${soreness.toInt()}/10", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Slider(value = soreness, onValueChange = { soreness = it }, valueRange = 1f..10f, steps = 8)

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = hasPain, onCheckedChange = { hasPain = it })
                                Text("I have sharp pain or an active injury", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            }

                            DisclaimerBanner(
                                text = "Readiness $readinessScore/100: $readinessAdvice",
                                isWarning = hasPain || readinessScore < 50
                            )
                        }

                        2 -> {
                            Text("Choose single or multiple body parts for today's workout:", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectionMode == "Single",
                                    onClick = {
                                        selectionMode = "Single"
                                        if (selectedParts.size > 1) {
                                            val first = selectedParts.first()
                                            selectedParts.clear()
                                            selectedParts.add(first)
                                        }
                                    },
                                    label = { Text("Single Body Part") }
                                )
                                FilterChip(
                                    selected = selectionMode == "Multiple",
                                    onClick = { selectionMode = "Multiple" },
                                    label = { Text("Multiple Body Parts") }
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SeedData.bodyParts.forEach { part ->
                                    val isSelected = part in selectedParts
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (selectionMode == "Single") {
                                                selectedParts.clear()
                                                selectedParts.add(part)
                                            } else {
                                                if (isSelected && selectedParts.size > 1) selectedParts.remove(part)
                                                else if (!isSelected) selectedParts.add(part)
                                            }
                                        },
                                        label = { Text(part) }
                                    )
                                }
                            }
                            Text(
                                text = "Selected: ${selectedParts.joinToString(", ")} (${exercises.count { ex -> selectedParts.any { it.equals(ex.muscleGroup, true) } }} matching exercises)",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }

                        else -> {
                            Text(
                                "All exercises for ${selectedParts.joinToString(", ")} (${chosenIds.size} selected):",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            if (matchingExercises.isEmpty()) {
                                Text("No exercises found for this selection.", color = colors.textSecondary)
                            } else {
                                matchingExercises.forEach { ex ->
                                    val checked = ex.id in chosenIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (checked) colors.accent.copy(alpha = 0.10f) else colors.bgSecondary)
                                            .border(1.dp, if (checked) colors.accent.copy(alpha = 0.55f) else colors.border, RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (checked) chosenIds.remove(ex.id) else chosenIds.add(ex.id)
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { if (it) chosenIds.add(ex.id) else chosenIds.remove(ex.id) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ex.name, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text(
                                                "${ex.muscleGroup} • ${ex.equipment} • ${ex.difficulty}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = step < 3 || chosenIds.isNotEmpty(),
                onClick = {
                    if (step < 3) {
                        step++
                    } else {
                        val picked = matchingExercises.filter { it.id in chosenIds }.map { ex ->
                            RoutineExerciseItem(
                                exerciseId = ex.id,
                                name = ex.name,
                                targetMuscle = ex.muscleGroup,
                                sets = if (readinessScore < 55) 2 else 3,
                                reps = if (ex.name.contains("Plank", true)) "40 sec" else "10-12",
                                restSeconds = 60,
                                equipment = ex.equipment,
                                instructions = ex.instructions,
                                easierAlternative = ex.easierAlternative,
                                progressionSuggestion = ex.progressionTip
                            )
                        }
                        val title = "${selectedParts.joinToString(" & ")} Workout"
                        onStartSession(title, selectedParts.toList(), readinessScore, picked)
                    }
                }
            ) {
                Text(
                    if (step < 3) "Next" else "Launch Workout (${chosenIds.size})",
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = { if (step > 1) step-- else onDismiss() }) {
                Text(if (step > 1) "Back" else "Cancel", color = colors.textSecondary)
            }
        }
    )
}
