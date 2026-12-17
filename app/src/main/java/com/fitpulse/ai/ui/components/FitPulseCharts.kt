package com.fitpulse.ai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitpulse.ai.ui.theme.FitPulseColors
import com.fitpulse.ai.ui.theme.MacroCarbsColor
import com.fitpulse.ai.ui.theme.MacroFatColor
import com.fitpulse.ai.ui.theme.MacroProteinColor

@Composable
fun AnimatedCircularRing(
    progress: Float,
    centerLabel: String,
    centerSubLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    strokeWidth: Dp = 10.dp,
    ringColor: Color? = null
) {
    val colors = FitPulseColors.current
    val activeColor = ringColor ?: colors.accent
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            drawArc(
                color = colors.border.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = colors.textPrimary,
                maxLines = 1
            )
            Text(
                text = centerSubLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                maxLines = 1
            )
        }
    }
}

data class ChartBarPoint(
    val label: String,
    val value: Float
)

@Composable
fun InteractiveBarChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier,
    barColor: Color? = null,
    height: Dp = 150.dp
) {
    val colors = FitPulseColors.current
    val activeColor = barColor ?: colors.accent
    val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            if (points.isEmpty()) return@Canvas
            val slotWidth = size.width / points.size
            val barWidth = (slotWidth * 0.52f).coerceIn(8.dp.toPx(), 28.dp.toPx())

            // Reference guide lines
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(
                    color = colors.border.copy(alpha = 0.35f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            points.forEachIndexed { idx, pt ->
                val ratio = (pt.value / maxVal).coerceIn(0f, 1f)
                val barH = (size.height * 0.88f * ratio).coerceAtLeast(if (pt.value > 0f) 6.dp.toPx() else 2.dp.toPx())
                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                val top = size.height - barH

                drawRoundRect(
                    color = if (pt.value > 0f) activeColor else colors.border.copy(alpha = 0.4f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

@Composable
fun InteractiveLineChart(
    points: List<ChartBarPoint>,
    modifier: Modifier = Modifier,
    lineColor: Color? = null,
    height: Dp = 150.dp
) {
    val colors = FitPulseColors.current
    val strokeColor = lineColor ?: colors.accent
    val maxVal = (points.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
    val minVal = (points.minOfOrNull { it.value } ?: 0f).coerceAtMost(maxVal - 1f)
    val range = (maxVal - minVal).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            if (points.size < 2) {
                drawLine(
                    color = colors.border.copy(alpha = 0.45f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5.dp.toPx()
                )
                return@Canvas
            }
            val stepX = size.width / (points.size - 1)
            val offsets = points.mapIndexed { i, p ->
                val normY = ((p.value - minVal) / range).coerceIn(0f, 1f)
                Offset(
                    x = i * stepX,
                    y = size.height - (normY * size.height * 0.84f) - size.height * 0.08f
                )
            }

            val linePath = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                for (i in 1 until offsets.size) {
                    val prev = offsets[i - 1]
                    val curr = offsets[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(offsets.last().x, size.height)
                lineTo(offsets.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(strokeColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = strokeColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            offsets.forEach { pt ->
                drawCircle(color = colors.bgMain, radius = 5.dp.toPx(), center = pt)
                drawCircle(color = strokeColor, radius = 3.5.dp.toPx(), center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val step = (points.size / 5).coerceAtLeast(1)
            points.forEachIndexed { idx, pt ->
                if (idx % step == 0 || idx == points.lastIndex) {
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun MacroDonutChart(
    proteinG: Float,
    carbsG: Float,
    fatG: Float,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    showLegend: Boolean = true
) {
    val colors = FitPulseColors.current
    val total = (proteinG + carbsG + fatG).coerceAtLeast(0.01f)
    val pSweep = if (proteinG + carbsG + fatG <= 0f) 0f else (proteinG / total) * 360f
    val cSweep = if (proteinG + carbsG + fatG <= 0f) 0f else (carbsG / total) * 360f
    val fSweep = if (proteinG + carbsG + fatG <= 0f) 0f else (fatG / total) * 360f

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(size)) {
                val stroke = 12.dp.toPx()
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                val tl = Offset(stroke / 2f, stroke / 2f)

                if (proteinG + carbsG + fatG <= 0f) {
                    drawArc(
                        color = colors.border,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(stroke)
                    )
                } else {
                    var start = -90f
                    drawArc(MacroProteinColor, start, pSweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    start += pSweep
                    drawArc(MacroCarbsColor, start, cSweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    start += cSweep
                    drawArc(MacroFatColor, start, fSweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${(proteinG + carbsG + fatG).toInt()}g",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    "Macros",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        if (showLegend) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroLegendRow("Protein", "${proteinG.toInt()} g", MacroProteinColor)
                MacroLegendRow("Carbs", "${carbsG.toInt()} g", MacroCarbsColor)
                MacroLegendRow("Fat", "${fatG.toInt()} g", MacroFatColor)
            }
        }
    }
}

@Composable
fun MacroLegendRow(label: String, amount: String, color: Color) {
    val colors = FitPulseColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            amount,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}