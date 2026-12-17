package com.fitpulse.ai.ui.screens.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.data.model.RoutineExerciseItem
import com.fitpulse.ai.domain.HealthCalculators
import com.fitpulse.ai.ui.components.AnimatedCircularRing
import com.fitpulse.ai.ui.components.DisclaimerBanner
import com.fitpulse.ai.ui.components.NeonPrimaryButton
import com.fitpulse.ai.ui.components.SecondaryOutlineButton
import com.fitpulse.ai.ui.components.TagBadge
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseError
import com.fitpulse.ai.ui.theme.FitPulseInfo
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.theme.FitPulseWarning

private data class MuscleMeta(
    val name: String,
    val subtitle: String,
    val icon: ImageVector
)

private val MuscleCatalog = listOf(
    MuscleMeta("Chest", "Pecs & Push", Icons.Rounded.FitnessCenter),
    MuscleMeta("Back", "Lats & Traps", Icons.Rounded.Shield),
    MuscleMeta("Shoulders", "Delts & Overhead", Icons.Rounded.KeyboardDoubleArrowUp),
    MuscleMeta("Biceps", "Curls & Peak", Icons.Rounded.Bolt),
    MuscleMeta("Triceps", "Push & Lockout", Icons.Rounded.OfflineBolt),
    MuscleMeta("Forearms", "Grip & Wrists", Icons.Rounded.PanTool),
    MuscleMeta("Legs", "Quads, Glutes & Hams", Icons.AutoMirrored.Rounded.DirectionsRun),
    MuscleMeta("Core", "Abs & Stability", Icons.Rounded.CenterFocusStrong),
    MuscleMeta("Cardio", "Stamina & Conditioning", Icons.Rounded.LocalFireDepartment),
    MuscleMeta("Mobility", "Joints & Recovery", Icons.Rounded.SelfImprovement)
)

private val SplitPresets = listOf(
    "Push Split" to listOf("Chest", "Shoulders", "Triceps"),
    "Pull Split" to listOf("Back", "Biceps", "Forearms"),
    "Arms Day" to listOf("Biceps", "Triceps", "Forearms"),
    "Upper Body" to listOf("Chest", "Back", "Shoulders", "Biceps", "Triceps"),
    "Lower & Core" to listOf("Legs", "Core"),
    "Full Body" to listOf("Chest", "Back", "Legs", "Core")
)

