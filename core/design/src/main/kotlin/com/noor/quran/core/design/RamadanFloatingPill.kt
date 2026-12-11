package com.noor.quran.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Port of iOS NoorDesign/RamadanFloatingPill.swift, itself a port of the web's
 * floating Ramadan reminder (apps/web/src/components/ramadan/ramadan-home-card.tsx).
 * The pill is a fixed brand illustration that looks the same in light and dark
 * mode on every platform, so its palette lives here as private constants
 * rather than in the adaptive NoorColors tokens.
 */
private object PillPalette {
    val ink = Color(0xFF1B1030)
    val mutedInk = Color(0xFF5A4C78)
    val baseFill = Color(0xFFF7F3FF)
    val lavender = Color(0xFFC9B8FF)
    val warmGold = Color(0xFFFFD28A)
    val warmPeach = Color(0xFFFFA977)
    val ringStart = Color(0xFF7C5CFF)
    val ringEnd = Color(0xFFFF8A3D)
}

/**
 * Floating lavender-to-peach Ramadan reminder: progress ring with a crescent,
 * title and subtitle, a dark plum call-to-action pill and a frosted dismiss
 * button. [progress] is clamped to 0..1; the ring always shows at least 8%.
 */
@Composable
fun RamadanFloatingPill(
    title: String,
    subtitle: String,
    ctaTitle: String,
    dismissContentDescription: String,
    onTapCTA: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Double = 0.14,
) {
    val clamped = progress.coerceIn(0.0, 1.0)
    Row(
        modifier = modifier
            .shadow(14.dp, CircleShape, ambientColor = PillPalette.ink.copy(alpha = 0.14f), spotColor = PillPalette.ink.copy(alpha = 0.14f))
            .clip(CircleShape)
            .pillBackground()
            .border(1.2.dp, Color.White.copy(alpha = 0.82f), CircleShape)
            .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ProgressMoon(progress = clamped)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = PillPalette.ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = PillPalette.mutedInk,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .shadow(8.dp, CircleShape, ambientColor = PillPalette.ink.copy(alpha = 0.28f), spotColor = PillPalette.ink.copy(alpha = 0.28f))
                .clip(CircleShape)
                .background(PillPalette.ink)
                .clickable(role = Role.Button, onClick = onTapCTA)
                .heightIn(min = 38.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = ctaTitle, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        DismissButton(contentDescription = dismissContentDescription, onClick = onDismiss)
    }
}

/** Leading white disc with a track, a violet-to-orange progress arc and a crescent. */
@Composable
private fun ProgressMoon(progress: Double, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(46.dp)
            .shadow(6.dp, CircleShape, ambientColor = PillPalette.ink.copy(alpha = 0.14f), spotColor = PillPalette.ink.copy(alpha = 0.14f))
            .background(Color.White.copy(alpha = 0.82f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = 3.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawCircle(
                color = PillPalette.ink.copy(alpha = 0.10f),
                radius = arcSize.width / 2,
                style = Stroke(width = stroke),
            )
            drawArc(
                brush = Brush.linearGradient(listOf(PillPalette.ringStart, PillPalette.ringEnd), Offset.Zero, Offset(size.width, size.height)),
                startAngle = -90f,
                sweepAngle = 360f * maxOf(0.08, progress).toFloat(),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Canvas(modifier = Modifier.size(17.dp)) { drawCrescent(PillPalette.ink) }
    }
}

@Composable
private fun DismissButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.62f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(10.dp)) {
            val w = 2.dp.toPx()
            drawLine(PillPalette.ink, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
            drawLine(PillPalette.ink, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
        }
    }
}

/** Outline crescent like SF Symbols "moon": a disc minus an offset disc, stroked. */
private fun DrawScope.drawCrescent(color: Color) {
    val r = size.minDimension / 2
    val outer = Path().apply { addOval(Rect(Offset(r, r), r)) }
    val cut = Path().apply { addOval(Rect(Offset(r * 1.75f, r * 0.55f), r * 0.85f)) }
    val crescent = Path().apply { op(outer, cut, PathOperation.Difference) }
    drawPath(crescent, color, style = Stroke(width = 1.6.dp.toPx()))
}

/**
 * Four layered radial glows on a pale lavender base plus a faint deterministic
 * grain, like the web pill. Leading/trailing corners follow the layout
 * direction so the wash mirrors in right-to-left languages.
 */
private fun Modifier.pillBackground(): Modifier = drawWithCache {
    val rtl = layoutDirection == LayoutDirection.Rtl
    fun x(fraction: Float) = size.width * if (rtl) 1f - fraction else fraction
    fun glow(color: Color, center: Offset, radiusDp: Float) = Brush.radialGradient(
        colors = listOf(color, color.copy(alpha = 0f)),
        center = center,
        radius = radiusDp.dp.toPx(),
    )
    val glows = listOf(
        glow(PillPalette.lavender, Offset(x(0f), 0f), 175f),
        glow(Color.White, Offset(x(0.52f), size.height * 0.9f), 150f),
        glow(PillPalette.warmGold, Offset(x(1f), 0f), 160f),
        glow(PillPalette.warmPeach, Offset(x(1f), size.height), 140f),
    )
    val (bright, dark) = grainPaths(size, 3.dp.toPx(), 1.5.dp.toPx())
    onDrawBehind {
        drawRect(PillPalette.baseFill)
        glows.forEach { drawRect(it) }
        drawPath(bright, Color.White.copy(alpha = GRAIN_ALPHA))
        drawPath(dark, Color.Black.copy(alpha = GRAIN_ALPHA))
    }
}

private const val GRAIN_ALPHA = 0.035f

/**
 * The same 64-bit LCG as iOS picks white or black for each grain dot, so the
 * texture is identical on every draw. Built once per size (drawWithCache):
 * O(width × height / step²) dots, a few thousand for a phone-wide pill.
 */
private fun grainPaths(size: Size, step: Float, dot: Float): Pair<Path, Path> {
    val bright = Path()
    val dark = Path()
    var seed = 0x5EEDCAFEuL
    var y = 0f
    while (y < size.height) {
        var x = 0f
        while (x < size.width) {
            seed = seed * 6364136223846793005uL + 1442695040888963407uL
            val target = if ((seed shr 63) == 1uL) bright else dark
            target.addRect(Rect(x, y, x + dot, y + dot))
            x += step
        }
        y += step
    }
    return bright to dark
}

@Preview
@Composable
private fun RamadanFloatingPillPreview() {
    NoorTheme {
        Box(modifier = Modifier.background(NoorThemeTokens.colors.groupedBackground).padding(Spacing.lg)) {
            RamadanFloatingPill(
                title = "Ramadan plan",
                subtitle = "Prepare your Quran journey.",
                ctaTitle = "Start",
                dismissContentDescription = "Close",
                onTapCTA = {},
                onDismiss = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
