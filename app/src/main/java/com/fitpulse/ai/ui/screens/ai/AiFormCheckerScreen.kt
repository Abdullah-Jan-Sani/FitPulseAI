package com.fitpulse.ai.ui.screens.ai

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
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
import com.fitpulse.ai.ai.FormExerciseType
import com.fitpulse.ai.ai.PoseAnalysisState
import com.fitpulse.ai.ai.PoseFormAnalyzer
import com.fitpulse.ai.ui.components.*
import com.fitpulse.ai.ui.theme.FitPulseAccent
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.viewmodel.FitPulseViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@Composable
fun AiFormCheckerScreen(viewModel: FitPulseViewModel) {
    val colors = FitPulseColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var selectedExercise by remember { mutableStateOf(FormExerciseType.SQUATS) }
    var cameraActive by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val analyzer = remember { PoseFormAnalyzer() }
    var analysisState by remember { mutableStateOf(PoseAnalysisState(exercise = selectedExercise)) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var sessionSummary by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            analyzer.reset()
            elapsedSec = 0
            cameraActive = true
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgMain)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI Exercise Form Checker", style = MaterialTheme.typography.headlineLarge, color = colors.textPrimary)
        Text("100% On-Device ML Kit Pose Detection • Video frames are never uploaded or stored", style = MaterialTheme.typography.bodySmall, color = colors.accent)

        // Required Safety & Privacy Notice
        DisclaimerBanner(
            text = "Important: Automated pose feedback is approximate, may make mistakes, and cannot guarantee correct technique or prevent injury. Camera frames are processed locally on your device and are not recorded or uploaded.",
            isWarning = true
        )

        // Exercise Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FormExerciseType.entries) { ex ->
                FilterChip(
                    selected = selectedExercise == ex,
                    onClick = {
                        selectedExercise = ex
                        analyzer.reset()
                        elapsedSec = 0
                        analysisState = PoseAnalysisState(exercise = ex)
                    },
                    label = { Text(ex.displayName) }
                )
            }
        }

        // Camera Instructions Card
        FitPulseCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CameraEnhance, contentDescription = null, tint = colors.accent)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Camera Setup • ${selectedExercise.displayName}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Text(selectedExercise.cameraInstruction, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }

        if (!cameraActive) {
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = colors.accent, modifier = Modifier.size(64.dp))
                    Text("Ready for Local Pose Analysis", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text(
                        "Supports real-time body landmark skeleton overlay, ${if (selectedExercise.isTimedHold) "hold timer" else "rep counting"}, and movement consistency cues.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    NeonPrimaryButton(
                        text = if (hasCameraPermission) "Start Camera Form Check" else "Grant Camera Permission & Start",
                        icon = Icons.Rounded.Videocam,
                        onClick = {
                            if (hasCameraPermission) {
                                analyzer.reset()
                                elapsedSec = 0
                                sessionSummary = null
                                cameraActive = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            // Live CameraX Preview + Pose Skeleton Overlay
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
                    exercise = selectedExercise,
                    analyzer = analyzer,
                    onPoseAnalyzed = { analysisState = it },
                    modifier = Modifier.fillMaxSize()
                )

                // Skeleton Overlay Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val map = analysisState.landmarks.associateBy { it.type }
                    PoseFormAnalyzer.skeletonConnections.forEach { (startType, endType) ->
                        val a = map[startType]
                        val b = map[endType]
                        if (a != null && b != null && a.inFrameLikelihood > 0.45f && b.inFrameLikelihood > 0.45f) {
                            drawLine(
                                color = FitPulseAccent,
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

                // Top Overlay Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagBadge(
                        text = if (analysisState.isBodyDetected) "TRACKING • ${analysisState.phase}" else "SEEKING BODY",
                        color = if (analysisState.isBodyDetected) FitPulseAccent else Color.Yellow
                    )
                    FilledTonalIconButton(onClick = { useFrontCamera = !useFrontCamera }) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch Camera")
                    }
                }

                // Bottom Overlay Metrics
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (selectedExercise.isTimedHold) "${analysisState.holdSeconds}s" else "${analysisState.repsCount}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                            color = FitPulseAccent
                        )
                        Text(if (selectedExercise.isTimedHold) "HOLD" else "REPS", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${elapsedSec}s", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("TIMER", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${analysisState.primaryAngleDeg}°", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("ANGLE", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                    }
                }
            }

            // Live Technique Feedback Card
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Text("Movement Feedback (Approximate)", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                Spacer(modifier = Modifier.height(4.dp))
                Text(analysisState.feedback, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryOutlineButton(
                    text = "Reset Counter",
                    icon = Icons.Rounded.Refresh,
                    onClick = { analyzer.reset(); elapsedSec = 0 },
                    modifier = Modifier.weight(1f)
                )
                NeonPrimaryButton(
                    text = "End Session",
                    icon = Icons.Rounded.Stop,
                    onClick = {
                        cameraActive = false
                        val metric = if (selectedExercise.isTimedHold) analysisState.holdSeconds else analysisState.repsCount
                        sessionSummary = "${selectedExercise.displayName}: ${if (selectedExercise.isTimedHold) "${metric}s stable hold" else "$metric reps"} in ${elapsedSec}s"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Session Summary + Opt-In Save
        sessionSummary?.let { sum ->
            FitPulseCard(highlightAccent = true, modifier = Modifier.fillMaxWidth()) {
                Text("Form Session Summary", style = MaterialTheme.typography.titleMedium, color = colors.accent)
                Spacer(modifier = Modifier.height(4.dp))
                Text(sum, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonPrimaryButton(
                        text = "Save Summary to Log",
                        onClick = {
                            val valNum = if (selectedExercise.isTimedHold) analysisState.holdSeconds else analysisState.repsCount
                            viewModel.saveFormCheckSession(selectedExercise.displayName, valNum, selectedExercise.isTimedHold, analysisState.feedback)
                            sessionSummary = null
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "Dismiss",
                        onClick = { sessionSummary = null }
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
    exercise: FormExerciseType,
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

    val currentExercise by rememberUpdatedState(exercise)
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
                    val imageAnalysis = ImageAnalysis.Builder()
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
                                    val result = analyzer.analyze(pose, w, h, currentExercise, currentFront)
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
