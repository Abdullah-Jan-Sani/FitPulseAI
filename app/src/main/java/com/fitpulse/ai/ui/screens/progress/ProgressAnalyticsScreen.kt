package com.fitpulse.ai.ui.screens.progress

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
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.domain.DateUtils
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.*
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun ProgressAnalyticsScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Analytics", "Skill Tree", "Weekly AI Report")

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2) viewModel.refreshWeeklyReport()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Progress & Analytics", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text("Training volume, personal records, skill tree & weekly AI insights", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accent
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> AnalyticsTab(viewModel)
                1 -> SkillTreeTab(viewModel)
                else -> WeeklyAiReportTab(viewModel)
            }
        }
    }
}

@Composable
private fun AnalyticsTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val workoutLogs by viewModel.workoutLogs.collectAsState()
    val setLogs by viewModel.setLogs.collectAsState()
    val recoveryLogs by viewModel.recoveryLogs.collectAsState()

    var range by remember { mutableStateOf("30D") } // 7D, 30D, 90D, ALL
    val cutoffDate = remember(range) {
        when (range) {
            "7D" -> DateUtils.daysAgoKey(6)
            "30D" -> DateUtils.daysAgoKey(29)
            "90D" -> DateUtils.daysAgoKey(89)
            else -> "0000-00-00"
        }
    }

    val filteredLogs = remember(workoutLogs, cutoffDate) {
        workoutLogs.filter { it.dateKey >= cutoffDate }
    }
    val filteredRecovery = remember(recoveryLogs, cutoffDate) {
        recoveryLogs.filter { it.dateKey >= cutoffDate }
    }

    val trackedExercises = remember(setLogs) {
        setLogs.map { it.exerciseName }.distinct()
    }
    var selectedExercise by remember(trackedExercises) {
        mutableStateOf(trackedExercises.firstOrNull() ?: "")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7D", "30D", "90D", "ALL").forEach { r ->
                    FilterChip(
                        selected = range == r,
                        onClick = { range = r },
                        label = { Text(if (r == "ALL") "All Time" else r) }
                    )
                }
            }
        }

        item {
            val totalMins = filteredLogs.sumOf { it.durationMinutes }
            val totalVol = filteredLogs.sumOf { it.totalVolumeKg }
            val avgReadiness = if (filteredRecovery.isNotEmpty()) filteredRecovery.map { it.readinessScore }.average().toInt() else null

            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Workouts", "${filteredLogs.size}", icon = Icons.Rounded.FitnessCenter, modifier = Modifier.weight(1f))
                    MetricPill("Total Time", "$totalMins min", icon = Icons.Rounded.Timer, modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Volume", "${totalVol.toInt()} kg", icon = Icons.Rounded.TrendingUp, accentColor = FitPulseInfo, modifier = Modifier.weight(1f))
                    MetricPill("Avg Readiness", avgReadiness?.let { "$it/100" } ?: "—", icon = Icons.Rounded.Favorite, accentColor = FitPulseSuccess, modifier = Modifier.weight(1f))
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.BarChart,
                    title = "No Analytics Data for $range Yet",
                    description = "All charts are computed exclusively from your real logged workouts. Complete a session or enable optional Demo Data in Settings to preview charts."
                )
            }
        } else {
            // Training Volume Chart
            item {
                val volPoints = filteredLogs.take(10).reversed().map {
                    ChartBarPoint(DateUtils.shortLabelForDateKey(it.dateKey), it.totalVolumeKg.toFloat())
                }
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Training Volume Progression (kg)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    InteractiveBarChart(points = volPoints, height = 150.dp)
                }
            }

            // Personal Records (PRs) Card
            item {
                val prs = setLogs.groupBy { it.exerciseName }
                    .mapNotNull { (exName, list) ->
                        val best = list.maxByOrNull { if (it.weightKg > 0) it.weightKg * 100 + it.reps else it.reps.toDouble() }
                        best?.let { exName to it }
                    }
                    .take(8)

                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Personal Records (PRs)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (prs.isEmpty()) {
                        Text("Log weighted or bodyweight sets during Active Workouts to unlock PR tracking.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    } else {
                        prs.forEach { (name, best) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                TagBadge(
                                    if (best.weightKg > 0) "${best.weightKg} kg × ${best.reps}" else "${best.reps} reps"
                                )
                            }
                        }
                    }
                }
            }

            // Individual Exercise Progression Chart
            if (trackedExercises.isNotEmpty()) {
                item {
                    FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Exercise Strength Progression", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(trackedExercises) { exName ->
                                FilterChip(
                                    selected = selectedExercise == exName,
                                    onClick = { selectedExercise = exName },
                                    label = { Text(exName) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        val exSets = setLogs.filter { it.exerciseName == selectedExercise }.reversed()
                        val pts = exSets.mapIndexed { idx, s ->
                            ChartBarPoint("S${idx + 1}", if (s.weightKg > 0) s.weightKg.toFloat() else s.reps.toFloat())
                        }
                        if (pts.size >= 2) {
                            InteractiveLineChart(points = pts, lineColor = FitPulseInfo, height = 140.dp)
                        } else {
                            Text("Log at least 2 sets of $selectedExercise to plot its strength progression curve.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }
            }
        }

        // Recovery Trend
        if (filteredRecovery.size >= 2) {
            item {
                val recPts = filteredRecovery.take(10).reversed().map {
                    ChartBarPoint(DateUtils.shortLabelForDateKey(it.dateKey), it.readinessScore.toFloat())
                }
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Recovery & Readiness Trend", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(10.dp))
                    InteractiveLineChart(points = recPts, lineColor = FitPulseSuccess, height = 135.dp)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

/**
 * Interactive Progressive Overload & Skill Tree covering all 8 required categories:
 * Push-ups, Pull-ups, Squats, Planks, Core, Grip, Mobility, Strength exercises.
 */
@Composable
private fun SkillTreeTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val progressRecords by viewModel.progressRecords.collectAsState()
    val recoveryLogs by viewModel.recoveryLogs.collectAsState()

    val categories = remember { SeedData.skillTreeNodes.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    val unlockedIds = remember(progressRecords) {
        progressRecords.filter { it.recordType == "skill_node" }.map { it.label }.toSet()
    }

    val nodes = remember(selectedCategory) {
        SeedData.skillTreeNodes.filter { it.category == selectedCategory }.sortedBy { it.tier }
    }
    val latestReadiness = recoveryLogs.firstOrNull()?.readinessScore

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DisclaimerBanner(
                text = if (latestReadiness != null && latestReadiness < 55) {
                    "Recovery Readiness is $latestReadiness/100—consolidate your current skill tier with crisp form before attempting the next tier."
                } else {
                    "Tap any milestone node when you've achieved clean, pain-free mastery to unlock the next progression stage."
                }
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(nodes, key = { it.id }) { node ->
            val unlocked = node.id in unlockedIds
            val prereqMet = node.prerequisiteId == null || node.prerequisiteId in unlockedIds
            FitPulseCard(
                highlightAccent = unlocked,
                onClick = { viewModel.toggleSkillNode(node.id, node.title) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    unlocked -> colors.accent
                                    prereqMet -> colors.accent.copy(alpha = 0.16f)
                                    else -> colors.bgSecondary
                                }
                            )
                            .border(1.5.dp, if (unlocked || prereqMet) colors.accent else colors.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                unlocked -> Icons.Rounded.Check
                                prereqMet -> Icons.Rounded.Bolt
                                else -> Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (unlocked) colors.onAccent else if (prereqMet) colors.accent else colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Tier ${node.tier}", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                            TagBadge(if (unlocked) "Mastered" else if (prereqMet) "Next Milestone" else "Upcoming")
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(node.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Target: ${node.milestoneTarget}", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                        Text(node.tip, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun WeeklyAiReportTab(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val report by viewModel.weeklyReport.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Weekly AI Report", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text("Generated from your real last-7-days records", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                IconButton(onClick = { viewModel.refreshWeeklyReport() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Report", tint = colors.accent)
                }
            }
        }

        val r = report
        if (r == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }
        } else {
            item {
                FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill("7D Workouts", "${r.completedWorkouts}", icon = Icons.Rounded.FitnessCenter, modifier = Modifier.weight(1f))
                        MetricPill("Consistency", "${r.consistencyPercent}%", icon = Icons.Rounded.TrendingUp, accentColor = FitPulseSuccess, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill("Active Min", "${r.totalMinutes} m", icon = Icons.Rounded.Timer, modifier = Modifier.weight(1f))
                        MetricPill("Volume", "${r.totalVolumeKg.toInt()} kg", icon = Icons.Rounded.Bolt, accentColor = FitPulseInfo, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricPill("Avg Readiness", r.averageReadiness?.let { "$it/100" } ?: "—", icon = Icons.Rounded.Favorite, modifier = Modifier.weight(1f))
                        MetricPill("Avg Water", if (r.averageWaterMl > 0) "${r.averageWaterMl} ml" else "—", icon = Icons.Rounded.WaterDrop, accentColor = HydrationBlue, modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Area for Improvement", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(r.topImprovementArea, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                }
            }

            item {
                FitPulseCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Suggested Upcoming Activities", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    r.suggestedUpcomingActivities.forEach { tip ->
                        Row(modifier = Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tip, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }
}
