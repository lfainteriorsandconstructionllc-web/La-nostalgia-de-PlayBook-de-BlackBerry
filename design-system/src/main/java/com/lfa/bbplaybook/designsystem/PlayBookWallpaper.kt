package com.lfa.bbplaybook.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class PlayBookWallpaperStyle(val label: String) {
    CARBON_FIBER("Carbon Chrome"),
    BBOS_MEDALLION("BBOS Medallion"),
    CLASSIC_BLUE("Classic Blue"),
    AURORA_TEAL("Aurora Teal"),
    DEEP_COBALT("Deep Cobalt")
}

object PlayBookWallpaperState {
    var activeStyle by mutableStateOf(PlayBookWallpaperStyle.BBOS_MEDALLION)
}

/**
 * Clean-room procedural recreation of BlackBerry PlayBook wallpapers,
 * pre-baked ONCE per (style, size) into a single GPU texture via drawWithCache
 * so every frame is a single <0.4ms texture blit even underneath translucent smoked-glass panels.
 */
@Composable
fun PlayBookStockWallpaper(
    style: PlayBookWallpaperStyle = PlayBookWallpaperState.activeStyle,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .drawWithCache {
                val fullW = size.width.toInt().coerceAtLeast(1)
                val fullH = size.height.toInt().coerceAtLeast(1)
                val scale = if (maxOf(fullW, fullH) > 1600) 0.72f else 1f
                val bakeW = (fullW * scale).toInt().coerceAtLeast(1)
                val bakeH = (fullH * scale).toInt().coerceAtLeast(1)
                val baked = ImageBitmap(bakeW, bakeH)
                val bakeCanvas = ComposeCanvas(baked)
                val drawScope = CanvasDrawScope()
                drawScope.draw(
                    density = this,
                    layoutDirection = LayoutDirection.Ltr,
                    canvas = bakeCanvas,
                    size = Size(bakeW.toFloat(), bakeH.toFloat())
                ) {
                    when (style) {
                        PlayBookWallpaperStyle.CARBON_FIBER -> drawCarbonFiberMedallion(withCrest = false)
                        PlayBookWallpaperStyle.BBOS_MEDALLION -> drawCarbonFiberMedallion(withCrest = true)
                        else -> drawColorWaveWallpaper(style)
                    }
                }
                val dst = IntSize(fullW, fullH)
                onDrawBehind {
                    drawImage(
                        image = baked,
                        dstSize = dst,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
    )
}

private fun DrawScope.drawColorWaveWallpaper(style: PlayBookWallpaperStyle) {
    val palette = when (style) {
        PlayBookWallpaperStyle.CLASSIC_BLUE -> listOf(
            Color(0xFF072347),
            Color(0xFF0D467C),
            Color(0xFF1572B6),
            Color(0xFF0D4E8A),
            Color(0xFF061F3E)
        )
        PlayBookWallpaperStyle.AURORA_TEAL -> listOf(
            Color(0xFF04222B),
            Color(0xFF074E5E),
            Color(0xFF0E8899),
            Color(0xFF08516A),
            Color(0xFF041C28)
        )
        PlayBookWallpaperStyle.DEEP_COBALT -> listOf(
            Color(0xFF050D1E),
            Color(0xFF0C224A),
            Color(0xFF143C7A),
            Color(0xFF0A2044),
            Color(0xFF040914)
        )
        else -> listOf(Color(0xFF0C0E11), Color(0xFF181B20))
    }
    val bloomColor = when (style) {
        PlayBookWallpaperStyle.CLASSIC_BLUE -> Color(0x8838C8FF)
        PlayBookWallpaperStyle.AURORA_TEAL -> Color(0x882EF2DC)
        PlayBookWallpaperStyle.DEEP_COBALT -> Color(0x773688FF)
        else -> Color(0x33FFFFFF)
    }

    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.linearGradient(
            colors = palette,
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(bloomColor, bloomColor.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(w * 0.55f, h * 0.28f),
            radius = w * 0.64f
        ),
        radius = w * 0.64f,
        center = Offset(w * 0.55f, h * 0.28f)
    )

    val wave1 = Path().apply {
        moveTo(0f, h * 0.58f)
        cubicTo(w * 0.24f, h * 0.24f, w * 0.58f, h * 0.72f, w, h * 0.18f)
        lineTo(w, h * 0.42f)
        cubicTo(w * 0.62f, h * 0.92f, w * 0.26f, h * 0.48f, 0f, h * 0.78f)
        close()
    }
    drawPath(
        path = wave1,
        brush = Brush.linearGradient(
            colors = listOf(
                bloomColor.copy(alpha = 0.18f),
                bloomColor.copy(alpha = 0.36f),
                Color.White.copy(alpha = 0.22f),
                bloomColor.copy(alpha = 0.12f)
            ),
            start = Offset(0f, h * 0.6f),
            end = Offset(w, h * 0.2f)
        ),
        style = Fill
    )

    val wave2 = Path().apply {
        moveTo(0f, h * 0.36f)
        cubicTo(w * 0.32f, h * 0.08f, w * 0.65f, h * 0.52f, w, h * 0.30f)
        lineTo(w, h * 0.44f)
        cubicTo(w * 0.62f, h * 0.64f, w * 0.30f, h * 0.24f, 0f, h * 0.48f)
        close()
    }
    drawPath(
        path = wave2,
        brush = Brush.linearGradient(
            colors = listOf(Color(0x16FFFFFF), bloomColor.copy(alpha = 0.26f), Color.Transparent),
            start = Offset(0f, h * 0.3f),
            end = Offset(w, h * 0.4f)
        ),
        style = Fill
    )

    val orbs = listOf(
        Triple(0.18f, 0.22f, 0.09f),
        Triple(0.42f, 0.16f, 0.06f),
        Triple(0.76f, 0.26f, 0.11f),
        Triple(0.84f, 0.58f, 0.08f),
        Triple(0.32f, 0.72f, 0.07f)
    )
    orbs.forEach { (fx, fy, fr) ->
        val r = w * fr
        val c = Offset(w * fx, h * fy)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.20f), bloomColor.copy(alpha = 0.09f), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x28041022), Color.Transparent, Color(0x48041022))
        )
    )
}

