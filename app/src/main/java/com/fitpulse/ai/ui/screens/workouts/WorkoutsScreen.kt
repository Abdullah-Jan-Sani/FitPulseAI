package com.fitpulse.ai.ui.screens.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.data.model.RoutineExerciseItem
import com.fitpulse.ai.data.model.WorkoutLogEntity
import com.fitpulse.ai.data.model.WorkoutRoutineEntity
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.navigation.AppRoute
import com.fitpulse.ai.ui.screens.dashboard.StartWorkoutGuidedWizardDialog
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import kotlinx.coroutines.delay

@Composable
fun WorkoutsScreen(
    viewModel: FitPulseViewModel,
    onNavigate: (String) -> Unit
) {
    val colors = FitPulseColors.current
    val uid by viewModel.activeUid.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val logs by viewModel.workoutLogs.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val activeWorkout by viewModel.activeWorkout.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRoutine by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var showCreateRoutine by remember { mutableStateOf(false) }
    var routineToDelete by remember { mutableStateOf<WorkoutRoutineEntity?>(null) }
    var logToDelete by remember { mutableStateOf<WorkoutLogEntity?>(null) }
    var showGuidedStart by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
    ) {
        // Header + Action Buttons
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Workouts", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                    Text("Routines, AI plans, active tracking & logs", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconButton(
                    onClick = { showCreateRoutine = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create Routine", tint = colors.onAccent)
                }
            }

            if (activeWorkout != null) {
                Spacer(modifier = Modifier.height(10.dp))
                FitPulseCard(highlightAccent = true, onClick = { onNavigate(AppRoute.ACTIVE_WORKOUT) }, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = colors.accent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Workout In Progress", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                Text(activeWorkout!!.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                        }
                        Text("Resume →", style = MaterialTheme.typography.labelLarge, color = colors.accent)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonPrimaryButton(
                    text = "Guided Start",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { showGuidedStart = true },
                    modifier = Modifier.weight(1f)
                )
                SecondaryOutlineButton(
                    text = "AI Generator",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { onNavigate(AppRoute.AI_WORKOUT_GEN) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            SecondaryOutlineButton(
                text = "Open AI Exercise Form Checker (Camera)",
                icon = Icons.Rounded.AccessibilityNew,
                onClick = { onNavigate(AppRoute.FORM_CHECKER) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accent
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Saved Routines (${routines.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("History (${logs.size})") })
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedTab == 0) {
                if (routines.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.FitnessCenter,
                            title = "No Saved Routines Yet",
                            description = "Create a custom routine or generate a personalized plan with the AI Workout Generator.",
                            actionLabel = "Create Routine",
                            onAction = { showCreateRoutine = true }
                        )
                    }
                } else {
                    items(routines, key = { it.id }) { routine ->
                        val itemsList = remember(routine.exercisesJson) {
                            viewModel.repository.parseRoutineExercises(routine.exercisesJson)
                        }
                        FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(routine.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        if (routine.isAiGenerated) TagBadge("AI")
                                    }
                                    Text(
                                        "${itemsList.size} exercises • ${routine.estimatedDurationMin} min • ${routine.difficulty}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingRoutine = routine }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { routineToDelete = routine }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error)
                                    }
                                }
                            }
                            if (itemsList.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    itemsList.joinToString(" • ") { "${it.name} (${it.sets}×${it.reps})" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            NeonPrimaryButton(
                                text = "Start Routine",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = {
                                    viewModel.startWorkoutFromExercises(
                                        title = routine.title,
                                        bodyParts = routine.targetMusclesCsv.split(",").filter { it.isNotBlank() },
                                        readinessScore = 78,
                                        selectedExercises = itemsList,
                                        routineId = routine.id
                                    )
                                    onNavigate(AppRoute.ACTIVE_WORKOUT)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                if (logs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.History,
                            title = "No Completed Workouts Yet",
                            description = "Finish your first guided or custom workout session to track volume, sets, and personal records.",
                            actionLabel = "Start First Workout",
                            onAction = { showGuidedStart = true }
                        )
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text(
                                        "${log.dateKey} • ${log.durationMinutes} min • ${log.totalSets} sets • ${log.totalVolumeKg.toInt()} kg vol",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    if (log.notes.isNotBlank()) {
                                        Text(log.notes, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                    }
                                }
                                IconButton(onClick = { logToDelete = log }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log", tint = colors.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateRoutine || editingRoutine != null) {
        RoutineEditorDialog(
            userId = uid ?: "guest_demo_user",
            existing = editingRoutine,
            existingExercises = editingRoutine?.let { viewModel.repository.parseRoutineExercises(it.exercisesJson) } ?: emptyList(),
            allExercises = exercises,
            onDismiss = { showCreateRoutine = false; editingRoutine = null },
            onSave = { routine ->
                viewModel.saveRoutine(routine)
                showCreateRoutine = false
                editingRoutine = null
            },
            serialize = { viewModel.repository.serializeRoutineExercises(it) }
        )
    }

    routineToDelete?.let { r ->
        ConfirmDeleteDialog(
            title = "Delete Routine?",
            message = "Remove \"${r.title}\" from your saved routines?",
            onConfirm = { viewModel.deleteRoutine(r); routineToDelete = null },
            onDismiss = { routineToDelete = null }
        )
    }

    logToDelete?.let { l ->
        ConfirmDeleteDialog(
            title = "Delete Workout Record?",
            message = "Delete \"${l.title}\" logged on ${l.dateKey}?",
            onConfirm = { viewModel.deleteWorkoutLog(l); logToDelete = null },
            onDismiss = { logToDelete = null }
        )
    }

    if (showGuidedStart) {
        StartWorkoutGuidedWizardDialog(
            exercises = exercises,
            defaultEquipment = prefs?.equipmentCategory ?: "Full Commercial Gym",
            onDismiss = { showGuidedStart = false },
            onStartSession = { title, bodyParts, readinessScore, chosen ->
                showGuidedStart = false
                viewModel.startWorkoutFromExercises(title, bodyParts, readinessScore, chosen)
                onNavigate(AppRoute.ACTIVE_WORKOUT)
            }
        )
    }
}

@Composable
private fun RoutineEditorDialog(
    userId: String,
    existing: WorkoutRoutineEntity?,
    existingExercises: List<RoutineExerciseItem>,
    allExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSave: (WorkoutRoutineEntity) -> Unit,
    serialize: (List<RoutineExerciseItem>) -> String
) {
    val colors = FitPulseColors.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var difficulty by remember { mutableStateOf(existing?.difficulty ?: "Intermediate") }
    var duration by remember { mutableStateOf((existing?.estimatedDurationMin ?: 40).toString()) }
    var search by remember { mutableStateOf("") }
    val picked = remember { mutableStateListOf<RoutineExerciseItem>().apply { addAll(existingExercises) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = { Text(if (existing == null) "Create Workout Routine" else "Edit Routine", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Routine Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Notes / Focus") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = duration,
                        onValueChange = { duration = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    listOf("Beginner", "Intermediate", "Advanced").forEach { lvl ->
                        FilterChip(selected = difficulty == lvl, onClick = { difficulty = lvl }, label = { Text(lvl.take(3)) })
                    }
                }

                Text("Selected Exercises (${picked.size})", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                picked.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.bgSecondary)
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Text("${item.sets} sets × ${item.reps} • ${item.restSeconds}s rest", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        IconButton(onClick = { picked[idx] = item.copy(sets = (item.sets + 1).coerceAtMost(6)) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add set", tint = colors.accent)
                        }
                        IconButton(onClick = { picked.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = colors.error)
                        }
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Add Exercise from Library") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                allExercises.filter { it.name.contains(search, true) || it.muscleGroup.contains(search, true) }
                    .take(6)
                    .forEach { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    picked.add(
                                        RoutineExerciseItem(
                                            exerciseId = ex.id,
                                            name = ex.name,
                                            targetMuscle = ex.muscleGroup,
                                            sets = 3,
                                            reps = "10-12",
                                            restSeconds = 60,
                                            equipment = ex.equipment,
                                            instructions = ex.instructions,
                                            easierAlternative = ex.easierAlternative,
                                            progressionSuggestion = ex.progressionTip
                                        )
                                    )
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(ex.name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("${ex.muscleGroup} • ${ex.equipment}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Add", tint = colors.accent)
                        }
                    }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty() && picked.isNotEmpty(),
                onClick = {
                    val entity = (existing ?: WorkoutRoutineEntity(userId = userId, title = title.trim())).copy(
                        title = title.trim(),
                        description = description.trim(),
                        difficulty = difficulty,
                        estimatedDurationMin = duration.toIntOrNull() ?: 40,
                        targetMusclesCsv = picked.map { it.targetMuscle }.distinct().joinToString(","),
                        exercisesJson = serialize(picked.toList())
                    )
                    onSave(entity)
                }
            ) {
                Text("Save Routine", color = colors.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } }
    )
}

/**
 * Interactive Active Workout Screen with live elapsed timer, automatic rest countdown timer,
 * per-set reps/weight editing, previous performance, next exercise preview, pause & finish summary!
 */
@Composable
fun ActiveWorkoutScreen(
    viewModel: FitPulseViewModel,
    onExitToDashboard: () -> Unit
) {
    val colors = FitPulseColors.current
    val state by viewModel.activeWorkout.collectAsState()
    val summary by viewModel.lastCompletionSummary.collectAsState()

    // Live elapsed clock + rest countdown
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(state?.isPaused, state != null) {
        while (state != null) {
            delay(1000L)
            if (state?.isPaused == false) {
                elapsedSeconds++
                val rest = state?.restRemainingSeconds ?: 0
                if (rest > 0) viewModel.adjustRestTimer(rest - 1)
            }
        }
    }

    // Completion Summary State
    if (state == null && summary != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgMain)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = colors.accent, modifier = Modifier.size(76.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Workout Complete!", style = MaterialTheme.typography.displaySmall, color = colors.textPrimary)
            Text(summary!!.title, style = MaterialTheme.typography.titleMedium, color = colors.accent)
            Spacer(modifier = Modifier.height(22.dp))
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Duration", "${summary!!.durationMinutes} min", icon = Icons.Rounded.Timer, modifier = Modifier.weight(1f))
                    MetricPill("Sets Logged", "${summary!!.totalSets}", icon = Icons.Rounded.CheckCircle, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Total Volume", "${summary!!.totalVolumeKg.toInt()} kg", icon = Icons.Rounded.FitnessCenter, modifier = Modifier.weight(1f))
                    MetricPill("New PRs", "${summary!!.prsCount}", icon = Icons.Rounded.Star, accentColor = FitPulseSuccess, modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            NeonPrimaryButton(
                text = "Return to Dashboard",
                onClick = onExitToDashboard,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    val workout = state
    if (workout == null || workout.exercises.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgMain)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = Icons.Rounded.FitnessCenter,
                title = "No Active Workout",
                description = "Start a routine or guided session from Dashboard or Workouts.",
                actionLabel = "Back to Dashboard",
                onAction = onExitToDashboard
            )
        }
        return
    }

    val currentEx = workout.exercises[workout.currentExerciseIndex]
    val nextEx = workout.exercises.getOrNull(workout.currentExerciseIndex + 1)
    var showFinishDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .padding(16.dp)
    ) {
        // Top Status Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(workout.title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                val mm = elapsedSeconds / 60
                val ss = elapsedSeconds % 60
                Text(
                    "Elapsed: %02d:%02d • Exercise %d/%d".format(mm, ss, workout.currentExerciseIndex + 1, workout.exercises.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = { viewModel.togglePauseActiveWorkout() }) {
                    Icon(
                        if (workout.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause/Resume",
                        tint = colors.accent
                    )
                }
                Button(
                    onClick = { showFinishDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Finish", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Rest Timer Banner
        if (workout.restRemainingSeconds > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            FitPulseCard(highlightAccent = true, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HourglassBottom, contentDescription = null, tint = colors.accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Rest Timer: ${workout.restRemainingSeconds}s", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                    }
                    Row {
                        TextButton(onClick = { viewModel.adjustRestTimer(workout.restRemainingSeconds + 15) }) {
                            Text("+15s", color = colors.textPrimary)
                        }
                        TextButton(onClick = { viewModel.adjustRestTimer(0) }) {
                            Text("Skip", color = colors.accent)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable Current Exercise Details + Sets
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        TagBadge(text = currentEx.targetMuscle)
                        Text(currentEx.previousBest, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(currentEx.name, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(currentEx.instructions, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sets & Resistance", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    TextButton(onClick = { viewModel.addSetToActiveExercise(workout.currentExerciseIndex) }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Set", color = colors.accent)
                    }
                }
            }

            items(currentEx.sets.size) { setIdx ->
                val row = currentEx.sets[setIdx]
                var repsStr by remember(workout.currentExerciseIndex, setIdx, row.reps) { mutableStateOf(row.reps.toString()) }
                var weightStr by remember(workout.currentExerciseIndex, setIdx, row.weightKg) {
                    mutableStateOf(if (row.weightKg == 0.0) "0" else row.weightKg.toString().removeSuffix(".0"))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (row.completed) colors.accent.copy(alpha = 0.14f) else colors.card)
                        .border(1.dp, if (row.completed) colors.accent else colors.border, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Set ${row.setNumber}", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, modifier = Modifier.width(44.dp))
                    OutlinedTextField(
                        value = weightStr,
                        onValueChange = {
                            weightStr = it.filter { c -> c.isDigit() || c == '.' }
                            viewModel.updateActiveSet(workout.currentExerciseIndex, setIdx, repsStr.toIntOrNull() ?: 0, weightStr.toDoubleOrNull() ?: 0.0, row.completed)
                        },
                        label = { Text("kg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsStr,
                        onValueChange = {
                            repsStr = it.filter { c -> c.isDigit() }
                            viewModel.updateActiveSet(workout.currentExerciseIndex, setIdx, repsStr.toIntOrNull() ?: 0, weightStr.toDoubleOrNull() ?: 0.0, row.completed)
                        },
                        label = { Text("Reps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            viewModel.updateActiveSet(
                                workout.currentExerciseIndex,
                                setIdx,
                                repsStr.toIntOrNull() ?: row.reps,
                                weightStr.toDoubleOrNull() ?: row.weightKg,
                                !row.completed
                            )
                        }
                    ) {
                        Icon(
                            if (row.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "Complete Set",
                            tint = if (row.completed) colors.accent else colors.textSecondary
                        )
                    }
                    if (currentEx.sets.size > 1) {
                        IconButton(onClick = { viewModel.removeSetFromActiveExercise(workout.currentExerciseIndex, setIdx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Delete Set", tint = colors.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = workout.notes,
                    onValueChange = { viewModel.updateActiveWorkoutNotes(it) },
                    label = { Text("Workout Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (nextEx != null) {
                item {
                    FitPulseCard(
                        onClick = { viewModel.selectActiveExercise(workout.currentExerciseIndex + 1) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("UP NEXT", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                        Text("${nextEx.name} (${nextEx.targetMuscle})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryOutlineButton(
                text = "Prev Exercise",
                enabled = workout.currentExerciseIndex > 0,
                onClick = { viewModel.selectActiveExercise(workout.currentExerciseIndex - 1) },
                modifier = Modifier.weight(1f)
            )
            NeonPrimaryButton(
                text = if (workout.currentExerciseIndex < workout.exercises.lastIndex) "Next Exercise" else "Finish Workout",
                onClick = {
                    if (workout.currentExerciseIndex < workout.exercises.lastIndex) {
                        viewModel.selectActiveExercise(workout.currentExerciseIndex + 1)
                    } else {
                        showFinishDialog = true
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showFinishDialog) {
        val completedSetsCount = workout.exercises.sumOf { ex -> ex.sets.count { it.completed } }
        val totalSetsCount = workout.exercises.sumOf { it.sets.size }
        val estVolumeKg = workout.exercises.sumOf { ex ->
            ex.sets.filter { it.completed }.sumOf { s ->
                if (s.weightKg > 0) s.weightKg * s.reps else s.reps * 10.0
            }
        }
        val durationMin = (elapsedSeconds / 60).coerceAtLeast(1)

        Dialog(
            onDismissRequest = { showFinishDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.card)
                    .border(1.5.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Finish Workout?",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.bgSecondary)
                        .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${durationMin}m",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                        Text("Time", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$completedSetsCount/$totalSetsCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text("Sets", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${estVolumeKg.toInt()} kg",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = FitPulseSuccess
                        )
                        Text("Volume", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                NeonPrimaryButton(
                    text = "Save Workout",
                    icon = Icons.Rounded.CheckCircle,
                    onClick = {
                        showFinishDialog = false
                        viewModel.finishActiveWorkout {}
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                SecondaryOutlineButton(
                    text = "Keep Going",
                    onClick = { showFinishDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = {
                        showFinishDialog = false
                        viewModel.cancelActiveWorkout()
                        onExitToDashboard()
                    }
                ) {
                    Text(
                        "Discard Workout",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.error
                    )
                }
            }
        }
    }
}