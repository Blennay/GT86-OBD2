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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.carplay.obd.obd.ConnectionState
import com.carplay.obd.obd.Gt86CockpitTheme
import com.carplay.obd.ui.theme.CarPlayColors
import com.carplay.obd.ui.theme.CarPlayGlassCard

/**
 * Apple CarPlay Liquid Glass Quick Menu opened by the 9-square grid icon in the left dock.
 * Hosts the 4 frosted circular CarPlay quick-action controls:
 * Gauges (Customizer), BT OBD (Adapter Picker), GT86 (Theme Switcher), and Picchi (Reset Peaks).
 */
@Composable
fun CarPlayQuickMenuDialog(
    connectionState: ConnectionState,
    cockpitTheme: Gt86CockpitTheme,
    onOpenCustomizer: () -> Unit,
    onOpenBluetoothPicker: () -> Unit,
    onCycleTheme: () -> Unit,
    onResetPeaks: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CarPlayGlassCard(
            modifier = Modifier.fillMaxWidth(0.58f),
            cornerRadius = 26.dp,
            borderColor = CarPlayColors.GlassBorderActive,
            borderWidth = 1.2.dp,
            showSubtleMesh = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Menu Rapido Blennay",
                            color = CarPlayColors.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tema attivo: ${cockpitTheme.label}",
                            color = CarPlayColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "CHIUDI",
                        color = CarPlayColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x28FFFFFF))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    )
                }

                // 4 Iconic Apple CarPlay Circular Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    QuickMenuCircularItem(
                        title = "Gauges",
                        subtitle = "Personalizza",
                        highlighted = false,
                        highlightColor = cockpitTheme.primary,
                        onClick = {
                            onDismiss()
                            onOpenCustomizer()
                        }
                    ) { color ->
                        SlidersVectorIcon(color = color, modifier = Modifier.size(26.dp))
                    }

                    QuickMenuCircularItem(
                        title = "BT OBD",
                        subtitle = if (connectionState is ConnectionState.Connected) "Connesso" else "ELM327",
                        highlighted = connectionState is ConnectionState.Connected,
                        highlightColor = CarPlayColors.AppleGreenConnected,
                        onClick = {
                            onDismiss()
                            onOpenBluetoothPicker()
                        }
                    ) { color ->
                        BluetoothVectorIcon(color = color, modifier = Modifier.size(26.dp))
                    }

                    QuickMenuCircularItem(
                        title = "GT86",
                        subtitle = cockpitTheme.label,
                        highlighted = true,
                        highlightColor = cockpitTheme.primary,
                        onClick = onCycleTheme
                    ) { color ->
                        GaugeVectorIcon(color = color, modifier = Modifier.size(26.dp))
                    }

                    QuickMenuCircularItem(
                        title = "Picchi",
                        subtitle = "Azzera max",
                        highlighted = false,
                        highlightColor = CarPlayColors.TrdRed,
                        onClick = {
                            onResetPeaks()
                            onDismiss()
                        }
                    ) { color ->
                        Text(
                            text = "0",
                            color = color,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun QuickMenuCircularItem(
    title: String,
    subtitle: String,
    highlighted: Boolean,
    highlightColor: Color,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    if (highlighted) highlightColor.copy(alpha = 0.88f)
                    else CarPlayColors.GlassCircleFill
                )
                .border(
                    width = 1.2.dp,
                    color = if (highlighted) Color.White.copy(alpha = 0.42f) else CarPlayColors.GlassBorder,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            icon(Color.White)
        }
        Text(
            text = title,
            color = CarPlayColors.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = subtitle,
            color = CarPlayColors.TextSecondary,
            fontSize = 11.sp
        )
    }
}
