package com.carplay.obd.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GaugeVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val pad = stroke
        drawArc(
            color = color,
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2, size.height - pad * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        drawLine(
            color = color,
            start = Offset(cx, cy),
            end = Offset(cx + size.width * 0.26f, cy - size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = stroke * 0.95f, center = Offset(cx, cy))
    }
}

/**
 * Classic automotive Check Engine / ECU Diagnostics icon for the Errori ECU tab.
 */
@Composable
fun EngineFaultVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.095f
        // Engine block silhouette
        val path = Path().apply {
            moveTo(size.width * 0.24f, size.height * 0.36f)
            lineTo(size.width * 0.66f, size.height * 0.36f)
            lineTo(size.width * 0.72f, size.height * 0.44f)
            lineTo(size.width * 0.84f, size.height * 0.44f)
            lineTo(size.width * 0.84f, size.height * 0.72f)
            lineTo(size.width * 0.72f, size.height * 0.72f)
            lineTo(size.width * 0.66f, size.height * 0.80f)
            lineTo(size.width * 0.30f, size.height * 0.80f)
            lineTo(size.width * 0.24f, size.height * 0.68f)
            lineTo(size.width * 0.16f, size.height * 0.68f)
            lineTo(size.width * 0.16f, size.height * 0.44f)
            lineTo(size.width * 0.24f, size.height * 0.44f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        // Top valve cover cap
        drawLine(
            color = color,
            start = Offset(size.width * 0.34f, size.height * 0.24f),
            end = Offset(size.width * 0.56f, size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.45f, size.height * 0.24f),
            end = Offset(size.width * 0.45f, size.height * 0.36f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        // Exclamation mark inside block
        drawLine(
            color = color,
            start = Offset(size.width * 0.48f, size.height * 0.48f),
            end = Offset(size.width * 0.48f, size.height * 0.60f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = color,
            radius = stroke * 0.55f,
            center = Offset(size.width * 0.48f, size.height * 0.69f)
        )
    }
}

@Composable
fun SettingsVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.38f
        val innerR = size.minDimension * 0.16f

        drawCircle(
            color = color,
            radius = outerR * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke)
        )
        drawCircle(
            color = color,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke * 0.85f)
        )
        for (i in 0 until 8) {
            val angle = (i * 45.0) * PI / 180.0
            val start = Offset(
                cx + (outerR * 0.72f * cos(angle)).toFloat(),
                cy + (outerR * 0.72f * sin(angle)).toFloat()
            )
            val end = Offset(
                cx + (outerR * 1.05f * cos(angle)).toFloat(),
                cy + (outerR * 1.05f * sin(angle)).toFloat()
            )
            drawLine(color = color, start = start, end = end, strokeWidth = stroke * 1.05f, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun BluetoothVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val cx = size.width * 0.50f
        val path = Path().apply {
            moveTo(size.width * 0.28f, size.height * 0.32f)
            lineTo(size.width * 0.72f, size.height * 0.68f)
            lineTo(cx, size.height * 0.88f)
            lineTo(cx, size.height * 0.12f)
            lineTo(size.width * 0.72f, size.height * 0.32f)
            lineTo(size.width * 0.28f, size.height * 0.68f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CarPlayHomeGridIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // Authentic Apple CarPlay 3x3 grid icon
        val gap = size.minDimension * 0.10f
        val cell = (size.minDimension - gap * 4f) / 3f
        val radius = CornerRadius(cell * 0.24f)
        for (r in 0..2) {
            for (c in 0..2) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(gap + c * (cell + gap), gap + r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
fun CarPlaySignalBarsIcon(activeColor: Color, isConnected: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val bars = 4
        val gap = size.width * 0.11f
        val barW = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val hFrac = 0.30f + i * 0.23f
            val barH = size.height * hFrac
            val x = i * (barW + gap)
            val y = size.height - barH
            drawRoundRect(
                color = if (isConnected) activeColor else Color.White.copy(alpha = 0.28f),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW * 0.45f)
            )
        }
    }
}

@Composable
fun AppleMiniBatteryIcon(voltage: Float, modifier: Modifier = Modifier) {
    val fillFrac = if (voltage.isNaN()) 0.5f else ((voltage - 11.2f) / 3.2f).coerceIn(0.12f, 1f)
    val fillColor = when {
        voltage.isNaN() -> Color.White.copy(alpha = 0.4f)
        voltage < 11.8f -> Color(0xFFE52822)
        else -> Color(0xFFE8ECF2)
    }
    Canvas(modifier = modifier) {
        val bodyW = size.width * 0.86f
        val bodyH = size.height * 0.78f
        val topY = (size.height - bodyH) / 2f
        val stroke = 2.2f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(0f, topY),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(bodyH * 0.28f),
            style = Stroke(width = stroke)
        )
        // Battery terminal nub
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            topLeft = Offset(bodyW + 2f, size.height * 0.34f),
            size = Size(size.width * 0.10f, size.height * 0.32f),
            cornerRadius = CornerRadius(2f)
        )
        // Charge fill
        val pad = stroke + 2f
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(pad, topY + pad),
            size = Size((bodyW - pad * 2) * fillFrac, bodyH - pad * 2),
            cornerRadius = CornerRadius(bodyH * 0.16f)
        )
    }
}

@Composable
fun EcoLeafVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val leaf = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.76f)
            quadraticTo(size.width * 0.18f, size.height * 0.22f, size.width * 0.82f, size.height * 0.18f)
            quadraticTo(size.width * 0.80f, size.height * 0.78f, size.width * 0.22f, size.height * 0.76f)
            close()
        }
        drawPath(leaf, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round))
        // Stem & center vein
        drawLine(
            color = color,
            start = Offset(size.width * 0.16f, size.height * 0.86f),
            end = Offset(size.width * 0.62f, size.height * 0.38f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Instant zero-text visual road slope icon: tilts uphill, flat, or downhill with a sleek car silhouette dot.
 */
@Composable
fun RoadSlopeVectorIcon(
    slopeAngleDeg: Float, // -18f = uphill, 0f = flat, +18f = downhill
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.095f
        val rad = slopeAngleDeg * PI / 180.0
        val cx = size.width * 0.5f
        val cy = size.height * 0.62f
        val halfLen = size.width * 0.38f
        val dx = (halfLen * cos(rad)).toFloat()
        val dy = (halfLen * sin(rad)).toFloat()

        // Tilted road line
        drawLine(
            color = color,
            start = Offset(cx - dx, cy - dy),
            end = Offset(cx + dx, cy + dy),
            strokeWidth = stroke * 1.25f,
            cap = StrokeCap.Round
        )

        // Sleek stylized GT86 coupe profile floating right above the road line
        val nx = (sin(rad)).toFloat() * size.height * 0.20f
        val ny = (-cos(rad)).toFloat() * size.height * 0.20f
        val carCenter = Offset(cx + nx, cy + ny)
        val cHalf = size.width * 0.20f
        val cdx = (cHalf * cos(rad)).toFloat()
        val cdy = (cHalf * sin(rad)).toFloat()
        val roofX = (sin(rad)).toFloat() * size.height * 0.12f
        val roofY = (-cos(rad)).toFloat() * size.height * 0.12f

        val coupe = Path().apply {
            moveTo(carCenter.x - cdx, carCenter.y - cdy)
            lineTo(carCenter.x - cdx * 0.45f + roofX, carCenter.y - cdy * 0.45f + roofY)
            lineTo(carCenter.x + cdx * 0.35f + roofX, carCenter.y + cdy * 0.35f + roofY)
            lineTo(carCenter.x + cdx, carCenter.y + cdy)
            close()
        }
        drawPath(coupe, color = color.copy(alpha = 0.28f))
        drawPath(coupe, color = color, style = Stroke(width = stroke * 0.9f, join = StrokeJoin.Round))
    }
}

/**
 * Clean automotive Heartbeat / Engine Health Pulse icon for the Salute FA20 tile.
 */
@Composable
fun HealthPulseVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val pulse = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.56f)
            lineTo(size.width * 0.28f, size.height * 0.56f)
            lineTo(size.width * 0.40f, size.height * 0.22f)
            lineTo(size.width * 0.54f, size.height * 0.82f)
            lineTo(size.width * 0.68f, size.height * 0.42f)
            lineTo(size.width * 0.78f, size.height * 0.56f)
            lineTo(size.width * 0.92f, size.height * 0.56f)
        }
        drawPath(
            path = pulse,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CoolantVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val cx = size.width * 0.5f
        drawLine(
            color = color,
            start = Offset(cx, size.height * 0.16f),
            end = Offset(cx, size.height * 0.64f),
            strokeWidth = stroke * 1.15f,
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = size.minDimension * 0.12f, center = Offset(cx, size.height * 0.68f))
        drawLine(color, Offset(cx + size.width * 0.14f, size.height * 0.28f), Offset(cx + size.width * 0.28f, size.height * 0.28f), stroke * 0.85f, StrokeCap.Round)
        drawLine(color, Offset(cx + size.width * 0.14f, size.height * 0.44f), Offset(cx + size.width * 0.28f, size.height * 0.44f), stroke * 0.85f, StrokeCap.Round)
        val wave = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.86f)
            quadraticTo(size.width * 0.33f, size.height * 0.78f, size.width * 0.5f, size.height * 0.86f)
            quadraticTo(size.width * 0.67f, size.height * 0.94f, size.width * 0.84f, size.height * 0.86f)
        }
        drawPath(wave, color = color, style = Stroke(width = stroke * 0.9f, cap = StrokeCap.Round))
    }
}

