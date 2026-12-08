package com.carplay.obd.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carplay.obd.obd.Gt86CockpitTheme

object CarPlayColors {
    // Matched directly to the 2013 Toyota GT86 OEM dashboard & gauge housing:
    // Neutral matte charcoal-graphite + brushed satin aluminum + crisp white + GT86 crimson red
    val BackgroundTop = Color(0xFF1A1B1F)
    val BackgroundMid = Color(0xFF121317)
    val BackgroundDeep = Color(0xFF0A0B0D)

    val GlassTileTop = Color(0xD924262C)
    val GlassTileBottom = Color(0xEB15161A)
    val GlassPillFill = Color(0xCC1E2026)
    val GlassCircleFill = Color(0xCC282A31)

    // Satin aluminum / brushed silver bezel borders matching the GT86 cluster rings
    val SatinSilver = Color(0xFFD4D8E0)
    val SatinSilverMuted = Color(0xFF8C929D)
    val GlassBorder = Color(0x2EE0E4EC)
    val GlassBorderActive = Color(0x78E4E8F0)

    val TextPrimary = Color(0xFFF5F6F8)
    val TextSecondary = Color(0xFFA2A7B2)
    val TextMuted = Color(0xFF6B707B)

    // Authentic 2013 GT86 Cluster Crimson Red (needles, redline blocks, H/R warning zones)
    val TrdRed = Color(0xFFE52822)
    val TrdSoftRed = Color(0xFFFF4A3D)
    val Gt86WhiteBand = Color(0xFFECEFF4)
    val Gt86Amber = Color(0xFFFF6A2A)

    // Restrained semantic tones (used gently only where needed, never clashing neon)
    val AppleBlue = Color(0xFF8AB4F8)
    val AppleCyan = Color(0xFF9AC5DC)
    val AppleGreen = Color(0xFFC8D2DC) // Neutral silver-white for normal driving states
    val AppleGreenConnected = Color(0xFF34C759) // Only for small Bluetooth/MIL OK status indicators
    val AppleYellow = Color(0xFFFFB340)
    val AppleOrange = Color(0xFFFF6B2C)
    val AppleRed = Color(0xFFE52822)
}

private val CarPlayTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        letterSpacing = (-1.4).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = CarPlayColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun CarPlayObdTheme(
    cockpitTheme: Gt86CockpitTheme = Gt86CockpitTheme.GT86_OEM_CLUSTER,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = cockpitTheme.primary,
        secondary = cockpitTheme.secondary,
        background = CarPlayColors.BackgroundDeep,
        surface = CarPlayColors.GlassTileBottom,
        surfaceVariant = CarPlayColors.GlassCircleFill,
        onBackground = CarPlayColors.TextPrimary,
        onSurface = CarPlayColors.TextPrimary,
        error = CarPlayColors.TrdRed
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = CarPlayTypography,
        content = content
    )
}

/**
 * Draws the exact interlocking wavy-chevron metallic mesh texture visible inside the
 * 2013 Toyota GT86 gauge faces, kept ultra-refined and low-opacity for Liquid Glass elegance.
 */
fun DrawScope.drawGt86WavyMesh(
    alpha: Float = 0.055f,
    cellWidth: Float = 26f,
    cellHeight: Float = 14f,
    strokeWidth: Float = 1.15f
) {
    val meshColor = Color(0xFFD6DAE2).copy(alpha = alpha)
    val path = Path()
    var y = -cellHeight
    var row = 0
    while (y < size.height + cellHeight * 2) {
        val xShift = if (row % 2 == 0) 0f else cellWidth * 0.5f
        path.moveTo(-cellWidth + xShift, y)
        var x = -cellWidth + xShift
        while (x < size.width + cellWidth * 2) {
            val midX = x + cellWidth * 0.5f
            val nextX = x + cellWidth
            path.quadraticTo(
                x + cellWidth * 0.25f, y - cellHeight * 0.42f,
                midX, y
            )
            path.quadraticTo(
                x + cellWidth * 0.75f, y + cellHeight * 0.42f,
                nextX, y
            )
            x = nextX
        }
        y += cellHeight
        row++
    }
    drawPath(path = path, color = meshColor, style = Stroke(width = strokeWidth))
}

/**
 * Unified 2013 GT86 Anthracite + Liquid Glass backdrop:
 * Matte charcoal-graphite depth with whisper-subtle GT86 wavy metallic mesh
 * and a soft satin-silver / crimson ambient highlight.
 */
@Composable
fun Gt86LiquidGlassBackdrop(
    cockpitTheme: Gt86CockpitTheme,
    isAlert: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Matte charcoal-graphite housing gradient matching the GT86 dashboard cowl
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CarPlayColors.BackgroundTop,
                    CarPlayColors.BackgroundMid,
                    CarPlayColors.BackgroundDeep
                )
            )
        )

        // Whisper-subtle GT86 wavy cluster mesh across the background
        drawGt86WavyMesh(alpha = 0.042f, cellWidth = 30f, cellHeight = 15f, strokeWidth = 1.1f)

        // Soft top-center satin/crimson Liquid Glass atmospheric glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    if (isAlert) CarPlayColors.TrdRed.copy(alpha = 0.28f)
                    else Color(0xFFFFFFFF).copy(alpha = 0.055f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.48f, size.height * 0.08f),
                radius = size.maxDimension * 0.55f
            ),
            radius = size.maxDimension * 0.55f,
            center = Offset(size.width * 0.48f, size.height * 0.08f)
        )

        // Subtle GT86 crimson ambient glow from right/bottom (matches night dashboard illumination)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cockpitTheme.primary.copy(alpha = if (isAlert) 0.22f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.84f, size.height * 0.30f),
                radius = size.maxDimension * 0.50f
            ),
            radius = size.maxDimension * 0.50f,
            center = Offset(size.width * 0.84f, size.height * 0.30f)
        )
    }
}

/**
 * Unified GT86 × Apple Liquid Glass card:
 * Frosted dark charcoal glass with subtle brushed-silver rim highlight and optional micro mesh.
 */
@Composable
fun CarPlayGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color = CarPlayColors.GlassBorder,
    borderWidth: Dp = 1.dp,
    radialTint: Color? = null,
    showSubtleMesh: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (radialTint != null) {
        Brush.verticalGradient(
            colors = listOf(
                radialTint.copy(alpha = 0.14f),
                CarPlayColors.GlassTileTop,
                CarPlayColors.GlassTileBottom
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                CarPlayColors.GlassTileTop,
                CarPlayColors.GlassTileBottom
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(borderWidth, borderColor), shape)
    ) {
        if (showSubtleMesh) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGt86WavyMesh(alpha = 0.05f, cellWidth = 22f, cellHeight = 11f, strokeWidth = 1.0f)
            }
        }
        content()
    }
}
