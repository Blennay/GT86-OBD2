package com.carplay.obd.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.AppSettings
import com.carplay.obd.obd.ConnectionState
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.obd.IsoTpFormula
import com.carplay.obd.obd.IsoTpOilProfile
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard
import java.util.Locale

/**
 * Landscape Settings Screen tailored for 2013 Toyota GT86 (ZN6 German Full + TRD Kit):
 * Gauge Layout Customizer, Bluetooth ELM327, GT86/TRD Cockpit Theme & Alerts, and FA20 ISO-TP Oil Temp.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    connectionState: ConnectionState,
    lastDeviceName: String,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenGaugeCustomizer: () -> Unit,
    onOpenBluetoothPicker: () -> Unit,
    onReconnectLast: () -> Unit,
    onStartDemo: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = settings.cockpitTheme

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- LEFT COLUMN: CUSTOMIZE GAUGES + BLUETOOTH + GT86 THEMES ---
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Gauge Customization Card
            CarPlayGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = theme.primary.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PERSONALIZZA STRUMENTI PLANCIA",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Manometri: ${settings.primaryGauges.joinToString(" • ") { it.shortLabel }}\nWidget: ${settings.secondaryWidgets.joinToString(" • ") { it.shortLabel }}",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                    CarPlayActionButton(
                        text = "CONFIGURA MANOMETRI E WIDGET",
                        color = theme.primary,
                        onClick = onOpenGaugeCustomizer,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // GT86 / TRD Cockpit Theme Card
            CarPlayGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "ALLESTIMENTO CRUSCOTTO GT86",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Gt86CockpitTheme.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { option ->
                                val selected = option == settings.cockpitTheme
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) option.primary.copy(alpha = 0.24f) else Color(0xFF14161F))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) option.primary else CarPlayColors.GlassBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onUpdateSettings { it.copy(cockpitTheme = option) } }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(if (option.isWhiteCenterDial) Color.White else option.primary)
                                                .border(1.dp, option.primary, CircleShape)
                                        )
                                        Text(
                                            text = option.label,
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = option.subtitle,
                                        color = CarPlayColors.TextSecondary,
                                        fontSize = 9.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bluetooth ELM327 Card
            CarPlayGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "ADATTATORE ELM327 (ATOTO A5 BLUETOOTH)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lastDeviceName.isNotBlank()) "Ultimo adattatore: $lastDeviceName"
                        else "Associa il tuo ELM327 nelle impostazioni Bluetooth di ATOTO A5.",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CarPlayActionButton(
                            text = "SCEGLI ELM327",
                            color = theme.primary,
                            onClick = onOpenBluetoothPicker,
                            modifier = Modifier.weight(1f)
                        )
                        CarPlayActionButton(
                            text = "RICONNETTI",
                            color = CarPlayColors.AppleGreen,
                            onClick = onReconnectLast,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CarPlayActionButton(
                            text = "SIMULAZIONE FA20",
                            color = CarPlayColors.AppleCyan,
                            onClick = onStartDemo,
                            modifier = Modifier.weight(1f)
                        )
                        CarPlayActionButton(
                            text = "DISCONNETTI",
                            color = CarPlayColors.TrdRed,
                            onClick = onDisconnect,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Riconnessione automatica Bluetooth",
                            color = CarPlayColors.TextPrimary,
                            fontSize = 12.sp
                        )
                        Switch(
                            checked = settings.autoReconnect,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoReconnect = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CarPlayColors.AppleGreen
                            )
                        )
                    }
                }
            }
        }

        // --- RIGHT COLUMN: GT86 FA20 THRESHOLDS & ISO-TP OIL TEMP PROFILE ---
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Thresholds Card
            CarPlayGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SOGLIE ALLERTA FA20 (GT86 2013)",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    StepperRow(
                        label = "Shift-Light / Zona Rossa RPM",
                        valueText = "${settings.redlineRpm} RPM",
                        onMinus = { onUpdateSettings { s -> s.copy(redlineRpm = (s.redlineRpm - 200).coerceAtLeast(5000)) } },
                        onPlus = { onUpdateSettings { s -> s.copy(redlineRpm = (s.redlineRpm + 200).coerceAtMost(8400)) } }
                    )
                    StepperRow(
                        label = "Allerta Temp. Acqua (ECT)",
                        valueText = "${settings.coolantWarnC.toInt()} °C",
                        onMinus = { onUpdateSettings { it.copy(coolantWarnC = (it.coolantWarnC - 2f).coerceAtLeast(92f)) } },
                        onPlus = { onUpdateSettings { it.copy(coolantWarnC = (it.coolantWarnC + 2f).coerceAtMost(118f)) } }
                    )
                    StepperRow(
                        label = "Allerta Temp. Olio (FA20)",
                        valueText = "${settings.oilWarnC.toInt()} °C",
                        onMinus = { onUpdateSettings { it.copy(oilWarnC = (it.oilWarnC - 5f).coerceAtLeast(105f)) } },
                        onPlus = { onUpdateSettings { it.copy(oilWarnC = (it.oilWarnC + 5f).coerceAtMost(145f)) } }
                    )
                    StepperRow(
                        label = "Allerta Batteria Bassa",
                        valueText = String.format(Locale.US, "%.1f V", settings.lowBatteryV),
                        onMinus = { onUpdateSettings { it.copy(lowBatteryV = (it.lowBatteryV - 0.2f).coerceAtLeast(10.8f)) } },
                        onPlus = { onUpdateSettings { it.copy(lowBatteryV = (it.lowBatteryV + 0.2f).coerceAtMost(12.6f)) } }
                    )
                }
            }

            // ISO-TP Oil Temp Profile Card
            CarPlayGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        text = "PROFILO ISO-TP TEMPERATURA OLIO",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Calibrato di fabbrica per Toyota GT86 2013 FA20 (TX 7E0 / RX 7E8 • Mode 2101 byte 28 = AC - 40).",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp
                    )

                    IsoTpOilProfile.entries.forEach { profile ->
                        val selected = settings.isoTpProfile == profile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) theme.primary.copy(alpha = 0.22f) else Color(0xFF14161F))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) theme.primary else CarPlayColors.GlassBorder,
                                    shape = RoundedCornerShape(13.dp)
                                )
                                .clickable { onUpdateSettings { it.copy(isoTpProfile = profile) } }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.displayName,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (profile != IsoTpOilProfile.CUSTOM) {
                                    Text(
                                        text = "TX ${profile.txHeader} / RX ${profile.rxFilter} • CMD ${profile.commandHex} [offset ${profile.byteOffset}]",
                                        color = CarPlayColors.TextSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(theme.primary)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("ATTIVO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    if (settings.isoTpProfile == IsoTpOilProfile.CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompactHexField(
                                label = "TX",
                                value = settings.customTxHeader,
                                onValueChange = { v -> onUpdateSettings { it.copy(customTxHeader = v.uppercase()) } },
                                modifier = Modifier.weight(1f)
                            )
                            CompactHexField(
                                label = "RX",
                                value = settings.customRxFilter,
                                onValueChange = { v -> onUpdateSettings { it.copy(customRxFilter = v.uppercase()) } },
                                modifier = Modifier.weight(1f)
                            )
                            CompactHexField(
                                label = "PID",
                                value = settings.customOilCommand,
                                onValueChange = { v -> onUpdateSettings { it.copy(customOilCommand = v.uppercase()) } },
                                modifier = Modifier.weight(1.2f)
                            )
                            CompactHexField(
                                label = "OFFSET",
                                value = settings.customOilByteOffset.toString(),
                                onValueChange = { v ->
                                    val parsed = v.filter { it.isDigit() }.toIntOrNull() ?: 0
                                    onUpdateSettings { it.copy(customOilByteOffset = parsed.coerceIn(0, 64)) }
                                },
                                modifier = Modifier.weight(0.9f)
                            )
                        }
                        IsoTpFormula.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { formula ->
                                    val isSel = settings.customOilFormula == formula
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) CarPlayColors.AppleOrange.copy(alpha = 0.25f) else Color(0xFF14161F))
                                            .border(
                                                1.dp,
                                                if (isSel) CarPlayColors.AppleOrange else CarPlayColors.GlassBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { onUpdateSettings { it.copy(customOilFormula = formula) } }
                                            .padding(horizontal = 9.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = formula.label,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = CarPlayColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepperCircleButton("−", onMinus)
            Text(
                text = valueText,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
            StepperCircleButton("+", onPlus)
        }
    }
}

@Composable
private fun StepperCircleButton(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0xFF1E212B))
            .border(1.dp, CarPlayColors.GlassBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = symbol, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompactHexField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 9.5.sp) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = CarPlayColors.TrdRed,
            unfocusedBorderColor = CarPlayColors.GlassBorder,
            focusedLabelColor = CarPlayColors.TrdRed,
            unfocusedLabelColor = CarPlayColors.TextSecondary
        ),
        modifier = modifier
    )
}