@Composable
fun StartWorkoutGuidedWizardDialog(
    exercises: List<ExerciseEntity>,
    defaultEquipment: String,
    onDismiss: () -> Unit,
    onStartSession: (String, List<String>, Int, List<RoutineExerciseItem>) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }

    // Step 1: Biometric Readiness
    var energy by remember { mutableFloatStateOf(8f) }
    var fatigue by remember { mutableFloatStateOf(3f) }
    var soreness by remember { mutableFloatStateOf(2f) }
    var hasPain by remember { mutableStateOf(false) }
    val (readinessScore, readinessAdvice) = HealthCalculators.evaluateReadiness(
        energy = energy.toInt(),
        fatigue = fatigue.toInt(),
        soreness = soreness.toInt(),
        sleepQuality = 7,
        hasPainOrInjury = hasPain
    )

    // Step 2: Target Body Parts
    var selectionMode by remember { mutableStateOf("Multiple") }
    val selectedParts = remember { mutableStateListOf("Chest", "Triceps") }

    // Step 3: Exercise Loadout
    var equipFilter by remember { mutableStateOf("All") }
    val matchingExercises = remember(selectedParts.toList(), exercises, equipFilter, defaultEquipment) {
        exercises.filter { ex ->
            val partMatch = selectedParts.any { it.equals(ex.muscleGroup, ignoreCase = true) }
            val eqMatch = when (equipFilter) {
                "Bodyweight" -> ex.equipment.contains("Bodyweight", ignoreCase = true)
                "Dumbbells" -> ex.equipment.contains("Dumbbell", ignoreCase = true)
                "My Gym" -> ex.equipment.contains("Gym", ignoreCase = true) ||
                        ex.equipment.equals(defaultEquipment, ignoreCase = true) ||
                        ex.equipment.contains("Dumbbell", ignoreCase = true) ||
                        ex.equipment.contains("Bodyweight", ignoreCase = true)
                else -> true
            }
            partMatch && eqMatch
        }
    }
    val chosenIds = remember(selectedParts.toList(), exercises) {
        val base = exercises.filter { ex -> selectedParts.any { it.equals(ex.muscleGroup, ignoreCase = true) } }
        mutableStateListOf<String>().apply { addAll(base.take(5).map { it.id }) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        StartWorkoutWizardContent(
            step = step,
            onStepChange = { step = it },
            energy = energy,
            onEnergyChange = { energy = it },
            fatigue = fatigue,
            onFatigueChange = { fatigue = it },
            soreness = soreness,
            onSorenessChange = { soreness = it },
            hasPain = hasPain,
            onPainChange = { hasPain = it },
            readinessScore = readinessScore,
            readinessAdvice = readinessAdvice,
            selectionMode = selectionMode,
            onSelectionModeChange = { mode ->
                selectionMode = mode
                if (mode == "Single" && selectedParts.size > 1) {
                    val first = selectedParts.first()
                    selectedParts.clear()
                    selectedParts.add(first)
                }
            },
            selectedParts = selectedParts,
            onTogglePart = { part ->
                if (selectionMode == "Single") {
                    selectedParts.clear()
                    selectedParts.add(part)
                } else {
                    if (part in selectedParts && selectedParts.size > 1) selectedParts.remove(part)
                    else if (part !in selectedParts) selectedParts.add(part)
                }
            },
            onApplyPreset = { parts ->
                selectionMode = "Multiple"
                selectedParts.clear()
                selectedParts.addAll(parts)
            },
            allExercises = exercises,
            matchingExercises = matchingExercises,
            equipFilter = equipFilter,
            onEquipFilterChange = { equipFilter = it },
            chosenIds = chosenIds,
            onToggleExercise = { id ->
                if (id in chosenIds) chosenIds.remove(id) else chosenIds.add(id)
            },
            onSelectAllMatching = {
                val allIn = matchingExercises.all { it.id in chosenIds }
                if (allIn) {
                    chosenIds.clear()
                } else {
                    matchingExercises.forEach { if (it.id !in chosenIds) chosenIds.add(it.id) }
                }
            },
            onDismiss = onDismiss,
            onLaunch = {
                val allForParts = exercises.filter { ex -> selectedParts.any { it.equals(ex.muscleGroup, true) } }
                val picked = allForParts.filter { it.id in chosenIds }.map { ex ->
                    RoutineExerciseItem(
                        exerciseId = ex.id,
                        name = ex.name,
                        targetMuscle = ex.muscleGroup,
                        sets = if (readinessScore < 55) 2 else 3,
                        reps = if (ex.name.contains("Plank", true) || ex.name.contains("Stretch", true) || ex.name.contains("Hang", true) || ex.name.contains("Walk", true)) "40 sec" else "10-12",
                        restSeconds = 60,
                        equipment = ex.equipment,
                        instructions = ex.instructions,
                        easierAlternative = ex.easierAlternative,
                        progressionSuggestion = ex.progressionTip
                    )
                }
                val title = "${selectedParts.take(3).joinToString(" & ")} Session"
                onStartSession(title, selectedParts.toList(), readinessScore, picked)
            }
        )
    }
}