private fun DrawScope.drawCarbonFiberMedallion(withCrest: Boolean) {
    // High-contrast 2x2 diagonal twill carbon-fiber weave matching 01 & 04 real PlayBook photos
    val tileSize = 10
    val bmp = ImageBitmap(tileSize, tileSize)
    val c = ComposeCanvas(bmp)
    val glintPaint = Paint().apply { color = Color.White.copy(alpha = 0.145f) }
    val midPaint = Paint().apply { color = Color(0xFF9AA4B2).copy(alpha = 0.08f) }
    val trenchPaint = Paint().apply { color = Color.Black.copy(alpha = 0.62f) }

    c.drawRect(0f, 0f, 4f, 4f, glintPaint)
    c.drawRect(1f, 4f, 5f, 6f, trenchPaint)
    c.drawRect(5f, 5f, 9f, 9f, glintPaint)
    c.drawRect(6f, 9f, 10f, 10f, trenchPaint)
    c.drawRect(5f, 0f, 9f, 3f, midPaint)
    c.drawRect(0f, 6f, 4f, 9f, midPaint)

    val carbonBrush = ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated))
    val w = size.width
    val h = size.height

    drawRect(color = Color(0xFF08090C))

    // Illuminated radial spotlight halo behind the medallion (so carbon weave gleams behind smoked glass!)
    val cx = w * 0.50f
    val cy = h * 0.48f
    val outerR = minOf(w, h) * 0.31f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF68717E),
                Color(0xFF3E444E),
                Color(0xFF1F232A),
                Color(0xFF0E1014),
                Color(0xFF060709)
            ),
            center = Offset(cx, cy),
            radius = maxOf(w, h) * 0.58f
        ),
        radius = maxOf(w, h) * 0.65f,
        center = Offset(cx, cy)
    )

    // Overlay crisp carbon twill weave across entire desktop
    drawRect(brush = carbonBrush)

    // Bright ambient silver halo immediately around the chrome ring
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color(0xFFB5C0CE).copy(alpha = 0.12f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = outerR * 1.38f
        ),
        radius = outerR * 1.38f,
        center = Offset(cx, cy)
    )

    // Deep drop shadow cast onto carbon fiber by the raised chrome medallion
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(cx, cy + outerR * 0.08f),
            radius = outerR * 1.18f
        ),
        radius = outerR * 1.18f,
        center = Offset(cx, cy + outerR * 0.08f)
    )

    // Inner convex smoked-glass dome body (illuminated upper hemisphere, deep obsidian lower base)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF5D6674),
                Color(0xFF2B3039),
                Color(0xFF13161C),
                Color(0xFF090B0E)
            ),
            center = Offset(cx - outerR * 0.10f, cy - outerR * 0.36f),
            radius = outerR * 1.24f
        ),
        radius = outerR * 0.94f,
        center = Offset(cx, cy)
    )
    // Subtle carbon texture subtly visible inside the glass dome
    drawCircle(
        brush = carbonBrush,
        radius = outerR * 0.92f,
        center = Offset(cx, cy),
        alpha = 0.36f
    )

    // Embossed berry/7-pip contour inside glass dome
    val pipW = outerR * 0.22f
    val pipH = outerR * 0.135f
    val pipCoords = listOf(
        Offset(-0.36f, -0.20f), Offset(-0.40f, 0.08f),
        Offset(-0.04f, -0.32f), Offset(-0.08f, -0.04f), Offset(-0.12f, 0.24f),
        Offset(0.28f, -0.14f), Offset(0.24f, 0.14f)
    )
    pipCoords.forEach { (fx, fy) ->
        val px = cx + outerR * fx - pipW / 2f
        val py = cy + outerR * fy - pipH / 2f
        drawOval(
            color = Color.White.copy(alpha = if (withCrest) 0.16f else 0.24f),
            topLeft = Offset(px, py),
            size = Size(pipW, pipH),
            style = Stroke(width = 2.dp.toPx())
        )
        drawOval(
            color = Color(0xFFB4C4D8).copy(alpha = if (withCrest) 0.08f else 0.15f),
            topLeft = Offset(px, py),
            size = Size(pipW, pipH)
        )
    }

    if (withCrest) {
        // Clean-room sculpted metallic silver + crimson dynamic crest strokes inspired by PlayBook Tablet OS era
        val accentRing = Path().apply {
            moveTo(cx - outerR * 0.56f, cy + outerR * 0.18f)
            cubicTo(
                cx - outerR * 0.22f, cy - outerR * 0.26f,
                cx + outerR * 0.18f, cy - outerR * 0.26f,
                cx + outerR * 0.58f, cy - outerR * 0.08f
            )
        }
        drawPath(
            path = accentRing,
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFFE8EEF5).copy(alpha = 0.72f),
                    Color(0xFFFFFFFF).copy(alpha = 0.85f),
                    Color(0xFFE02424).copy(alpha = 0.88f)
                )
            ),
            style = Stroke(width = (outerR * 0.055f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Subtle lower red reflection accent inside the dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD61F1F).copy(alpha = 0.24f), Color.Transparent),
                center = Offset(cx + outerR * 0.28f, cy + outerR * 0.04f),
                radius = outerR * 0.48f
            ),
            radius = outerR * 0.48f,
            center = Offset(cx + outerR * 0.28f, cy + outerR * 0.04f)
        )
    }

    // Glossy convex glass dome reflection crescent across upper hemisphere
    val glassArc = Path().apply {
        moveTo(cx - outerR * 0.85f, cy - outerR * 0.10f)
        cubicTo(
            cx - outerR * 0.58f, cy - outerR * 0.94f,
            cx + outerR * 0.58f, cy - outerR * 0.94f,
            cx + outerR * 0.85f, cy - outerR * 0.10f
        )
        cubicTo(
            cx + outerR * 0.36f, cy - outerR * 0.38f,
            cx - outerR * 0.36f, cy - outerR * 0.38f,
            cx - outerR * 0.85f, cy - outerR * 0.10f
        )
        close()
    }
    drawPath(
        path = glassArc,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.03f)),
            startY = cy - outerR * 0.92f,
            endY = cy - outerR * 0.05f
        )
    )

    // Lower hemisphere subtle bounce highlight
    drawArc(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f))
        ),
        startAngle = 25f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(cx - outerR * 0.86f, cy - outerR * 0.86f),
        size = Size(outerR * 1.72f, outerR * 1.72f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
    )

    // Multi-ring machined bright chrome outer bezel (1:1 with 01 & 04 real photos!)
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                Color(0xFFBDC6D2),
                Color(0xFF333942),
                Color(0xFFF2F6FA),
                Color(0xFF565E6B)
            ),
            start = Offset(cx - outerR, cy - outerR),
            end = Offset(cx + outerR, cy + outerR)
        ),
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = (outerR * 0.065f).coerceAtLeast(5.dp.toPx()))
    )
    // Recessed dark precision groove inside chrome ring
    drawCircle(
        color = Color(0xFF101318),
        radius = outerR - (outerR * 0.036f),
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx())
    )
    // Inner bright specular chrome lip
    drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = outerR - (outerR * 0.055f),
        center = Offset(cx, cy),
        style = Stroke(width = 1.3.dp.toPx())
    )

    // Gentle edge vignette so top status bar and bottom dock blend seamlessly
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x66040507),
                Color.Transparent,
                Color.Transparent,
                Color(0x7A040507)
            )
        )
    )
}
