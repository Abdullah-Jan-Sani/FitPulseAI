package com.fitpulse.ai.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitpulse.ai.ui.theme.FitPulseAccent
import com.fitpulse.ai.ui.theme.FitPulseBgDark
import com.fitpulse.ai.ui.theme.FitPulseBgSecondaryDark
import com.fitpulse.ai.ui.theme.FitPulseBorderDark
import com.fitpulse.ai.ui.theme.FitPulseColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom animated vector logo for FITPULSE AI.
 * Features a hexagonal athletic crest, subtle neon aura, and a live-drawing ECG pulse waveform.
 */
@Composable
fun FitPulseLogo(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    pulseProgress: Float = 1f,
    animateGlow: Boolean = true
) {
    val colors = FitPulseColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "logoGlow")
    val glowAlpha by if (animateGlow) {
        infiniteTransition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.38f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowAlpha"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.22f) }
    }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Layered radial neon glow behind crest
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(cx, cy)
        )

        // Outer Hexagon Crest
        val hexPath = Path().apply {
            moveTo(cx, h * 0.10f)
            lineTo(w * 0.85f, h * 0.28f)
            lineTo(w * 0.85f, h * 0.72f)
            lineTo(cx, h * 0.90f)
            lineTo(w * 0.15f, h * 0.72f)
            lineTo(w * 0.15f, h * 0.28f)
            close()
        }
        drawPath(
            path = hexPath,
            color = if (colors.isDark) FitPulseBgSecondaryDark else colors.card
        )
        drawPath(
            path = hexPath,
            color = colors.accent.copy(alpha = 0.28f),
            style = Stroke(width = w * 0.068f, join = StrokeJoin.Round)
        )
        drawPath(
            path = hexPath,
            color = colors.accent,
            style = Stroke(width = w * 0.032f, join = StrokeJoin.Round)
        )

        // Inner Hexagon Frame
        val innerHex = Path().apply {
            moveTo(cx, h * 0.18f)
            lineTo(w * 0.78f, h * 0.33f)
            lineTo(w * 0.78f, h * 0.67f)
            lineTo(cx, h * 0.82f)
            lineTo(w * 0.22f, h * 0.67f)
            lineTo(w * 0.22f, h * 0.33f)
            close()
        }
        drawPath(
            path = innerHex,
            color = colors.border.copy(alpha = 0.75f),
            style = Stroke(width = w * 0.014f, join = StrokeJoin.Round)
        )

        // Dynamic ECG Pulse Wave
        val fullPulsePath = Path().apply {
            moveTo(w * 0.21f, h * 0.53f)
            lineTo(w * 0.33f, h * 0.53f)
            lineTo(w * 0.39f, h * 0.37f)
            lineTo(w * 0.47f, h * 0.68f)
            lineTo(w * 0.55f, h * 0.29f)
            lineTo(w * 0.62f, h * 0.59f)
            lineTo(w * 0.68f, h * 0.49f)
            lineTo(w * 0.79f, h * 0.49f)
        }

        val measure = PathMeasure()
        measure.setPath(fullPulsePath, false)
        val animatedPath = Path()
        measure.getSegment(0f, measure.length * pulseProgress.coerceIn(0f, 1f), animatedPath, true)

        // Glow stroke under wave
        drawPath(
            path = animatedPath,
            color = colors.accent.copy(alpha = 0.38f),
            style = Stroke(
                width = w * 0.09f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crisp neon wave stroke
        drawPath(
            path = animatedPath,
            color = colors.accent,
            style = Stroke(
                width = w * 0.044f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Bright peak spark node when wave reaches the apex
        if (pulseProgress > 0.62f) {
            drawCircle(
                color = colors.accent.copy(alpha = 0.45f),
                radius = w * 0.068f,
                center = Offset(w * 0.55f, h * 0.29f)
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.032f,
                center = Offset(w * 0.55f, h * 0.29f)
            )
        }
    }
}

private data class FloatingSpark(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val speed: Float
)

/**
 * Full-screen cinematic animated Splash Screen for FITPULSE AI.
 * Features a biometric grid, floating neon sparks, counter-rotating HUD rings,
 * triple sonar shockwaves, full-width ECG laser sweep, kinetic title reveal,
 * and a live bottom boot telemetry bar.
 */
@Composable
fun AnimatedSplashScreen(
    onSplashFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.42f) }
    val logoAlpha = remember { Animatable(0f) }
    val pulseTrace = remember { Animatable(0f) }
    val laserSweep = remember { Animatable(0f) }
    val burstAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val bootProgress = remember { Animatable(0f) }
    var statusIndex by remember { mutableIntStateOf(0) }

    val bootStatuses = remember {
        listOf(
            "INITIALIZING BIOMETRICS",
            "CALIBRATING AI COACH",
            "LOADING WORKOUT ENGINE",
            "READY TO TRAIN"
        )
    }

    val sparks = remember {
        listOf(
            FloatingSpark(0.12f, 0.22f, 2.2f, 0.0f, 1.0f),
            FloatingSpark(0.86f, 0.19f, 2.6f, 0.4f, 0.8f),
            FloatingSpark(0.24f, 0.72f, 1.8f, 0.8f, 1.2f),
            FloatingSpark(0.78f, 0.68f, 2.4f, 1.1f, 0.9f),
            FloatingSpark(0.08f, 0.54f, 1.6f, 1.6f, 1.1f),
            FloatingSpark(0.92f, 0.47f, 2.0f, 2.0f, 1.0f),
            FloatingSpark(0.32f, 0.16f, 1.5f, 2.5f, 1.3f),
            FloatingSpark(0.68f, 0.82f, 2.1f, 3.0f, 0.85f),
            FloatingSpark(0.18f, 0.84f, 1.7f, 3.6f, 1.05f),
            FloatingSpark(0.84f, 0.34f, 1.9f, 4.1f, 1.15f),
            FloatingSpark(0.42f, 0.88f, 1.5f, 4.7f, 0.95f),
            FloatingSpark(0.58f, 0.12f, 2.0f, 5.2f, 1.1f)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashHud")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outerAngle"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "innerAngle"
    )
    val sonarPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sonarPhase"
    )
    val sparkPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkPhase"
    )

    LaunchedEffect(Unit) {
        launch { bootProgress.animateTo(1f, tween(2300, easing = FastOutSlowInEasing)) }
        launch { logoAlpha.animateTo(1f, tween(380)) }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch { laserSweep.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }

        delay(180)
        statusIndex = 1
        pulseTrace.animateTo(1f, tween(760, easing = FastOutSlowInEasing))

        // Quick neon peak flash right as ECG hits apex
        launch {
            burstAlpha.animateTo(0.55f, tween(120))
            burstAlpha.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
        }

        launch {
            titleAlpha.animateTo(1f, tween(420))
        }
        launch {
            titleOffsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }

        delay(260)
        statusIndex = 2
        subtitleAlpha.animateTo(1f, tween(420))

        delay(560)
        statusIndex = 3
        delay(420)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF06090B),
                        FitPulseBgDark,
                        Color(0xFF070E0A)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // 1. Subtle Biometric Grid + Ambient Neon Spotlight + Floating Sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.44f)

            // Radial ambient glow behind crest
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        FitPulseAccent.copy(alpha = 0.14f + burstAlpha.value * 0.35f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = center
            )

            // Ultra-subtle telemetry grid
            val step = 38.dp.toPx()
            val gridColor = FitPulseBorderDark.copy(alpha = 0.18f)
            var x = 0f
            while (x <= w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.8f)
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.8f)
                y += step
            }

            // Drifting neon sparks
            sparks.forEach { sp ->
                val driftY = sin(sparkPhase * sp.speed + sp.phaseOffset) * 14.dp.toPx()
                val driftX = cos(sparkPhase * sp.speed + sp.phaseOffset) * 6.dp.toPx()
                val alpha = (0.25f + 0.55f * ((sin(sparkPhase + sp.phaseOffset) + 1f) / 2f))
                drawCircle(
                    color = FitPulseAccent.copy(alpha = alpha),
                    radius = sp.radiusDp.dp.toPx(),
                    center = Offset(w * sp.xFraction + driftX, h * sp.yFraction + driftY)
                )
            }

            // Full-width horizontal ECG laser sweep behind crest
            val sweepY = h * 0.44f
            val ecgPath = Path().apply {
                moveTo(0f, sweepY)
                lineTo(w * 0.18f, sweepY)
                lineTo(w * 0.24f, sweepY - 20.dp.toPx())
                lineTo(w * 0.28f, sweepY + 14.dp.toPx())
                lineTo(w * 0.34f, sweepY)
                lineTo(w * 0.66f, sweepY)
                lineTo(w * 0.72f, sweepY - 22.dp.toPx())
                lineTo(w * 0.76f, sweepY + 18.dp.toPx())
                lineTo(w * 0.82f, sweepY)
                lineTo(w, sweepY)
            }
            val pm = PathMeasure()
            pm.setPath(ecgPath, false)
            val drawn = Path()
            val len = pm.length * laserSweep.value.coerceIn(0f, 1f)
            pm.getSegment(0f, len, drawn, true)
            drawPath(
                path = drawn,
                color = FitPulseAccent.copy(alpha = 0.22f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = drawn,
                color = FitPulseAccent.copy(alpha = 0.68f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (laserSweep.value in 0.02f..0.98f) {
                val tip = pm.getPosition(len)
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = tip)
            }
        }

        // 2. Center Crest + Counter-Rotating HUD Rings + Triple Sonar Shockwaves
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .offset(y = (-24).dp)
        ) {
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.34f

                    // Triple staggered sonar waves
                    listOf(0f, 0.33f, 0.66f).forEach { offset ->
                        val p = (sonarPhase + offset) % 1f
                        val r = baseR * (0.85f + p * 0.65f)
                        val a = (1f - p) * 0.26f
                        drawCircle(
                            color = FitPulseAccent.copy(alpha = a),
                            radius = r,
                            center = c,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    // Counter-rotating outer segmented arc ring
                    rotate(outerAngle, pivot = c) {
                        val arcSize = Size(baseR * 2.28f, baseR * 2.28f)
                        val tl = Offset(c.x - arcSize.width / 2f, c.y - arcSize.height / 2f)
                        drawArc(
                            color = FitPulseAccent.copy(alpha = 0.65f),
                            startAngle = 0f,
                            sweepAngle = 68f,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = FitPulseAccent.copy(alpha = 0.35f),
                            startAngle = 120f,
                            sweepAngle = 52f,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.45f),
                            startAngle = 220f,
                            sweepAngle = 36f,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Inner dashed spinning ring
                    rotate(innerAngle, pivot = c) {
                        drawCircle(
                            color = FitPulseBorderDark.copy(alpha = 0.7f),
                            radius = baseR * 0.96f,
                            center = c,
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                            )
                        )
                    }

                    // Peak energy flash burst
                    if (burstAlpha.value > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = burstAlpha.value), Color.Transparent),
                                center = c,
                                radius = baseR * 1.4f
                            ),
                            radius = baseR * 1.4f,
                            center = c
                        )
                    }
                }

                FitPulseLogo(
                    size = 136.dp,
                    pulseProgress = pulseTrace.value,
                    modifier = Modifier
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Kinetic Title: FITPULSE + neon AI pill badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset(y = titleOffsetY.value.dp)
            ) {
                Text(
                    text = "FITPULSE",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp
                    ),
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(FitPulseAccent)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp
                        ),
                        color = FitPulseBgDark
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "TRAIN SMARTER  •  RECOVER BETTER  •  STAY CONSISTENT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = FitPulseAccent.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(subtitleAlpha.value)
            )
        }

        // 3. Bottom Live Telemetry Boot Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 42.dp, vertical = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(FitPulseAccent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                AnimatedContent(
                    targetState = bootStatuses[statusIndex],
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "bootStatusText"
                ) { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        ),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FitPulseBorderDark.copy(alpha = 0.55f))
                    .border(0.5.dp, FitPulseAccent.copy(alpha = 0.25f), RoundedCornerShape(50))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(bootProgress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    FitPulseAccent.copy(alpha = 0.65f),
                                    FitPulseAccent,
                                    Color.White
                                )
                            )
                        )
                )
            }
        }
    }
}