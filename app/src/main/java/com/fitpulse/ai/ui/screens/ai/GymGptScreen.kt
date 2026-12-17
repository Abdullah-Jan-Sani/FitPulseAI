package com.fitpulse.ai.ui.screens.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.platform.LocalContext
import com.fitpulse.ai.ai.VoiceCoachHelper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitpulse.ai.ui.components.ConfirmDeleteDialog
import com.fitpulse.ai.ui.components.FitPulseLogo
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseSuccess
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel

private data class StarterPrompt(
    val title: String,
    val prompt: String,
    val icon: ImageVector
)

@Composable
fun GymGptScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val messages by viewModel.chatHistory.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val isTyping by viewModel.isChatTyping.collectAsState()

    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var showInfoNote by remember { mutableStateOf(false) }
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
    val isLive = viewModel.repository.aiService.isGeminiConfigured

    val starterCards = remember {
        listOf(
            StarterPrompt("Recovery Plan", "How should I adjust training if I'm sore today?", Icons.Rounded.Favorite),
            StarterPrompt("Smart Swaps", "Give me dumbbell alternatives for gym machines", Icons.Rounded.SwapHoriz),
            StarterPrompt("Desi High-Protein", "High-protein Pakistani dinner ideas", Icons.Rounded.Restaurant),
            StarterPrompt("Form & Overload", "How do I apply progressive overload safely?", Icons.Rounded.TrendingUp)
        )
    }

    val quickChips = remember {
        listOf(
            "Push-up & squat tips",
            "Build bigger biceps",
            "Best post-workout meal",
            "Fix lower back soreness",
            "15-min home finisher"
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "pulseAiStatus")
    val livePulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "livePulse"
    )
    val orbBreath by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orbBreath"
    )

    LaunchedEffect(messages.size, isTyping) {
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
        val target = messages.size + (if (isTyping) 1 else 0)
        if (target > 0) {
            listState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(colors.bgSecondary, colors.bgMain, colors.bgMain)
                )
            )
            .imePadding()
    ) {
        // 1. Sleek Compact Cyber Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bgSecondary.copy(alpha = 0.96f))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .scale(orbBreath)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.2.dp, colors.accent.copy(alpha = 0.55f), CircleShape)
                        )
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Pulse AI",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(colors.bgSecondary)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(if (isLive) FitPulseSuccess.copy(alpha = livePulse) else colors.accent.copy(alpha = livePulse))
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Pulse AI",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.accent.copy(alpha = 0.18f))
                                    .border(0.6.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (isLive) "LIVE" else "LOCAL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = colors.accent
                                )
                            }
                        }
                        Text(
                            if (isLive) "Neural Coach" else "Offline Coach",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Compact Context Toggle Pill + Info + Clear (spaced cleanly, no overlap)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (allowContext) colors.accent.copy(alpha = 0.16f) else colors.card)
                            .border(1.dp, if (allowContext) colors.accent.copy(alpha = 0.55f) else colors.border, RoundedCornerShape(50))
                            .clickable { viewModel.updatePreferences { it.copy(allowAiContextSharing = !allowContext) } }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (allowContext) Icons.Rounded.Psychology else Icons.Rounded.PsychologyAlt,
                            contentDescription = "Profile context",
                            tint = if (allowContext) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )

                    }

                    if (isSpeaking) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.error.copy(alpha = 0.16f))
                                .border(1.dp, colors.error.copy(alpha = 0.6f), CircleShape)
                                .clickable { voiceCoach.stop() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Stop,
                                contentDescription = "Stop voice",
                                tint = colors.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (voiceReplyEnabled) colors.accent.copy(alpha = 0.16f) else colors.card)
                            .border(1.dp, if (voiceReplyEnabled) colors.accent.copy(alpha = 0.5f) else colors.border, CircleShape)
                            .clickable {
                                voiceReplyEnabled = !voiceReplyEnabled
                                if (!voiceReplyEnabled) voiceCoach.stop()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (voiceReplyEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Toggle voice replies",
                            tint = if (voiceReplyEnabled) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.card)
                            .border(1.dp, colors.border, CircleShape)
                            .clickable { showInfoNote = !showInfoNote },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = "Disclaimer",
                            tint = if (showInfoNote) colors.accent else colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (messages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.card)
                                .border(1.dp, colors.border, CircleShape)
                                .clickable { showClearDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear chat",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Compact Disclaimer (keeps chat spacious!)
            AnimatedVisibility(visible = showInfoNote) {
                Text(
                    text = "Pulse AI offers general fitness & nutrition guidance only — not medical advice.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.card)
                        .border(0.8.dp, colors.border, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        HorizontalDivider(color = colors.border.copy(alpha = 0.5f))

        // 2. Chat Feed / Welcome Hub
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(92.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(orbBreath)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(colors.accent.copy(alpha = 0.28f), Color.Transparent)
                                        )
                                    )
                            )
                            FitPulseLogo(size = 64.dp, animateGlow = true)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "Meet Pulse AI",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Your personal coach for smarter workouts, form cues, recovery & desi high-protein meals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // 2x2 Sleek Interactive Starter Cards
                        starterCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { card ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(colors.card)
                                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                                            .clickable { viewModel.sendChatMessage(card.prompt) }
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                card.icon,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            card.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary,
                                            maxLines = 1
                                        )
                                        Text(
                                            card.prompt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    val bubbleShape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = if (isUser) 20.dp else 6.dp,
                        bottomEnd = if (isUser) 6.dp else 20.dp
                    )
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 4 }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            if (!isUser) {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 8.dp, bottom = 2.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent.copy(alpha = 0.16f))
                                        .border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .widthIn(max = 296.dp)
                                    .clip(bubbleShape)
                                    .background(
                                        if (isUser) {
                                            Brush.linearGradient(
                                                colors = listOf(colors.accent, colors.accent.copy(alpha = 0.88f))
                                            )
                                        } else {
                                            Brush.linearGradient(
                                                colors = listOf(colors.card, colors.bgSecondary)
                                            )
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (isUser) colors.accent else colors.accent.copy(alpha = 0.22f),
                                        bubbleShape
                                    )
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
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
                                            Text(
                                                "Pulse AI",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = colors.accent
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(colors.bgMain)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    if (msg.sourceEngine == "gemini") "GEMINI" else "LOCAL",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.6.sp
                                                    ),
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Speak reply",
                                            tint = colors.accent,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .clickable { voiceCoach.speak(msg.message) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                Text(
                                    text = msg.message,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                    color = if (isUser) colors.onAccent else colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 3-Dot Pulsing AI Typing Indicator
            if (isTyping) {
                item {
                    PulseTypingBubble()
                }
            }
        }

        // Quick Prompts Strip (shown cleanly above composer once chatting)
        if (messages.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickChips) { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(50))
                            .clickable { viewModel.sendChatMessage(suggestion) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            suggestion,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Floating Pill Input Composer
        val canSend = input.isNotBlank()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.card)
                .border(
                    1.2.dp,
                    if (canSend) colors.accent.copy(alpha = 0.7f) else colors.border,
                    RoundedCornerShape(28.dp)
                )
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        "Message Pulse AI...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.bgSecondary)
                    .border(1.dp, colors.accent.copy(alpha = 0.5f), CircleShape)
                    .clickable {
                        voiceCoach.stop()
                        runCatching {
                            voiceInputLauncher.launch(VoiceCoachHelper.createVoiceInputIntent())
                        }.onFailure {
                            viewModel.postStatus("Speech recognition is not available on this device.")
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Mic,
                    contentDescription = "Voice input",
                    tint = colors.accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (canSend) colors.accent else colors.bgSecondary)
                    .clickable(enabled = canSend) {
                        val text = input.trim()
                        if (text.isNotEmpty()) {
                            voiceCoach.stop()
                            input = ""
                            viewModel.sendChatMessage(text)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send",
                    tint = if (canSend) colors.onAccent else colors.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }

    if (showClearDialog) {
        ConfirmDeleteDialog(
            title = "Clear Pulse AI Chat?",
            message = "Delete all saved Pulse AI messages from your chat history?",
            confirmLabel = "Clear",
            onConfirm = { viewModel.clearChat(); showClearDialog = false },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun PulseTypingBubble() {
    val colors = FitPulseColors.current
    val transition = rememberInfiniteTransition(label = "typingDots")
    val dot1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 0, easing = LinearEasing), RepeatMode.Reverse),
        label = "d1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 180, easing = LinearEasing), RepeatMode.Reverse),
        label = "d2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 360, easing = LinearEasing), RepeatMode.Reverse),
        label = "d3"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.16f))
                .border(1.dp, colors.accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp))
                .background(colors.card)
                .border(1.dp, colors.accent.copy(alpha = 0.25f), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 6.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(dot1, dot2, dot3).forEach { a ->
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .alpha(a)
                        .clip(CircleShape)
                        .background(colors.accent)
                )
            }
        }
    }
}