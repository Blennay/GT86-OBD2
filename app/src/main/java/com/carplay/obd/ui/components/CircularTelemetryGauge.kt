package com.carplay.obd.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.drawGt86WavyMesh
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class GaugeZone(
    val startValue: Float,
    val endValue: Float,
    val color: Color
)

/**
 * Unified Apple Liquid Glass × 2013 Toyota GT86 OEM Cluster Circular Dial:
 * - When `isGt86WhiteBand = true` (RPM in GT86 OEM theme): renders the exact 2013 GT86
 *   signature matte-white outer crescent band around a dark charcoal wavy-mesh inner hub,
 *   satin brushed-aluminum outer bezel, segmented GT86 redline blocks, and glowing crimson arc!
 * - On secondary/side dials: dark charcoal wavy-mesh dial face, satin silver bezel rim,
 *   crisp white-silver scale ticks, GT86 crimson hot/warning zone, and luminous crimson tracking dot.
 */
@Composable
fun CleanCarPlayGaugeTile(
    title: String,
    subtitle: String,
    value: Float,
    valueText: String,
    unit: String,
    minValue: Float,
    maxValue: Float,
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier,
    peakValue: Float = Float.NaN,
    zones: List<GaugeZone> = emptyList(),
    isWarning: Boolean = false,
    warningText: String = "ALLERTA",
    valueFontSize: TextUnit = 36.sp,
    snappyPhysics: Boolean = false,
    isWhiteDialFace: Boolean = false
) {
    val safeValue = if (value.isNaN()) minValue else value.coerceIn(minValue, maxValue)
    val animatedValue by animateFloatAsState(
        targetValue = safeValue,
        animationSpec = if (snappyPhysics) {
            spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessLow)
        },
        label = "gt86_clean_gauge_$title"
    )

    val pulseTransition = rememberInfiniteTransition(label = "gt86_warn_$title")
    val warnAlpha by pulseTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gt86_warn_alpha_$title"
    )

    val startAngle = 135f
    val totalSweep = 270f
    val range = (maxValue - minValue).coerceAtLeast(0.001f)
    val fraction = ((animatedValue - minValue) / range).coerceIn(0f, 1f)

    val activeEndColor = if (isWarning) CarPlayColors.TrdRed else accentEnd

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val minDim = size.minDimension
                val center = Offset(size.width / 2f, size.height / 2f)
                val bezelRadius = minDim * 0.478f
                val trackRadius = minDim * 0.408f
                val strokeW = minDim * 0.044f

                // 1. Circular dark charcoal dial face clipped with subtle GT86 wavy mesh texture
                val dialClip = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            center.x - bezelRadius,
                            center.y - bezelRadius,
                            center.x + bezelRadius,
                            center.y + bezelRadius
                        )
                    )
                }
                clipPath(dialClip) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (isWarning) CarPlayColors.TrdRed.copy(alpha = 0.44f * warnAlpha)
                                else Color(0xFF23252C),
                                if (isWarning) Color(0xFF2B0C0E) else Color(0xFF15161B),
                                Color(0xFF0E0F13)
                            ),
                            center = center,
                            radius = bezelRadius
                        ),
                        radius = bezelRadius,
                        center = center
                    )
                    drawGt86WavyMesh(alpha = 0.085f, cellWidth = 20f, cellHeight = 10f, strokeWidth = 1.0f)
                }

                // 2. Authentic 2013 GT86 Satin Brushed-Silver Outer Bezel Ring (pulses bright red on warning!)
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            if (isWarning) CarPlayColors.TrdRed.copy(alpha = 0.65f + 0.35f * warnAlpha)
                            else CarPlayColors.SatinSilver.copy(alpha = if (isWhiteDialFace) 0.92f else 0.55f),
                            if (isWarning) CarPlayColors.TrdSoftRed.copy(alpha = 0.85f) else Color(0xFF434750),
                            if (isWarning) CarPlayColors.TrdRed
                            else CarPlayColors.SatinSilver.copy(alpha = if (isWhiteDialFace) 0.72f else 0.35f)
                        ),
                        start = Offset(center.x - bezelRadius, center.y - bezelRadius),
                        end = Offset(center.x + bezelRadius, center.y + bezelRadius)
                    ),
                    radius = bezelRadius,
                    center = center,
                    style = Stroke(width = if (isWarning) minDim * 0.028f else if (isWhiteDialFace) minDim * 0.022f else minDim * 0.013f)
                )

                val arcTopLeft = Offset(center.x - trackRadius, center.y - trackRadius)
                val arcSize = Size(trackRadius * 2f, trackRadius * 2f)

                // 3. Signature 2013 GT86 Matte-White Outer Crescent Band (on RPM in GT86 OEM theme)
                if (isWhiteDialFace) {
                    val bandWidth = minDim * 0.115f
                    drawArc(
                        color = CarPlayColors.Gt86WhiteBand.copy(alpha = 0.94f),
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = bandWidth, cap = StrokeCap.Butt)
                    )
                    // Inner hairline framing the dark charcoal mesh center
                    drawCircle(
                        color = Color(0xFF2E313A),
                        radius = trackRadius - bandWidth * 0.52f,
                        center = center,
                        style = Stroke(width = 1.5f)
                    )
                } else {
                    // Clean smoked translucent Liquid Glass base arc
                    drawArc(
                        color = Color(0x2AE2E6EE),
                        startAngle = startAngle,
                        sweepAngle = totalSweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                // 4. Semantic / Redline Zone Arc (GT86 segmented crimson redline blocks!)
                zones.forEach { zone ->
                    val zStart = ((zone.startValue - minValue) / range).coerceIn(0f, 1f)
                    val zEnd = ((zone.endValue - minValue) / range).coerceIn(0f, 1f)
                    if (zEnd > zStart) {
                        val zoneR = if (isWhiteDialFace) trackRadius + minDim * 0.026f else trackRadius
                        val zTL = Offset(center.x - zoneR, center.y - zoneR)
                        val zSz = Size(zoneR * 2f, zoneR * 2f)
                        drawArc(
                            color = zone.color.copy(alpha = 0.92f),
                            startAngle = startAngle + zStart * totalSweep,
                            sweepAngle = (zEnd - zStart) * totalSweep,
                            useCenter = false,
                            topLeft = zTL,
                            size = zSz,
                            style = Stroke(
                                width = if (isWhiteDialFace) minDim * 0.032f else strokeW * 0.60f,
                                cap = StrokeCap.Butt
                            )
                        )
                    }
                }

                // 5. Crisp Minimal Radial Index Ticks
                val tickCount = if (isWhiteDialFace) 9 else 8
                val tickOuter = if (isWhiteDialFace) trackRadius + minDim * 0.048f else trackRadius - strokeW * 1.15f
                val tickInner = if (isWhiteDialFace) trackRadius - minDim * 0.015f else tickOuter - minDim * 0.028f

                for (i in 0..tickCount) {
                    val f = i.toFloat() / tickCount.toFloat()
                    val rad = (startAngle + f * totalSweep) * PI / 180.0
                    val tickVal = minValue + f * range
                    val zoneColor = zones.firstOrNull { tickVal >= it.startValue && tickVal <= it.endValue }?.color
                    val tColor = when {
                        zoneColor != null -> zoneColor
                        isWhiteDialFace -> Color(0xFF1A1C22)
                        else -> CarPlayColors.SatinSilver.copy(alpha = 0.55f)
                    }

                    drawLine(
                        color = tColor,
                        start = Offset(center.x + (tickOuter * cos(rad)).toFloat(), center.y + (tickOuter * sin(rad)).toFloat()),
                        end = Offset(center.x + (tickInner * cos(rad)).toFloat(), center.y + (tickInner * sin(rad)).toFloat()),
                        strokeWidth = if (isWhiteDialFace) 2.4f else 1.8f,
                        cap = StrokeCap.Round
                    )
                }

                // 6. Active Luminous Sweep Arc + GT86 Crimson Indicator Dot
                val activeSweep = fraction * totalSweep
                if (!value.isNaN() && activeSweep > 0.5f) {
                    val activeRadius = if (isWhiteDialFace) trackRadius - minDim * 0.036f else trackRadius
                    val aTL = Offset(center.x - activeRadius, center.y - activeRadius)
                    val aSz = Size(activeRadius * 2f, activeRadius * 2f)
                    val activeW = if (isWhiteDialFace) strokeW * 0.85f else strokeW

                    // Soft glow behind arc
                    drawArc(
                        color = activeEndColor.copy(alpha = if (isWarning) 0.44f * warnAlpha else 0.26f),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = aTL,
                        size = aSz,
                        style = Stroke(width = activeW * 2.1f, cap = StrokeCap.Round)
                    )

                    // Core luminous sweep
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (isWarning) CarPlayColors.Gt86Amber else accentStart,
                                activeEndColor
                            ),
                            start = Offset(center.x - activeRadius, center.y + activeRadius),
                            end = Offset(center.x + activeRadius, center.y - activeRadius)
                        ),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = aTL,
                        size = aSz,
                        style = Stroke(width = activeW, cap = StrokeCap.Round)
                    )

                    // Crisp GT86 Crimson / White glowing tracking dot (echoing the red cluster needles!)
                    val dotRad = (startAngle + activeSweep) * PI / 180.0
                    val dotPos = Offset(
                        center.x + (activeRadius * cos(dotRad)).toFloat(),
                        center.y + (activeRadius * sin(dotRad)).toFloat()
                    )
                    drawCircle(
                        color = CarPlayColors.TrdRed.copy(alpha = 0.65f),
                        radius = activeW * 1.25f,
                        center = dotPos
                    )
                    drawCircle(
                        color = CarPlayColors.TrdRed,
                        radius = activeW * 0.78f,
                        center = dotPos
                    )
                    drawCircle(
                        color = Color.White,
                        radius = activeW * 0.34f,
                        center = dotPos
                    )
                }

                // 7. Subtle Satin-Silver Peak Pin
                if (!peakValue.isNaN() && peakValue > minValue) {
                    val pFrac = ((peakValue - minValue) / range).coerceIn(0f, 1f)
                    val pRad = (startAngle + pFrac * totalSweep) * PI / 180.0
                    val pR = if (isWhiteDialFace) trackRadius - minDim * 0.036f else trackRadius + strokeW * 0.9f
                    val pPos = Offset(
                        center.x + (pR * cos(pRad)).toFloat(),
                        center.y + (pR * sin(pRad)).toFloat()
                    )
                    drawCircle(
                        color = CarPlayColors.SatinSilver.copy(alpha = 0.90f),
                        radius = strokeW * 0.36f,
                        center = pPos
                    )
                }
            }

            // 8. Centered Crisp Tabular Readout (always on the dark charcoal inner hub!)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    color = if (isWarning) CarPlayColors.TrdRed else CarPlayColors.TextPrimary,
                    fontSize = valueFontSize,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.4).sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = if (isWarning) warningText else unit.uppercase(),
                    color = if (isWarning) CarPlayColors.TrdRed else CarPlayColors.TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Clean Apple CarPlay bottom-left caption inside each glass card
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                color = CarPlayColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = if (isWarning) CarPlayColors.TrdSoftRed else CarPlayColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

