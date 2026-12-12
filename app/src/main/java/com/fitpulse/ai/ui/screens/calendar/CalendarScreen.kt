package com.fitpulse.ai.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.model.WorkoutCalendarEntity
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseInfo
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.theme.FitPulseWarning
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun CalendarScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val uid by viewModel.activeUid.collectAsState()
    val entries by viewModel.calendarEntries.collectAsState()

    var viewMode by remember { mutableStateOf("Weekly") } // Daily, Weekly, Monthly
    var selectedDateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<WorkoutCalendarEntity?>(null) }
    var entryToDelete by remember { mutableStateOf<WorkoutCalendarEntity?>(null) }

    val dateRangeKeys = remember(viewMode) {
        when (viewMode) {
            "Daily" -> listOf(DateUtils.todayKey())
            "Weekly" -> (-2..4).map { DateUtils.daysFromNowKey(it) }
            else -> (-7..20).map { DateUtils.daysFromNowKey(it) }
        }
    }

    val visibleEntries = remember(entries, viewMode, selectedDateKey, dateRangeKeys) {
        when (viewMode) {
            "Daily" -> entries.filter { it.dateKey == selectedDateKey }
            "Weekly" -> entries.filter { it.dateKey in dateRangeKeys }
            else -> entries.filter { it.dateKey in dateRangeKeys }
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
                    Text("Workout Calendar", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
                    Text("Schedule workouts, rest days & reminders", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.clip(CircleShape).background(colors.accent)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Schedule Activity", tint = colors.onAccent)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Daily", "Weekly", "Monthly").forEach { mode ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        label = { Text(mode) }
                    )
                }
            }

            // Interactive Date Strip
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dateRangeKeys) { dk ->
                    val dayEntries = entries.filter { it.dateKey == dk }
                    val isSelected = dk == selectedDateKey
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) colors.accent else colors.card)
                            .border(1.dp, if (isSelected) colors.accent else colors.border, RoundedCornerShape(14.dp))
                            .clickable { selectedDateKey = dk }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            DateUtils.dayShortForDateKey(dk),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onAccent else colors.textSecondary
                        )
                        Text(
                            dk.takeLast(2),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) colors.onAccent else colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            dayEntries.take(3).forEach { e ->
                                val dotColor = when (e.entryType) {
                                    "completed" -> FitPulseSuccess
                                    "rest" -> FitPulseInfo
                                    else -> FitPulseWarning
                                }
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.onAccent else dotColor)
                                )
                            }
                        }
                    }
                }
            }

            SecondaryOutlineButton(
                text = "Generate AI Schedule Recommendations",
                icon = Icons.Rounded.AutoAwesome,
                onClick = { viewModel.generateAiCalendarRecommendations() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleEntries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Nothing Scheduled Yet",
                        description = "Add a workout, plan a restorative rest day, or let FitPulse AI recommend a balanced weekly schedule.",
                        actionLabel = "Add Activity",
                        onAction = { showAddDialog = true }
                    )
                }
            } else {
                items(visibleEntries, key = { it.id }) { entry ->
                    val badgeColor = when (entry.entryType) {
                        "completed" -> FitPulseSuccess
                        "rest" -> FitPulseInfo
                        else -> FitPulseWarning
                    }
                    FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TagBadge(entry.entryType.replaceFirstChar { it.uppercase() }, color = badgeColor)
                                    Text(DateUtils.shortLabelForDateKey(entry.dateKey), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "${entry.durationMin} min${if (entry.reminderTime.isNotBlank()) " • Reminder ${entry.reminderTime}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                if (entry.notes.isNotBlank()) {
                                    Text(entry.notes, style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                }
                            }
                            Row {
                                IconButton(onClick = { editingEntry = entry }) {
                                    Icon(Icons.Rounded.EditCalendar, contentDescription = "Reschedule/Edit", tint = colors.textSecondary)
                                }
                                IconButton(onClick = { entryToDelete = entry }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.error)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showAddDialog || editingEntry != null) {
        val base = editingEntry
        var title by remember(base) { mutableStateOf(base?.title ?: "") }
        var dateKey by remember(base) { mutableStateOf(base?.dateKey ?: selectedDateKey) }
        var type by remember(base) { mutableStateOf(base?.entryType ?: "scheduled") }
        var duration by remember(base) { mutableStateOf((base?.durationMin ?: 45).toString()) }
        var reminder by remember(base) { mutableStateOf(base?.reminderTime ?: "18:00") }
        var notes by remember(base) { mutableStateOf(base?.notes ?: "") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingEntry = null },
            containerColor = colors.card,
            title = { Text(if (base == null) "Schedule Activity" else "Edit / Reschedule Activity", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Activity Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateKey, onValueChange = { dateKey = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("scheduled", "rest", "completed").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = duration, onValueChange = { duration = it.filter { c -> c.isDigit() } }, label = { Text("Min") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = reminder, onValueChange = { reminder = it }, label = { Text("Reminder (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && dateKey.length == 10,
                    onClick = {
                        val updated = (base ?: WorkoutCalendarEntity(userId = uid ?: "guest_demo_user", dateKey = dateKey, title = title.trim(), entryType = type)).copy(
                            title = title.trim(),
                            dateKey = dateKey.trim(),
                            entryType = type,
                            durationMin = duration.toIntOrNull() ?: 45,
                            reminderTime = reminder.trim(),
                            notes = notes.trim()
                        )
                        viewModel.saveCalendarEntry(updated)
                        showAddDialog = false
                        editingEntry = null
                    }
                ) { Text("Save", color = colors.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false; editingEntry = null }) { Text("Cancel", color = colors.textSecondary) } }
        )
    }

    entryToDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Scheduled Activity?",
            message = "Remove \"${item.title}\" on ${item.dateKey}?",
            onConfirm = { viewModel.deleteCalendarEntry(item); entryToDelete = null },
            onDismiss = { entryToDelete = null }
        )
    }
}
