package com.fitpulse.ai.ui.screens.recovery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.domain.HealthCalculators
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.*
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecoveryScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val recoveryLogs by viewModel.recoveryLogs.collectAsState()
    val workoutLogs by viewModel.workoutLogs.collectAsState()

    var energy by remember { mutableFloatStateOf(7f) }
    var fatigue by remember { mutableFloatStateOf(3f) }
    var soreness by remember { mutableFloatStateOf(3f) }
    var sleepQuality by remember { mutableFloatStateOf(7f) }
    var sleepHours by remember { mutableFloatStateOf(7.5f) }
    var hasPain by remember { mutableStateOf(false) }
    val soreMuscles = remember { mutableStateListOf<String>() }

    val (previewScore, previewAdvice) = HealthCalculators.evaluateReadiness(
        energy = energy.toInt(),
        fatigue = fatigue.toInt(),
        soreness = soreness.toInt(),
        sleepQuality = sleepQuality.toInt(),
        hasPainOrInjury = hasPain
    )

    val recent7dWorkouts = workoutLogs.count { it.dateKey >= DateUtils.daysAgoKey(6) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Recovery & Readiness", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text("Monitor fatigue, soreness, sleep & training load safely", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        // Daily Readiness Preview & Load Context
        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedCircularRing(
                        progress = previewScore / 100f,
                        centerLabel = "$previewScore",
                        centerSubLabel = "Readiness",
                        ringColor = when {
                            hasPain || previewScore < 45 -> FitPulseError
                            previewScore < 70 -> FitPulseWarning
                            else -> FitPulseSuccess
                        },
                        size = 104.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recent Training Load", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("$recent7dWorkouts workouts logged in the last 7 days", style = MaterialTheme.typography.bodySmall, color = colors.accent)
                        Text(previewAdvice, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }

        // Interactive Readiness Check-In Form
        item {
            FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                Text("Daily Readiness Check-In", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))

                RecoverySliderRow("Energy Level", energy, { energy = it }, "${energy.toInt()}/10")
                RecoverySliderRow("Fatigue Level", fatigue, { fatigue = it }, "${fatigue.toInt()}/10")
                RecoverySliderRow("Muscle Soreness", soreness, { soreness = it }, "${soreness.toInt()}/10")
                RecoverySliderRow("Sleep Quality", sleepQuality, { sleepQuality = it }, "${sleepQuality.toInt()}/10")
                RecoverySliderRow("Sleep Duration", sleepHours, { sleepHours = (it * 2).toInt() / 2f }, "${sleepHours} hrs", 3f..12f)

                Spacer(modifier = Modifier.height(8.dp))
                Text("Sore Muscle Areas (optional)", style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeedData.bodyParts.filter { it != "Cardio" && it != "Mobility" }.forEach { m ->
                        val selected = m in soreMuscles
                        FilterChip(
                            selected = selected,
                            onClick = { if (selected) soreMuscles.remove(m) else soreMuscles.add(m) },
                            label = { Text(m) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasPain, onCheckedChange = { hasPain = it })
                    Text("Experiencing sharp pain, joint discomfort, or exhaustion", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }

                if (hasPain || fatigue >= 8f) {
                    Spacer(modifier = Modifier.height(6.dp))
                    DisclaimerBanner(
                        text = "Never exercise through significant pain or exhaustion. Take a full rest day, hydrate, and consult a healthcare professional if pain persists.",
                        isWarning = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                NeonPrimaryButton(
                    text = "Save Today's Readiness Check-In",
                    icon = Icons.Rounded.Favorite,
                    onClick = {
                        viewModel.submitRecoveryCheckIn(
                            energy = energy.toInt(),
                            fatigue = fatigue.toInt(),
                            soreness = soreness.toInt(),
                            sleepQuality = sleepQuality.toInt(),
                            sleepHours = sleepHours.toDouble(),
                            soreMuscles = soreMuscles.toList(),
                            hasPainOrInjury = hasPain
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Recovery Trend Chart
        if (recoveryLogs.isNotEmpty()) {
            item {
                val points = recoveryLogs.take(7).reversed().map {
                    ChartBarPoint(DateUtils.shortLabelForDateKey(it.dateKey), it.readinessScore.toFloat())
                }
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Readiness Score History", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    InteractiveLineChart(points = points, lineColor = FitPulseSuccess, height = 140.dp)
                }
            }

            item { SectionHeader(title = "Recent Check-Ins") }

            items(recoveryLogs.take(10), key = { it.id }) { log ->
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(DateUtils.shortLabelForDateKey(log.dateKey), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        TagBadge(
                            "Readiness ${log.readinessScore}/100",
                            color = if (log.readinessScore >= 70) FitPulseSuccess else if (log.readinessScore >= 45) FitPulseWarning else FitPulseError
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Energy ${log.energyLevel}/10 • Fatigue ${log.fatigueLevel}/10 • Soreness ${log.muscleSoreness}/10 • Sleep ${log.sleepHours}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(log.recommendation, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun RecoverySliderRow(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    displayValue: String,
    range: ClosedFloatingPointRange<Float> = 1f..10f
) {
    val colors = FitPulseColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
            Text(displayValue, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = colors.accent)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
