package com.carplay.obd.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.AppSettings
import com.carplay.obd.obd.ConnectionState
import com.carplay.obd.obd.PeakTelemetry
import com.carplay.obd.obd.TelemetryData
import com.carplay.obd.obd.TelemetryMetric
import com.carplay.obd.ui.components.BatteryVectorIcon
import com.carplay.obd.ui.components.CleanCarPlayGaugeTile
import com.carplay.obd.ui.components.CleanCompactGaugeTile
import com.carplay.obd.ui.components.CoolantVectorIcon
import com.carplay.obd.ui.components.GaugeVectorIcon
import com.carplay.obd.ui.components.GaugeZone
import com.carplay.obd.ui.components.OilCanVectorIcon
import com.carplay.obd.ui.components.SparkPlugVectorIcon
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard
import java.util.Locale

/**
 * Full-width Apple CarPlay Liquid Glass Telemetry Dashboard for 2013 Toyota GT86.
 * Quick actions live cleanly inside the 9-square dock menu, maximizing space for
 * the 3 large circular gauges and 4 bottom telemetry tiles.
 * Any safety threshold breach highlights the offending gauge in pulsing crimson red.
 */
@Composable
fun GaugesDashboardScreen(
    telemetry: TelemetryData,
    peaks: PeakTelemetry,
    connectionState: ConnectionState,
    settings: AppSettings,
    onOpenCustomizer: (isPrimary: Boolean, slotIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = settings.cockpitTheme
    val isDisconnected = connectionState is ConnectionState.Disconnected

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: 3 Spacious Full-Width Circular Gauge Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            settings.primaryGauges.forEachIndexed { slotIndex, metric ->
                val spec = buildGaugeSpec(
                    metric = metric,
                    telemetry = telemetry,
                    peaks = peaks,
                    settings = settings,
                    isDisconnected = isDisconnected
                )
                val useWhiteDial = theme.isWhiteCenterDial && (metric == TelemetryMetric.RPM || slotIndex == 0)

                CarPlayGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onOpenCustomizer(true, slotIndex) },
                    cornerRadius = 22.dp,
                    borderColor = when {
                        spec.isWarning -> CarPlayColors.TrdRed
                        slotIndex == 0 -> CarPlayColors.GlassBorderActive
                        else -> CarPlayColors.GlassBorder
                    },
                    borderWidth = when {
                        spec.isWarning -> 2.0.dp
                        slotIndex == 0 -> 1.4.dp
                        else -> 1.dp
                    },
                    radialTint = when {
                        spec.isWarning -> CarPlayColors.TrdRed
                        metric == TelemetryMetric.RPM -> theme.primary
                        else -> null
                    },
                    showSubtleMesh = true
                ) {
                    CleanCarPlayGaugeTile(
                        title = metric.title,
                        subtitle = spec.subtitle,
                        value = spec.value,
                        valueText = spec.valueText,
                        unit = spec.unit,
                        minValue = spec.minValue,
                        maxValue = spec.maxValue,
                        accentStart = spec.accentStart,
                        accentEnd = spec.accentEnd,
                        peakValue = spec.peakValue,
                        zones = spec.zones,
                        isWarning = spec.isWarning,
                        warningText = spec.warningText,
                        valueFontSize = if (metric == TelemetryMetric.RPM) 36.sp else 38.sp,
                        snappyPhysics = metric == TelemetryMetric.RPM || metric == TelemetryMetric.THROTTLE,
                        isWhiteDialFace = useWhiteDial
                    )
                }
            }
        }

        // Row 2: 4 Full-Width Secondary Telemetry Cards (also flash red if threshold exceeded)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            settings.secondaryWidgets.forEachIndexed { slotIndex, metric ->
                val spec = buildGaugeSpec(
                    metric = metric,
                    telemetry = telemetry,
                    peaks = peaks,
                    settings = settings,
                    isDisconnected = isDisconnected
                )
                CarPlayGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onOpenCustomizer(false, slotIndex) },
                    cornerRadius = 18.dp,
                    borderColor = if (spec.isWarning) CarPlayColors.TrdRed else CarPlayColors.GlassBorder,
                    borderWidth = if (spec.isWarning) 1.8.dp else 1.dp,
                    radialTint = if (spec.isWarning) CarPlayColors.TrdRed else null
                ) {
                    CleanCompactGaugeTile(
                        title = metric.shortLabel,
                        subtitle = if (spec.isWarning && spec.warningText.isNotBlank()) spec.warningText else spec.statusLabel,
                        value = spec.value,
                        valueText = spec.valueText.trimEnd('°', '%'),
                        unit = spec.shortUnit,
                        minValue = spec.minValue,
                        maxValue = spec.maxValue,
                        arcColor = spec.statusColor,
                        isWarning = spec.isWarning,
                        centerIcon = { color -> MetricSmallIcon(metric = metric, color = color) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricSmallIcon(metric: TelemetryMetric, color: Color) {
    val mod = Modifier.size(20.dp)
    when (metric) {
        TelemetryMetric.BATTERY_VOLTAGE -> BatteryVectorIcon(color, mod)
        TelemetryMetric.COOLANT_TEMP -> CoolantVectorIcon(color, mod)
        TelemetryMetric.OIL_TEMP -> OilCanVectorIcon(color, mod)
        TelemetryMetric.TIMING_ADVANCE -> SparkPlugVectorIcon(color, mod)
        else -> GaugeVectorIcon(color, mod)
    }
}

private data class MetricGaugeSpec(
    val value: Float,
    val valueText: String,
    val unit: String,
    val shortUnit: String,
    val minValue: Float,
    val maxValue: Float,
    val accentStart: Color,
    val accentEnd: Color,
    val peakValue: Float,
    val subtitle: String,
    val statusLabel: String,
    val statusColor: Color,
    val zones: List<GaugeZone>,
    val isWarning: Boolean,
    val warningText: String
)

private fun buildGaugeSpec(
    metric: TelemetryMetric,
    telemetry: TelemetryData,
    peaks: PeakTelemetry,
    settings: AppSettings,
    isDisconnected: Boolean
): MetricGaugeSpec {
    val theme = settings.cockpitTheme
    val rawVal = if (isDisconnected) Float.NaN else telemetry.valueFor(metric)
    val hasVal = !rawVal.isNaN()

    return when (metric) {
        TelemetryMetric.RPM -> {
            val warn = hasVal && rawVal >= settings.redlineRpm
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) rawVal.toInt().toString() else "--",
                unit = "RPM",
                shortUnit = "rpm",
                minValue = 0f,
                maxValue = settings.maxRpmScale.toFloat(),
                accentStart = theme.primary,
                accentEnd = theme.secondary,
                peakValue = peaks.maxRpm,
                subtitle = if (warn) "ZONA ROSSA • CAMBIA MARCIA"
                else "${telemetry.speedKmh.toInt()} km/h  •  Marcia ${telemetry.gearEstimate}",
                statusLabel = "M${telemetry.gearEstimate} • ${telemetry.speedKmh.toInt()} km/h",
                statusColor = if (warn) CarPlayColors.TrdRed else theme.secondary,
                zones = listOf(
                    GaugeZone(settings.redlineRpm.toFloat(), settings.maxRpmScale.toFloat(), CarPlayColors.TrdRed)
                ),
                isWarning = warn,
                warningText = "SHIFT!"
            )
        }

        TelemetryMetric.COOLANT_TEMP -> {
            val warn = hasVal && rawVal >= settings.coolantWarnC
            val cColor = when {
                !hasVal -> CarPlayColors.SatinSilverMuted
                rawVal < 70f -> CarPlayColors.AppleCyan
                rawVal < settings.coolantWarnC -> CarPlayColors.SatinSilver
                else -> CarPlayColors.TrdRed
            }
            val label = when {
                !hasVal -> "In attesa"
                rawVal < 70f -> "Motore freddo"
                rawVal < settings.coolantWarnC -> "Ottimale"
                else -> "SOGLIA SUPERATA"
            }
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) "${rawVal.toInt()}°" else "--",
                unit = "ACQUA °C",
                shortUnit = "°C",
                minValue = 40f,
                maxValue = 130f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = cColor,
                peakValue = peaks.maxCoolantC,
                subtitle = "$label  •  Max ${settings.coolantWarnC.toInt()}°C",
                statusLabel = label,
                statusColor = cColor,
                zones = listOf(
                    GaugeZone(settings.coolantWarnC, 130f, CarPlayColors.TrdRed)
                ),
                isWarning = warn,
                warningText = "ACQUA ALTA!"
            )
        }

        TelemetryMetric.OIL_TEMP -> {
            val warn = hasVal && rawVal >= settings.oilWarnC
            val oColor = when {
                !hasVal -> CarPlayColors.SatinSilverMuted
                rawVal < 76f -> CarPlayColors.AppleCyan
                rawVal < 116f -> CarPlayColors.SatinSilver
                rawVal < settings.oilWarnC -> CarPlayColors.Gt86Amber
                else -> CarPlayColors.TrdRed
            }
            val label = when {
                !hasVal -> "ISO-TP"
                rawVal < 76f -> "In riscaldamento"
                rawVal < 116f -> "Ottimale"
                rawVal < settings.oilWarnC -> "Caldo"
                else -> "SOGLIA SUPERATA"
            }
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) "${rawVal.toInt()}°" else "--",
                unit = "OLIO °C",
                shortUnit = "°C",
                minValue = 50f,
                maxValue = 150f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = oColor,
                peakValue = peaks.maxOilC,
                subtitle = "$label  •  ${telemetry.oilTempSource}",
                statusLabel = label,
                statusColor = oColor,
                zones = listOf(
                    GaugeZone(settings.oilWarnC, 150f, CarPlayColors.TrdRed)
                ),
                isWarning = warn,
                warningText = "OLIO ALTO!"
            )
        }

        TelemetryMetric.BATTERY_VOLTAGE -> {
            val lowWarn = hasVal && rawVal < settings.lowBatteryV
            val highWarn = hasVal && rawVal > 15.0f
            val warn = lowWarn || highWarn
            val (lbl, col) = when {
                !hasVal -> "--" to CarPlayColors.TextMuted
                lowWarn -> "Tensione bassa!" to CarPlayColors.TrdRed
                highWarn -> "Sovratensione!" to CarPlayColors.TrdRed
                rawVal >= 13.4f -> "Alternatore OK" to CarPlayColors.SatinSilver
                else -> "Solo batteria" to CarPlayColors.Gt86Amber
            }
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) String.format(Locale.US, "%.1f", rawVal) else "--",
                unit = "VOLTS",
                shortUnit = "V",
                minValue = 10.5f,
                maxValue = 15.5f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = col,
                peakValue = peaks.maxBatteryV,
                subtitle = lbl,
                statusLabel = if (!warn && rawVal >= 13.4f) "Alt. OK" else lbl,
                statusColor = col,
                zones = listOf(
                    GaugeZone(10.5f, settings.lowBatteryV, CarPlayColors.TrdRed),
                    GaugeZone(15.0f, 15.5f, CarPlayColors.TrdRed)
                ),
                isWarning = warn,
                warningText = if (highWarn) "VOLT ALTO!" else "VOLT BASSO!"
            )
        }

        TelemetryMetric.SPEED -> {
            val warn = hasVal && rawVal >= 210f
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) "${rawVal.toInt()}" else "--",
                unit = "KM/H",
                shortUnit = "km/h",
                minValue = 0f,
                maxValue = 260f,
                accentStart = CarPlayColors.SatinSilver,
                accentEnd = if (warn) CarPlayColors.TrdRed else theme.primary,
                peakValue = peaks.maxSpeedKmh,
                subtitle = "Marcia ${telemetry.gearEstimate}  •  TL70",
                statusLabel = "Marcia ${telemetry.gearEstimate}",
                statusColor = if (warn) CarPlayColors.TrdRed else CarPlayColors.SatinSilver,
                zones = listOf(GaugeZone(210f, 260f, CarPlayColors.TrdRed)),
                isWarning = warn,
                warningText = "ALTA VEL.!"
            )
        }

        TelemetryMetric.TIMING_ADVANCE -> {
            val warn = hasVal && rawVal < 0f
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) String.format(Locale.US, "%.1f°", rawVal) else "--",
                unit = "BTDC",
                shortUnit = "°",
                minValue = -10f,
                maxValue = 50f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = if (warn) CarPlayColors.TrdRed else CarPlayColors.SatinSilver,
                peakValue = peaks.maxTimingDeg,
                subtitle = if (warn) "Ritardo / Knock!" else "Accensione FA20",
                statusLabel = if (warn) "Knock!" else "FA20 Ign.",
                statusColor = if (warn) CarPlayColors.TrdRed else CarPlayColors.SatinSilver,
                zones = listOf(GaugeZone(-10f, 0f, CarPlayColors.TrdRed)),
                isWarning = warn,
                warningText = "RITARDO!"
            )
        }

        TelemetryMetric.AFR -> {
            val leanWarn = hasVal && rawVal > 15.2f && telemetry.throttlePct > 70f
            val col = when {
                !hasVal -> CarPlayColors.SatinSilverMuted
                leanWarn -> CarPlayColors.TrdRed
                rawVal < 13.3f -> CarPlayColors.Gt86Amber
                else -> CarPlayColors.SatinSilver
            }
            val lbl = when {
                !hasVal -> "Lambda"
                leanWarn -> "Miscela magra!"
                rawVal < 13.3f -> "Ricca WOT"
                rawVal <= 15.1f -> "Stechio"
                else -> "Cut-off"
            }
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) String.format(Locale.US, "%.1f", rawVal) else "--",
                unit = "AFR :1",
                shortUnit = ":1",
                minValue = 10f,
                maxValue = 20f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = col,
                peakValue = Float.NaN,
                subtitle = lbl,
                statusLabel = lbl,
                statusColor = col,
                zones = listOf(GaugeZone(15.5f, 20f, CarPlayColors.TrdRed)),
                isWarning = leanWarn,
                warningText = "MAGRA!"
            )
        }

        TelemetryMetric.INTAKE_TEMP -> {
            val warn = hasVal && rawVal >= 55f
            val col = when {
                warn -> CarPlayColors.TrdRed
                hasVal && rawVal > 45f -> CarPlayColors.Gt86Amber
                else -> CarPlayColors.SatinSilver
            }
            MetricGaugeSpec(
                value = rawVal,
                valueText = if (hasVal) "${rawVal.toInt()}°" else "--",
                unit = "IAT °C",
                shortUnit = "°C",
                minValue = 0f,
                maxValue = 80f,
                accentStart = CarPlayColors.SatinSilverMuted,
                accentEnd = col,
                peakValue = Float.NaN,
                subtitle = when {
                    warn -> "Aria troppo calda!"
                    hasVal && rawVal > 45f -> "Aria calda"
                    else -> "Aspirazione OK"
                },
                statusLabel = when {
                    warn -> "Calda!"
                    hasVal && rawVal > 45f -> "Calda"
                    else -> "Aria OK"
                },
                statusColor = col,
                zones = listOf(GaugeZone(55f, 80f, CarPlayColors.TrdRed)),
                isWarning = warn,
                warningText = "ARIA CALDA!"
            )
        }

        TelemetryMetric.MAP_KPA -> MetricGaugeSpec(
            value = rawVal,
            valueText = if (hasVal) "${rawVal.toInt()}" else "--",
            unit = "kPa MAP",
            shortUnit = "kPa",
            minValue = 20f,
            maxValue = 110f,
            accentStart = CarPlayColors.SatinSilverMuted,
            accentEnd = if (hasVal && rawVal > 90f) theme.primary else CarPlayColors.SatinSilver,
            peakValue = peaks.maxMapKpa,
            subtitle = if (hasVal && rawVal > 90f) "Pieno carico" else "Depressione",
            statusLabel = if (hasVal && rawVal > 90f) "WOT" else "Vacuum",
            statusColor = if (hasVal && rawVal > 90f) theme.primary else CarPlayColors.SatinSilver,
            zones = emptyList(),
            isWarning = false,
            warningText = ""
        )

        TelemetryMetric.ENGINE_LOAD -> MetricGaugeSpec(
            value = rawVal,
            valueText = if (hasVal) "${rawVal.toInt()}%" else "--",
            unit = "CARICO",
            shortUnit = "%",
            minValue = 0f,
            maxValue = 100f,
            accentStart = CarPlayColors.SatinSilver,
            accentEnd = if (hasVal && rawVal > 85f) theme.primary else CarPlayColors.SatinSilver,
            peakValue = Float.NaN,
            subtitle = "Carico motore",
            statusLabel = "ECU Load",
            statusColor = if (hasVal && rawVal > 85f) theme.primary else CarPlayColors.SatinSilver,
            zones = listOf(GaugeZone(85f, 100f, CarPlayColors.TrdRed)),
            isWarning = false,
            warningText = ""
        )

        TelemetryMetric.THROTTLE -> MetricGaugeSpec(
            value = rawVal,
            valueText = if (hasVal) "${rawVal.toInt()}%" else "--",
            unit = "TPS",
            shortUnit = "%",
            minValue = 0f,
            maxValue = 100f,
            accentStart = CarPlayColors.SatinSilver,
            accentEnd = if (hasVal && rawVal > 82f) theme.primary else CarPlayColors.SatinSilver,
            peakValue = Float.NaN,
            subtitle = if (hasVal && rawVal > 82f) "Pieno gas" else "Farfalla",
            statusLabel = if (hasVal && rawVal > 82f) "Full Gas" else "TPS OK",
            statusColor = if (hasVal && rawVal > 82f) theme.primary else CarPlayColors.SatinSilver,
            zones = listOf(GaugeZone(85f, 100f, CarPlayColors.TrdRed)),
            isWarning = false,
            warningText = ""
        )
    }
}
