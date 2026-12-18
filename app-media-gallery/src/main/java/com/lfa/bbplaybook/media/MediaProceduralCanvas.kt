package com.lfa.bbplaybook.media

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lfa.bbplaybook.designsystem.PlayBookColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ProceduralArtworkCanvas(
    artKind: ProceduralArtKind,
    modifier: Modifier = Modifier,
    animationPhase: Float = 0f,
    withGlassSheen: Boolean = false
) {
    Canvas(modifier = modifier) {
        when (artKind) {
            ProceduralArtKind.OBSIDIAN_ARC -> drawObsidianArc(animationPhase)
            ProceduralArtKind.TORONTO_SKYLINE -> drawTorontoSkyline(animationPhase)
            ProceduralArtKind.ALPINE_DUSK -> drawAlpineDusk(animationPhase)
            ProceduralArtKind.STUDIO_CHROME_SPHERE -> drawChromeSphere(animationPhase)
            ProceduralArtKind.GLASS_ATRIUM -> drawGlassAtrium(animationPhase)
            ProceduralArtKind.COASTAL_HORIZON -> drawCoastalHorizon(animationPhase)
            ProceduralArtKind.QNX_NEURAL_WAVE -> drawQnxNeuralWave(animationPhase)
            ProceduralArtKind.CARBON_PRISM -> drawCarbonPrism(animationPhase)
            ProceduralArtKind.BRIDGE_NOCTURNE -> drawBridgeNocturne(animationPhase)
            ProceduralArtKind.AURORA_RIDGE -> drawAuroraRidge(animationPhase)
            ProceduralArtKind.BRUSHED_TITANIUM -> drawBrushedTitanium(animationPhase)
            ProceduralArtKind.STUDIO_MONO_GEOMETRY -> drawStudioMonoGeometry(animationPhase)
        }

        if (withGlassSheen) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f
                ),
                size = Size(size.width, size.height * 0.42f)
            )
        }
    }
}

@Composable
fun ProceduralAlbumArtwork(
    artKind: ProceduralArtKind,
    accentColor: Color,
    cornerRadius: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, PlayBookColors.BevelHighlight.copy(alpha = 0.55f), shape)
    ) {
        ProceduralArtworkCanvas(
            artKind = artKind,
            withGlassSheen = true,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle bottom accent edge + dark vignette
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.45f)
                    ),
                    startY = size.height * 0.65f,
                    endY = size.height
                )
            )
            drawLine(
                color = accentColor.copy(alpha = 0.85f),
                start = Offset(0f, size.height - 1.5f),
                end = Offset(size.width, size.height - 1.5f),
                strokeWidth = 3f
            )
        }
    }
}

private fun DrawScope.drawObsidianArc(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF06090F), Color(0xFF0E1826), Color(0xFF070A0F)),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    // Ambient cyan radial glow
    val drift = sin(phase * 2f * PI.toFloat()) * w * 0.04f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF00A8E8).copy(alpha = 0.42f),
                Color(0xFF005B8F).copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = Offset(w * 0.68f + drift, h * 0.34f),
            radius = w * 0.62f
        ),
        center = Offset(w * 0.68f + drift, h * 0.34f),
        radius = w * 0.62f
    )
    // Sweeping QNX metallic light arcs
    for (i in 0..5) {
        val t = i / 5f
        val path = Path().apply {
            moveTo(-w * 0.1f, h * (0.85f - t * 0.25f))
            cubicTo(
                w * 0.32f, h * (0.18f + t * 0.22f) + drift * 0.2f,
                w * 0.68f, h * (0.76f - t * 0.18f),
                w * 1.1f, h * (0.12f + t * 0.14f)
            )
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF006EA6).copy(alpha = 0.15f),
                    Color(0xFF00A8E8).copy(alpha = 0.72f - t * 0.08f),
                    Color(0xFF8BE2FF).copy(alpha = 0.85f - t * 0.1f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = (3.4f - t * 0.35f).coerceAtLeast(1.2f))
        )
    }
    // Fine carbon horizontal weave lines
    val step = (h / 18f).coerceAtLeast(6f)
    var y = 0f
    while (y < h) {
        drawLine(
            color = Color.White.copy(alpha = 0.03f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1f
        )
        y += step
    }
}

