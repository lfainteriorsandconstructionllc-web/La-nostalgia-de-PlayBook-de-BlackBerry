package com.lfa.bbplaybook.designsystem

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * Full clean-room catalog of 19 iconic BlackBerry PlayBook OS 2.1 native application icons,
 * modeled directly from real PlayBook Tablet OS 2.1 hardware & UI guidelines.
 */
enum class PlayBookNativeIconId(
    val defaultTitle: String,
    val targetBuiltInApp: PlayBookAppId?,
    val categories: Set<PlayBookTrayCategory>
) {
    BROWSER(
        defaultTitle = "Navegador",
        targetBuiltInApp = PlayBookAppId.BROWSER,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    MESSAGES(
        defaultTitle = "Mensajes",
        targetBuiltInApp = PlayBookAppId.MESSAGES,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CALENDAR(
        defaultTitle = "Calendario",
        targetBuiltInApp = PlayBookAppId.CALENDAR,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CONTACTS(
        defaultTitle = "Contactos",
        targetBuiltInApp = PlayBookAppId.CONTACTS,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CALCULATOR(
        defaultTitle = "Calculadora",
        targetBuiltInApp = PlayBookAppId.CALCULATOR,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    CLOCK(
        defaultTitle = "Reloj",
        targetBuiltInApp = PlayBookAppId.CLOCK,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    NOTES(
        defaultTitle = "GroovyNotes",
        targetBuiltInApp = PlayBookAppId.NOTES,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES)
    ),
    PICTURES(
        defaultTitle = "Imágenes",
        targetBuiltInApp = PlayBookAppId.MEDIA,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA, PlayBookTrayCategory.FAVORITES)
    ),
    MUSIC(
        defaultTitle = "Música",
        targetBuiltInApp = PlayBookAppId.MEDIA,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA)
    ),
    VIDEOS(
        defaultTitle = "Videos",
        targetBuiltInApp = PlayBookAppId.MEDIA,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA)
    ),
    VIDEO_CAMERA(
        defaultTitle = "Video Camera",
        targetBuiltInApp = PlayBookAppId.MEDIA,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA, PlayBookTrayCategory.FAVORITES)
    ),
    BLACKBERRY_WORLD(
        defaultTitle = "BlackBerry World",
        targetBuiltInApp = PlayBookAppId.BROWSER,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.FAVORITES, PlayBookTrayCategory.GAMES)
    ),
    DOCS_TO_GO(
        defaultTitle = "Docs To Go",
        targetBuiltInApp = PlayBookAppId.FILES,
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    PRINT_TO_GO(
        defaultTitle = "Print To Go",
        targetBuiltInApp = PlayBookAppId.FILES,
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    VOICE_NOTES(
        defaultTitle = "Notas de Voz",
        targetBuiltInApp = PlayBookAppId.NOTES,
        categories = setOf(PlayBookTrayCategory.ALL, PlayBookTrayCategory.MEDIA)
    ),
    WEATHER(
        defaultTitle = "Clima",
        targetBuiltInApp = PlayBookAppId.BROWSER,
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    BB_BRIDGE(
        defaultTitle = "BB Bridge",
        targetBuiltInApp = null,
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    FILES(
        defaultTitle = "Archivos",
        targetBuiltInApp = PlayBookAppId.FILES,
        categories = setOf(PlayBookTrayCategory.ALL)
    ),
    SETTINGS(
        defaultTitle = "Configuración",
        targetBuiltInApp = null,
        categories = setOf(PlayBookTrayCategory.ALL)
    )
}

fun PlayBookAppId.toNativeIconId(): PlayBookNativeIconId = when (this) {
    PlayBookAppId.CALCULATOR -> PlayBookNativeIconId.CALCULATOR
    PlayBookAppId.CLOCK -> PlayBookNativeIconId.CLOCK
    PlayBookAppId.CALENDAR -> PlayBookNativeIconId.CALENDAR
    PlayBookAppId.MESSAGES -> PlayBookNativeIconId.MESSAGES
    PlayBookAppId.CONTACTS -> PlayBookNativeIconId.CONTACTS
    PlayBookAppId.NOTES -> PlayBookNativeIconId.NOTES
    PlayBookAppId.MEDIA -> PlayBookNativeIconId.PICTURES
    PlayBookAppId.FILES -> PlayBookNativeIconId.FILES
    PlayBookAppId.BROWSER -> PlayBookNativeIconId.BROWSER
}

/**
 * Matches standard Android system apps (Camera, Gallery, Calculator, Clock, Calendar, Files,
 * Contacts, Settings, Play Store, Browser, Recorder, Weather, Docs) to an optional 3D PlayBook native icon skin.
 */
fun resolveNativePlayBookSkin(packageName: String, label: String): PlayBookNativeIconId? {
    val pkg = packageName.lowercase()
    val lbl = label.lowercase()
    return when {
        pkg == "com.android.vending" -> PlayBookNativeIconId.BLACKBERRY_WORLD
        pkg.contains("deskclock") || pkg.endsWith(".clock") || lbl == "reloj" || lbl == "clock" -> PlayBookNativeIconId.CLOCK
        pkg.contains("calculator") || lbl == "calculadora" || lbl == "calculator" -> PlayBookNativeIconId.CALCULATOR
        pkg.contains("calendar") || lbl == "calendario" || lbl == "calendar" -> PlayBookNativeIconId.CALENDAR
        pkg.contains("contacts") || lbl == "contactos" || lbl == "contacts" -> PlayBookNativeIconId.CONTACTS
        pkg == "com.android.settings" || lbl == "ajustes" || lbl == "configuración" || lbl == "settings" -> PlayBookNativeIconId.SETTINGS
        pkg.contains("documentsui") || pkg.contains("filemanager") || lbl == "archivos" || lbl == "files" -> PlayBookNativeIconId.FILES
        pkg.contains("camera") || lbl == "cámara" || lbl == "camera" -> PlayBookNativeIconId.VIDEO_CAMERA
        pkg.contains("gallery") || lbl == "galería" || lbl == "fotos" -> PlayBookNativeIconId.PICTURES
        pkg.contains("soundrecorder") || pkg.contains("recorder") || lbl.contains("grabadora") -> PlayBookNativeIconId.VOICE_NOTES
        pkg.contains("browser") || pkg == "org.lineageos.jelly" || lbl == "navegador" -> PlayBookNativeIconId.BROWSER
        pkg.contains("messaging") || pkg.contains("mms") || lbl == "mensajes" -> PlayBookNativeIconId.MESSAGES
        pkg.contains("music") && (pkg.startsWith("com.android.") || pkg.startsWith("org.lineageos.")) -> PlayBookNativeIconId.MUSIC
        pkg.contains("weather") || lbl == "clima" -> PlayBookNativeIconId.WEATHER
        else -> null
    }
}

private val NativeIconBitmapCache = LruCache<String, ImageBitmap>(96)

@Composable
fun PlayBookBespokeIcon(
    appId: PlayBookAppId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    PlayBookNativeIcon(
        iconId = appId.toNativeIconId(),
        size = size,
        modifier = modifier
    )
}

@Composable
fun PlayBookNativeIcon(
    iconId: PlayBookNativeIconId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sizePx = with(density) { size.roundToPx().coerceIn(16, 256) }
    val todayNum = remember { LocalDate.now().dayOfMonth.toString() }
    val cachedBitmap = remember(iconId, sizePx) {
        val key = "${iconId.name}_v2_$sizePx"
        NativeIconBitmapCache.get(key) ?: bakeNativeIconBitmap(iconId, sizePx, density).also {
            NativeIconBitmapCache.put(key, it)
        }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = cachedBitmap,
            contentDescription = iconId.defaultTitle,
            modifier = Modifier.fillMaxSize()
        )
        if (iconId == PlayBookNativeIconId.CALENDAR) {
            Text(
                text = todayNum,
                fontSize = (size.value * 0.43f).sp,
                lineHeight = (size.value * 0.45f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1A1F26),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = size * 0.11f)
            )
        } else if (iconId == PlayBookNativeIconId.MESSAGES) {
            Text(
                text = "@",
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF20252C),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = (-size * 0.01f), y = size * 0.05f)
            )
        }
    }
}

