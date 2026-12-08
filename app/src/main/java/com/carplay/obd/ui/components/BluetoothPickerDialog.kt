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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carplay.obd.obd.BluetoothDeviceItem
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.ui.screens.CarPlayActionButton
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard

/**
 * Apple CarPlay style Bluetooth Classic ELM327 Device Picker modal.
 */
@Composable
fun BluetoothPickerDialog(
    devices: List<BluetoothDeviceItem>,
    hasPermissions: Boolean,
    isBluetoothEnabled: Boolean,
    accent: Gt86CockpitTheme,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDevice: (BluetoothDeviceItem) -> Unit,
    onStartDemoMode: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CarPlayGlassCard(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .heightIn(max = 460.dp),
            cornerRadius = 24.dp,
            borderColor = CarPlayColors.GlassBorderActive
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BluetoothVectorIcon(color = accent.primary, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "Connetti Adattatore ELM327",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dispositivi Bluetooth Classic associati su ATOTO A5",
                                color = CarPlayColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Text(
                        text = "CHIUDI",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1A2438))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                if (!hasPermissions) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1D1724))
                            .border(1.dp, CarPlayColors.AppleOrange, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Servono i permessi Bluetooth per accedere agli adattatori associati.",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.size(12.dp))
                            CarPlayActionButton(
                                text = "CONSENTI",
                                color = CarPlayColors.AppleOrange,
                                onClick = onRequestPermissions
                            )
                        }
                    }
                } else if (!isBluetoothEnabled) {
                    Text(
                        text = "Il Bluetooth risulta disattivato. Attivalo dalle impostazioni di sistema Android e premi Aggiorna.",
                        color = CarPlayColors.AppleOrange,
                        fontSize = 13.sp
                    )
                }

                if (devices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0D1322))
                            .border(1.dp, CarPlayColors.GlassBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Nessun dispositivo Bluetooth associato trovato",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Associa prima \"OBDII\" / \"ELM327\" (PIN 1234 o 0000) nelle impostazioni ATOTO",
                                color = CarPlayColors.TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(devices) { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (device.isLikelyObd) accent.primary.copy(alpha = 0.16f)
                                        else Color(0xFF121A2B)
                                    )
                                    .border(
                                        1.dp,
                                        if (device.isLikelyObd) accent.primary.copy(alpha = 0.7f)
                                        else CarPlayColors.GlassBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectDevice(device) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = device.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = device.address,
                                        color = CarPlayColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (device.isLikelyObd) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(CarPlayColors.AppleGreen.copy(alpha = 0.22f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "ELM327 / OBD",
                                                color = CarPlayColors.AppleGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "CONNETTI →",
                                        color = accent.secondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CarPlayActionButton(
                        text = "AGGIORNA LISTA",
                        color = accent.primary,
                        onClick = onRefresh,
                        modifier = Modifier.weight(1f)
                    )
                    CarPlayActionButton(
                        text = "AVVIA MODALITÀ DEMO",
                        color = CarPlayColors.AppleCyan,
                        onClick = {
                            onStartDemoMode()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
