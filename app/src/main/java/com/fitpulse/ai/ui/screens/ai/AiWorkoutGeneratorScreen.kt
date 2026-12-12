package com.fitpulse.ai.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.ai.WorkoutGenerationInput
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.navigation.AppRoute
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiWorkoutGeneratorScreen(
    viewModel: FitPulseViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = FitPulseColors.current
    val prefs by viewModel.preferences.collectAsState()
    val workoutLogs by viewModel.workoutLogs.collectAsState()
    val recoveryLogs by viewModel.recoveryLogs.collectAsState()
    val generatedPlan by viewModel.generatedWorkout.collectAsState()
    val isGenerating by viewModel.isGeneratingWorkout.collectAsState()

    val latestReadiness = recoveryLogs.firstOrNull()?.readinessScore

    var selectedGoal by remember(prefs) {
        mutableStateOf(prefs?.fitnessGoalsCsv?.split(",")?.firstOrNull { it.isNotBlank() } ?: "General fitness")
    }
    var experience by remember(prefs) { mutableStateOf(prefs?.experienceLevel ?: "Intermediate") }
    var equipment by remember(prefs) { mutableStateOf(prefs?.equipmentCategory ?: "Full Commercial Gym") }
    var duration by remember(prefs) { mutableFloatStateOf((prefs?.preferredDurationMin ?: 45).toFloat()) }
    var energy by remember { mutableFloatStateOf(7f) }
    var soreness by remember { mutableFloatStateOf(3f) }
    val selectedBodyParts = remember { mutableStateListOf("Chest", "Back", "Legs") }
    var editingExerciseIndex by remember { mutableStateOf<Int?>(null) }

    fun triggerGenerate() {
        viewModel.generateAiWorkout(
            WorkoutGenerationInput(
                goals = listOf(selectedGoal),
                experience = experience,
                equipment = equipment,
                durationMin = duration.toInt(),
                targetBodyParts = selectedBodyParts.toList(),
                energyLevel = energy.toInt(),
                sorenessLevel = soreness.toInt(),
                trainingFrequencyDays = prefs?.availableDaysCsv?.split(",")?.count { it.isNotBlank() } ?: 3,
                recentWorkoutsCount = workoutLogs.size,
                latestReadinessScore = latestReadiness
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("AI Workout Generator", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text(
                if (viewModel.repository.aiService.isGeminiConfigured)
                    "Powered by Gemini AI • Adapts to equipment, goals & recovery"
                else
                    "Running FitPulse Offline Adaptive Engine • Add Gemini key in Settings for cloud AI",
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent
            )
        }

        // Configuration Card
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("1. Goal & Experience", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("General fitness", "Strength development", "Endurance", "Mobility", "Athletic performance").forEach { g ->
                        FilterChip(selected = selectedGoal == g, onClick = { selectedGoal = g }, label = { Text(g) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Beginner", "Intermediate", "Advanced").forEach { exp ->
                        FilterChip(selected = experience == exp, onClick = { experience = exp }, label = { Text(exp) })
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("2. Equipment & Target Body Parts", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Full Commercial Gym", "Local Gym", "Dumbbells", "Resistance bands", "Pull-up bar", "Bodyweight only").forEach { eq ->
                        FilterChip(selected = equipment == eq, onClick = { equipment = eq }, label = { Text(eq) })
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("Full Body") + SeedData.bodyParts).forEach { part ->
                        val active = part in selectedBodyParts
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (part == "Full Body") {
                                    selectedBodyParts.clear(); selectedBodyParts.add("Full Body")
                                } else {
                                    selectedBodyParts.remove("Full Body")
                                    if (active && selectedBodyParts.size > 1) selectedBodyParts.remove(part) else if (!active) selectedBodyParts.add(part)
                                }
                            },
                            label = { Text(part) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("3. Duration (${duration.toInt()} min) • Energy (${energy.toInt()}/10) • Soreness (${soreness.toInt()}/10)", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                Slider(value = duration, onValueChange = { duration = (it / 5).toInt() * 5f }, valueRange = 15f..90f)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Energy: ${energy.toInt()}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..10f, steps = 8)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Soreness: ${soreness.toInt()}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        Slider(value = soreness, onValueChange = { soreness = it }, valueRange = 1f..10f, steps = 8)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                NeonPrimaryButton(
                    text = if (isGenerating) "Generating Plan..." else "Generate Workout",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = !isGenerating,
                    onClick = { triggerGenerate() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Generated Plan Display
        generatedPlan?.let { plan ->
            item {
                FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagBadge(plan.sourceEngine)
                        Text("${plan.estimatedDurationMin} min • ${plan.difficulty}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(plan.title, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(plan.coachNotes, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryOutlineButton(
                            text = "Regenerate",
                            icon = Icons.Rounded.Refresh,
                            onClick = { triggerGenerate() },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryOutlineButton(
                            text = "Save Workout",
                            icon = Icons.Rounded.BookmarkAdd,
                            onClick = { viewModel.saveGeneratedWorkout() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    NeonPrimaryButton(
                        text = "Start Workout Now",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            viewModel.saveGeneratedWorkout()
                            viewModel.startWorkoutFromExercises(
                                title = plan.title,
                                bodyParts = plan.targetMuscles,
                                readinessScore = latestReadiness ?: (energy.toInt() * 10),
                                selectedExercises = plan.exercises
                            )
                            onNavigate(AppRoute.ACTIVE_WORKOUT)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            itemsIndexed(plan.exercises) { idx, ex ->
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${ex.name}", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "${ex.targetMuscle} • ${ex.sets} sets × ${ex.reps} • Rest ${ex.restSeconds}s • ${ex.equipment}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                        Row {
                            IconButton(onClick = { editingExerciseIndex = idx }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit Exercise", tint = colors.textSecondary)
                            }
                            IconButton(onClick = { viewModel.replaceGeneratedExercise(idx) }) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Replace Exercise", tint = colors.accent)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(ex.instructions, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    if (ex.easierAlternative.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Easier alternative: ${ex.easierAlternative}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    if (ex.progressionSuggestion.isNotBlank()) {
                        Text("Progression: ${ex.progressionSuggestion}", style = MaterialTheme.typography.labelSmall, color = colors.info)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    editingExerciseIndex?.let { idx ->
        val ex = generatedPlan?.exercises?.getOrNull(idx)
        if (ex != null) {
            var setsStr by remember { mutableStateOf(ex.sets.toString()) }
            var repsStr by remember { mutableStateOf(ex.reps) }
            var restStr by remember { mutableStateOf(ex.restSeconds.toString()) }
            AlertDialog(
                onDismissRequest = { editingExerciseIndex = null },
                containerColor = colors.card,
                title = { Text("Edit ${ex.name}", color = colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter { c -> c.isDigit() } }, label = { Text("Sets") }, singleLine = true)
                        OutlinedTextField(value = repsStr, onValueChange = { repsStr = it }, label = { Text("Reps / Hold") }, singleLine = true)
                        OutlinedTextField(value = restStr, onValueChange = { restStr = it.filter { c -> c.isDigit() } }, label = { Text("Rest (seconds)") }, singleLine = true)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.updateGeneratedExercise(idx, setsStr.toIntOrNull() ?: ex.sets, repsStr.ifBlank { ex.reps }, restStr.toIntOrNull() ?: ex.restSeconds)
                        editingExerciseIndex = null
                    }) { Text("Apply", color = colors.accent, fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { editingExerciseIndex = null }) { Text("Cancel", color = colors.textSecondary) } }
            )
        }
    }
}