private fun DrawScope.drawTorontoSkyline(phase: Float) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.74f
    // Twilight sky gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF09101D),
                Color(0xFF14243D),
                Color(0xFF284768),
                Color(0xFF49627B)
            ),
            startY = 0f,
            endY = horizonY
        ),
        size = Size(w, horizonY)
    )
    // Water reflection plane
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF16273B), Color(0xFF080D14)),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )
    // Spire tower silhouette
    val spireX = w * 0.28f
    drawLine(
        color = Color(0xFF101824),
        start = Offset(spireX, h * 0.10f),
        end = Offset(spireX, horizonY),
        strokeWidth = (w * 0.012f).coerceAtLeast(3f)
    )
    drawRoundRect(
        color = Color(0xFF1A283A),
        topLeft = Offset(spireX - w * 0.028f, h * 0.26f),
        size = Size(w * 0.056f, h * 0.05f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Geometric glass towers
    val buildings = listOf(
        Triple(0.06f, 0.09f, 0.36f),
        Triple(0.16f, 0.08f, 0.44f),
        Triple(0.36f, 0.11f, 0.28f),
        Triple(0.49f, 0.10f, 0.20f),
        Triple(0.61f, 0.12f, 0.30f),
        Triple(0.75f, 0.09f, 0.40f),
        Triple(0.86f, 0.09f, 0.48f)
    )
    buildings.forEachIndexed { idx, (xFrac, wFrac, topFrac) ->
        val left = w * xFrac
        val bw = w * wFrac
        val top = h * topFrac
        val bh = horizonY - top
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1C2D42), Color(0xFF0B111A)),
                startY = top,
                endY = horizonY
            ),
            topLeft = Offset(left, top),
            size = Size(bw, bh)
        )
        // Edge specular line
        drawLine(
            color = Color(0xFF7EC8E3).copy(alpha = 0.45f),
            start = Offset(left + 1f, top),
            end = Offset(left + 1f, horizonY),
            strokeWidth = 1.5f
        )
        // Lit architectural windows
        val rows = 6
        for (r in 1 until rows) {
            val wy = top + bh * (r.toFloat() / rows)
            val pulse = if ((idx + r) % 3 == 0) 0.7f + 0.2f * sin(phase * 6f + idx) else 0.45f
            drawLine(
                color = if ((idx + r) % 2 == 0) Color(0xFFE8B86D).copy(alpha = pulse)
                else Color(0xFF5CD1FF).copy(alpha = pulse),
                start = Offset(left + bw * 0.18f, wy),
                end = Offset(left + bw * 0.82f, wy),
                strokeWidth = 2f
            )
        }
        // Subtle water reflection shimmer
        drawRect(
            color = Color(0xFF00A8E8).copy(alpha = 0.14f),
            topLeft = Offset(left + bw * 0.1f, horizonY + 4f),
            size = Size(bw * 0.8f, (h - horizonY) * 0.65f)
        )
    }
    // Crisp glowing horizon seam
    drawLine(
        color = Color(0xFF7FD9FF).copy(alpha = 0.65f),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.5f
    )
}

