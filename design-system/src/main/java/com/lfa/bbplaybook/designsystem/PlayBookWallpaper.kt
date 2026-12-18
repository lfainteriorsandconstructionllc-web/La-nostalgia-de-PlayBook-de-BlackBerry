package com.lfa.bbplaybook.designsystem

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

enum class PlayBookWallpaperStyle(val label: String) {
    CARBON_FIBER("Carbon Fiber"),
    CLASSIC_BLUE("Classic Blue"),
    AURORA_TEAL("Aurora Teal"),
    DEEP_COBALT("Deep Cobalt")
}

object PlayBookWallpaperState {
    var activeStyle by mutableStateOf(PlayBookWallpaperStyle.CARBON_FIBER)
}

/**
 * Clean-room procedural recreation of BlackBerry PlayBook wallpapers,
 * pre-baked ONCE per (style, size) into a single GPU texture via drawWithCache
 * so every frame is a single <0.4ms opaque texture blit instead of 19MP of procedural shaders.
 */
@Composable
fun PlayBookStockWallpaper(
    style: PlayBookWallpaperStyle = PlayBookWallpaperState.activeStyle,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .drawWithCache {
                val fullW = size.width.toInt().coerceAtLeast(1)
                val fullH = size.height.toInt().coerceAtLeast(1)
                // Bake at 1:1 up to 1280px or 0.65x on 2560px displays for crisp carbon weave + minimal VRAM
                val scale = if (maxOf(fullW, fullH) > 1600) 0.65f else 1f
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
                    if (style == PlayBookWallpaperStyle.CARBON_FIBER) {
                        drawCarbonFiberMedallion()
                    } else {
                        drawColorWaveWallpaper(style)
                    }
                }
                val dst = IntSize(fullW, fullH)
                onDrawBehind {
                    drawImage(
                        image = baked,
                        dstSize = dst,
                        filterQuality = FilterQuality.Low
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
        PlayBookWallpaperStyle.CARBON_FIBER -> listOf(Color(0xFF0C0E11), Color(0xFF181B20))
    }
    val bloomColor = when (style) {
        PlayBookWallpaperStyle.CLASSIC_BLUE -> Color(0x8838C8FF)
        PlayBookWallpaperStyle.AURORA_TEAL -> Color(0x882EF2DC)
        PlayBookWallpaperStyle.DEEP_COBALT -> Color(0x773688FF)
        PlayBookWallpaperStyle.CARBON_FIBER -> Color(0x33FFFFFF)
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

private fun DrawScope.drawCarbonFiberMedallion() {
    val tileSize = 12
    val bmp = ImageBitmap(tileSize, tileSize)
    val c = ComposeCanvas(bmp)
    val lightPaint = Paint().apply { color = Color.White.copy(alpha = 0.085f) }
    val darkPaint = Paint().apply { color = Color.Black.copy(alpha = 0.45f) }

    c.drawRect(0f, 0f, 5f, 4f, lightPaint)
    c.drawRect(2f, 3f, 7f, 6f, darkPaint)
    c.drawRect(6f, 6f, 11f, 10f, lightPaint)
    c.drawRect(8f, 9f, 12f, 12f, darkPaint)
    c.drawRect(6f, 0f, 10f, 2f, darkPaint)
    c.drawRect(0f, 6f, 4f, 8f, darkPaint)

    val carbonBrush = ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated))
    val w = size.width
    val h = size.height

    drawRect(color = Color(0xFF0A0B0E))

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF424750),
                Color(0xFF282C33),
                Color(0xFF14171C),
                Color(0xFF08090C)
            ),
            center = Offset(w * 0.50f, h * 0.44f),
            radius = w * 0.68f
        ),
        radius = w * 0.68f,
        center = Offset(w * 0.50f, h * 0.44f)
    )

    drawRect(brush = carbonBrush)

    val cx = w * 0.50f
    val cy = h * 0.50f
    val outerR = minOf(w, h) * 0.37f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent),
            center = Offset(cx, cy + outerR * 0.06f),
            radius = outerR * 1.16f
        ),
        radius = outerR * 1.16f,
        center = Offset(cx, cy + outerR * 0.06f)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xAA1F242D),
                Color(0xCC0D1015),
                Color(0xE6050608)
            ),
            center = Offset(cx, cy - outerR * 0.18f),
            radius = outerR
        ),
        radius = outerR,
        center = Offset(cx, cy)
    )

    val pipW = outerR * 0.18f
    val pipH = outerR * 0.11f
    val pipCoords = listOf(
        Offset(-0.34f, -0.22f), Offset(-0.38f, 0.04f),
        Offset(-0.04f, -0.26f), Offset(-0.08f, 0.00f), Offset(-0.12f, 0.26f),
        Offset(0.26f, -0.09f), Offset(0.22f, 0.17f)
    )
    pipCoords.forEach { (fx, fy) ->
        drawOval(
            color = Color(0xFF93A8C4).copy(alpha = 0.16f),
            topLeft = Offset(cx + outerR * fx - pipW / 2f, cy + outerR * fy - pipH / 2f),
            size = Size(pipW, pipH)
        )
    }

    val glassArc = Path().apply {
        moveTo(cx - outerR * 0.86f, cy - outerR * 0.14f)
        cubicTo(
            cx - outerR * 0.55f, cy - outerR * 0.94f,
            cx + outerR * 0.55f, cy - outerR * 0.94f,
            cx + outerR * 0.86f, cy - outerR * 0.14f
        )
        cubicTo(
            cx + outerR * 0.36f, cy - outerR * 0.42f,
            cx - outerR * 0.36f, cy - outerR * 0.42f,
            cx - outerR * 0.86f, cy - outerR * 0.14f
        )
        close()
    }
    drawPath(
        path = glassArc,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.02f)),
            startY = cy - outerR,
            endY = cy
        )
    )

    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFDFE5EC),
                Color(0xFF6B7380),
                Color(0xFF232830),
                Color(0xFFB5BECB)
            ),
            start = Offset(cx - outerR, cy - outerR),
            end = Offset(cx + outerR, cy + outerR)
        ),
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.42f),
        radius = outerR - 2.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 1.dp.toPx())
    )

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x80040507),
                Color.Transparent,
                Color.Transparent,
                Color(0x99040507)
            )
        )
    )
}