@Composable
fun StartWorkoutWizardContent(
    step: Int,
    onStepChange: (Int) -> Unit,
    energy: Float,
    onEnergyChange: (Float) -> Unit,
    fatigue: Float,
    onFatigueChange: (Float) -> Unit,
    soreness: Float,
    onSorenessChange: (Float) -> Unit,
    hasPain: Boolean,
    onPainChange: (Boolean) -> Unit,
    readinessScore: Int,
    readinessAdvice: String,
    selectionMode: String,
    onSelectionModeChange: (String) -> Unit,
    selectedParts: List<String>,
    onTogglePart: (String) -> Unit,
    onApplyPreset: (List<String>) -> Unit,
    allExercises: List<ExerciseEntity>,
    matchingExercises: List<ExerciseEntity>,
    equipFilter: String,
    onEquipFilterChange: (String) -> Unit,
    chosenIds: List<String>,
    onToggleExercise: (String) -> Unit,
    onSelectAllMatching: () -> Unit,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit
) {
    val colors = FitPulseColors.current
    val totalMatchedForParts = remember(selectedParts, allExercises) {
        allExercises.count { ex -> selectedParts.any { it.equals(ex.muscleGroup, ignoreCase = true) } }
    }
    val setsPerMove = if (readinessScore < 55) 2 else 3
    val estMinutes = (chosenIds.size * setsPerMove * 2.5).toInt().coerceAtLeast(10)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 20.dp)
            .heightIn(max = 690.dp),
        shape = RoundedCornerShape(26.dp),
        color = colors.bgSecondary,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, colors.accent.copy(alpha = 0.40f)),
        shadowElevation = 16.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Gradient Header + Connected 3-Step Timeline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.14f),
                                colors.bgSecondary
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GUIDED WORKOUT BUILDER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (step) {
                                1 -> "Biometric Readiness"
                                2 -> "Target Muscle Zones"
                                else -> "Customize Exercise Loadout"
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                            color = colors.textPrimary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.card)
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                WizardStepTimeline(currentStep = step)
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

            // Main Scrollable Step Content
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
            ) {
                AnimatedContent(targetState = step, label = "proWizardStep") { currentStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (currentStep) {
                            1 -> ReadinessStepBody(
                                energy = energy,
                                onEnergyChange = onEnergyChange,
                                fatigue = fatigue,
                                onFatigueChange = onFatigueChange,
                                soreness = soreness,
                                onSorenessChange = onSorenessChange,
                                hasPain = hasPain,
                                onPainChange = onPainChange,
                                readinessScore = readinessScore,
                                readinessAdvice = readinessAdvice
                            )

                            2 -> TargetMuscleStepBody(
                                selectionMode = selectionMode,
                                onSelectionModeChange = onSelectionModeChange,
                                selectedParts = selectedParts,
                                onTogglePart = onTogglePart,
                                onApplyPreset = onApplyPreset,
                                allExercises = allExercises,
                                totalMatchedForParts = totalMatchedForParts
                            )

                            else -> ExerciseLoadoutStepBody(
                                selectedParts = selectedParts,
                                matchingExercises = matchingExercises,
                                equipFilter = equipFilter,
                                onEquipFilterChange = onEquipFilterChange,
                                chosenIds = chosenIds,
                                setsPerMove = setsPerMove,
                                estMinutes = estMinutes,
                                onToggleExercise = onToggleExercise,
                                onSelectAllMatching = onSelectAllMatching
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.border.copy(alpha = 0.6f))

            // Crisp Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.card.copy(alpha = 0.75f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryOutlineButton(
                    text = if (step > 1) "Back" else "Cancel",
                    onClick = { if (step > 1) onStepChange(step - 1) else onDismiss() },
                    modifier = Modifier.weight(0.9f)
                )
                NeonPrimaryButton(
                    text = when (step) {
                        1 -> "Select Muscles"
                        2 -> "Pick Exercises ($totalMatchedForParts)"
                        else -> "Launch (${chosenIds.size})"
                    },
                    icon = if (step < 3) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.PlayArrow,
                    enabled = step < 3 || chosenIds.isNotEmpty(),
                    onClick = {
                        if (step < 3) onStepChange(step + 1) else onLaunch()
                    },
                    modifier = Modifier.weight(1.45f)
                )
            }
        }
    }
}

@Composable
private fun WizardStepTimeline(currentStep: Int) {
    val colors = FitPulseColors.current
    val labels = listOf("Readiness", "Muscles", "Exercises")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { idx, label ->
            val num = idx + 1
            val isActive = currentStep == num
            val isDone = currentStep > num
            val pillColor by animateColorAsState(
                targetValue = when {
                    isActive -> colors.accent
                    isDone -> colors.accent.copy(alpha = 0.25f)
                    else -> colors.card
                },
                animationSpec = tween(220),
                label = "stepNodeColor"
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                        .border(
                            1.dp,
                            if (isActive || isDone) colors.accent else colors.border,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    } else {
                        Text(
                            text = "$num",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isActive) colors.onAccent else colors.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isActive) colors.accent else if (isDone) colors.textPrimary else colors.textSecondary
                )
            }

            if (idx < labels.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isDone) colors.accent else colors.border)
                )
            }
        }
    }
}