private fun DrawScope.drawAlpineDusk(phase: Float) {
    val w = size.width
    val h = size.height
    val lakeY = h * 0.68f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF080D18), Color(0xFF162848), Color(0xFF3A5C84)),
            startY = 0f,
            endY = lakeY
        ),
        size = Size(w, lakeY)
    )
    // Stars
    val starOffsets = listOf(
        0.12f to 0.14f, 0.24f to 0.22f, 0.39f to 0.11f, 0.56f to 0.18f,
        0.72f to 0.12f, 0.84f to 0.20f, 0.91f to 0.09f, 0.48f to 0.26f
    )
    starOffsets.forEachIndexed { i, (sx, sy) ->
        val twinkle = 0.5f + 0.45f * sin(phase * 6f + i * 1.4f)
        drawCircle(
            color = Color.White.copy(alpha = twinkle),
            radius = if (i % 2 == 0) 2.2f else 1.5f,
            center = Offset(w * sx, h * sy)
        )
    }
    // Distant ridge
    val backRidge = Path().apply {
        moveTo(0f, lakeY)
        lineTo(w * 0.18f, h * 0.36f)
        lineTo(w * 0.38f, h * 0.52f)
        lineTo(w * 0.62f, h * 0.28f)
        lineTo(w * 0.84f, h * 0.46f)
        lineTo(w, h * 0.34f)
        lineTo(w, lakeY)
        close()
    }
    drawPath(backRidge, color = Color(0xFF1D314F))

    // Foreground sharp alpine range
    val frontRidge = Path().apply {
        moveTo(0f, lakeY)
        lineTo(w * 0.12f, h * 0.46f)
        lineTo(w * 0.29f, h * 0.58f)
        lineTo(w * 0.50f, h * 0.37f)
        lineTo(w * 0.74f, h * 0.56f)
        lineTo(w * 0.90f, h * 0.42f)
        lineTo(w, h * 0.54f)
        lineTo(w, lakeY)
        close()
    }
    drawPath(
        path = frontRidge,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF284162), Color(0xFF0E1726)),
            startY = h * 0.36f,
            endY = lakeY
        )
    )
    // Mirror lake
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF19304C), Color(0xFF0A101B)),
            startY = lakeY,
            endY = h
        ),
        topLeft = Offset(0f, lakeY),
        size = Size(w, h - lakeY)
    )
    // Subtle reflection ripples
    for (r in 1..6) {
        val ry = lakeY + (h - lakeY) * (r / 7f)
        val drift = sin(phase * 4f + r) * 8f
        drawLine(
            color = Color(0xFF8CD9FF).copy(alpha = 0.22f - r * 0.025f),
            start = Offset(w * 0.18f + drift, ry),
            end = Offset(w * 0.82f + drift, ry),
            strokeWidth = 1.4f
        )
    }
}

private fun DrawScope.drawChromeSphere(phase: Float) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.72f
    // Studio dark cyclorama
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2A3342), Color(0xFF11151C), Color(0xFF07080B)),
            center = Offset(w * 0.5f, h * 0.42f),
            radius = w * 0.75f
        )
    )
    // Reflective studio floor
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1B2029), Color(0xFF090B0E)),
            startY = floorY,
            endY = h
        ),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY)
    )
    val radius = minOf(w, h) * 0.28f
    val cx = w * 0.5f
    val cy = floorY - radius * 0.88f
    // Ground contact shadow
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent),
            center = Offset(cx, floorY + radius * 0.06f),
            radius = radius * 1.15f
        ),
        topLeft = Offset(cx - radius * 1.1f, floorY - radius * 0.12f),
        size = Size(radius * 2.2f, radius * 0.36f)
    )
    // Metallic chrome sphere
    val sheenShift = sin(phase * 2f * PI.toFloat()) * radius * 0.12f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFB5C7DC),
                Color(0xFF3E4B5E),
                Color(0xFF11161F),
                Color(0xFF00A8E8).copy(alpha = 0.75f)
            ),
            center = Offset(cx - radius * 0.34f + sheenShift, cy - radius * 0.34f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    // Cyan rim highlight ring
    drawCircle(
        color = Color(0xFF00A8E8).copy(alpha = 0.55f),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = 2.2f)
    )
}

