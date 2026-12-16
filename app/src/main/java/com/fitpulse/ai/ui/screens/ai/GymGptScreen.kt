package com.fitpulse.ai.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.ai.VoiceCoachHelper
import com.fitpulse.ai.ui.components.ConfirmDeleteDialog
import com.fitpulse.ai.ui.components.DisclaimerBanner
import com.fitpulse.ai.ui.components.TagBadge
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

@Composable
fun GymGptScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val messages by viewModel.chatHistory.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val isTyping by viewModel.isChatTyping.collectAsState()

    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var voiceReplyEnabled by remember { mutableStateOf(true) }
    var isSpeaking by remember { mutableStateOf(false) }
    val voiceCoach = remember { VoiceCoachHelper(context) { active -> isSpeaking = active } }
    var initialMsgCount by remember { mutableIntStateOf(-1) }
    var lastSpokenId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    DisposableEffect(Unit) {
        onDispose { voiceCoach.release() }
    }

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val spoken = VoiceCoachHelper.parseVoiceResult(res.resultCode, res.data)
        if (spoken != null) {
            voiceReplyEnabled = true
            viewModel.sendChatMessage(spoken)
        }
    }

    val allowContext = prefs?.allowAiContextSharing ?: true

    val suggestedQuestions = listOf(
        "How should I adjust training if I'm sore today?",
        "Give me dumbbell alternatives for gym machines",
        "High-protein Pakistani dinner ideas",
        "How do I apply progressive overload safely?",
        "Push-up and squat technique tips"
    )

    LaunchedEffect(messages.size) {
        if (initialMsgCount == -1) {
            initialMsgCount = messages.size
            lastSpokenId = messages.lastOrNull()?.id
        } else if (messages.isNotEmpty()) {
            val latest = messages.last()
            if (latest.role != "user" && latest.id != lastSpokenId) {
                lastSpokenId = latest.id
                if (voiceReplyEnabled) {
                    voiceCoach.speak(latest.message)
                }
            }
        }
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
    ) {
        // Header + Context Permission Toggle + Non-Medical Disclaimer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgSecondary)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = colors.accent)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("GymGPT AI Coach", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(
                            if (viewModel.repository.aiService.isGeminiConfigured) "Gemini Live AI Connected" else "Offline Knowledge Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.accent
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSpeaking) {
                        IconButton(onClick = { voiceCoach.stop() }) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = "Stop voice", tint = colors.error)
                        }
                    }
                    IconButton(
                        onClick = {
                            voiceReplyEnabled = !voiceReplyEnabled
                            if (!voiceReplyEnabled) voiceCoach.stop()
                        }
                    ) {
                        Icon(
                            if (voiceReplyEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Toggle voice replies",
                            tint = if (voiceReplyEnabled) colors.accent else colors.textSecondary
                        )
                    }
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear chat", tint = colors.textSecondary)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Allow GymGPT to use my profile & recovery context",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = allowContext,
                    onCheckedChange = { enabled ->
                        viewModel.updatePreferences { it.copy(allowAiContextSharing = enabled) }
                    }
                )
            }

            DisclaimerBanner(
                text = "GymGPT provides general fitness and nutrition education only. It is not a medical professional and cannot diagnose conditions or prescribe treatment."
            )
        }

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(42.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Ask GymGPT Anything", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Workouts, exercise alternatives, recovery strategy, and balanced nutrition education.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 18.dp,
                                        bottomStart = if (isUser) 18.dp else 4.dp,
                                        bottomEnd = if (isUser) 4.dp else 18.dp
                                    )
                                )
                                .background(if (isUser) colors.accent else colors.card)
                                .border(1.dp, if (isUser) colors.accent else colors.border, RoundedCornerShape(18.dp))
                                .padding(12.dp)
                        ) {
                            if (!isUser) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("GymGPT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.accent)
                                        TagBadge(if (msg.sourceEngine == "gemini") "Gemini" else "Offline")
                                    }
                                    IconButton(
                                        onClick = { voiceCoach.speak(msg.message) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Speak reply",
                                            tint = colors.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
            }

            if (isTyping) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                        Text("GymGPT is thinking...", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }
        }

        // Suggested Prompts Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(suggestedQuestions) { suggestion ->
                AssistChip(
                    onClick = { viewModel.sendChatMessage(suggestion) },
                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgSecondary)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask about workouts, form, recovery, food...") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(16.dp)
            )
            IconButton(
                onClick = {
                    voiceCoach.stop()
                    runCatching {
                        voiceInputLauncher.launch(VoiceCoachHelper.createVoiceInputIntent())
                    }.onFailure {
                        viewModel.postStatus("Speech recognition is not available on this device.")
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.card)
                    .border(1.dp, colors.accent.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = colors.accent)
            }
            IconButton(
                onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        voiceCoach.stop()
                        input = ""
                        viewModel.sendChatMessage(text)
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = colors.onAccent)
            }
        }
    }

    if (showClearDialog) {
        ConfirmDeleteDialog(
            title = "Clear Conversation?",
            message = "Delete all saved GymGPT messages from your chat history?",
            confirmLabel = "Clear",
            onConfirm = { viewModel.clearChat(); showClearDialog = false },
            onDismiss = { showClearDialog = false }
        )
    }
}
