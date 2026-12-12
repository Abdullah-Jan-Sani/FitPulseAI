package com.fitpulse.ai.ui.screens.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun AchievementsScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val achievements by viewModel.achievements.collectAsState()
    val unlocked = achievements.count { it.isUnlocked }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Achievements", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
            Text("Celebrating sustainable training, consistency & smart recovery", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }

        item {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Unlocked Badges", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                        Text("$unlocked / ${achievements.size}", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black), color = colors.accent)
                    }
                    AnimatedCircularRing(
                        progress = if (achievements.isEmpty()) 0f else unlocked / achievements.size.toFloat(),
                        centerLabel = "${if (achievements.isEmpty()) 0 else (unlocked * 100) / achievements.size}%",
                        centerSubLabel = "Complete",
                        size = 86.dp
                    )
                }
            }
        }

        items(achievements, key = { it.id }) { badge ->
            FitPulseCard(highlightAccent = badge.isUnlocked, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (badge.isUnlocked) colors.accent.copy(alpha = 0.2f) else colors.bgSecondary)
                            .border(1.5.dp, if (badge.isUnlocked) colors.accent else colors.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (badge.isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (badge.isUnlocked) colors.accent else colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(badge.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            TagBadge(
                                text = if (badge.isUnlocked) "Unlocked" else "${badge.currentValue}/${badge.targetValue}",
                                color = if (badge.isUnlocked) FitPulseSuccess else colors.accent
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(badge.description, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (badge.currentValue / badge.targetValue.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (badge.isUnlocked) FitPulseSuccess else colors.accent,
                            trackColor = colors.border
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}