private fun DrawScope.drawGlassAtrium(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF0B121E), Color(0xFF1F334B), Color(0xFF0C1018)),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )
    // Skylight shafts
    val beamShift = sin(phase * 2f * PI.toFloat()) * w * 0.03f
    for (b in 0..3) {
        val bx = w * (0.14f + b * 0.24f) + beamShift
        val beam = Path().apply {
            moveTo(bx, 0f)
            lineTo(bx + w * 0.12f, 0f)
            lineTo(bx - w * 0.16f, h)
            lineTo(bx - w * 0.28f, h)
            close()
        }
        drawPath(
            path = beam,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF79D4FF).copy(alpha = 0.24f),
                    Color(0xFF00A8E8).copy(alpha = 0.06f),
                    Color.Transparent
                )
            )
        )
    }
    // Architectural steel truss diagonal grid
    val cols = 7
    for (i in -2..cols + 2) {
        val x = w * (i.toFloat() / cols)
        drawLine(
            color = Color(0xFF47576B).copy(alpha = 0.75f),
            start = Offset(x, 0f),
            end = Offset(x + w * 0.35f, h),
            strokeWidth = 2.5f
        )
        drawLine(
            color = Color(0xFF232C38).copy(alpha = 0.85f),
            start = Offset(x + w * 0.35f, 0f),
            end = Offset(x, h),
            strokeWidth = 2f
        )
    }
    // Horizontal crossbars
    for (r in 1..4) {
        val y = h * (r / 5f)
        drawLine(
            color = Color(0xFF94A7BC).copy(alpha = 0.35f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.5f
        )
    }
}

private fun DrawScope.drawCoastalHorizon(phase: Float) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.56f
    // Sunset gradient sky
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF101829),
                Color(0xFF2B3452),
                Color(0xFF9E532E),
                Color(0xFFE88B28)
            ),
            startY = 0f,
            endY = horizonY
        ),
        size = Size(w, horizonY)
    )
    // Glowing solar disc
    val sunX = w * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFE0A6),
                Color(0xFFE88B28).copy(alpha = 0.65f),
                Color.Transparent
            ),
            center = Offset(sunX, horizonY - h * 0.04f),
            radius = h * 0.30f
        ),
        center = Offset(sunX, horizonY - h * 0.04f),
        radius = h * 0.30f
    )
    // Deep slate ocean
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1E2D3D), Color(0xFF0A1018)),
            startY = horizonY,
            endY = h
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )
    // Shimmering sunset track across swells
    for (i in 0..8) {
        val t = i / 8f
        val y = horizonY + (h - horizonY) * t * 0.92f + 4f
        val span = w * (0.08f + t * 0.22f)
        val waveShift = sin(phase * 6f + i) * 7f
        drawLine(
            color = Color(0xFFF6B562).copy(alpha = 0.65f - t * 0.42f),
            start = Offset(sunX - span * 0.5f + waveShift, y),
            end = Offset(sunX + span * 0.5f + waveShift, y),
            strokeWidth = (2.8f - t * 1.1f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawQnxNeuralWave(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF090D14))
    // Precision oscilloscope micro-grid
    val gridCols = 10
    val gridRows = 6
    for (c in 1 until gridCols) {
        val x = w * (c.toFloat() / gridCols)
        drawLine(Color(0xFF1A2535), Offset(x, 0f), Offset(x, h), 1f)
    }
    for (r in 1 until gridRows) {
        val y = h * (r.toFloat() / gridRows)
        drawLine(Color(0xFF1A2535), Offset(0f, y), Offset(w, y), 1f)
    }
    // Triple oscilloscope ribbons
    val waveConfigs = listOf(
        Triple(Color(0xFF00A8E8), 0.20f, 1.0f),
        Triple(Color(0xFF68DCFF), 0.14f, 1.7f),
        Triple(Color(0xFFE88B28), 0.10f, 2.3f)
    )
    waveConfigs.forEachIndexed { idx, (color, ampFrac, freq) ->
        val path = Path()
        val samples = 48
        for (s in 0..samples) {
            val t = s.toFloat() / samples
            val x = w * t
            val angle = t * freq * 2f * PI.toFloat() + phase * 2f * PI.toFloat() + idx * 1.1f
            val env = sin(t * PI.toFloat())
            val y = h * 0.5f + sin(angle) * h * ampFrac * env
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.85f),
            style = Stroke(width = if (idx == 0) 3f else 2f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawCarbonPrism(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1D2430), Color(0xFF0A0C10)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = w * 0.7f
        )
    )
    // Incoming white beam
    drawLine(
        color = Color.White.copy(alpha = 0.72f),
        start = Offset(0f, h * 0.62f),
        end = Offset(w * 0.42f, h * 0.46f),
        strokeWidth = 3f
    )
    // Refracted spectrum fans
    val beamColors = listOf(
        Color(0xFF00A8E8),
        Color(0xFF38BDF8),
        Color(0xFF2ECC71),
        Color(0xFFE88B28)
    )
    val fanShift = sin(phase * 2f * PI.toFloat()) * h * 0.03f
    beamColors.forEachIndexed { i, color ->
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.48f)
            lineTo(w, h * (0.34f + i * 0.11f) + fanShift)
            lineTo(w, h * (0.41f + i * 0.11f) + fanShift)
            close()
        }
        drawPath(path, color = color.copy(alpha = 0.36f))
    }
    // Central faceted obsidian crystal triangle
    val apex = Offset(w * 0.5f, h * 0.16f)
    val leftBase = Offset(w * 0.28f, h * 0.80f)
    val rightBase = Offset(w * 0.72f, h * 0.80f)
    val midInner = Offset(w * 0.52f, h * 0.54f)

    val leftFacet = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(leftBase.x, leftBase.y)
        lineTo(midInner.x, midInner.y)
        close()
    }
    val rightFacet = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(rightBase.x, rightBase.y)
        lineTo(midInner.x, midInner.y)
        close()
    }
    val bottomFacet = Path().apply {
        moveTo(leftBase.x, leftBase.y)
        lineTo(rightBase.x, rightBase.y)
        lineTo(midInner.x, midInner.y)
        close()
    }
    drawPath(leftFacet, color = Color(0xFF2B3544))
    drawPath(rightFacet, color = Color(0xFF181F29))
    drawPath(bottomFacet, color = Color(0xFF11161E))
    val outline = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(rightBase.x, rightBase.y)
        lineTo(leftBase.x, leftBase.y)
        close()
    }
    drawPath(outline, color = Color(0xFF7FD9FF).copy(alpha = 0.75f), style = Stroke(width = 2f))
}