@Composable
fun OilCanVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val can = Path().apply {
            moveTo(size.width * 0.14f, size.height * 0.44f)
            lineTo(size.width * 0.28f, size.height * 0.44f)
            lineTo(size.width * 0.34f, size.height * 0.68f)
            lineTo(size.width * 0.66f, size.height * 0.68f)
            lineTo(size.width * 0.82f, size.height * 0.42f)
            lineTo(size.width * 0.60f, size.height * 0.48f)
            lineTo(size.width * 0.32f, size.height * 0.48f)
        }
        drawPath(can, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color = color, radius = size.minDimension * 0.075f, center = Offset(size.width * 0.85f, size.height * 0.68f))
    }
}

@Composable
fun BatteryVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.14f, size.height * 0.30f),
            size = Size(size.width * 0.72f, size.height * 0.50f),
            cornerRadius = CornerRadius(size.minDimension * 0.12f),
            style = Stroke(width = stroke)
        )
        drawLine(color, Offset(size.width * 0.28f, size.height * 0.22f), Offset(size.width * 0.38f, size.height * 0.22f), stroke * 1.1f, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.62f, size.height * 0.22f), Offset(size.width * 0.72f, size.height * 0.22f), stroke * 1.1f, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.64f, size.height * 0.55f), Offset(size.width * 0.76f, size.height * 0.55f), stroke * 0.85f, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.70f, size.height * 0.49f), Offset(size.width * 0.70f, size.height * 0.61f), stroke * 0.85f, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.26f, size.height * 0.55f), Offset(size.width * 0.38f, size.height * 0.55f), stroke * 0.85f, StrokeCap.Round)
    }
}

@Composable
fun SparkPlugVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val path = Path().apply {
            moveTo(size.width * 0.58f, size.height * 0.12f)
            lineTo(size.width * 0.24f, size.height * 0.55f)
            lineTo(size.width * 0.50f, size.height * 0.55f)
            lineTo(size.width * 0.40f, size.height * 0.88f)
            lineTo(size.width * 0.78f, size.height * 0.44f)
            lineTo(size.width * 0.52f, size.height * 0.44f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = stroke, join = StrokeJoin.Round))
    }
}

@Composable
fun SlidersVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.10f
        val rows = listOf(0.26f to 0.35f, 0.50f to 0.68f, 0.74f to 0.44f)
        rows.forEach { (yFrac, knobX) ->
            val y = size.height * yFrac
            drawLine(color, Offset(size.width * 0.14f, y), Offset(size.width * 0.86f, y), stroke, StrokeCap.Round)
            drawCircle(color, radius = stroke * 1.45f, center = Offset(size.width * knobX, y))
        }
    }
}
