package com.carplay.obd.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carplay.obd.obd.AppSettings
import com.carplay.obd.obd.TelemetryMetric
import com.carplay.obd.ui.screens.CarPlayActionButton
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard

/**
 * Interactive Apple CarPlay / GT86 Dashboard Customizer Modal:
 * Lets the driver assign any OBD2 sensor to each of the 3 circular gauges and 4 bottom widgets.
 */
@Composable
fun GaugeCustomizerDialog(
    settings: AppSettings,
    initialIsPrimary: Boolean = true,
    initialSlotIndex: Int = 0,
    onSelectPrimaryMetric: (slotIndex: Int, TelemetryMetric) -> Unit,
    onSelectSecondaryMetric: (slotIndex: Int, TelemetryMetric) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    var editingPrimary by remember { mutableStateOf(initialIsPrimary) }
    var selectedSlot by remember { mutableIntStateOf(initialSlotIndex) }
    val theme = settings.cockpitTheme

    val currentAssignedMetric = if (editingPrimary) {
        settings.primaryGauges.getOrElse(selectedSlot) { TelemetryMetric.RPM }
    } else {
        settings.secondaryWidgets.getOrElse(selectedSlot) { TelemetryMetric.BATTERY_VOLTAGE }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CarPlayGlassCard(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .heightIn(max = 500.dp),
            cornerRadius = 22.dp,
            borderColor = CarPlayColors.GlassBorderActive
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PERSONALIZZA PLANCIA GT86",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "Seleziona prima uno slot qui sotto, poi tocca il sensore OBD2 da visualizzare",
                            color = CarPlayColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "DEFAULT GT86",
                            color = CarPlayColors.AppleOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(CarPlayColors.AppleOrange.copy(alpha = 0.16f))
                                .clickable(onClick = onResetDefault)
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                        Text(
                            text = "FATTO",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(theme.primary)
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Row 1: 3 Primary Circular Gauge Slots
                Text(
                    text = "MANOMETRI CIRCOLARI PRINCIPALI (3 SLOT)",
                    color = CarPlayColors.TextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val slotNames = listOf("Manometro SX", "Manometro Centro", "Manometro DX")
                    settings.primaryGauges.forEachIndexed { idx, metric ->
                        val active = editingPrimary && selectedSlot == idx
                        SlotSelectorChip(
                            slotTitle = slotNames[idx],
                            metricName = metric.title,
                            selected = active,
                            accentColor = theme.primary,
                            onClick = {
                                editingPrimary = true
                                selectedSlot = idx
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Row 2: 4 Secondary Bottom Widget Slots
                Text(
                    text = "WIDGET INFERIORI (4 SLOT)",
                    color = CarPlayColors.TextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    settings.secondaryWidgets.forEachIndexed { idx, metric ->
                        val active = !editingPrimary && selectedSlot == idx
                        SlotSelectorChip(
                            slotTitle = "Widget ${idx + 1}",
                            metricName = metric.shortLabel,
                            selected = active,
                            accentColor = theme.primary,
                            onClick = {
                                editingPrimary = false
                                selectedSlot = idx
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Sensor Catalog Grid (4 columns)
                Text(
                    text = "SCEGLI SENSORE PER LO SLOT SELEZIONATO:",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.7.sp
                )
                TelemetryMetric.entries.chunked(4).forEach { rowMetrics ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMetrics.forEach { metric ->
                            val isSelected = currentAssignedMetric == metric
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) theme.primary.copy(alpha = 0.28f)
                                        else Color(0xFF14161F)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) theme.primary else CarPlayColors.GlassBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (editingPrimary) {
                                            onSelectPrimaryMetric(selectedSlot, metric)
                                        } else {
                                            onSelectSecondaryMetric(selectedSlot, metric)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = metric.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${metric.unit} • ${metric.pidLabel}",
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else CarPlayColors.TextMuted,
                                    fontSize = 9.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(4 - rowMetrics.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotSelectorChip(
    slotTitle: String,
    metricName: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accentColor.copy(alpha = 0.24f) else Color(0xFF14161E))
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) accentColor else CarPlayColors.GlassBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = slotTitle.uppercase(),
            color = if (selected) Color.White else CarPlayColors.TextMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
        Text(
            text = metricName,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
