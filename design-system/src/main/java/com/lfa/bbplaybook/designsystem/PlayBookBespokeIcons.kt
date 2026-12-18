package com.lfa.bbplaybook.designsystem

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BespokeIconBitmapCache = LruCache<String, ImageBitmap>(36)

/**
 * Authentic clean-room bespoke icons inspired by BlackBerry PlayBook OS 2.1,
 * pre-baked once per (appId, sizePx) into a cached GPU ImageBitmap so scrolling 23+ icons costs ~0ms.
 */
@Composable
fun PlayBookBespokeIcon(
    appId: PlayBookAppId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx().coerceIn(16, 256) }
    val todayNum = remember { LocalDate.now().dayOfMonth.toString() }
    val cachedBitmap = remember(appId, sizePx) {
        val key = "${appId.name}_$sizePx"
        BespokeIconBitmapCache.get(key) ?: bakeBespokeIconBitmap(appId, sizePx, density).also {
            BespokeIconBitmapCache.put(key, it)
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = cachedBitmap,
            contentDescription = appId.title,
            modifier = Modifier.fillMaxSize()
        )
        // Dynamic crisp date number overlay for Calendar icon
        if (appId == PlayBookAppId.CALENDAR) {
            Text(
                text = todayNum,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF181D24),
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else if (appId == PlayBookAppId.MESSAGES) {
            Text(
                text = "@",
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF232830),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

private fun bakeBespokeIconBitmap(
    appId: PlayBookAppId,
    sizePx: Int,
    density: Density
): ImageBitmap {
    val bmp = ImageBitmap(sizePx, sizePx)
    val canvas = ComposeCanvas(bmp)
    CanvasDrawScope().draw(
        density = density,
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(sizePx.toFloat(), sizePx.toFloat())
    ) {
        drawBespokeIconVector(appId)
    }
    return bmp
}

private fun DrawScope.drawBespokeIconVector(appId: PlayBookAppId) {
            val w = this.size.width
            val h = this.size.height
            val cr = w * 0.21f

            when (appId) {
                PlayBookAppId.CALCULATOR -> {
                    // Authentic Real-Photo PlayBook Calculator icon (01 & 04 photos)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.50f),
                        topLeft = Offset(w * 0.11f, h * 0.05f),
                        size = Size(w * 0.78f, h * 0.93f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    // Metallic silver-graphite calculator housing
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFDDE3EA), Color(0xFFA7B0BC), Color(0xFF6B737E))
                        ),
                        topLeft = Offset(w * 0.11f, h * 0.02f),
                        size = Size(w * 0.78f, h * 0.94f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.115f, h * 0.025f),
                        size = Size(w * 0.77f, h * 0.93f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        style = Stroke(width = 1.2f)
                    )
                    // Dark brown-graphite recessed top LCD screen
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF3E3531), Color(0xFF28211E))),
                        topLeft = Offset(w * 0.18f, h * 0.11f),
                        size = Size(w * 0.64f, h * 0.19f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    // 4x4 miniature keypad matching real PlayBook Calculator (cyan top row, orange C, white digits, tall cyan =)
                    val padX = w * 0.18f
                    val startY = h * 0.36f
                    val gap = w * 0.032f
                    val kw = (w * 0.64f - gap * 3f) / 4f
                    val kh = (h * 0.52f - gap * 3f) / 4f
                    for (r in 0 until 4) {
                        for (c in 0 until 4) {
                            if (c == 3 && (r == 2 || r == 3)) continue // Tall cyan = drawn below
                            val keyColor = when {
                                r == 0 && c == 3 -> Color(0xFFF25427) // Orange-red C
                                r == 0 -> Color(0xFF00B0EE)           // Cyan memory row
                                c == 3 -> Color(0xFFB4BFC9)           // Slate operator
                                else -> Color(0xFFFAFBFD)             // Ice-white digits
                            }
                            drawRoundRect(
                                color = keyColor,
                                topLeft = Offset(padX + c * (kw + gap), startY + r * (kh + gap)),
                                size = Size(kw, kh),
                                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                            )
                        }
                    }
                    // Tall vertical cyan = button on bottom-right
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF05BAFA), Color(0xFF0076B8))),
                        topLeft = Offset(padX + 3 * (kw + gap), startY + 2 * (kh + gap)),
                        size = Size(kw, kh * 2f + gap),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                }

                PlayBookAppId.CLOCK -> {
                    // Glossy circular metallic brushed-steel PlayBook analog clock
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.47f
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = r,
                        center = Offset(cx, cy + h * 0.03f)
                    )
                    // Outer brushed chrome bezel
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFF0F4F8), Color(0xFF9EA8B5), Color(0xFF47505C), Color(0xFFD5DCE5)),
                            start = Offset(cx - r, cy - r),
                            end = Offset(cx + r, cy + r)
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    // Deep black glossy dial face
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF222832), Color(0xFF0A0D12)),
                            center = Offset(cx, cy - r * 0.2f),
                            radius = r * 0.9f
                        ),
                        radius = r * 0.83f,
                        center = Offset(cx, cy)
                    )
                    // 12 crisp hour markers
                    for (i in 0 until 12) {
                        val angle = (i * 30.0 - 90.0) * PI / 180.0
                        val inner = if (i % 3 == 0) r * 0.58f else r * 0.67f
                        val outer = r * 0.76f
                        drawLine(
                            color = if (i % 3 == 0) Color.White else Color(0xFF98A4B3),
                            start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                            end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                            strokeWidth = if (i % 3 == 0) w * 0.045f else w * 0.024f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Hour hand (10 o'clock)
                    drawLine(
                        color = Color.White,
                        start = Offset(cx, cy),
                        end = Offset(cx - r * 0.34f, cy - r * 0.24f),
                        strokeWidth = w * 0.065f,
                        cap = StrokeCap.Round
                    )
                    // Minute hand (2 o'clock)
                    drawLine(
                        color = Color.White,
                        start = Offset(cx, cy),
                        end = Offset(cx + r * 0.44f, cy - r * 0.34f),
                        strokeWidth = w * 0.048f,
                        cap = StrokeCap.Round
                    )
                    // Signature PlayBook cyan/red second hand
                    drawLine(
                        color = Color(0xFF00B4F0),
                        start = Offset(cx - r * 0.14f, cy + r * 0.16f),
                        end = Offset(cx + r * 0.46f, cy + r * 0.30f),
                        strokeWidth = w * 0.025f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = Color(0xFF00B4F0), radius = w * 0.055f, center = Offset(cx, cy))
                }

                PlayBookAppId.CALENDAR -> {
                    // Authentic PlayBook green-top white desk calendar matching 01_launcher_carpeta_offices.jpg
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.06f, h * 0.06f),
                        size = Size(w * 0.88f, h * 0.90f),
                        cornerRadius = CornerRadius(cr * 0.75f, cr * 0.75f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE4EAEF))),
                        topLeft = Offset(w * 0.06f, h * 0.04f),
                        size = Size(w * 0.88f, h * 0.90f),
                        cornerRadius = CornerRadius(cr * 0.75f, cr * 0.75f)
                    )
                    // Vivid PlayBook emerald green top band
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4CD964), Color(0xFF1F9D45))),
                        topLeft = Offset(w * 0.06f, h * 0.04f),
                        size = Size(w * 0.88f, h * 0.25f),
                        cornerRadius = CornerRadius(cr * 0.75f, cr * 0.75f)
                    )
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF33B952), Color(0xFF1F9D45))),
                        topLeft = Offset(w * 0.06f, h * 0.19f),
                        size = Size(w * 0.88f, h * 0.11f)
                    )
                    drawRoundRect(
                        color = Color(0xFF8C97A4),
                        topLeft = Offset(w * 0.06f, h * 0.04f),
                        size = Size(w * 0.88f, h * 0.90f),
                        cornerRadius = CornerRadius(cr * 0.75f, cr * 0.75f),
                        style = Stroke(width = 1.2f)
                    )
                }

                PlayBookAppId.MESSAGES -> {
                    // Authentic PlayBook layered white envelopes with @ emblem (01_launcher_carpeta_offices.jpg)
                    drawRoundRect(
                        color = Color(0xFFDCE3EC),
                        topLeft = Offset(w * 0.14f, h * 0.12f),
                        size = Size(w * 0.68f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE6ECF2))),
                        topLeft = Offset(w * 0.08f, h * 0.22f),
                        size = Size(w * 0.82f, h * 0.64f),
                        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
                    )
                    drawRoundRect(
                        color = Color(0xFF8C97A6),
                        topLeft = Offset(w * 0.08f, h * 0.22f),
                        size = Size(w * 0.82f, h * 0.64f),
                        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                        style = Stroke(width = 1.2f)
                    )
                }

                PlayBookAppId.CONTACTS -> {
                    // Authentic PlayBook dark charcoal address book with bright cyan user silhouette (01 photo)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.48f),
                        topLeft = Offset(w * 0.14f, h * 0.06f),
                        size = Size(w * 0.72f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF434C59), Color(0xFF1D222B))),
                        topLeft = Offset(w * 0.14f, h * 0.04f),
                        size = Size(w * 0.72f, h * 0.90f),
                        cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                    )
                    // Metallic top binder teeth
                    for (i in 0..4) {
                        drawRoundRect(
                            color = Color(0xFFD5DCE6),
                            topLeft = Offset(w * (0.20f + i * 0.13f), h * 0.02f),
                            size = Size(w * 0.06f, h * 0.07f),
                            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                        )
                    }
                    // Signature bright cyan user silhouette
                    drawCircle(
                        brush = Brush.verticalGradient(listOf(Color(0xFF56DCFF), Color(0xFF009CD8))),
                        radius = w * 0.13f,
                        center = Offset(w * 0.50f, h * 0.39f)
                    )
                    val shoulders = Path().apply {
                        moveTo(w * 0.28f, h * 0.76f)
                        cubicTo(w * 0.28f, h * 0.55f, w * 0.72f, h * 0.55f, w * 0.72f, h * 0.76f)
                        close()
                    }
                    drawPath(
                        path = shoulders,
                        brush = Brush.verticalGradient(listOf(Color(0xFF42D0FF), Color(0xFF0088C2)))
                    )
                }

                PlayBookAppId.NOTES -> {
                    // Authentic GroovyNotes spiral notebook icon with colored left index tabs (01 photo)
                    val tabColors = listOf(
                        Color(0xFFF57C20),
                        Color(0xFFC9BCE6),
                        Color(0xFFF0468C),
                        Color(0xFF00D65B)
                    )
                    tabColors.forEachIndexed { idx, col ->
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(w * 0.04f, h * (0.12f + idx * 0.18f)),
                            size = Size(w * 0.18f, h * 0.15f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                        )
                    }
                    // Left cream page & right white page
                    drawRoundRect(
                        color = Color(0xFFF5E5C0),
                        topLeft = Offset(w * 0.16f, h * 0.06f),
                        size = Size(w * 0.34f, h * 0.88f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFFFFF),
                        topLeft = Offset(w * 0.48f, h * 0.06f),
                        size = Size(w * 0.46f, h * 0.88f),
                        cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
                    )
                    // Center vertical spiral spine + metallic rings
                    drawLine(
                        color = Color(0xFF20242A),
                        start = Offset(w * 0.49f, h * 0.06f),
                        end = Offset(w * 0.49f, h * 0.94f),
                        strokeWidth = w * 0.03f
                    )
                    for (r in 0..4) {
                        val ry = h * (0.17f + r * 0.16f)
                        drawRoundRect(
                            color = Color(0xFF2B3038),
                            topLeft = Offset(w * 0.41f, ry),
                            size = Size(w * 0.16f, h * 0.045f),
                            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                        )
                    }
                    // Dark folded bottom-right badge matching GroovyNotes icon
                    drawCircle(
                        color = Color(0xFF1A1E24),
                        radius = w * 0.15f,
                        center = Offset(w * 0.77f, h * 0.77f)
                    )
                    drawCircle(
                        color = Color(0xFF00D65B),
                        radius = w * 0.06f,
                        center = Offset(w * 0.77f, h * 0.77f)
                    )
                }

                PlayBookAppId.MEDIA -> {
                    // Glossy optical PlayBook Media camera/music aperture ring
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF2F3542), Color(0xFF141820))),
                        size = Size(w, h * 0.96f),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                    val cx = w / 2f
                    val cy = h * 0.48f
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(Color(0xFF00C6FF), Color(0xFF8E44AD), Color(0xFFE84393), Color(0xFFF39C12), Color(0xFF00C6FF))
                        ),
                        radius = w * 0.34f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.11f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF284B6E), Color(0xFF0A0F18))),
                        radius = w * 0.24f,
                        center = Offset(cx, cy)
                    )
                    // Play triangle inside lens
                    val tri = Path().apply {
                        moveTo(cx - w * 0.07f, cy - h * 0.11f)
                        lineTo(cx + w * 0.12f, cy)
                        lineTo(cx - w * 0.07f, cy + h * 0.11f)
                        close()
                    }
                    drawPath(path = tri, color = Color.White)
                }

                PlayBookAppId.FILES -> {
                    // Glossy 3D metallic PlayBook blue folder with white document peeking out
                    val tab = Path().apply {
                        moveTo(w * 0.08f, h * 0.28f)
                        lineTo(w * 0.08f, h * 0.17f)
                        lineTo(w * 0.40f, h * 0.17f)
                        lineTo(w * 0.48f, h * 0.26f)
                        lineTo(w * 0.92f, h * 0.26f)
                        lineTo(w * 0.92f, h * 0.84f)
                        lineTo(w * 0.08f, h * 0.84f)
                        close()
                    }
                    drawPath(path = tab, color = Color(0xFF155E99))
                    // Crisp white sheet peeking out
                    drawRoundRect(
                        color = Color(0xFFF5F8FB),
                        topLeft = Offset(w * 0.16f, h * 0.24f),
                        size = Size(w * 0.68f, h * 0.22f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    // Glossy front metallic-blue flap
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4BB4F5), Color(0xFF1E7CC8), Color(0xFF12528A))),
                        topLeft = Offset(w * 0.06f, h * 0.33f),
                        size = Size(w * 0.88f, h * 0.55f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(w * 0.12f, h * 0.35f),
                        end = Offset(w * 0.88f, h * 0.35f),
                        strokeWidth = 2f
                    )
                }

                PlayBookAppId.BROWSER -> {
                    // Iconic glossy 3D royal-blue PlayBook Web Globe with silver meridians & compass ring
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = w * 0.46f
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.42f),
                        radius = r,
                        center = Offset(cx, cy + h * 0.03f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF66D9FF), Color(0xFF1683D8), Color(0xFF0A4380)),
                            center = Offset(cx - r * 0.28f, cy - r * 0.28f),
                            radius = r * 1.35f
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    // Latitude & longitude silver arcs
                    drawOval(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(cx - r * 0.48f, cy - r),
                        size = Size(r * 0.96f, r * 2f),
                        style = Stroke(width = w * 0.032f)
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(cx - r, cy),
                        end = Offset(cx + r, cy),
                        strokeWidth = w * 0.032f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.40f),
                        start = Offset(cx - r * 0.86f, cy - r * 0.45f),
                        end = Offset(cx + r * 0.86f, cy - r * 0.45f),
                        strokeWidth = w * 0.025f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.40f),
                        start = Offset(cx - r * 0.86f, cy + r * 0.45f),
                        end = Offset(cx + r * 0.86f, cy + r * 0.45f),
                        strokeWidth = w * 0.025f
                    )
                    // Glossy chrome outer ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.04f)
                    )
                }
            }
}