private fun DrawScope.drawBridgeNocturne(phase: Float) {
    val w = size.width
    val h = size.height
    val deckY = h * 0.66f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0A0E17), Color(0xFF1B2B44), Color(0xFF0C121D))
        )
    )
    // Dual suspension pylons
    val p1 = w * 0.30f
    val p2 = w * 0.70f
    val pylonTop = h * 0.16f
    for (px in listOf(p1, p2)) {
        drawLine(Color(0xFF9FB0C4), Offset(px, pylonTop), Offset(px, h * 0.88f), 4f)
        // Stay cables radiating to deck
        for (k in 1..5) {
            val dx = w * 0.055f * k
            drawLine(
                color = Color(0xFF6982A0).copy(alpha = 0.55f),
                start = Offset(px, pylonTop + k * 7f),
                end = Offset(px - dx, deckY),
                strokeWidth = 1.2f
            )
            drawLine(
                color = Color(0xFF6982A0).copy(alpha = 0.55f),
                start = Offset(px, pylonTop + k * 7f),
                end = Offset(px + dx, deckY),
                strokeWidth = 1.2f
            )
        }
    }
    // Glowing roadway deck
    drawLine(Color(0xFF253244), Offset(0f, deckY), Offset(w, deckY), 6f)
    val lightPulse = 0.75f + 0.25f * sin(phase * 6f)
    drawLine(
        color = Color(0xFFE8A24A).copy(alpha = lightPulse),
        start = Offset(0f, deckY - 2f),
        end = Offset(w, deckY - 2f),
        strokeWidth = 2f
    )
    // River reflection
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF00A8E8).copy(alpha = 0.16f), Color.Transparent),
            startY = deckY + 6f,
            endY = h
        ),
        topLeft = Offset(0f, deckY + 6f),
        size = Size(w, h - deckY)
    )
}