@Composable
private fun ReadinessStepBody(
    energy: Float,
    onEnergyChange: (Float) -> Unit,
    fatigue: Float,
    onFatigueChange: (Float) -> Unit,
    soreness: Float,
    onSorenessChange: (Float) -> Unit,
    hasPain: Boolean,
    onPainChange: (Boolean) -> Unit,
    readinessScore: Int,
    readinessAdvice: String
) {
    val colors = FitPulseColors.current
    val scoreColor = when {
        hasPain || readinessScore < 45 -> FitPulseError
        readinessScore < 70 -> FitPulseWarning
        else -> FitPulseSuccess
    }
    val statusBadge = when {
        hasPain -> "SAFETY RECOVERY CAP"
        readinessScore >= 75 -> "PEAK TRAINING WINDOW"
        readinessScore >= 50 -> "MODERATE INTENSITY"
        else -> "LIGHT MOBILITY FOCUS"
    }

    // Hero Biometric Readiness Card
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(1.dp, scoreColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedCircularRing(
            progress = readinessScore / 100f,
            centerLabel = "$readinessScore",
            centerSubLabel = "READY",
            size = 86.dp,
            strokeWidth = 8.dp,
            ringColor = scoreColor
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TagBadge(text = statusBadge, color = scoreColor)
            Text(
                text = readinessAdvice,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary
            )
        }
    }

    ReadinessSliderTile(
        label = "Energy Drive",
        value = energy,
        onValueChange = onEnergyChange,
        icon = Icons.Rounded.Bolt,
        accent = FitPulseSuccess
    )
    ReadinessSliderTile(
        label = "Systemic Fatigue",
        value = fatigue,
        onValueChange = onFatigueChange,
        icon = Icons.Rounded.BatteryChargingFull,
        accent = FitPulseInfo
    )
    ReadinessSliderTile(
        label = "Muscle Soreness",
        value = soreness,
        onValueChange = onSorenessChange,
        icon = Icons.Rounded.FitnessCenter,
        accent = FitPulseWarning
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (hasPain) FitPulseError.copy(alpha = 0.12f) else colors.card)
            .border(1.dp, if (hasPain) FitPulseError else colors.border, RoundedCornerShape(16.dp))
            .clickable { onPainChange(!hasPain) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = if (hasPain) FitPulseError else colors.textSecondary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text("Sharp Pain or Active Injury", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text("Automatically caps volume for safe training", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
            }
        }
        Switch(checked = hasPain, onCheckedChange = onPainChange)
    }
}

@Composable
private fun ReadinessSliderTile(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    icon: ImageVector,
    accent: Color
) {
    val colors = FitPulseColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            }
            TagBadge(text = "${value.toInt()} / 10", color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = accent,
                inactiveTrackColor = colors.border
            )
        )
    }
}

