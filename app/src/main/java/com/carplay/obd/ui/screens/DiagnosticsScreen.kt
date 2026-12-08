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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.carplay.obd.obd.DtcCode
import com.carplay.obd.obd.DtcSeverity
import com.carplay.obd.obd.EcuStatusSummary
import com.carplay.obd.obd.LogDirection
import com.carplay.obd.obd.LogEntry
import com.carplay.obd.ui.components.EngineFaultVectorIcon
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard

/**
 * Dedicated ECU Fault Code (DTC) Reader & Clearer for 2013 Toyota GT86 (FA20)
 * supporting MIL lamp check (Mode 0101), Confirmed DTCs (Mode 03), Pending DTCs (Mode 07),
 * and Clear ECU Memory / Turn off CEL (Mode 04), alongside a live ELM327 / ISO-TP console.
 */
@Composable
fun DiagnosticsScreen(
    connectionState: ConnectionState,
    ecuStatus: EcuStatusSummary,
    dtcs: List<DtcCode>,
    isDtcLoading: Boolean,
    dtcFeedback: String?,
    logs: List<LogEntry>,
    settings: AppSettings,
    onReadDtcs: () -> Unit,
    onClearDtcs: () -> Unit,
    onSendAtCommand: (String) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmClearDialog by remember { mutableStateOf(false) }
    var customCmd by remember { mutableStateOf("") }
    val logListState = rememberLazyListState()
    val theme = settings.cockpitTheme

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            logListState.animateScrollToItem(logs.lastIndex)
        }
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            containerColor = Color(0xFF151720),
            titleContentColor = Color.White,
            textContentColor = CarPlayColors.TextSecondary,
            title = { Text("Cancellare gli errori ECU (Mode 04)?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Verranno azzerati tutti i codici guasto (DTC confermati e pendenti) della centralina FA20 e verrà spenta la spia motore (MIL). Consigliato a quadro acceso (ON) e motore spento."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearDialog = false
                    onClearDtcs()
                }) {
                    Text("CANCELLA ERRORI", color = CarPlayColors.TrdRed, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) {
                    Text("ANNULLA", color = CarPlayColors.TextSecondary)
                }
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // --- LEFT COLUMN: GT86 ECU FAULT CODES & CLEAR ---
        CarPlayGlassCard(
            modifier = Modifier
                .weight(1.22f)
                .fillMaxHeight(),
            borderColor = if (ecuStatus.milOn) CarPlayColors.TrdRed.copy(alpha = 0.75f)
            else CarPlayColors.GlassBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header + MIL Lamp Status Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EngineFaultVectorIcon(
                            color = if (ecuStatus.milOn) CarPlayColors.AppleOrange else CarPlayColors.AppleGreen,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "ERRORI CENTRALINA ECU (FA20)",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = when (connectionState) {
                                    is ConnectionState.Connected -> "Connesso: ${connectionState.protocol}"
                                    is ConnectionState.Simulating -> "Modalità Demo GT86 attiva"
                                    else -> "Connetti ELM327 per interrogare la centralina"
                                },
                                color = CarPlayColors.TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (ecuStatus.milOn) CarPlayColors.TrdRed.copy(alpha = 0.25f)
                                else CarPlayColors.AppleGreen.copy(alpha = 0.18f)
                            )
                            .border(
                                1.dp,
                                if (ecuStatus.milOn) CarPlayColors.TrdRed else CarPlayColors.AppleGreen,
                                RoundedCornerShape(50)
                            )
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (ecuStatus.milOn) "SPIA MIL ACCESA (${dtcs.size})" else "SPIA MIL OK",
                            color = if (ecuStatus.milOn) CarPlayColors.TrdRed else CarPlayColors.AppleGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Read & Clear Action Buttons
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CarPlayActionButton(
                        text = if (isDtcLoading) "SCANSIONE IN CORSO…" else "LEGGI ERRORI (03 / 07)",
                        color = theme.primary,
                        onClick = onReadDtcs,
                        modifier = Modifier.weight(1f)
                    )
                    CarPlayActionButton(
                        text = "CANCELLA ERRORI (04)",
                        color = CarPlayColors.AppleOrange,
                        onClick = { confirmClearDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!dtcFeedback.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF171A24))
                            .border(1.dp, CarPlayColors.GlassBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = dtcFeedback,
                            color = CarPlayColors.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // DTC List or Clean Status Card
                if (dtcs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D0F15))
                            .border(1.dp, CarPlayColors.GlassBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "NESSUN CODICE GUASTO RILEVATO",
                                color = CarPlayColors.AppleGreen,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "Tocca \"LEGGI ERRORI (03 / 07)\" per scansionare gli errori confermati e pendenti della tua GT86.",
                                color = CarPlayColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(dtcs) { dtc ->
                            val isConfirmed = dtc.severity == DtcSeverity.CONFIRMED
                            val badgeColor = if (isConfirmed) CarPlayColors.TrdRed else CarPlayColors.AppleOrange
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF191318))
                                    .border(1.dp, badgeColor.copy(alpha = 0.60f), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(badgeColor)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = dtc.code,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (isConfirmed) "ATTIVO" else "PENDENTE",
                                        color = badgeColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = dtc.description,
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- RIGHT COLUMN: LIVE ELM327 / GT86 ISO-TP CONSOLE ---
        CarPlayGlassCard(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TERMINALE ELM327 / ISO-TP",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "PULISCI",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1D202B))
                            .clickable(onClick = onClearLogs)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Quick GT86 diagnostic commands
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ATRV", "0101", "03", settings.activeOilCommand).forEach { quickCmd ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF191C26))
                                .border(1.dp, CarPlayColors.GlassBorder, RoundedCornerShape(9.dp))
                                .clickable { onSendAtCommand(quickCmd) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = quickCmd,
                                color = CarPlayColors.AppleCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                LazyColumn(
                    state = logListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF07080C))
                        .border(1.dp, CarPlayColors.GlassBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(logs) { entry ->
                        val tagColor = when (entry.direction) {
                            LogDirection.TX -> CarPlayColors.AppleCyan
                            LogDirection.RX -> CarPlayColors.AppleGreen
                            LogDirection.INFO -> CarPlayColors.AppleYellow
                            LogDirection.ERROR -> CarPlayColors.TrdRed
                        }
                        Text(
                            text = "[${entry.timestamp}] ${entry.direction.name}: ${entry.message}",
                            color = tagColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customCmd,
                        onValueChange = { customCmd = it.uppercase() },
                        placeholder = { Text("Comando AT / OBD (es. 2101)", fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = theme.primary,
                            unfocusedBorderColor = CarPlayColors.GlassBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    CarPlayActionButton(
                        text = "INVIA",
                        color = theme.primary,
                        onClick = {
                            if (customCmd.isNotBlank()) {
                                onSendAtCommand(customCmd)
                                customCmd = ""
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CarPlayActionButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(color.copy(alpha = 0.24f))
            .border(1.2.dp, color, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
    }
}
