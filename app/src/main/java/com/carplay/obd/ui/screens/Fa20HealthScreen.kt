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
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.Fa20HealthState
import com.carplay.obd.obd.HealthCheckStatus
import com.carplay.obd.obd.TelemetryData
import com.carplay.obd.obd.WarmupPhase
import com.carplay.obd.ui.components.BatteryVectorIcon
import com.carplay.obd.ui.components.EngineFaultVectorIcon
import com.carplay.obd.ui.components.HealthPulseVectorIcon
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard
import java.util.Locale

private val HealthBlue = Color(0xFF64B5F6)
private val HealthAmber = Color(0xFFFF9F0A)
private val HealthGreen = Color(0xFF34C759)
private val HealthRed = Color(0xFFE52822)

/**
 * Salute & Warm-Up FA20 Screen (Apple Liquid Glass × 2013 Toyota GT86):
 * Modern, mechanically accurate thermal coach (Cold Start -> Active Warm-Up -> Ready Full -> Cool-Down)
 * plus live D-4S Fuel Trim (LTFT/STFT), Electrical/Alternator, and ECU MIL health checks.
 */
@Composable
fun Fa20HealthScreen(
    health: Fa20HealthState,
    telemetry: TelemetryData,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetPhaseColor = when {
        health.isExceedingColdLimit -> HealthRed
        health.phase == WarmupPhase.COLD_START -> HealthBlue
        health.phase == WarmupPhase.ACTIVE_WARMUP -> HealthAmber
        health.phase == WarmupPhase.READY_FULL -> HealthGreen
        else -> HealthRed
    }

    val phaseColor by animateColorAsState(
        targetValue = targetPhaseColor,
        animationSpec = tween(350),
        label = "health_phase_color"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = health.warmupProgress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "health_warmup_prog"
    )

    val pulse = rememberInfiniteTransition(label = "health_alert_pulse")
    val alertAlpha by pulse.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "health_alert_alpha"
    )

    val isAlert = health.isExceedingColdLimit || health.phase == WarmupPhase.COOLDOWN

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- LEFT HERO CARD: FA20 THERMAL & WARM-UP COACH ---
        CarPlayGlassCard(
            modifier = Modifier
                .weight(1.38f)
                .fillMaxHeight(),
            cornerRadius = 24.dp,
            borderColor = phaseColor.copy(alpha = if (isAlert) alertAlpha else 0.65f),
            borderWidth = if (isAlert) 2.0.dp else 1.4.dp,
            radialTint = phaseColor,
            showSubtleMesh = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Section Header + RPM Limit Guidance Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SALUTE & WARM-UP FA20",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(phaseColor.copy(alpha = 0.22f))
                            .border(1.dp, phaseColor.copy(alpha = 0.70f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = health.rpmLimitHint,
                            color = phaseColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                    }
                }

                // Center: Glowing Oil Readiness Ring + Clear Modern Warm-Up Guidance
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(
                        modifier = Modifier.size(124.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 10f
                            val pad = stroke
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(
                                color = Color(0x28FFFFFF),
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = phaseColor.copy(alpha = 0.28f),
                                startAngle = 135f,
                                sweepAngle = 270f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke * 2.0f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = phaseColor,
                                startAngle = 135f,
                                sweepAngle = 270f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (!health.referenceTempC.isNaN()) "${health.referenceTempC.toInt()}°" else "--",
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Light,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = if (health.isUsingOilTemp) "OLIO FA20" else "ACQUA",
                                color = CarPlayColors.TextSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = health.headline,
                            color = if (isAlert) phaseColor else Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 2
                        )
                        Text(
                            text = health.detail,
                            color = CarPlayColors.TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            maxLines = 2
                        )
                    }
                }

                // Bottom: 4-Phase Stepper Indicator + Oil / Coolant / Delta Chips
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stages = listOf(
                            WarmupPhase.COLD_START to "AVVIO",
                            WarmupPhase.ACTIVE_WARMUP to "WARM-UP",
                            WarmupPhase.READY_FULL to "PRONTA",
                            WarmupPhase.COOLDOWN to "COOL-DOWN"
                        )
                        stages.forEach { (stage, shortName) ->
                            val active = health.phase == stage
                            val chipColor = when (stage) {
                                WarmupPhase.COLD_START -> HealthBlue
                                WarmupPhase.ACTIVE_WARMUP -> HealthAmber
                                WarmupPhase.READY_FULL -> HealthGreen
                                WarmupPhase.COOLDOWN -> HealthRed
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (active) chipColor else Color(0x26FFFFFF))
                                )
                                Text(
                                    text = shortName,
                                    color = if (active) Color.White else CarPlayColors.TextMuted,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThermalMiniPill(
                            label = "OLIO",
                            value = if (telemetry.hasOil) "${telemetry.oilTempC.toInt()} °C" else "--",
                            modifier = Modifier.weight(1f)
                        )
                        ThermalMiniPill(
                            label = "ACQUA",
                            value = if (telemetry.hasCoolant) "${telemetry.coolantTempC.toInt()} °C" else "--",
                            modifier = Modifier.weight(1f)
                        )
                        ThermalMiniPill(
                            label = "DELTA",
                            value = health.thermalDeltaC?.let { d ->
                                val sign = if (d >= 0f) "+" else ""
                                "$sign${d.toInt()} °C"
                            } ?: "--",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // --- RIGHT COLUMN: 3 BOXER HEALTH CHECK CARDS ---
        Column(
            modifier = Modifier
                .weight(0.92f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 1. D-4S Fuel Trim (LTFT + STFT)
            val ltftTxt = if (telemetry.hasLtft) String.format(Locale.US, "%+.1f%%", telemetry.ltftPct) else "--"
            val stftTxt = if (telemetry.hasStft) String.format(Locale.US, "%+.1f%%", telemetry.stftPct) else "--"
            HealthCheckCard(
                title = "CARBURAZIONE (FUEL TRIM)",
                mainValue = "LTFT $ltftTxt  •  STFT $stftTxt",
                subtitle = health.fuelTrimLabel,
                status = health.fuelTrimStatus,
                icon = { c -> HealthPulseVectorIcon(color = c, modifier = Modifier.size(20.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 2. Electrical / Alternator Health
            val voltTxt = if (telemetry.hasBattery) String.format(Locale.US, "%.2f V", telemetry.batteryVoltage) else "--"
            HealthCheckCard(
                title = "IMPIANTO ELETTRICO",
                mainValue = voltTxt,
                subtitle = health.electricalLabel,
                status = health.electricalStatus,
                icon = { c -> BatteryVectorIcon(color = c, modifier = Modifier.size(20.dp)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            // 3. ECU MIL / Faults (tap to jump to Errori ECU)
            HealthCheckCard(
                title = "CENTRALINA ECU (MIL)",
                mainValue = if (health.ecuStatus == HealthCheckStatus.ALERT) "Controlla DTC" else "Nessun Guasto",
                subtitle = health.ecuLabel,
                status = health.ecuStatus,
                icon = { c -> EngineFaultVectorIcon(color = c, modifier = Modifier.size(21.dp)) },
                onClick = onOpenDiagnostics,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun ThermalMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x20FFFFFF))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CarPlayColors.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun HealthCheckCard(
    title: String,
    mainValue: String,
    subtitle: String,
    status: HealthCheckStatus,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val statusColor = when (status) {
        HealthCheckStatus.GOOD -> HealthGreen
        HealthCheckStatus.WATCH -> HealthAmber
        HealthCheckStatus.ALERT -> HealthRed
        HealthCheckStatus.UNKNOWN -> CarPlayColors.SatinSilverMuted
    }

    CarPlayGlassCard(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        cornerRadius = 18.dp,
        borderColor = if (status == HealthCheckStatus.ALERT) HealthRed.copy(alpha = 0.85f)
        else CarPlayColors.GlassBorder,
        radialTint = if (status == HealthCheckStatus.ALERT) HealthRed else null,
        showSubtleMesh = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    icon(statusColor)
                    Text(
                        text = title,
                        color = CarPlayColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = status.badge,
                        color = statusColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Text(
                text = mainValue,
                color = if (status == HealthCheckStatus.ALERT) HealthRed else Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )

            Text(
                text = subtitle,
                color = CarPlayColors.TextSecondary,
                fontSize = 11.5.sp,
                maxLines = 1
            )
        }
    }
}
