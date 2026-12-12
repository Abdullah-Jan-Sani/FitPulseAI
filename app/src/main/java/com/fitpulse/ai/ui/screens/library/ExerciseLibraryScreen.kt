package com.fitpulse.ai.ui.screens.library

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.data.model.ExerciseEntity
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun ExerciseLibraryScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val uid by viewModel.activeUid.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val setLogs by viewModel.setLogs.collectAsState()

    var query by remember { mutableStateOf("") }
    var selectedMuscle by remember { mutableStateOf("All") }
    var selectedEquip by remember { mutableStateOf("All") }
    var inspectedExercise by remember { mutableStateOf<ExerciseEntity?>(null) }
    var showCreateCustom by remember { mutableStateOf(false) }
    var exerciseToDelete by remember { mutableStateOf<ExerciseEntity?>(null) }

    val muscles = listOf("All") + SeedData.bodyParts
    val equipments = listOf("All", "Commercial Gym", "Local Gym", "Dumbbells", "Resistance Bands", "Pull-up Bar", "Bodyweight")

    val filtered = remember(exercises, query, selectedMuscle, selectedEquip) {
        exercises.filter { ex ->
            (query.isBlank() || ex.name.contains(query, true) || ex.muscleGroup.contains(query, true) || ex.specificMachine.contains(query, true)) &&
                (selectedMuscle == "All" || ex.muscleGroup.equals(selectedMuscle, true)) &&
                (selectedEquip == "All" || ex.equipment.equals(selectedEquip, true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Exercise Library", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                    Text("${filtered.size} movements • Commercial, Local Gym & Home", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconButton(
                    onClick = { showCreateCustom = true },
                    modifier = Modifier.clip(CircleShape).background(colors.accent)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Custom Exercise", tint = colors.onAccent)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search exercises, muscles, machines...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(muscles) { m ->
                    FilterChip(selected = selectedMuscle == m, onClick = { selectedMuscle = m }, label = { Text(m) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(equipments) { eq ->
                    FilterChip(selected = selectedEquip == eq, onClick = { selectedEquip = eq }, label = { Text(eq) })
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.SearchOff,
                        title = "No Matching Exercises",
                        description = "Try clearing a filter or create your own custom exercise.",
                        actionLabel = "Add Custom Exercise",
                        onAction = { showCreateCustom = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { ex ->
                    FitPulseCard(onClick = { inspectedExercise = ex }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(ex.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    if (ex.isCustom) TagBadge("Custom")
                                }
                                Text(
                                    "${ex.muscleGroup} • ${ex.equipment}${if (ex.specificMachine.isNotBlank()) " (${ex.specificMachine})" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TagBadge(text = ex.difficulty)
                                if (ex.isCustom) {
                                    IconButton(onClick = { exerciseToDelete = ex }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    inspectedExercise?.let { ex ->
        val historySets = setLogs.filter { it.exerciseName.equals(ex.name, true) }.take(5)
        AlertDialog(
            onDismissRequest = { inspectedExercise = null },
            containerColor = colors.card,
            title = { Text(ex.name, color = colors.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagBadge(ex.muscleGroup)
                        TagBadge(ex.equipment)
                        TagBadge(ex.difficulty)
                    }
                    if (ex.secondaryMuscles.isNotBlank()) {
                        Text("Secondary: ${ex.secondaryMuscles}", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                    Text("How to Perform", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                    Text(ex.instructions, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    if (ex.easierAlternative.isNotBlank()) {
                        Text("Easier Alternative", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                        Text(ex.easierAlternative, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (ex.progressionTip.isNotBlank()) {
                        Text("Progression Tip", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                        Text(ex.progressionTip, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (historySets.isNotEmpty()) {
                        Text("Your Recent Logged Sets", style = MaterialTheme.typography.titleSmall, color = colors.accent)
                        historySets.forEach { s ->
                            Text("• Set ${s.setNumber}: ${s.reps} reps @ ${s.weightKg} kg", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedExercise = null }) {
                    Text("Close", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCreateCustom) {
        var name by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf("Chest") }
        var equipment by remember { mutableStateOf("Dumbbells") }
        var difficulty by remember { mutableStateOf("Beginner") }
        var instructions by remember { mutableStateOf("") }
        var easier by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateCustom = false },
            containerColor = colors.card,
            title = { Text("Add Custom Exercise", color = colors.textPrimary) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Target Muscle Group *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = difficulty, onValueChange = { difficulty = it }, label = { Text("Difficulty") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = easier, onValueChange = { easier = it }, label = { Text("Easier Alternative") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && instructions.isNotBlank(),
                    onClick = {
                        viewModel.saveCustomExercise(
                            ExerciseEntity(
                                userId = uid ?: "guest_demo_user",
                                name = name.trim(),
                                muscleGroup = muscle.trim(),
                                equipment = equipment.trim(),
                                difficulty = difficulty.trim(),
                                instructions = instructions.trim(),
                                easierAlternative = easier.trim(),
                                isCustom = true
                            )
                        )
                        showCreateCustom = false
                    }
                ) {
                    Text("Save", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showCreateCustom = false }) { Text("Cancel", color = colors.textSecondary) } }
        )
    }

    exerciseToDelete?.let { ex ->
        ConfirmDeleteDialog(
            title = "Delete Custom Exercise?",
            message = "Remove \"${ex.name}\" from your Exercise Library?",
            onConfirm = { viewModel.deleteCustomExercise(ex); exerciseToDelete = null },
            onDismiss = { exerciseToDelete = null }
        )
    }
}