@Composable
private fun TargetMuscleStepBody(
    selectionMode: String,
    onSelectionModeChange: (String) -> Unit,
    selectedParts: List<String>,
    onTogglePart: (String) -> Unit,
    onApplyPreset: (List<String>) -> Unit,
    allExercises: List<ExerciseEntity>,
    totalMatchedForParts: Int
) {
    val colors = FitPulseColors.current

    // Sleek Segmented Mode Toggle (No 2-line wrapping!)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("Single" to "Single Focus", "Multiple" to "Multi-Muscle Split").forEach { (mode, title) ->
            val active = selectionMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (active) colors.accent else Color.Transparent)
                    .clickable { onSelectionModeChange(mode) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
                    ),
                    color = if (active) colors.onAccent else colors.textSecondary,
                    maxLines = 1
                )
            }
        }
    }

    // Quick Gym Split Presets Strip
    if (selectionMode == "Multiple") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SplitPresets) { (presetLabel, presetParts) ->
                val isMatch = selectedParts.size == presetParts.size && selectedParts.containsAll(presetParts)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (isMatch) colors.accent.copy(alpha = 0.22f) else colors.card)
                        .border(1.dp, if (isMatch) colors.accent else colors.border, RoundedCornerShape(50))
                        .clickable { onApplyPreset(presetParts) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isMatch) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = presetLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isMatch) colors.accent else colors.textPrimary
                    )
                }
            }
        }
    }

    // Live Neon Anatomical Heatmap Banner
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(colors.card, colors.accent.copy(alpha = 0.08f))
                )
            )
            .border(1.dp, colors.accent.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AthleteMuscleHeatmapCanvas(
            selectedParts = selectedParts,
            accentColor = colors.accent,
            baseColor = colors.border,
            modifier = Modifier.size(width = 74.dp, height = 114.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TagBadge(text = "${selectedParts.size} ZONE${if (selectedParts.size > 1) "S" else ""} ACTIVE")
            Text(
                text = selectedParts.joinToString(" • "),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary
            )
            Text(
                text = "$totalMatchedForParts tailored exercises unlocked for your selection.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent
            )
        }
    }

    // 2-Column Rich Muscle Zone Grid Cards (10 zones = even 2x5 grid)
    MuscleCatalog.chunked(2).forEach { rowPair ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rowPair.forEach { meta ->
                val selected = meta.name in selectedParts
                val count = allExercises.count { it.muscleGroup.equals(meta.name, ignoreCase = true) }
                MuscleZoneCard(
                    meta = meta,
                    exerciseCount = count,
                    selected = selected,
                    onClick = { onTogglePart(meta.name) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MuscleZoneCard(
    meta: MuscleMeta,
    exerciseCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FitPulseColors.current
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.accent.copy(alpha = 0.16f) else colors.card,
        animationSpec = tween(180),
        label = "muscleCardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.border,
        animationSpec = tween(180),
        label = "muscleCardBorder"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(if (selected) 1.6.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.accent else colors.bgSecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    meta.icon,
                    contentDescription = meta.name,
                    tint = if (selected) colors.onAccent else colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else Color.Transparent)
                    .border(1.dp, if (selected) colors.accent else colors.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Column {
            Text(
                text = meta.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) colors.accent else colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = "$exerciseCount moves • ${meta.subtitle}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AthleteMuscleHeatmapCanvas(
    selectedParts: List<String>,
    accentColor: Color,
    baseColor: Color,
    modifier: Modifier = Modifier
) {
    val hasChest = selectedParts.any { it.equals("Chest", true) }
    val hasBack = selectedParts.any { it.equals("Back", true) }
    val hasShoulders = selectedParts.any { it.equals("Shoulders", true) }
    val hasBiceps = selectedParts.any { it.equals("Biceps", true) }
    val hasTriceps = selectedParts.any { it.equals("Triceps", true) }
    val hasForearms = selectedParts.any { it.equals("Forearms", true) }
    val hasCore = selectedParts.any { it.equals("Core", true) }
    val hasLegs = selectedParts.any { it.equals("Legs", true) }
    val hasFullAura = selectedParts.any { it.equals("Cardio", true) || it.equals("Mobility", true) }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val inactive = baseColor.copy(alpha = 0.65f)

        if (hasFullAura) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, h * 0.5f),
                    radius = h * 0.52f
                ),
                radius = h * 0.52f,
                center = Offset(cx, h * 0.5f)
            )
        }

        // Head
        drawCircle(
            color = if (hasFullAura) accentColor else inactive,
            radius = w * 0.11f,
            center = Offset(cx, h * 0.10f)
        )

        // Shoulders (Left & Right Delts)
        val deltColor = if (hasShoulders || hasFullAura) accentColor else inactive
        drawCircle(color = deltColor, radius = w * 0.09f, center = Offset(cx - w * 0.24f, h * 0.24f))
        drawCircle(color = deltColor, radius = w * 0.09f, center = Offset(cx + w * 0.24f, h * 0.24f))

        // Back / Lats Outer Wing Contour
        if (hasBack) {
            drawRoundRect(
                color = accentColor.copy(alpha = 0.40f),
                topLeft = Offset(cx - w * 0.23f, h * 0.21f),
                size = Size(w * 0.46f, h * 0.24f),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 4f)
            )
        }

        // Chest / Upper Torso
        val chestColor = when {
            hasChest -> accentColor
            hasBack -> accentColor.copy(alpha = 0.72f)
            else -> inactive
        }
        drawRoundRect(
            color = chestColor,
            topLeft = Offset(cx - w * 0.17f, h * 0.21f),
            size = Size(w * 0.34f, h * 0.15f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Core / Abs
        val coreColor = if (hasCore || hasFullAura) accentColor else inactive
        drawRoundRect(
            color = coreColor,
            topLeft = Offset(cx - w * 0.13f, h * 0.38f),
            size = Size(w * 0.26f, h * 0.16f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Upper Arms (Biceps inner / Triceps outer contour)
        val upperArmColor = when {
            hasBiceps || hasTriceps || hasFullAura -> accentColor
            else -> inactive
        }
        drawLine(
            color = upperArmColor,
            start = Offset(cx - w * 0.26f, h * 0.27f),
            end = Offset(cx - w * 0.30f, h * 0.40f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = upperArmColor,
            start = Offset(cx + w * 0.26f, h * 0.27f),
            end = Offset(cx + w * 0.30f, h * 0.40f),
            strokeWidth = w * 0.10f,
            cap = StrokeCap.Round
        )

        // Triceps outer glow ring when specifically selected
        if (hasTriceps) {
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(cx - w * 0.32f, h * 0.28f),
                end = Offset(cx - w * 0.35f, h * 0.39f),
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(cx + w * 0.32f, h * 0.28f),
                end = Offset(cx + w * 0.35f, h * 0.39f),
                strokeWidth = w * 0.04f,
                cap = StrokeCap.Round
            )
        }

        // Forearms (Lower Arm segment)
        val forearmColor = if (hasForearms || hasFullAura) accentColor else inactive
        drawLine(
            color = forearmColor,
            start = Offset(cx - w * 0.31f, h * 0.44f),
            end = Offset(cx - w * 0.35f, h * 0.56f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = forearmColor,
            start = Offset(cx + w * 0.31f, h * 0.44f),
            end = Offset(cx + w * 0.35f, h * 0.56f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round
        )

        // Legs (Left & Right Quads/Calves)
        val legColor = if (hasLegs || hasFullAura) accentColor else inactive
        drawLine(
            color = legColor,
            start = Offset(cx - w * 0.10f, h * 0.57f),
            end = Offset(cx - w * 0.13f, h * 0.92f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = legColor,
            start = Offset(cx + w * 0.10f, h * 0.57f),
            end = Offset(cx + w * 0.13f, h * 0.92f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ExerciseLoadoutStepBody(
    selectedParts: List<String>,
    matchingExercises: List<ExerciseEntity>,
    equipFilter: String,
    onEquipFilterChange: (String) -> Unit,
    chosenIds: List<String>,
    setsPerMove: Int,
    estMinutes: Int,
    onToggleExercise: (String) -> Unit,
    onSelectAllMatching: () -> Unit
) {
    val colors = FitPulseColors.current

    // Live Session Summary Telemetry Bar
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${chosenIds.size}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = colors.accent)
            Text("EXERCISES", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${chosenIds.size * setsPerMove}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = colors.textPrimary)
            Text("TOTAL SETS", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("~$estMinutes m", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = colors.textPrimary)
            Text("EST. TIME", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
    }

    // Equipment Filter + Select All
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(listOf("All", "My Gym", "Dumbbells", "Bodyweight")) { eq ->
                val active = equipFilter == eq
                FilterChip(
                    selected = active,
                    onClick = { onEquipFilterChange(eq) },
                    label = { Text(eq, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.card,
                        labelColor = colors.textPrimary,
                        selectedContainerColor = colors.accent,
                        selectedLabelColor = colors.onAccent
                    )
                )
            }
        }
        TextButton(onClick = onSelectAllMatching) {
            val allIn = matchingExercises.isNotEmpty() && matchingExercises.all { it.id in chosenIds }
            Text(if (allIn) "Clear" else "All", color = colors.accent, fontWeight = FontWeight.Bold)
        }
    }

    if (matchingExercises.isEmpty()) {
        DisclaimerBanner(
            text = "No ${selectedParts.joinToString("/")} exercises match '$equipFilter'. Tap 'All' to view every movement."
        )
    } else {
        matchingExercises.forEach { ex ->
            val checked = ex.id in chosenIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (checked) colors.accent.copy(alpha = 0.14f) else colors.card)
                    .border(
                        if (checked) 1.5.dp else 1.dp,
                        if (checked) colors.accent else colors.border,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onToggleExercise(ex.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (checked) colors.accent else colors.bgSecondary)
                        .border(1.dp, if (checked) colors.accent else colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ex.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${ex.muscleGroup} • ${ex.equipment} • ${ex.difficulty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
                TagBadge(text = "${setsPerMove}×10")
            }
        }
    }
}