/**
 * Unified GT86 × Apple Liquid Glass secondary mini-ring card (satin silver + crimson dot).
 */
@Composable
fun CleanCompactGaugeTile(
    title: String,
    subtitle: String,
    value: Float,
    valueText: String,
    unit: String,
    minValue: Float,
    maxValue: Float,
    arcColor: Color,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier,
    centerIcon: @Composable ((Color) -> Unit)? = null
) {
    val safeVal = if (value.isNaN()) minValue else value.coerceIn(minValue, maxValue)
    val animated by animateFloatAsState(
        targetValue = safeVal,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "gt86_compact_$title"
    )
    val pulseTransition = rememberInfiniteTransition(label = "compact_warn_$title")
    val warnAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compact_warn_alpha_$title"
    )
    val frac = ((animated - minValue) / (maxValue - minValue).coerceAtLeast(0.001f)).coerceIn(0f, 1f)
    val effectiveArcColor = if (isWarning) CarPlayColors.TrdRed else arcColor

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .weight(0.42f, fill = false),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = size.minDimension * 0.105f
                val pad = stroke * 0.9f
                val radius = (size.minDimension - pad * 2) / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val arcSize = Size(radius * 2f, radius * 2f)
                val topLeft = Offset(center.x - radius, center.y - radius)

                if (isWarning) {
                    drawCircle(
                        color = CarPlayColors.TrdRed.copy(alpha = 0.25f * warnAlpha),
                        radius = radius * 1.08f,
                        center = center
                    )
                }

                drawArc(
                    color = if (isWarning) CarPlayColors.TrdRed.copy(alpha = 0.35f) else Color(0x2CE2E6EE),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (!value.isNaN() && frac > 0.01f) {
                    val sweep = frac * 270f
                    drawArc(
                        color = effectiveArcColor.copy(alpha = if (isWarning) 0.42f * warnAlpha else 0.22f),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke * 1.9f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = effectiveArcColor,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    val tipRad = (135f + sweep) * PI / 180.0
                    val tipPos = Offset(
                        center.x + (radius * cos(tipRad)).toFloat(),
                        center.y + (radius * sin(tipRad)).toFloat()
                    )
                    drawCircle(
                        color = CarPlayColors.TrdRed,
                        radius = stroke * 0.65f,
                        center = tipPos
                    )
                }
            }
            if (centerIcon != null) {
                centerIcon(effectiveArcColor)
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = valueText,
                    color = if (isWarning) CarPlayColors.TrdRed else CarPlayColors.TextPrimary,
                    fontSize = 23.sp,
                    fontWeight = if (isWarning) FontWeight.SemiBold else FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
                Text(
                    text = " $unit",
                    color = if (isWarning) CarPlayColors.TrdSoftRed else CarPlayColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.padding(bottom = 3.dp),
                    maxLines = 1
                )
            }
            Text(
                text = title,
                color = if (isWarning) CarPlayColors.TrdSoftRed else CarPlayColors.TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = if (isWarning) CarPlayColors.TrdRed else CarPlayColors.TextSecondary,
                fontSize = 10.5.sp,
                fontWeight = if (isWarning) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}
