package com.carplay.obd.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.ConnectionState
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.viewmodel.CarPlayTab
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimalist authentic Apple CarPlay Left Dock:
 * Clock + OBD Signal + Apple Battery indicator, single centered GT86 TRD app tile,
 * and classic 3x3 CarPlay Home Grid button at the bottom.
 */
@Composable
fun CarPlayDock(
    selectedTab: CarPlayTab,
    connectionState: ConnectionState,
    batteryVoltage: Float,
    cockpitTheme: Gt86CockpitTheme,
    onTapGt86Home: () -> Unit,
    onTapEcoCoach: () -> Unit,
    onTapHealth: () -> Unit,
    onOpenBluetoothPicker: () -> Unit,
    onOpenQuickMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    var clockText by remember { mutableStateOf(formatNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = formatNow()
            delay(5000)
        }
    }

    val isLiveOrSim = connectionState is ConnectionState.Connected || connectionState is ConnectionState.Simulating
    val signalColor = when (connectionState) {
        is ConnectionState.Connected -> Color.White
        is ConnectionState.Simulating -> Color.White.copy(alpha = 0.88f)
        is ConnectionState.Connecting, is ConnectionState.Initializing -> CarPlayColors.AppleOrange
        is ConnectionState.Error -> CarPlayColors.TrdRed
        ConnectionState.Disconnected -> Color.White.copy(alpha = 0.30f)
    }

    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(74.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD9111319),
                            Color(0xE80A0B10)
                        )
                    )
                )
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top CarPlay status cluster (Clock + Signal + Battery)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenBluetoothPicker)
                    .padding(vertical = 1.dp)
            ) {
                Text(
                    text = clockText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CarPlaySignalBarsIcon(
                        activeColor = signalColor,
                        isConnected = isLiveOrSim,
                        modifier = Modifier.size(width = 15.dp, height = 10.dp)
                    )
                    BluetoothVectorIcon(
                        color = if (connectionState is ConnectionState.Connected) CarPlayColors.AppleGreenConnected else signalColor,
                        modifier = Modifier.size(11.dp)
                    )
                }

                AppleMiniBatteryIcon(
                    voltage = batteryVoltage,
                    modifier = Modifier.size(width = 22.dp, height = 12.dp)
                )

                if (!batteryVoltage.isNaN()) {
                    Text(
                        text = String.format(Locale.US, "%.1fV", batteryVoltage),
                        color = CarPlayColors.TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Middle: GT86 -> ECO -> Salute tiles cleanly stacked above the 9-square menu
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                val isEcoActive = selectedTab == CarPlayTab.ECO
                val isHealthActive = selectedTab == CarPlayTab.HEALTH
                val isMainActive = !isEcoActive && !isHealthActive

                // 1. GT 86 Tile (opens Plancia)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isMainActive) listOf(Color(0xFF282B36), Color(0xFF15171E))
                                else listOf(Color(0xFF1C1E26), Color(0xFF111217))
                            )
                        )
                        .border(
                            width = if (isMainActive) 1.4.dp else 1.dp,
                            color = if (isMainActive) cockpitTheme.primary.copy(alpha = 0.78f)
                            else Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onTapGt86Home),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "GT",
                            color = CarPlayColors.TrdRed,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "86",
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.4.sp
                        )
                    }
                }

                // 2. ECO Coach Tile
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isEcoActive) listOf(Color(0xFF1C3B28), Color(0xFF102418))
                                else listOf(Color(0xFF1E2028), Color(0xFF121319))
                            )
                        )
                        .border(
                            width = if (isEcoActive) 1.5.dp else 1.dp,
                            color = if (isEcoActive) Color(0xFF34C759)
                            else Color(0x5534C759),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onTapEcoCoach),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        EcoLeafVectorIcon(
                            color = Color(0xFF34C759),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ECO",
                            color = if (isEcoActive) Color.White else Color(0xFF9DE3B0),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp
                        )
                    }
                }

                // 3. Salute & Warm-Up FA20 Tile (right between ECO and 9 cubes)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = if (isHealthActive) listOf(Color(0xFF3A1A1E), Color(0xFF211013))
                                else listOf(Color(0xFF1E2028), Color(0xFF121319))
                            )
                        )
                        .border(
                            width = if (isHealthActive) 1.5.dp else 1.dp,
                            color = if (isHealthActive) CarPlayColors.TrdRed
                            else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(onClick = onTapHealth),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        HealthPulseVectorIcon(
                            color = if (isHealthActive) CarPlayColors.TrdSoftRed else CarPlayColors.SatinSilver,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "FA20",
                            color = if (isHealthActive) Color.White else CarPlayColors.TextSecondary,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }

            // Bottom: Classic 3x3 Apple CarPlay 9-square Quick Menu button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0x22FFFFFF))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(11.dp))
                    .clickable(onClick = onOpenQuickMenu),
                contentAlignment = Alignment.Center
            ) {
                CarPlayHomeGridIcon(
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Whisper-thin vertical hairline divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.10f))
        )
    }
}

/**
 * Authentic iOS 26 / Liquid Glass Apple CarPlay floating top-center segmented navigation pill
 * (matching the clean `Drive | Jeep | Controls` pill in the user's reference).
 */
@Composable
fun CarPlayTopPillNavBar(
    selectedTab: CarPlayTab,
    dtcCount: Int,
    connectionState: ConnectionState,
    pollingHz: Float,
    cockpitTheme: Gt86CockpitTheme,
    onSelectTab: (CarPlayTab) -> Unit,
    onOpenBluetoothPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (statusLabel, statusDot) = when (connectionState) {
        is ConnectionState.Connected -> {
            val hz = if (pollingHz > 0.5f) String.format(Locale.US, " %.0fHz", pollingHz) else ""
            "${connectionState.deviceName}$hz" to CarPlayColors.AppleGreenConnected
        }
        is ConnectionState.Simulating -> "FA20 Demo" to CarPlayColors.SatinSilver
        is ConnectionState.Connecting, is ConnectionState.Initializing -> "Connessione…" to CarPlayColors.Gt86Amber
        is ConnectionState.Error -> "Errore BT" to CarPlayColors.TrdRed
        ConnectionState.Disconnected -> "Disconnesso" to CarPlayColors.TextMuted
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Left clean signature brand: "Blennay"
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Blennay",
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            )
        }

        // Center Floating Liquid Glass Segmented Pill (Plancia | Errori ECU | Setup)
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(50))
                .background(CarPlayColors.GlassPillFill)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(CarPlayTab.GAUGES, CarPlayTab.DIAGNOSTICS, CarPlayTab.SETTINGS).forEach { tab ->
                val isSelected = selectedTab == tab
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSelected) cockpitTheme.primary.copy(alpha = 0.34f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) cockpitTheme.primary.copy(alpha = 0.72f) else Color.Transparent,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 20.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) Color.White else CarPlayColors.TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    if (tab == CarPlayTab.DIAGNOSTICS && dtcCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(CarPlayColors.TrdRed)
                        )
                    }
                }
            }
        }

        // Right subtle Liquid Glass Bluetooth Status Pill
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(50))
                .background(CarPlayColors.GlassPillFill)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                .clickable(onClick = onOpenBluetoothPicker)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusDot)
            )
            Text(
                text = statusLabel,
                color = CarPlayColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

private fun formatNow(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
