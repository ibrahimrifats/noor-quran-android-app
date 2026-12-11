package com.noor.quran.core.design

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/*
 * The water's own sky-blue colours: they exist only here, like the web's
 * `water-fill` rule in globals.css and iOS `WaterFill.swift`.
 */
private val LightWaterFrom = Color(0x667DD3FC) // rgb(125,211,252) at 40 %
private val LightWaterTo = Color(0x9938BDF8) // rgb(56,189,248) at 60 %
private val DarkWaterFrom = Color(0x590284C7) // rgb(2,132,199) at 35 %
private val DarkWaterTo = Color(0x8C0EA5E9) // rgb(14,165,233) at 55 %

private const val SHINE_WIDTH_DP = 240f
private const val FLOW_PERIOD_MS = 2400
private const val SWAY_PERIOD_MS = 1800
private const val MINIMUM_FRACTION = 0.1f
private const val EDGE_WIDTH_DP = 20f

/**
 * Blue water that fills a bar from its start edge while the AI model
 * downloads (port of iOS `WaterFill`):
 *
 * - a translucent sky-blue gradient, so text on top stays readable
 * - a light shine band, 240 dp wide, flowing across every 2.4 s
 * - a swaying front edge, 20 dp wide, every 1.8 s
 * - the width eases over 600 ms, and is at least 10 % so the start shows
 *
 * Right-to-left layouts fill from the right. With animations turned off in
 * the system settings the water still fills, but nothing flows or sways.
 *
 * @param fraction 0..1.
 */
@Composable
public fun WaterFill(fraction: Float, modifier: Modifier = Modifier) {
    val isDark = NoorThemeTokens.colors == DarkNoorColors
    val from = if (isDark) DarkWaterFrom else LightWaterFrom
    val to = if (isDark) DarkWaterTo else LightWaterTo
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val shineWidth = with(density) { SHINE_WIDTH_DP.dp.toPx() }
    val edgeWidth = with(density) { EDGE_WIDTH_DP.dp.toPx() }

    val shown by animateFloatAsState(
        targetValue = fraction.coerceIn(MINIMUM_FRACTION, 1f),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "waterFraction",
    )
    val transition = rememberInfiniteTransition(label = "water")
    val flow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(FLOW_PERIOD_MS, easing = LinearEasing)),
        label = "flow",
    )
    val swayPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SWAY_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "sway",
    )

    Canvas(modifier) {
        val width = size.width * shown
        val start = if (isRtl) size.width - width else 0f
        val waterBrush = Brush.horizontalGradient(
            colors = if (isRtl) listOf(to, from) else listOf(from, to),
            startX = start,
            endX = start + width,
        )
        drawRect(waterBrush, topLeft = Offset(start, 0f), size = Size(width, size.height))

        // The shine band, repeated across the water and clipped to it.
        val phase = if (reduceMotion) 0f else flow
        val shift = phase * shineWidth * (if (isRtl) -1f else 1f)
        clipRect(left = start, right = start + width) {
            var x = shift - shineWidth
            while (x < size.width + shineWidth) {
                drawRect(
                    brush = Brush.linearGradient(
                        0.3f to Color.Transparent,
                        0.45f to Color.White.copy(alpha = 0.45f),
                        0.6f to Color.Transparent,
                        start = Offset(x, -size.height * 0.09f),
                        end = Offset(x + shineWidth, size.height * 1.09f),
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(shineWidth, size.height),
                )
                x += shineWidth
            }
        }

        // The swaying front edge: half of it rides past the water's front.
        val wave = if (reduceMotion) 0f else ((sin(swayPhase * 2 * PI) + 1) / 2).toFloat()
        val edgeW = edgeWidth * (1f + 0.25f * wave)
        val edgeH = size.height * 1.4f
        val front = if (isRtl) start else start + width
        val center = Offset(front, size.height / 2)
        rotate(degrees = 6f * (wave - 0.5f) * (if (isRtl) -1f else 1f), pivot = center) {
            drawOval(
                color = to,
                topLeft = Offset(center.x - edgeW / 2, center.y - edgeH / 2),
                size = Size(edgeW, edgeH),
            )
        }
    }
}

/** True when the reader turned system animations off (Android's "Remove animations"). */
@Composable
private fun rememberReduceMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

@Preview(widthDp = 320, heightDp = 66)
@Composable
private fun WaterFillPreview() {
    NoorTheme { WaterFill(fraction = 0.42f) }
}
