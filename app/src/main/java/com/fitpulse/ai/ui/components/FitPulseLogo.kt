package com.fitpulse.ai.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
            initialValue = 0.14f,
            targetValue = 0.34f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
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

        // Subtle radial neon glow behind crest
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.accent.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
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
            color = colors.accent.copy(alpha = 0.32f),
            style = Stroke(
                width = w * 0.085f,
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

        // AI Spark Node at peak when wave reaches it
        if (pulseProgress > 0.62f) {
            drawCircle(
                color = Color.White,
                radius = w * 0.032f,
                center = Offset(w * 0.55f, h * 0.29f)
            )
        }
    }
}

/**
 * Full-screen animated Splash Screen for FITPULSE AI.
 * Animates expanding pulse rings, crest spring-in, ECG trace, title, and tagline.
 */
@Composable
fun AnimatedSplashScreen(
    onSplashFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val pulseTrace = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val subtitleAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splashRings")
    val ringExpand by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringExpand"
    )

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(420))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(240)
        pulseTrace.animateTo(1f, tween(850, easing = FastOutSlowInEasing))
        launch {
            textAlpha.animateTo(1f, tween(450))
        }
        delay(220)
        subtitleAlpha.animateTo(1f, tween(450))
        delay(700)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FitPulseBgDark),
        contentAlignment = Alignment.Center
    ) {
        // Subtle expanding telemetry rings
        Canvas(modifier = Modifier.size(280.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f
            val alpha1 = (1.45f - ringExpand).coerceIn(0f, 1f) * 0.26f
            drawCircle(
                color = FitPulseAccent.copy(alpha = alpha1),
                radius = baseRadius * ringExpand,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = FitPulseBorderDark.copy(alpha = 0.35f),
                radius = baseRadius * 0.95f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            FitPulseLogo(
                size = 132.dp,
                pulseProgress = pulseTrace.value,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            )

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "FITPULSE AI",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = 3.sp
                ),
                color = Color.White,
                modifier = Modifier.alpha(textAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Train Smarter. Recover Better. Stay Consistent.",
                style = MaterialTheme.typography.bodyMedium,
                color = FitPulseAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(subtitleAlpha.value)
            )
        }
    }
}