private fun bakeNativeIconBitmap(
    iconId: PlayBookNativeIconId,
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
        drawNativePlayBookIconVector(iconId)
    }
    return bmp
}

private fun DrawScope.drawNativePlayBookIconVector(iconId: PlayBookNativeIconId) {
    val w = this.size.width
    val h = this.size.height
    val cr = w * 0.20f

    when (iconId) {
        PlayBookNativeIconId.BROWSER -> {
            // 1:1 Real PlayBook Browser Globe + 3D Curved Cyan Arrow (01 & 04 real photos)
            val cx = w * 0.50f
            val cy = h * 0.49f
            val r = w * 0.44f
            // Drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.48f),
                radius = r * 1.02f,
                center = Offset(cx, cy + h * 0.045f)
            )
            // Deep ocean glossy sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF96EEFF),
                        Color(0xFF1BA3EC),
                        Color(0xFF0A5AA8),
                        Color(0xFF062C5E)
                    ),
                    center = Offset(cx - r * 0.28f, cy - r * 0.32f),
                    radius = r * 1.42f
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            // Sculpted light-cyan continents (Americas left, Eurasia/Africa right)
            val americas = Path().apply {
                moveTo(cx - r * 0.62f, cy - r * 0.44f)
                cubicTo(cx - r * 0.28f, cy - r * 0.56f, cx - r * 0.14f, cy - r * 0.22f, cx - r * 0.30f, cy - r * 0.05f)
                cubicTo(cx - r * 0.10f, cy + r * 0.12f, cx - r * 0.16f, cy + r * 0.56f, cx - r * 0.38f, cy + r * 0.64f)
                cubicTo(cx - r * 0.54f, cy + r * 0.38f, cx - r * 0.72f, cy - r * 0.08f, cx - r * 0.62f, cy - r * 0.44f)
                close()
            }
            drawPath(
                path = americas,
                brush = Brush.verticalGradient(listOf(Color(0xFFB5F7FF), Color(0xFF4AD0F5))),
                alpha = 0.72f
            )
            val eurasia = Path().apply {
                moveTo(cx + r * 0.08f, cy - r * 0.56f)
                cubicTo(cx + r * 0.54f, cy - r * 0.52f, cx + r * 0.74f, cy - r * 0.14f, cx + r * 0.52f, cy + r * 0.18f)
                cubicTo(cx + r * 0.32f, cy + r * 0.24f, cx + r * 0.14f, cy - r * 0.08f, cx + r * 0.08f, cy - r * 0.56f)
                close()
            }
            drawPath(
                path = eurasia,
                brush = Brush.verticalGradient(listOf(Color(0xFFC2F9FF), Color(0xFF53D2F7))),
                alpha = 0.66f
            )
            // Upper glass dome highlight
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.04f))
                ),
                topLeft = Offset(cx - r * 0.68f, cy - r * 0.90f),
                size = Size(r * 1.36f, r * 0.84f)
            )
            // Iconic PlayBook 3D swooshing cyan-blue arrow wrapping bottom-left -> center-right!
            val arrowShadow = Path().apply {
                moveTo(cx - r * 0.88f, cy + r * 0.50f)
                cubicTo(cx - r * 0.48f, cy + r * 0.76f, cx + r * 0.02f, cy + r * 0.58f, cx + r * 0.24f, cy + r * 0.24f)
                lineTo(cx + r * 0.04f, cy + r * 0.12f)
                lineTo(cx + r * 0.58f, cy - r * 0.08f)
                lineTo(cx + r * 0.52f, cy + r * 0.48f)
                lineTo(cx + r * 0.36f, cy + r * 0.36f)
                cubicTo(cx + r * 0.06f, cy + r * 0.82f, cx - r * 0.52f, cy + r * 0.94f, cx - r * 0.88f, cy + r * 0.50f)
                close()
            }
            drawPath(path = arrowShadow, color = Color(0xFF032044).copy(alpha = 0.55f))
            val arrowBody = Path().apply {
                moveTo(cx - r * 0.90f, cy + r * 0.44f)
                cubicTo(cx - r * 0.48f, cy + r * 0.70f, cx + r * 0.02f, cy + r * 0.52f, cx + r * 0.24f, cy + r * 0.18f)
                lineTo(cx + r * 0.04f, cy + r * 0.06f)
                lineTo(cx + r * 0.58f, cy - r * 0.14f)
                lineTo(cx + r * 0.52f, cy + r * 0.42f)
                lineTo(cx + r * 0.36f, cy + r * 0.30f)
                cubicTo(cx + r * 0.06f, cy + r * 0.76f, cx - r * 0.52f, cy + r * 0.88f, cx - r * 0.90f, cy + r * 0.44f)
                close()
            }
            drawPath(
                path = arrowBody,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0A64BA), Color(0xFF28C4FF), Color(0xFFB5F6FF)),
                    start = Offset(cx - r * 0.85f, cy + r * 0.70f),
                    end = Offset(cx + r * 0.58f, cy - r * 0.14f)
                )
            )
            drawPath(
                path = arrowBody,
                color = Color.White.copy(alpha = 0.75f),
                style = Stroke(width = w * 0.018f, join = StrokeJoin.Round)
            )
        }

        PlayBookNativeIconId.MESSAGES -> {
            // 1:1 Real PlayBook fanned white paper envelopes with @ (01_launcher_carpeta_offices.jpg)
            rotate(degrees = 7f, pivot = Offset(w * 0.54f, h * 0.48f)) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.38f),
                    topLeft = Offset(w * 0.16f, h * 0.17f),
                    size = Size(w * 0.72f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF6F9FC), Color(0xFFD5DEE8))),
                    topLeft = Offset(w * 0.15f, h * 0.14f),
                    size = Size(w * 0.72f, h * 0.58f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
            }
            rotate(degrees = -4.5f, pivot = Offset(w * 0.48f, h * 0.56f)) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.44f),
                    topLeft = Offset(w * 0.09f, h * 0.27f),
                    size = Size(w * 0.80f, h * 0.61f),
                    cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE9EFF5))),
                    topLeft = Offset(w * 0.08f, h * 0.24f),
                    size = Size(w * 0.80f, h * 0.61f),
                    cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
                )
                // Subtle envelope V-flap crease
                val flap = Path().apply {
                    moveTo(w * 0.11f, h * 0.27f)
                    lineTo(w * 0.48f, h * 0.51f)
                    lineTo(w * 0.85f, h * 0.27f)
                }
                drawPath(
                    path = flap,
                    color = Color(0xFFC8D3DF),
                    style = Stroke(width = w * 0.018f, join = StrokeJoin.Round)
                )
                drawRoundRect(
                    color = Color(0xFF9BA7B6),
                    topLeft = Offset(w * 0.08f, h * 0.24f),
                    size = Size(w * 0.80f, h * 0.61f),
                    cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
                    style = Stroke(width = 1.2f)
                )
            }
        }

        PlayBookNativeIconId.CALENDAR -> {
            // 1:1 Real PlayBook green-header desk calendar (01_launcher_carpeta_offices.jpg)
            val rad = CornerRadius(w * 0.13f, w * 0.13f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.48f),
                topLeft = Offset(w * 0.08f, h * 0.09f),
                size = Size(w * 0.84f, h * 0.87f),
                cornerRadius = rad
            )
            // Stacked lower pages hint
            drawRoundRect(
                color = Color(0xFFBCC6D2),
                topLeft = Offset(w * 0.08f, h * 0.08f),
                size = Size(w * 0.84f, h * 0.86f),
                cornerRadius = rad
            )
            // Main crisp white tear-off sheet
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F6F9), Color(0xFFE2E8F0))),
                topLeft = Offset(w * 0.08f, h * 0.05f),
                size = Size(w * 0.84f, h * 0.86f),
                cornerRadius = rad
            )
            // Glossy emerald-lime PlayBook top band
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF7BE858), Color(0xFF36BD3D), Color(0xFF1E932B))),
                topLeft = Offset(w * 0.08f, h * 0.05f),
                size = Size(w * 0.84f, h * 0.24f),
                cornerRadius = rad
            )
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF34B83B), Color(0xFF1E932B))),
                topLeft = Offset(w * 0.08f, h * 0.18f),
                size = Size(w * 0.84f, h * 0.11f)
            )
            // Subtle diagonal sheen lines on green header
            for (i in 0..5) {
                val sx = w * (0.14f + i * 0.13f)
                drawLine(
                    color = Color.White.copy(alpha = 0.20f),
                    start = Offset(sx, h * 0.06f),
                    end = Offset(sx - w * 0.07f, h * 0.28f),
                    strokeWidth = w * 0.024f
                )
            }
            drawRoundRect(
                color = Color(0xFF8C97A4),
                topLeft = Offset(w * 0.08f, h * 0.05f),
                size = Size(w * 0.84f, h * 0.86f),
                cornerRadius = rad,
                style = Stroke(width = 1.2f)
            )
        }

        PlayBookNativeIconId.CONTACTS -> {
            // 1:1 Real PlayBook dark hardcover Contacts book with 3D white page edges & cyan avatar (01 photo)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.52f),
                topLeft = Offset(w * 0.14f, h * 0.08f),
                size = Size(w * 0.74f, h * 0.88f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )
            // White stacked pages visible on top & right edge (3D book block)
            drawRoundRect(
                color = Color(0xFFF2F6FA),
                topLeft = Offset(w * 0.17f, h * 0.04f),
                size = Size(w * 0.71f, h * 0.87f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            // Dark charcoal front leather cover
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF424A56), Color(0xFF252B34), Color(0xFF151920)),
                    start = Offset(w * 0.14f, h * 0.07f),
                    end = Offset(w * 0.84f, h * 0.94f)
                ),
                topLeft = Offset(w * 0.14f, h * 0.08f),
                size = Size(w * 0.70f, h * 0.86f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            // Left spine groove
            drawLine(
                color = Color.Black.copy(alpha = 0.60f),
                start = Offset(w * 0.22f, h * 0.09f),
                end = Offset(w * 0.22f, h * 0.93f),
                strokeWidth = w * 0.025f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(w * 0.24f, h * 0.09f),
                end = Offset(w * 0.24f, h * 0.93f),
                strokeWidth = w * 0.014f
            )
            // Glowing cyan user silhouette
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFF6AE3FF), Color(0xFF009EE0))),
                radius = w * 0.125f,
                center = Offset(w * 0.52f, h * 0.42f)
            )
            val shoulders = Path().apply {
                moveTo(w * 0.31f, h * 0.77f)
                cubicTo(w * 0.31f, h * 0.56f, w * 0.73f, h * 0.56f, w * 0.73f, h * 0.77f)
                close()
            }
            drawPath(
                path = shoulders,
                brush = Brush.verticalGradient(listOf(Color(0xFF4CD6FF), Color(0xFF0084C4)))
            )
        }

        PlayBookNativeIconId.CALCULATOR -> {
            // 1:1 Real PlayBook Calculator icon (01 & 04 real photos)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.50f),
                topLeft = Offset(w * 0.12f, h * 0.06f),
                size = Size(w * 0.76f, h * 0.91f),
                cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFE3E8EF), Color(0xFFAEB7C3), Color(0xFF707884))
                ),
                topLeft = Offset(w * 0.12f, h * 0.03f),
                size = Size(w * 0.76f, h * 0.92f),
                cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(w * 0.125f, h * 0.035f),
                size = Size(w * 0.75f, h * 0.91f),
                cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                style = Stroke(width = 1.3f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF3E3531), Color(0xFF241E1B))),
                topLeft = Offset(w * 0.19f, h * 0.11f),
                size = Size(w * 0.62f, h * 0.19f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            val padX = w * 0.19f
            val startY = h * 0.36f
            val gap = w * 0.032f
            val kw = (w * 0.62f - gap * 3f) / 4f
            val kh = (h * 0.51f - gap * 3f) / 4f
            for (r in 0 until 4) {
                for (c in 0 until 4) {
                    if (c == 3 && (r == 2 || r == 3)) continue
                    val keyColor = when {
                        r == 0 && c == 3 -> Color(0xFFF45627)
                        r == 0 -> Color(0xFF00B2F0)
                        c == 3 -> Color(0xFFB5C0CA)
                        else -> Color(0xFFFAFBFD)
                    }
                    drawRoundRect(
                        color = keyColor,
                        topLeft = Offset(padX + c * (kw + gap), startY + r * (kh + gap)),
                        size = Size(kw, kh),
                        cornerRadius = CornerRadius(w * 0.028f, w * 0.028f)
                    )
                }
            }
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF06BCFC), Color(0xFF0078BA))),
                topLeft = Offset(padX + 3 * (kw + gap), startY + 2 * (kh + gap)),
                size = Size(kw, kh * 2f + gap),
                cornerRadius = CornerRadius(w * 0.028f, w * 0.028f)
            )
        }

        PlayBookNativeIconId.CLOCK -> {
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.46f
            drawCircle(color = Color.Black.copy(alpha = 0.48f), radius = r, center = Offset(cx, cy + h * 0.035f))
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFF6F9FC), Color(0xFFA4AEBC), Color(0xFF454E5A), Color(0xFFDCE3EC)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF252C37), Color(0xFF0A0D12)),
                    center = Offset(cx, cy - r * 0.22f),
                    radius = r * 0.9f
                ),
                radius = r * 0.82f,
                center = Offset(cx, cy)
            )
            for (i in 0 until 12) {
                val angle = (i * 30.0 - 90.0) * PI / 180.0
                val inner = if (i % 3 == 0) r * 0.57f else r * 0.66f
                val outer = r * 0.75f
                drawLine(
                    color = if (i % 3 == 0) Color.White else Color(0xFF9BA7B6),
                    start = Offset(cx + (cos(angle) * inner).toFloat(), cy + (sin(angle) * inner).toFloat()),
                    end = Offset(cx + (cos(angle) * outer).toFloat(), cy + (sin(angle) * outer).toFloat()),
                    strokeWidth = if (i % 3 == 0) w * 0.045f else w * 0.024f,
                    cap = StrokeCap.Round
                )
            }
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx - r * 0.34f, cy - r * 0.24f),
                strokeWidth = w * 0.065f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy),
                end = Offset(cx + r * 0.44f, cy - r * 0.34f),
                strokeWidth = w * 0.048f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF00B8F5),
                start = Offset(cx - r * 0.14f, cy + r * 0.16f),
                end = Offset(cx + r * 0.46f, cy + r * 0.30f),
                strokeWidth = w * 0.025f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color(0xFF00B8F5), radius = w * 0.055f, center = Offset(cx, cy))
        }

        PlayBookNativeIconId.NOTES -> {
            // 1:1 GroovyNotes / Memo spiral notebook (01_launcher_carpeta_offices.jpg)
            val tabColors = listOf(
                Color(0xFFF57C20),
                Color(0xFF66C2FF),
                Color(0xFFF0468C),
                Color(0xFF00D65B)
            )
            tabColors.forEachIndexed { idx, col ->
                drawRoundRect(
                    color = col,
                    topLeft = Offset(w * 0.05f, h * (0.12f + idx * 0.18f)),
                    size = Size(w * 0.17f, h * 0.15f),
                    cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
                )
            }
            drawRoundRect(
                color = Color(0xFFF5E5C0),
                topLeft = Offset(w * 0.16f, h * 0.06f),
                size = Size(w * 0.34f, h * 0.88f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.48f, h * 0.06f),
                size = Size(w * 0.45f, h * 0.88f),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
            )
            drawLine(
                color = Color(0xFF20242A),
                start = Offset(w * 0.49f, h * 0.06f),
                end = Offset(w * 0.49f, h * 0.94f),
                strokeWidth = w * 0.028f
            )
            for (r in 0..4) {
                val ry = h * (0.16f + r * 0.16f)
                drawRoundRect(
                    color = Color(0xFF2B3038),
                    topLeft = Offset(w * 0.41f, ry),
                    size = Size(w * 0.16f, h * 0.045f),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
            }
            drawCircle(color = Color(0xFF1A1E24), radius = w * 0.15f, center = Offset(w * 0.77f, h * 0.77f))
            drawCircle(color = Color(0xFF8BE858), radius = w * 0.065f, center = Offset(w * 0.77f, h * 0.77f))
        }

        PlayBookNativeIconId.VIDEO_CAMERA -> {
            // 1:1 Real PlayBook "Video Camera" brushed silver camcorder body (01 & 04 real photos!)
            val rad = CornerRadius(w * 0.10f, w * 0.10f)
            // Shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.50f),
                topLeft = Offset(w * 0.08f, h * 0.21f),
                size = Size(w * 0.84f, h * 0.65f),
                cornerRadius = rad
            )
            // Top shutter rocker button
            drawRoundRect(
                color = Color(0xFFD5DCE4),
                topLeft = Offset(w * 0.56f, h * 0.13f),
                size = Size(w * 0.22f, h * 0.08f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
            // Main horizontal brushed silver-white camera chassis
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFFFBFDFF), Color(0xFFDDE3EC), Color(0xFFA7B1BE))
                ),
                topLeft = Offset(w * 0.08f, h * 0.18f),
                size = Size(w * 0.84f, h * 0.64f),
                cornerRadius = rad
            )
            // Side grip seam lines matching PlayBook camcorder engraving
            drawLine(
                color = Color(0xFF7D8794),
                start = Offset(w * 0.46f, h * 0.19f),
                end = Offset(w * 0.46f, h * 0.81f),
                strokeWidth = w * 0.018f
            )
            drawLine(
                color = Color(0xFF7D8794),
                start = Offset(w * 0.46f, h * 0.36f),
                end = Offset(w * 0.91f, h * 0.36f),
                strokeWidth = w * 0.018f
            )
            // Top-left recessed dark rectangular optical lens housing
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2D333D), Color(0xFF11151B))),
                topLeft = Offset(w * 0.15f, h * 0.26f),
                size = Size(w * 0.24f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF66D9FF), Color(0xFF103454))),
                radius = w * 0.065f,
                center = Offset(w * 0.27f, h * 0.37f)
            )
            // Top-right small indicator slots
            drawRoundRect(
                color = Color(0xFF2B313A),
                topLeft = Offset(w * 0.54f, h * 0.24f),
                size = Size(w * 0.10f, h * 0.045f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFF2B313A),
                topLeft = Offset(w * 0.70f, h * 0.24f),
                size = Size(w * 0.12f, h * 0.045f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            // Signature bottom-right green LED recording badge
            drawCircle(
                color = Color.White,
                radius = w * 0.095f,
                center = Offset(w * 0.76f, h * 0.67f)
            )
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFF6AE85B), Color(0xFF229E32))),
                radius = w * 0.072f,
                center = Offset(w * 0.76f, h * 0.67f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.80f),
                topLeft = Offset(w * 0.085f, h * 0.185f),
                size = Size(w * 0.83f, h * 0.63f),
                cornerRadius = rad,
                style = Stroke(width = 1.3f)
            )
        }

        PlayBookNativeIconId.BLACKBERRY_WORLD -> {
            // 1:1 Real PlayBook "BlackBerry World" chrome ring + 7 white pips medallion (01 & 04 real photos!)
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.45f
            drawCircle(color = Color.Black.copy(alpha = 0.50f), radius = r, center = Offset(cx, cy + h * 0.04f))
            // Outer gleaming chrome ring
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFFFFFFF), Color(0xFFABB4C0), Color(0xFF47505C), Color(0xFFE7EDF4)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            // Inner glossy charcoal-slate glass sphere
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF58616E), Color(0xFF282E37), Color(0xFF12151B)),
                    center = Offset(cx - r * 0.2f, cy - r * 0.3f),
                    radius = r * 1.15f
                ),
                radius = r * 0.84f,
                center = Offset(cx, cy)
            )
            // Upper glass reflection crescent
            drawOval(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
                ),
                topLeft = Offset(cx - r * 0.62f, cy - r * 0.78f),
                size = Size(r * 1.24f, r * 0.68f)
            )
            // Iconic 7 crisp white BlackBerry pips
            val pw = w * 0.125f
            val ph = h * 0.085f
            val pips = listOf(
                Offset(cx - r * 0.44f, cy - r * 0.20f),
                Offset(cx - r * 0.48f, cy + r * 0.12f),
                Offset(cx - r * 0.10f, cy - r * 0.34f),
                Offset(cx - r * 0.14f, cy - r * 0.02f),
                Offset(cx - r * 0.18f, cy + r * 0.30f),
                Offset(cx + r * 0.24f, cy - r * 0.16f),
                Offset(cx + r * 0.20f, cy + r * 0.16f)
            )
            pips.forEach { pt ->
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(pt.x - pw / 2f, pt.y - ph / 2f),
                    size = Size(pw, ph),
                    cornerRadius = CornerRadius(ph * 0.45f, ph * 0.45f)
                )
            }
        }

        PlayBookNativeIconId.PICTURES -> {
            // Classic PlayBook OS 2.1 Pictures: Stack of glossy white-framed landscape photos
            rotate(degrees = -7f, pivot = Offset(w * 0.5f, h * 0.5f)) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.40f),
                    topLeft = Offset(w * 0.12f, h * 0.18f),
                    size = Size(w * 0.74f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                drawRoundRect(
                    color = Color(0xFFE7EDF4),
                    topLeft = Offset(w * 0.11f, h * 0.15f),
                    size = Size(w * 0.74f, h * 0.64f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
            }
            rotate(degrees = 4f, pivot = Offset(w * 0.52f, h * 0.54f)) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.11f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.65f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(w * 0.10f, h * 0.19f),
                    size = Size(w * 0.80f, h * 0.65f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                // Inner sky
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1A8CE8), Color(0xFF7BE0FF))),
                    topLeft = Offset(w * 0.15f, h * 0.24f),
                    size = Size(w * 0.70f, h * 0.53f)
                )
                // Golden sun
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFF4A3), Color(0xFFFFB319))),
                    radius = w * 0.085f,
                    center = Offset(w * 0.68f, h * 0.37f)
                )
                // Rolling emerald hills
                val hills = Path().apply {
                    moveTo(w * 0.15f, h * 0.60f)
                    cubicTo(w * 0.32f, h * 0.46f, w * 0.50f, h * 0.52f, w * 0.62f, h * 0.62f)
                    cubicTo(w * 0.72f, h * 0.52f, w * 0.80f, h * 0.54f, w * 0.85f, h * 0.60f)
                    lineTo(w * 0.85f, h * 0.77f)
                    lineTo(w * 0.15f, h * 0.77f)
                    close()
                }
                drawPath(
                    path = hills,
                    brush = Brush.verticalGradient(listOf(Color(0xFF56D84E), Color(0xFF1C8728)))
                )
            }
        }

        PlayBookNativeIconId.MUSIC -> {
            // Classic PlayBook OS 2.1 Music: Brushed dark-titanium circular speaker cone + glowing cyan eighth-note
            val cx = w / 2f
            val cy = h / 2f
            val r = w * 0.45f
            drawCircle(color = Color.Black.copy(alpha = 0.48f), radius = r, center = Offset(cx, cy + h * 0.04f))
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color(0xFFE6ECF4), Color(0xFF7A8696), Color(0xFF313842), Color(0xFFCBD4E0)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF1F4E78), Color(0xFF0E233A), Color(0xFF090D14)),
                    center = Offset(cx - r * 0.15f, cy - r * 0.2f),
                    radius = r * 0.95f
                ),
                radius = r * 0.84f,
                center = Offset(cx, cy)
            )
            // Beamed musical note ♫ in glossy cyan-white
            val noteBrush = Brush.verticalGradient(listOf(Color(0xFFB5F5FF), Color(0xFF08B6F5)))
            drawOval(
                brush = noteBrush,
                topLeft = Offset(w * 0.25f, h * 0.56f),
                size = Size(w * 0.17f, h * 0.13f)
            )
            drawOval(
                brush = noteBrush,
                topLeft = Offset(w * 0.53f, h * 0.51f),
                size = Size(w * 0.17f, h * 0.13f)
            )
            drawRect(brush = noteBrush, topLeft = Offset(w * 0.38f, h * 0.30f), size = Size(w * 0.045f, h * 0.32f))
            drawRect(brush = noteBrush, topLeft = Offset(w * 0.66f, h * 0.25f), size = Size(w * 0.045f, h * 0.32f))
            val beam = Path().apply {
                moveTo(w * 0.38f, h * 0.30f)
                lineTo(w * 0.705f, h * 0.24f)
                lineTo(w * 0.705f, h * 0.33f)
                lineTo(w * 0.38f, h * 0.39f)
                close()
            }
            drawPath(path = beam, brush = noteBrush)
        }

        PlayBookNativeIconId.VIDEOS -> {
            // Classic PlayBook OS 2.1 Videos: Glossy slate cinema clapperboard with diagonal silver stripes & cyan play
            val rad = CornerRadius(w * 0.10f, w * 0.10f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.50f),
                topLeft = Offset(w * 0.08f, h * 0.15f),
                size = Size(w * 0.84f, h * 0.76f),
                cornerRadius = rad
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2E3642), Color(0xFF141920))),
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, h * 0.76f),
                cornerRadius = rad
            )
            // Top clapper bar with silver diagonal stripes
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE5ECF4), Color(0xFFAEB8C6))),
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, h * 0.20f),
                cornerRadius = rad
            )
            for (i in 0..3) {
                val sx = w * (0.18f + i * 0.20f)
                val stripe = Path().apply {
                    moveTo(sx, h * 0.12f)
                    lineTo(sx + w * 0.10f, h * 0.12f)
                    lineTo(sx + w * 0.03f, h * 0.32f)
                    lineTo(sx - w * 0.07f, h * 0.32f)
                    close()
                }
                drawPath(path = stripe, color = Color(0xFF1B2028))
            }
            // Glowing cyan play triangle
            val tri = Path().apply {
                moveTo(w * 0.41f, h * 0.44f)
                lineTo(w * 0.65f, h * 0.58f)
                lineTo(w * 0.41f, h * 0.72f)
                close()
            }
            drawPath(
                path = tri,
                brush = Brush.verticalGradient(listOf(Color(0xFF6AE3FF), Color(0xFF0096D8)))
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, h * 0.76f),
                cornerRadius = rad,
                style = Stroke(width = 1.2f)
            )
        }

        PlayBookNativeIconId.DOCS_TO_GO -> {
            // 1:1 Real PlayBook "Docs To Go" 3 overlapping glossy tiles: Orange top, Green bottom-left, Cyan bottom-right (01 photo!)
            fun drawDocTile(x: Float, y: Float, sz: Float, topC: Color, botC: Color) {
                val r = CornerRadius(sz * 0.18f, sz * 0.18f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.42f),
                    topLeft = Offset(x, y + h * 0.03f),
                    size = Size(sz, sz),
                    cornerRadius = r
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(topC, botC)),
                    topLeft = Offset(x, y),
                    size = Size(sz, sz),
                    cornerRadius = r
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(x + sz * 0.06f, y + sz * 0.06f),
                    size = Size(sz * 0.88f, sz * 0.88f),
                    cornerRadius = CornerRadius(sz * 0.14f, sz * 0.14f),
                    style = Stroke(width = w * 0.028f)
                )
            }
            val s = w * 0.44f
            drawDocTile(w * 0.28f, h * 0.08f, s, Color(0xFFFFB24D), Color(0xFFD96416))
            drawDocTile(w * 0.08f, h * 0.42f, s, Color(0xFF7BE868), Color(0xFF238E38))
            drawDocTile(w * 0.46f, h * 0.44f, s, Color(0xFF66E2FF), Color(0xFF0A86CC))
        }

        PlayBookNativeIconId.PRINT_TO_GO -> {
            // 1:1 Real PlayBook "Print To Go" white sheets + dark tablet frame + curved cyan arrow (01 photo!)
            // Back staggered white paper sheets
            drawRoundRect(
                color = Color(0xFFDCE4EE),
                topLeft = Offset(w * 0.18f, h * 0.06f),
                size = Size(w * 0.56f, h * 0.62f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.12f, h * 0.12f),
                size = Size(w * 0.58f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            // Front PlayBook mini tablet screen on bottom-right
            drawRoundRect(
                color = Color(0xFF1F242D),
                topLeft = Offset(w * 0.24f, h * 0.44f),
                size = Size(w * 0.64f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF7FA4EB), Color(0xFF3B5EA8))),
                topLeft = Offset(w * 0.29f, h * 0.49f),
                size = Size(w * 0.54f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
            // Bold cyan arrow curving down into the tablet
            val arrow = Path().apply {
                moveTo(w * 0.88f, h * 0.34f)
                cubicTo(w * 0.90f, h * 0.54f, w * 0.74f, h * 0.66f, w * 0.54f, h * 0.68f)
                lineTo(w * 0.56f, h * 0.78f)
                lineTo(w * 0.36f, h * 0.64f)
                lineTo(w * 0.56f, h * 0.50f)
                lineTo(w * 0.55f, h * 0.59f)
                cubicTo(w * 0.70f, h * 0.57f, w * 0.80f, h * 0.48f, w * 0.88f, h * 0.34f)
                close()
            }
            drawPath(
                path = arrow,
                brush = Brush.linearGradient(listOf(Color(0xFF7CF0FF), Color(0xFF009CE6)))
            )
        }

        PlayBookNativeIconId.VOICE_NOTES -> {
            // Classic PlayBook OS 2.1 Voice Notes: Brushed chrome studio microphone over dark slate badge
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF353D4A), Color(0xFF161A22))),
                topLeft = Offset(w * 0.08f, h * 0.06f),
                size = Size(w * 0.84f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(w * 0.08f, h * 0.06f),
                size = Size(w * 0.84f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 1.2f)
            )
            // Silver microphone capsule
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFB5BECB), Color.White, Color(0xFF8893A2))),
                topLeft = Offset(w * 0.36f, h * 0.16f),
                size = Size(w * 0.28f, h * 0.44f),
                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
            )
            // Grille lines
            for (i in 0..3) {
                val gy = h * (0.24f + i * 0.07f)
                drawLine(
                    color = Color(0xFF47505C),
                    start = Offset(w * 0.39f, gy),
                    end = Offset(w * 0.61f, gy),
                    strokeWidth = w * 0.02f
                )
            }
            // U-cradle & stand
            drawArc(
                color = Color(0xFF00B8F5),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(w * 0.29f, h * 0.34f),
                size = Size(w * 0.42f, h * 0.36f),
                style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
            )
            drawLine(
                color = Color(0xFFD8E0EA),
                start = Offset(w * 0.50f, h * 0.70f),
                end = Offset(w * 0.50f, h * 0.82f),
                strokeWidth = w * 0.05f
            )
            drawLine(
                color = Color(0xFFD8E0EA),
                start = Offset(w * 0.36f, h * 0.82f),
                end = Offset(w * 0.64f, h * 0.82f),
                strokeWidth = w * 0.05f,
                cap = StrokeCap.Round
            )
        }

        PlayBookNativeIconId.WEATHER -> {
            // Classic PlayBook OS 2.1 AccuWeather Sun + Glossy White Cloud on Deep Sky Plaque
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2AA4F4), Color(0xFF0D5CA8))),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr)
            )
            // Golden glowing sun
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF6B0), Color(0xFFFFB81C), Color(0xFFE67E00)),
                    center = Offset(w * 0.38f, h * 0.38f),
                    radius = w * 0.25f
                ),
                radius = w * 0.21f,
                center = Offset(w * 0.38f, h * 0.38f)
            )
            // Volumetric 3D white cloud
            val cloudColor = Brush.verticalGradient(listOf(Color.White, Color(0xFFD9E6F2)))
            drawCircle(brush = cloudColor, radius = w * 0.16f, center = Offset(w * 0.44f, h * 0.58f))
            drawCircle(brush = cloudColor, radius = w * 0.20f, center = Offset(w * 0.58f, h * 0.52f))
            drawCircle(brush = cloudColor, radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.60f))
            drawRoundRect(
                brush = cloudColor,
                topLeft = Offset(w * 0.30f, h * 0.56f),
                size = Size(w * 0.54f, h * 0.18f),
                cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 1.2f)
            )
        }

        PlayBookNativeIconId.BB_BRIDGE -> {
            // Classic PlayBook OS 2.1 BlackBerry Bridge: Royal-blue badge with Tablet + Phone + glowing link arc
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF1F92E6), Color(0xFF0A4A8A))),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr)
            )
            // Tablet outline
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.18f, h * 0.26f),
                size = Size(w * 0.48f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.04f)
            )
            // Phone outline bottom-right
            drawRoundRect(
                color = Color(0xFF0B3C72),
                topLeft = Offset(w * 0.56f, h * 0.44f),
                size = Size(w * 0.24f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                color = Color(0xFF7CF0FF),
                topLeft = Offset(w * 0.56f, h * 0.44f),
                size = Size(w * 0.24f, h * 0.36f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                style = Stroke(width = w * 0.038f)
            )
            // Bridge link arc
            drawArc(
                color = Color(0xFF8CF4FF),
                startAngle = -140f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(w * 0.30f, h * 0.16f),
                size = Size(w * 0.46f, h * 0.40f),
                style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 1.2f)
            )
        }

        PlayBookNativeIconId.FILES -> {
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
            drawRoundRect(
                color = Color(0xFFF5F8FB),
                topLeft = Offset(w * 0.16f, h * 0.23f),
                size = Size(w * 0.68f, h * 0.22f),
                cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF56BEFF), Color(0xFF1E7CC8), Color(0xFF104D82))),
                topLeft = Offset(w * 0.06f, h * 0.33f),
                size = Size(w * 0.88f, h * 0.55f),
                cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.62f),
                start = Offset(w * 0.12f, h * 0.35f),
                end = Offset(w * 0.88f, h * 0.35f),
                strokeWidth = 2f
            )
        }

        PlayBookNativeIconId.SETTINGS -> {
            // Classic PlayBook OS 2.1 Brushed Steel Precision Gear on Dark Gunmetal Plaque
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF3E4654), Color(0xFF181C24))),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr)
            )
            val cx = w / 2f
            val cy = h / 2f
            val gearBrush = Brush.linearGradient(
                listOf(Color(0xFFF5F8FC), Color(0xFFA7B2C0), Color(0xFF687382), Color(0xFFE0E6EE)),
                start = Offset(cx - w * 0.3f, cy - h * 0.3f),
                end = Offset(cx + w * 0.3f, cy + h * 0.3f)
            )
            for (i in 0 until 8) {
                rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
                    drawRoundRect(
                        brush = gearBrush,
                        topLeft = Offset(cx - w * 0.065f, cy - h * 0.36f),
                        size = Size(w * 0.13f, h * 0.72f),
                        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
                    )
                }
            }
            drawCircle(brush = gearBrush, radius = w * 0.27f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF1C212A), radius = w * 0.12f, center = Offset(cx, cy))
            drawCircle(
                color = Color(0xFF00B4F0),
                radius = w * 0.12f,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.025f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.42f),
                topLeft = Offset(w * 0.07f, h * 0.06f),
                size = Size(w * 0.86f, h * 0.88f),
                cornerRadius = CornerRadius(cr, cr),
                style = Stroke(width = 1.2f)
            )
        }
    }
}
