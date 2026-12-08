package com.carplay.obd.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.EcoCoachState
import com.carplay.obd.obd.EcoGearAdvice
import com.carplay.obd.obd.EcoSeverity
import com.carplay.obd.obd.RoadGrade
import com.carplay.obd.obd.TelemetryData
import com.carplay.obd.ui.components.RoadSlopeVectorIcon
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard
import java.util.Locale

private val EcoGreen = Color(0xFF34C759)
private val EcoCyan = Color(0xFF5AC8FA)
private val EcoAmber = Color(0xFFFF9F0A)
private val EcoRed = Color(0xFFE52822)

/**
 * Zero-Distraction FA20 Eco Driving Coach Screen (Liquid Glass × GT86).
 * Engineered to communicate in < 0.3 seconds via peripheral color aura, giant gear shift cue,
 * live effort balance slider, and animated road-slope silhouette (Salita / Pianura / Discesa).
 */
@Composable
fun EcoCoachScreen(
    ecoState: EcoCoachState,
    telemetry: TelemetryData,
    modifier: Modifier = Modifier
) {
    val targetAccentColor = when (ecoState.severity) {
        EcoSeverity.OPTIMAL -> EcoGreen
        EcoSeverity.COASTING -> EcoCyan
        EcoSeverity.ADVISORY -> EcoAmber
        EcoSeverity.STRESS -> EcoRed
    }

    val statusColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = tween(durationMillis = 360),
        label = "eco_status_color"
    )

    val animatedEffort by animateFloatAsState(
        targetValue = ecoState.effortGaugeFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "eco_effort_slider"
    )

    val animatedSlopeDeg by animateFloatAsState(
        targetValue = when (ecoState.grade) {
            RoadGrade.UPHILL -> -19f
            RoadGrade.FLAT -> 0f
            RoadGrade.DOWNHILL -> 19f
        },
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow),
        label = "eco_road_slope"
    )

    val pulseTransition = rememberInfiniteTransition(label = "eco_pulse")
    val stressPulse by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eco_stress_pulse"
    )

    val isStress = ecoState.severity == EcoSeverity.STRESS

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- LEFT / CENTER DOMINANT ZERO-DISTRACTION COACH CARD ---
        CarPlayGlassCard(
            modifier = Modifier
                .weight(1.48f)
                .fillMaxHeight(),
            cornerRadius = 24.dp,
            borderColor = statusColor.copy(alpha = if (isStress) stressPulse else 0.70f),
            borderWidth = if (isStress) 2.2.dp else 1.5.dp,
            radialTint = statusColor,
            showSubtleMesh = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Subtle Mode Tag + FA20 Effort Status Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COACH GUIDA FA20",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusColor.copy(alpha = 0.20f))
                            .border(1.dp, statusColor.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Text(
                            text = ecoState.effortLevel.label,
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                // Center Hero: Giant Glanceable Action Cue (Gear Arrow + Headline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // Giant Visual Action Circle (readable in 0.2 seconds!)
                    Box(
                        modifier = Modifier
                            .size(126.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        statusColor.copy(alpha = if (isStress) 0.36f * stressPulse else 0.24f),
                                        Color(0xFF14161D)
                                    )
                                )
                            )
                            .border(
                                width = 2.5.dp,
                                color = statusColor.copy(alpha = if (isStress) stressPulse else 0.85f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        EcoHeroSymbol(
                            advice = ecoState.advice,
                            currentGear = ecoState.currentGear,
                            targetGear = ecoState.targetGear,
                            color = statusColor
                        )
                    }

                    // Crisp Headline + 1-Line Concise Coaching Cue
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ecoState.headline,
                            color = if (isStress) statusColor else CarPlayColors.TextPrimary,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.8).sp,
                            maxLines = 1
                        )
                        Text(
                            text = ecoState.shortReason,
                            color = CarPlayColors.TextSecondary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniReadoutChip(
                                label = "MARCIA",
                                value = if (ecoState.targetGear != null) {
                                    "${ecoState.currentGear}ª → ${ecoState.targetGear}ª"
                                } else {
                                    "${ecoState.currentGear}ª"
                                },
                                accent = statusColor
                            )
                            MiniReadoutChip(
                                label = "REGIME",
                                value = "${telemetry.rpm.toInt()} rpm",
                                accent = CarPlayColors.SatinSilver
                            )
                        }
                    }
                }

                // Bottom Hero: Instant Peripheral "Right-Foot Effort / Eco Sweet-Spot" Bar
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CUT-OFF",
                            color = EcoCyan.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "ZONA ECO IDEALE FA20",
                            color = EcoGreen.copy(alpha = 0.90f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "SFORZO / CONSUMO",
                            color = EcoRed.copy(alpha = 0.90f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }

                    EffortBalanceBar(
                        fraction = animatedEffort,
                        indicatorColor = statusColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                    )
                }
            }
        }

        // --- RIGHT COLUMN: ROAD SLOPE + CONSUMPTION & ECO SCORE ---
        Column(
            modifier = Modifier
                .weight(0.76f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Animated Road Grade (Salita / Pianura / Discesa)
            val gradeColor = when (ecoState.grade) {
                RoadGrade.UPHILL -> EcoAmber
                RoadGrade.FLAT -> CarPlayColors.SatinSilver
                RoadGrade.DOWNHILL -> EcoCyan
            }
            CarPlayGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cornerRadius = 22.dp,
                borderColor = if (ecoState.grade != RoadGrade.FLAT) gradeColor.copy(alpha = 0.55f)
                else CarPlayColors.GlassBorder,
                radialTint = if (ecoState.grade != RoadGrade.FLAT) gradeColor else null,
                showSubtleMesh = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PENDENZA STRADA",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.0.sp
                    )

                    RoadSlopeVectorIcon(
                        slopeAngleDeg = animatedSlopeDeg,
                        color = gradeColor,
                        modifier = Modifier.size(width = 112.dp, height = 66.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = ecoState.grade.label,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = ecoState.grade.hint,
                            color = CarPlayColors.TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }

            // Card 2: Instant Fuel Estimate + Eco Score + Oil Warmup Health
            CarPlayGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cornerRadius = 22.dp,
                borderColor = CarPlayColors.GlassBorder,
                showSubtleMesh = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONSUMO STIMATO",
                            color = CarPlayColors.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(EcoGreen.copy(alpha = 0.20f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "ECO ${ecoState.ecoScore}",
                                color = EcoGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (ecoState.isFuelCutOff) "0.0"
                            else String.format(Locale.US, "%.1f", ecoState.instantLPer100Km),
                            color = if (ecoState.isFuelCutOff) EcoCyan else Color.White,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-1.2).sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = " L/100km",
                            color = CarPlayColors.TextSecondary,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }

                    val oilText = when {
                        ecoState.isEngineCold -> "Motore freddo: resta sotto i 3000 giri"
                        telemetry.hasOil -> "Olio FA20 ${telemetry.oilTempC.toInt()}°C • In temperatura"
                        else -> "Motore in temperatura ottimale"
                    }
                    Text(
                        text = oilText,
                        color = if (ecoState.isEngineCold) EcoAmber else CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = if (ecoState.isEngineCold) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun EcoHeroSymbol(
    advice: EcoGearAdvice,
    currentGear: String,
    targetGear: String?,
    color: Color
) {
    when (advice) {
        EcoGearAdvice.SHIFT_UP -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(46.dp)) {
                    val stroke = 7.5f
                    val p = Path().apply {
                        moveTo(size.width * 0.20f, size.height * 0.52f)
                        lineTo(size.width * 0.50f, size.height * 0.18f)
                        lineTo(size.width * 0.80f, size.height * 0.52f)
                    }
                    drawPath(p, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(
                        color = color,
                        start = Offset(size.width * 0.50f, size.height * 0.22f),
                        end = Offset(size.width * 0.50f, size.height * 0.86f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = "${targetGear ?: ""}ª",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        EcoGearAdvice.SHIFT_DOWN -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${targetGear ?: ""}ª",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Canvas(modifier = Modifier.size(46.dp)) {
                    val stroke = 7.5f
                    val p = Path().apply {
                        moveTo(size.width * 0.20f, size.height * 0.48f)
                        lineTo(size.width * 0.50f, size.height * 0.82f)
                        lineTo(size.width * 0.80f, size.height * 0.48f)
                    }
                    drawPath(p, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(
                        color = color,
                        start = Offset(size.width * 0.50f, size.height * 0.14f),
                        end = Offset(size.width * 0.50f, size.height * 0.78f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        EcoGearAdvice.EASE_THROTTLE, EcoGearAdvice.WARMUP_GENTLE -> {
            // Bold exclamation / lift-foot cue
            Canvas(modifier = Modifier.size(54.dp)) {
                val stroke = 9f
                drawLine(
                    color = color,
                    start = Offset(size.width * 0.5f, size.height * 0.16f),
                    end = Offset(size.width * 0.5f, size.height * 0.60f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = color,
                    radius = stroke * 0.62f,
                    center = Offset(size.width * 0.5f, size.height * 0.80f)
                )
            }
        }

        EcoGearAdvice.COAST_CUTOFF -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "0.0",
                    color = color,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Text(
                    text = "L/100",
                    color = CarPlayColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        EcoGearAdvice.HOLD_OPTIMAL -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val p = Path().apply {
                        moveTo(size.width * 0.18f, size.height * 0.54f)
                        lineTo(size.width * 0.42f, size.height * 0.76f)
                        lineTo(size.width * 0.82f, size.height * 0.26f)
                    }
                    drawPath(p, color = color, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                Text(
                    text = if (currentGear == "N") "OK" else "${currentGear}ª",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MiniReadoutChip(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x20FFFFFF))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CarPlayColors.TextMuted,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun EffortBalanceBar(
    fraction: Float,
    indicatorColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val trackH = size.height * 0.44f
        val topY = (size.height - trackH) / 2f
        val r = CornerRadius(trackH / 2f)

        // Base smoked glass bar
        drawRoundRect(
            color = Color(0x28FFFFFF),
            topLeft = Offset(0f, topY),
            size = Size(size.width, trackH),
            cornerRadius = r
        )

        // Color-coded eco zones along the bar: Cyan Cut-Off | Green Eco Ideal | Amber | Red Stress
        drawRoundRect(
            brush = Brush.horizontalGradient(
                0.0f to EcoCyan.copy(alpha = 0.50f),
                0.18f to EcoGreen.copy(alpha = 0.55f),
                0.56f to EcoGreen.copy(alpha = 0.55f),
                0.72f to EcoAmber.copy(alpha = 0.65f),
                1.0f to EcoRed.copy(alpha = 0.85f)
            ),
            topLeft = Offset(0f, topY),
            size = Size(size.width, trackH),
            cornerRadius = r
        )

        // Glowing sliding live position thumb
        val thumbX = (size.width * fraction.coerceIn(0.03f, 0.97f))
        val cy = size.height / 2f
        drawCircle(
            color = indicatorColor.copy(alpha = 0.45f),
            radius = size.height * 0.58f,
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = indicatorColor,
            radius = size.height * 0.42f,
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = Color.White,
            radius = size.height * 0.21f,
            center = Offset(thumbX, cy)
        )
    }
}
