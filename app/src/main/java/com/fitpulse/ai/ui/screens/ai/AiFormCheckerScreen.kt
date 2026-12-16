package com.fitpulse.ai.ui.screens.ai

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fitpulse.ai.ai.ExerciseFormCatalog
import com.fitpulse.ai.ai.ExerciseFormProfile
import com.fitpulse.ai.ai.FormTelemetrySummary
import com.fitpulse.ai.ai.PoseAnalysisState
import com.fitpulse.ai.ai.PoseFormAnalyzer
import com.fitpulse.ai.ai.VoiceCoachHelper
import com.fitpulse.ai.data.local.SeedData
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseAccent
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.FitPulseWarning
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@Composable
fun AiFormCheckerScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val dbExercises by viewModel.exercises.collectAsState()
    val allExercises = remember(dbExercises) {
        dbExercises.ifEmpty { SeedData.defaultExercises() }
    }

    val muscleGroups = remember { listOf("All") + SeedData.bodyParts }
    var selectedMuscle by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredExercises = remember(allExercises, selectedMuscle, searchQuery) {
        allExercises.filter { ex ->
            val groupMatch = selectedMuscle == "All" || ex.muscleGroup.equals(selectedMuscle, ignoreCase = true)
            val queryMatch = searchQuery.isBlank() || ex.name.contains(searchQuery.trim(), ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    var selectedExerciseId by remember { mutableStateOf("ex_bw_squat") }
    val activeExercise = remember(allExercises, filteredExercises, selectedExerciseId) {
        allExercises.firstOrNull { it.id == selectedExerciseId }
            ?: filteredExercises.firstOrNull()
            ?: allExercises.first()
    }
    val activeProfile = remember(activeExercise) {
        ExerciseFormCatalog.profileFor(activeExercise)
    }

    var cameraActive by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var voiceCoachEnabled by remember { mutableStateOf(true) }
    var isVoiceSpeaking by remember { mutableStateOf(false) }
    val voiceCoach = remember { VoiceCoachHelper(context) { speaking -> isVoiceSpeaking = speaking } }

    DisposableEffect(Unit) {
        onDispose { voiceCoach.release() }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val analyzer = remember { PoseFormAnalyzer() }
    var analysisState by remember(activeProfile.exerciseId) {
        mutableStateOf(
            PoseAnalysisState(
                exerciseName = activeProfile.displayName,
                isTimedHold = activeProfile.isTimedHold
            )
        )
    }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var sessionSummary by remember { mutableStateOf<String?>(null) }
    var lastTelemetry by remember { mutableStateOf<FormTelemetrySummary?>(null) }
    var aiCoachReview by remember { mutableStateOf<String?>(null) }
    var isReviewLoading by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            analyzer.reset()
            elapsedSec = 0
            cameraActive = true
            if (voiceCoachEnabled) {
                voiceCoach.speak("Starting ${activeProfile.displayName}. ${activeProfile.cameraInstruction}")
            }
        } else {
            viewModel.postStatus("Camera permission is needed for live on-device pose tracking.")
        }
    }

    LaunchedEffect(cameraActive) {
        while (cameraActive) {
            delay(1000L)
            elapsedSec++
        }
    }

    // Real-time voice form correction trigger
    LaunchedEffect(analysisState.voiceCue, analysisState.repsCount, analysisState.holdSeconds) {
        val cue = analysisState.voiceCue
        if (cameraActive && voiceCoachEnabled && !cue.isNullOrBlank()) {
            // Rep counts speak promptly; posture/range corrections respect cooldown
            if (cue.all { it.isDigit() }) {
                voiceCoach.speak(cue, flush = true)
            } else {
                voiceCoach.speakFormCue(cue)
            }
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = colors.bgSecondary,
        labelColor = colors.textPrimary,
        selectedContainerColor = colors.accent,
        selectedLabelColor = colors.onAccent
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Voice Coach Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Exercise Form Checker", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                Text(
                    "${allExercises.size} Exercises • 480p On-Device Pose + Real-Time Voice Coach",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accent
                )
            }
            FilledTonalIconButton(
                onClick = {
                    voiceCoachEnabled = !voiceCoachEnabled
                    if (!voiceCoachEnabled) voiceCoach.stop()
                }
            ) {
                Icon(
                    if (voiceCoachEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = "Toggle Voice Coach",
                    tint = if (voiceCoachEnabled) colors.accent else colors.textSecondary
                )
            }
        }

        DisclaimerBanner(
            text = "Automated pose feedback is approximate and cannot guarantee injury prevention. Video runs 100% locally at 480p and is never uploaded.",
            isWarning = true
        )

        // Search & Muscle Group Filter for All Exercises
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search any exercise (e.g., Squat, Curl, Deadlift, Row...)") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(muscleGroups) { group ->
                val selected = selectedMuscle == group
                FilterChip(
                    selected = selected,
                    onClick = { selectedMuscle = group },
                    label = { Text(group, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    colors = chipColors
                )
            }
        }

        // All Matching Exercises Strip
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredExercises, key = { it.id }) { ex ->
                val selected = activeExercise.id == ex.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        selectedExerciseId = ex.id
                        analyzer.reset()
                        elapsedSec = 0
                        sessionSummary = null
                        aiCoachReview = null
                        val nextProfile = ExerciseFormCatalog.profileFor(ex)
                        analysisState = PoseAnalysisState(
                            exerciseName = nextProfile.displayName,
                            isTimedHold = nextProfile.isTimedHold
                        )
                        if (cameraActive && voiceCoachEnabled) {
                            voiceCoach.speak("Switched to ${nextProfile.displayName}.")
                        }
                    },
                    label = { Text(ex.name, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) },
                    colors = chipColors
                )
            }
        }

        // Camera Setup Card
        FitPulseCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CameraEnhance, contentDescription = null, tint = colors.accent)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Setup • ${activeProfile.displayName} (${activeProfile.muscleGroup})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(activeProfile.cameraInstruction, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }

        if (!cameraActive) {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = colors.accent, modifier = Modifier.size(58.dp))
                    Text("Ready for ${activeProfile.displayName}", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "Live skeleton overlay, ${if (activeProfile.isTimedHold) "aligned hold timer" else "automatic rep counting"}, and real-time voice form corrections.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    NeonPrimaryButton(
                        text = if (hasCameraPermission) "Start Form Check" else "Grant Camera & Start",
                        icon = Icons.Rounded.Videocam,
                        onClick = {
                            if (hasCameraPermission) {
                                analyzer.reset()
                                elapsedSec = 0
                                sessionSummary = null
                                aiCoachReview = null
                                cameraActive = true
                                if (voiceCoachEnabled) {
                                    voiceCoach.speak("Starting ${activeProfile.displayName}. Get into position.")
                                }
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Live 480p CameraX Preview + Pose Skeleton Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(370.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black)
            ) {
                CameraPosePreview(
                    lifecycleOwner = lifecycleOwner,
                    useFrontCamera = useFrontCamera,
                    profile = activeProfile,
                    analyzer = analyzer,
                    onPoseAnalyzed = { analysisState = it },
                    modifier = Modifier.fillMaxSize()
                )

                val skeletonColor = if (analysisState.hasActiveFault) FitPulseWarning else FitPulseAccent
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val map = analysisState.landmarks.associateBy { it.type }
                    PoseFormAnalyzer.skeletonConnections.forEach { (startType, endType) ->
                        val a = map[startType]
                        val b = map[endType]
                        if (a != null && b != null && a.inFrameLikelihood > 0.45f && b.inFrameLikelihood > 0.45f) {
                            drawLine(
                                color = skeletonColor,
                                start = Offset(a.x * size.width, a.y * size.height),
                                end = Offset(b.x * size.width, b.y * size.height),
                                strokeWidth = 5f
                            )
                        }
                    }
                    analysisState.landmarks.filter { it.inFrameLikelihood > 0.5f }.forEach { pt ->
                        drawCircle(
                            color = Color.White,
                            radius = 7f,
                            center = Offset(pt.x * size.width, pt.y * size.height)
                        )
                    }
                }

                // Top Overlay Status & Camera Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TagBadge(
                            text = if (analysisState.isBodyDetected) "TRACKING • ${analysisState.phase}" else "SEEKING BODY",
                            color = if (analysisState.hasActiveFault) FitPulseWarning else if (analysisState.isBodyDetected) FitPulseAccent else Color.Yellow
                        )
                        if (voiceCoachEnabled) {
                            TagBadge(
                                text = if (isVoiceSpeaking) "VOICE SPEAKING" else "VOICE ON",
                                color = FitPulseAccent
                            )
                        }
                    }
                    FilledTonalIconButton(onClick = { useFrontCamera = !useFrontCamera }) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch Camera")
                    }
                }

                // Bottom Overlay Telemetry
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (activeProfile.isTimedHold) "${analysisState.holdSeconds}s" else "${analysisState.repsCount}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                            color = FitPulseAccent
                        )
                        Text(if (activeProfile.isTimedHold) "HOLD" else "REPS", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${elapsedSec}s", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("TIMER", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${analysisState.primaryAngleDeg}°", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("JOINT", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                }
            }

            // Live Coaching Cue Card
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Text(
                    if (analysisState.hasActiveFault) "Real-Time Correction Needed" else "Live Form Coach",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (analysisState.hasActiveFault) FitPulseWarning else colors.accent
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(analysisState.feedback, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryOutlineButton(
                    text = "Reset",
                    icon = Icons.Rounded.Refresh,
                    onClick = { analyzer.reset(); elapsedSec = 0 },
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "Finish Set",
                    icon = Icons.Rounded.Stop,
                    onClick = {
                        cameraActive = false
                        val telemetry = analyzer.buildTelemetry(activeProfile, elapsedSec)
                        lastTelemetry = telemetry
                        val metric = if (activeProfile.isTimedHold) "${telemetry.holdSeconds}s hold" else "${telemetry.repsCount} reps"
                        sessionSummary = "${activeProfile.displayName}: $metric in ${elapsedSec}s • Range ${telemetry.minPrimaryAngleDeg}°–${telemetry.maxPrimaryAngleDeg}°"
                        // Trigger lightweight AI telemetry breakdown automatically
                        isReviewLoading = true
                        scope.launch {
                            val review = viewModel.repository.aiService.reviewFormTelemetry(telemetry)
                            aiCoachReview = review
                            isReviewLoading = false
                            if (voiceCoachEnabled) {
                                voiceCoach.speak(review)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Post-Set Summary + AI Telemetry Coaching + Save
        sessionSummary?.let { sum ->
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Set Summary & AI Coach Review", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                    if (!aiCoachReview.isNullOrBlank()) {
                        IconButton(onClick = { voiceCoach.speak(aiCoachReview!!) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Replay voice review", tint = colors.accent)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(sum, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = colors.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))

                if (isReviewLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.accent)
                        Text("Analyzing joint-angle telemetry...", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                } else if (!aiCoachReview.isNullOrBlank()) {
                    Text(aiCoachReview!!, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonPrimaryButton(
                        text = "Save to Workout Log",
                        onClick = {
                            val t = lastTelemetry
                            val valNum = if (activeProfile.isTimedHold) (t?.holdSeconds ?: 0) else (t?.repsCount ?: 0)
                            viewModel.saveFormCheckSession(
                                activeProfile.displayName,
                                valNum,
                                activeProfile.isTimedHold,
                                aiCoachReview ?: analysisState.feedback
                            )
                            sessionSummary = null
                            aiCoachReview = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "Dismiss",
                        onClick = {
                            voiceCoach.stop()
                            sessionSummary = null
                            aiCoachReview = null
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPosePreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    useFrontCamera: Boolean,
    profile: ExerciseFormProfile,
    analyzer: PoseFormAnalyzer,
    onPoseAnalyzed: (PoseAnalysisState) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )
    }

    val currentProfile by rememberUpdatedState(profile)
    val currentFront by rememberUpdatedState(useFrontCamera)

    DisposableEffect(Unit) {
        onDispose {
            runCatching { poseDetector.close() }
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        update = { previewView ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    // Ultra-low CPU/RAM footprint: cap analysis stream to 640x480 + drop stale frames
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(executor) { imageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val rotation = imageProxy.imageInfo.rotationDegrees
                            val inputImage = InputImage.fromMediaImage(mediaImage, rotation)
                            val w = if (rotation == 90 || rotation == 270) imageProxy.height else imageProxy.width
                            val h = if (rotation == 90 || rotation == 270) imageProxy.width else imageProxy.height

                            poseDetector.process(inputImage)
                                .addOnSuccessListener { pose ->
                                    val result = analyzer.analyzeProfile(pose, w, h, currentProfile, currentFront)
                                    onPoseAnalyzed(result)
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }

                    val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                }
            }, ContextCompat.getMainExecutor(context))
        }
    )
}