private fun DrawScope.drawAuroraRidge(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF050A12), Color(0xFF0B1C28), Color(0xFF09121B))
        )
    )
    // Flowing emerald & cyan aurora curtains
    val waveOffset = sin(phase * 2f * PI.toFloat()) * w * 0.05f
    for (band in 0..3) {
        val baseH = h * (0.18f + band * 0.10f)
        val path = Path().apply {
            moveTo(0f, baseH)
            cubicTo(
                w * 0.28f + waveOffset, baseH - h * 0.14f,
                w * 0.65f - waveOffset, baseH + h * 0.16f,
                w, baseH - h * 0.06f
            )
            lineTo(w, baseH + h * 0.18f)
            lineTo(0f, baseH + h * 0.18f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (band % 2 == 0) Color(0xFF2ECC71).copy(alpha = 0.34f)
                    else Color(0xFF00A8E8).copy(alpha = 0.32f),
                    Color.Transparent
                ),
                startY = baseH - h * 0.12f,
                endY = baseH + h * 0.20f
            )
        )
    }
    // Dark snowy ridge silhouette
    val ridge = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * 0.72f)
        lineTo(w * 0.24f, h * 0.56f)
        lineTo(w * 0.48f, h * 0.70f)
        lineTo(w * 0.74f, h * 0.50f)
        lineTo(w, h * 0.66f)
        lineTo(w, h)
        close()
    }
    drawPath(ridge, color = Color(0xFF0B1119))
}

private fun DrawScope.drawBrushedTitanium(phase: Float) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val maxR = minOf(w, h) * 0.44f
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF242A33), Color(0xFF12161C), Color(0xFF2A313D)),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    // Concentric machined rings
    for (i in 1..6) {
        val r = maxR * (i / 6f)
        drawCircle(
            color = if (i == 4) Color(0xFF00A8E8).copy(alpha = 0.78f)
            else Color(0xFF8C97A8).copy(alpha = 0.24f),
            radius = r,
            center = center,
            style = Stroke(width = if (i == 4) 3f else 1.5f)
        )
    }
    // Sweeping specular dial needle
    val angle = (phase * 2f * PI.toFloat()) - PI.toFloat() / 4f
    drawLine(
        color = Color(0xFF00A8E8),
        start = center,
        end = Offset(center.x + cos(angle) * maxR * 0.85f, center.y + sin(angle) * maxR * 0.85f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )
    drawCircle(color = Color(0xFFD6E0EC), radius = 5f, center = center)
}

private fun DrawScope.drawStudioMonoGeometry(phase: Float) {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF262C36), Color(0xFF14181F), Color(0xFF0A0C10))
        )
    )
    // Architectural cylinders with rim shadows
    val cols = listOf(
        Triple(0.18f, 0.18f, 0.24f),
        Triple(0.42f, 0.22f, 0.14f),
        Triple(0.68f, 0.16f, 0.32f)
    )
    val lightShift = sin(phase * 2f * PI.toFloat()) * 0.08f
    cols.forEach { (xFrac, wFrac, topFrac) ->
        val left = w * xFrac
        val bw = w * wFrac
        val top = h * topFrac
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFF5D6878),
                    Color(0xFF2C333F),
                    Color(0xFF11151B)
                ),
                startX = left + bw * lightShift,
                endX = left + bw
            ),
            topLeft = Offset(left, top),
            size = Size(bw, h - top)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.35f),
            start = Offset(left + 1f, top),
            end = Offset(left + 1f, h),
            strokeWidth = 2f
        )
    }
}
