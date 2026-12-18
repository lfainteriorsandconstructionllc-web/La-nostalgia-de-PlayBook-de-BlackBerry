package com.lfa.bbplaybook.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookColors
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PlayBookDeskAnalogClock(
    now: ZonedDateTime,
    modifier: Modifier = Modifier
) {
    val millis = now.nano / 1_000_000f
    val smoothSeconds = now.second + millis / 1000f
    val smoothMinutes = now.minute + smoothSeconds / 60f
    val smoothHours = (now.hour % 12) + smoothMinutes / 60f

    val secondAngle = smoothSeconds * 6f
    val minuteAngle = smoothMinutes * 6f
    val hourAngle = smoothHours * 30f

    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = min(size.width, size.height)
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // 1. Deep outer chassis shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(center.x, center.y + radius * 0.04f),
                    radius = radius * 1.02f
                ),
                radius = radius,
                center = Offset(center.x, center.y + radius * 0.03f)
            )

            // 2. Outer brushed gunmetal bezel ring (conic/sweep metallic sheen)
            val bezelOuterRadius = radius * 0.96f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF2D333E),
                        Color(0xFF5D6777),
                        Color(0xFF262B34),
                        Color(0xFF47505E),
                        Color(0xFF1A1E25),
                        Color(0xFF535D6C),
                        Color(0xFF2D333E)
                    ),
                    center = center
                ),
                radius = bezelOuterRadius,
                center = center
            )

            // Top specular bevel arc on outer rim
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.65f)
                    ),
                    startY = center.y - bezelOuterRadius,
                    endY = center.y + bezelOuterRadius
                ),
                radius = bezelOuterRadius - 1.5f,
                center = center,
                style = Stroke(width = 2.4f)
            )

            // 3. Recessed chamfer ring between bezel and dial
            val chamferRadius = radius * 0.875f
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0C10),
                        Color(0xFF242A33),
                        Color(0xFF434C5A)
                    ),
                    startY = center.y - chamferRadius,
                    endY = center.y + chamferRadius
                ),
                radius = chamferRadius,
                center = center
            )

            // 4. Deep obsidian-slate dial face
            val dialRadius = radius * 0.845f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1E242E),
                        Color(0xFF13171E),
                        Color(0xFF0A0C10)
                    ),
                    center = Offset(center.x, center.y - dialRadius * 0.18f),
                    radius = dialRadius * 1.15f
                ),
                radius = dialRadius,
                center = center
            )

            // Subtle top glass reflection sheen (upper hemisphere curve)
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = center.y - dialRadius,
                    endY = center.y
                ),
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = true,
                topLeft = Offset(center.x - dialRadius, center.y - dialRadius),
                size = Size(dialRadius * 2f, dialRadius * 2f)
            )

            // Concentric technical inner chapter ring
            drawCircle(
                color = Color(0xFF2B323E),
                radius = dialRadius * 0.72f,
                center = center,
                style = Stroke(width = 1.2f)
            )
            drawCircle(
                color = PlayBookColors.PlayBookCyan.copy(alpha = 0.16f),
                radius = dialRadius * 0.94f,
                center = center,
                style = Stroke(width = 1f)
            )

            // 5. Precision 60-tick chapter scale
            for (i in 0 until 60) {
                val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                val isCardinal = i % 15 == 0
                val isHour = i % 5 == 0

                val outerTickR = dialRadius * 0.91f
                val innerTickR = when {
                    isCardinal -> dialRadius * 0.75f
                    isHour -> dialRadius * 0.79f
                    else -> dialRadius * 0.855f
                }

                val start = Offset(
                    x = center.x + (cos(angleRad) * innerTickR).toFloat(),
                    y = center.y + (sin(angleRad) * innerTickR).toFloat()
                )
                val end = Offset(
                    x = center.x + (cos(angleRad) * outerTickR).toFloat(),
                    y = center.y + (sin(angleRad) * outerTickR).toFloat()
                )

                when {
                    isCardinal -> {
                        // Subtle cyan glow accent on 12, 3, 6, 9
                        drawLine(
                            color = PlayBookColors.PlayBookCyan.copy(alpha = 0.35f),
                            start = start,
                            end = end,
                            strokeWidth = (diameter * 0.024f).coerceAtLeast(4f),
                            cap = StrokeCap.Butt
                        )
                        drawLine(
                            color = Color(0xFFF3F7FC),
                            start = start,
                            end = end,
                            strokeWidth = (diameter * 0.015f).coerceAtLeast(2.6f),
                            cap = StrokeCap.Butt
                        )
                    }
                    isHour -> {
                        drawLine(
                            color = Color(0xFFD0D9E6),
                            start = start,
                            end = end,
                            strokeWidth = (diameter * 0.011f).coerceAtLeast(2f),
                            cap = StrokeCap.Round
                        )
                    }
                    else -> {
                        drawLine(
                            color = Color(0xFF4F5969),
                            start = start,
                            end = end,
                            strokeWidth = (diameter * 0.0045f).coerceAtLeast(1f),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 6. Luminous Hour Hand (with drop shadow + metallic spine)
            rotate(degrees = hourAngle, pivot = center) {
                val handLength = dialRadius * 0.50f
                val tailLength = dialRadius * 0.12f
                val handWidth = (diameter * 0.026f).coerceAtLeast(4.5f)
                // Shadow
                drawLine(
                    color = Color.Black.copy(alpha = 0.65f),
                    start = Offset(center.x + 2f, center.y + tailLength + 3f),
                    end = Offset(center.x + 2f, center.y - handLength + 3f),
                    strokeWidth = handWidth + 1.5f,
                    cap = StrokeCap.Round
                )
                // Metallic outer body
                drawLine(
                    color = Color(0xFF9BA6B8),
                    start = Offset(center.x, center.y + tailLength),
                    end = Offset(center.x, center.y - handLength),
                    strokeWidth = handWidth,
                    cap = StrokeCap.Round
                )
                // Luminous white center inlay
                drawLine(
                    color = Color(0xFFF5F9FF),
                    start = Offset(center.x, center.y - dialRadius * 0.06f),
                    end = Offset(center.x, center.y - handLength * 0.90f),
                    strokeWidth = handWidth * 0.48f,
                    cap = StrokeCap.Round
                )
            }

            // 7. Luminous Minute Hand
            rotate(degrees = minuteAngle, pivot = center) {
                val handLength = dialRadius * 0.72f
                val tailLength = dialRadius * 0.14f
                val handWidth = (diameter * 0.018f).coerceAtLeast(3.2f)
                // Shadow
                drawLine(
                    color = Color.Black.copy(alpha = 0.60f),
                    start = Offset(center.x + 2.5f, center.y + tailLength + 3.5f),
                    end = Offset(center.x + 2.5f, center.y - handLength + 3.5f),
                    strokeWidth = handWidth + 1.4f,
                    cap = StrokeCap.Round
                )
                // Brushed silver edge
                drawLine(
                    color = Color(0xFFB5C0D1),
                    start = Offset(center.x, center.y + tailLength),
                    end = Offset(center.x, center.y - handLength),
                    strokeWidth = handWidth,
                    cap = StrokeCap.Round
                )
                // Luminous inlay
                drawLine(
                    color = Color(0xFFFFFFFF),
                    start = Offset(center.x, center.y - dialRadius * 0.07f),
                    end = Offset(center.x, center.y - handLength * 0.93f),
                    strokeWidth = handWidth * 0.50f,
                    cap = StrokeCap.Round
                )
            }

            // 8. Smooth Sweeping PlayBook Cyan (#00A8E8) Second Hand
            rotate(degrees = secondAngle, pivot = center) {
                val handLength = dialRadius * 0.81f
                val tailLength = dialRadius * 0.21f
                val strokeW = (diameter * 0.0085f).coerceAtLeast(1.8f)

                // Soft cyan glow trail
                drawLine(
                    color = PlayBookColors.PlayBookCyan.copy(alpha = 0.30f),
                    start = Offset(center.x, center.y + tailLength),
                    end = Offset(center.x, center.y - handLength),
                    strokeWidth = strokeW * 2.6f,
                    cap = StrokeCap.Round
                )
                // Main crisp cyan needle
                drawLine(
                    color = PlayBookColors.PlayBookCyan,
                    start = Offset(center.x, center.y + tailLength),
                    end = Offset(center.x, center.y - handLength),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                // Counterbalance weight disc on tail
                drawCircle(
                    color = PlayBookColors.PlayBookCyan,
                    radius = (diameter * 0.015f).coerceAtLeast(3f),
                    center = Offset(center.x, center.y + tailLength * 0.72f)
                )
            }

            // 9. Polished metallic center pinion cap
            val hubOuter = (diameter * 0.042f).coerceAtLeast(7f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9AA5B7), Color(0xFF343B47), Color(0xFF11141A)),
                    center = Offset(center.x - hubOuter * 0.25f, center.y - hubOuter * 0.25f),
                    radius = hubOuter * 1.3f
                ),
                radius = hubOuter,
                center = center
            )
            drawCircle(
                color = PlayBookColors.PlayBookCyan,
                radius = hubOuter * 0.38f,
                center = center
            )
        }

        // Crisp subtle dial caption below 12 o'clock
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 52.dp)
        ) {
            Text(
                text = "PLAYBOOK",
                fontSize = 8.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
                color = PlayBookColors.TextDim.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun PlayBookMiniAnalogClock(
    cityTime: ZonedDateTime,
    isDaytime: Boolean,
    modifier: Modifier = Modifier
) {
    val hourAngle = ((cityTime.hour % 12) + cityTime.minute / 60f) * 30f
    val minuteAngle = cityTime.minute * 6f

    Canvas(modifier = modifier.aspectRatio(1f)) {
        val r = min(size.width, size.height) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        // Metallic rim
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF5A6373), Color(0xFF21262F))
            ),
            radius = r,
            center = c
        )

        // Face (subtle cool slate for night, slightly warmer metallic slate for day)
        val faceColor = if (isDaytime) Color(0xFF1F2733) else Color(0xFF0E1218)
        drawCircle(
            color = faceColor,
            radius = r * 0.88f,
            center = c
        )

        // 12 hour markers
        for (i in 0 until 12) {
            val rad = (i * 30.0 - 90.0) * PI / 180.0
            val inner = if (i % 3 == 0) r * 0.64f else r * 0.72f
            val outer = r * 0.82f
            drawLine(
                color = if (i % 3 == 0) Color(0xFFD5DFEC) else Color(0xFF5D6777),
                start = Offset(c.x + (cos(rad) * inner).toFloat(), c.y + (sin(rad) * inner).toFloat()),
                end = Offset(c.x + (cos(rad) * outer).toFloat(), c.y + (sin(rad) * outer).toFloat()),
                strokeWidth = if (i % 3 == 0) 1.8f else 1f,
                cap = StrokeCap.Round
            )
        }

        // Hour hand
        rotate(hourAngle, c) {
            drawLine(
                color = Color(0xFFF4F7FA),
                start = c,
                end = Offset(c.x, c.y - r * 0.44f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )
        }

        // Minute hand
        rotate(minuteAngle, c) {
            drawLine(
                color = if (isDaytime) PlayBookColors.AmberOrangeTop else PlayBookColors.PlayBookCyan,
                start = c,
                end = Offset(c.x, c.y - r * 0.65f),
                strokeWidth = 1.7f,
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = PlayBookColors.TextBright,
            radius = 2.2f,
            center = c
        )
    }
}

@Composable
fun PlayBookRecessedDigitalReadout(
    now: ZonedDateTime,
    nextAlarm: PlayBookAlarm?,
    modifier: Modifier = Modifier
) {
    val timeHm = remember(now.hour, now.minute) {
        now.format(DateTimeFormatter.ofPattern("hh:mm", Locale.US))
    }
    val secondsStr = remember(now.second) {
        String.format(Locale.US, ":%02d", now.second)
    }
    val amPmStr = remember(now.hour) {
        if (now.hour < 12) "AM" else "PM"
    }
    val dateStr = remember(now.year, now.dayOfYear) {
        now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF090B0E),
                        Color(0xFF10141B),
                        Color(0xFF151A23)
                    )
                )
            )
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Inner recessed glow line along bottom
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.65f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = timeHm,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp,
                    lineHeight = 34.sp,
                    color = PlayBookColors.TextBright
                )
                Text(
                    text = secondsStr,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    fontSize = 19.sp,
                    color = PlayBookColors.PlayBookCyan,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF1D2430))
                        .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = amPmStr,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = PlayBookColors.TextSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = dateStr,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = PlayBookColors.TextSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (nextAlarm != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = "Next Alarm",
                        tint = PlayBookColors.PlayBookCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Next: ${nextAlarm.formattedTime} ${nextAlarm.amPm} · ${nextAlarm.label}",
                        fontSize = 11.sp,
                        color = PlayBookColors.PlayBookCyan.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun PlayBookBedsideModeOverlay(
    now: ZonedDateTime,
    nextAlarm: PlayBookAlarm?,
    onExit: () -> Unit
) {
    val timeHm = remember(now.hour, now.minute) {
        now.format(DateTimeFormatter.ofPattern("hh:mm", Locale.US))
    }
    val secondsStr = remember(now.second) {
        String.format(Locale.US, ":%02d", now.second)
    }
    val amPmStr = remember(now.hour) {
        if (now.hour < 12) "AM" else "PM"
    }
    val dateStr = remember(now.year, now.dayOfYear) {
        now.format(DateTimeFormatter.ofPattern("EEEE · MMMM d, yyyy", Locale.US)).uppercase(Locale.US)
    }

    val dimmedCyan = Color(0xFF4BA6CC)
    val dimmedText = Color(0xFF8AA8BA)
    val dimmedMuted = Color(0xFF3E4E59)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onExit
            )
            .padding(horizontal = 36.dp, vertical = 24.dp)
    ) {
        // Subtle top-left bedside indicator
        Row(
            modifier = Modifier.align(Alignment.TopStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bedtime,
                contentDescription = "Bedside Mode",
                tint = dimmedMuted,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "BEDSIDE MODE",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.8.sp,
                color = dimmedMuted
            )
        }

        // Center massive dimmed desk digits
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = timeHm,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Light,
                    fontSize = 112.sp,
                    lineHeight = 112.sp,
                    letterSpacing = 2.sp,
                    color = dimmedCyan
                )
                Column(
                    modifier = Modifier.padding(start = 10.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = amPmStr,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        color = dimmedText.copy(alpha = 0.72f)
                    )
                    Text(
                        text = secondsStr,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Normal,
                        fontSize = 28.sp,
                        color = dimmedMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = dateStr,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.2.sp,
                color = dimmedText.copy(alpha = 0.65f)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Next alarm dimmed indicator
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0A0D10))
                    .border(1.dp, Color(0xFF1A2229), RoundedCornerShape(6.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Alarm,
                        contentDescription = "Next Alarm",
                        tint = if (nextAlarm != null) dimmedCyan.copy(alpha = 0.8f) else dimmedMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (nextAlarm != null) {
                            "NEXT ALARM  ${nextAlarm.formattedTime} ${nextAlarm.amPm}  ·  ${nextAlarm.label}"
                        } else {
                            "NO ALARMS ARMED"
                        },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                        color = if (nextAlarm != null) dimmedText.copy(alpha = 0.78f) else dimmedMuted
                    )
                }
            }
        }

        // Unobtrusive bottom hint
        Text(
            text = "Tap anywhere to exit Bedside Mode",
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = dimmedMuted.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * Classic BlackBerry PlayBook Mechanical Split-Flap / Flip-Clock Display.
 * Features sculpted dual-half charcoal tiles with metallic hinge pins, center mechanical seam,
 * animated flip pulse on digit transitions, and PlayBook cyan accents.
 */
@Composable
fun PlayBookDigitalFlipClock(
    now: ZonedDateTime,
    modifier: Modifier = Modifier
) {
    val hour12 = remember(now.hour) {
        val h = now.hour % 12
        String.format(Locale.US, "%02d", if (h == 0) 12 else h)
    }
    val minuteStr = remember(now.minute) { String.format(Locale.US, "%02d", now.minute) }
    val secondStr = remember(now.second) { String.format(Locale.US, "%02d", now.second) }
    val amPmStr = remember(now.hour) { if (now.hour < 12) "AM" else "PM" }
    val dayShort = remember(now.dayOfWeek) {
        now.format(DateTimeFormatter.ofPattern("EEE", Locale.US)).uppercase(Locale.US)
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val compact = maxWidth < 340.dp || maxHeight < 180.dp
        val mainTileW = if (compact) 98.dp else 132.dp
        val mainTileH = if (compact) 114.dp else 152.dp
        val mainFontSp = if (compact) 54.sp else 74.sp
        val secTileW = if (compact) 58.dp else 72.dp
        val secTileH = if (compact) 68.dp else 86.dp
        val secFontSp = if (compact) 28.sp else 36.sp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PLAYBOOK SPLIT-FLAP CHRONOGRAPH",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = PlayBookColors.TextDim
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                // Hours Flip Tile (with top-left AM/PM plate)
                MechanicalFlipTile(
                    value = hour12,
                    cornerBadge = amPmStr,
                    width = mainTileW,
                    height = mainTileH,
                    fontSize = mainFontSp,
                    digitColor = Color(0xFFF3F7FC)
                )

                // Illuminated cyan colon separators
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val pulse = now.second % 2 == 0
                    val dotColor = if (pulse) PlayBookColors.PlayBookCyan else PlayBookColors.PlayBookCyan.copy(alpha = 0.35f)
                    Box(
                        modifier = Modifier
                            .size(if (compact) 7.dp else 9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(dotColor)
                    )
                    Box(
                        modifier = Modifier
                            .size(if (compact) 7.dp else 9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(dotColor)
                    )
                }

                // Minutes Flip Tile (with top-right day abbreviation)
                MechanicalFlipTile(
                    value = minuteStr,
                    cornerBadge = dayShort,
                    width = mainTileW,
                    height = mainTileH,
                    fontSize = mainFontSp,
                    digitColor = Color(0xFFF3F7FC)
                )

                // Compact Seconds Flip Tile
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MechanicalFlipTile(
                        value = secondStr,
                        cornerBadge = "SEC",
                        width = secTileW,
                        height = secTileH,
                        fontSize = secFontSp,
                        digitColor = PlayBookColors.PlayBookCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun MechanicalFlipTile(
    value: String,
    cornerBadge: String,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    digitColor: Color
) {
    val flipShadow = remember { Animatable(0f) }
    LaunchedEffect(value) {
        flipShadow.snapTo(1f)
        flipShadow.animateTo(0f, animationSpec = tween(durationMillis = 220))
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = 10.dp.toPx()
            val midY = size.height / 2f

            // Outer recessed metallic housing
            drawRoundRect(
                color = Color(0xFF07090D),
                cornerRadius = CornerRadius(r, r)
            )

            // Upper flap half (slightly brighter charcoal aluminum sheen)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF323946),
                        Color(0xFF212630),
                        Color(0xFF181C24)
                    ),
                    startY = 2.dp.toPx(),
                    endY = midY
                ),
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), midY - 3.dp.toPx()),
                cornerRadius = CornerRadius(r - 2.dp.toPx(), r - 2.dp.toPx())
            )

            // Lower flap half (slightly deeper angled shadow)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF141820),
                        Color(0xFF1D222B),
                        Color(0xFF272E3A)
                    ),
                    startY = midY,
                    endY = size.height - 2.dp.toPx()
                ),
                topLeft = Offset(2.dp.toPx(), midY + 1.dp.toPx()),
                size = Size(size.width - 4.dp.toPx(), midY - 3.dp.toPx()),
                cornerRadius = CornerRadius(r - 2.dp.toPx(), r - 2.dp.toPx())
            )

            // Subtle flip transition shadow sweeping the lower flap when digit ticks
            if (flipShadow.value > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.55f * flipShadow.value),
                            Color.Transparent
                        ),
                        startY = midY,
                        endY = size.height
                    ),
                    topLeft = Offset(2.dp.toPx(), midY),
                    size = Size(size.width - 4.dp.toPx(), midY - 2.dp.toPx())
                )
            }

            // Outer machined gunmetal bevel rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF636E80),
                        Color(0xFF333A46),
                        Color(0xFF1B2028)
                    )
                ),
                topLeft = Offset(1f, 1f),
                size = Size(size.width - 2f, size.height - 2f),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Crisp high-contrast split-flap numerals
        Text(
            text = value,
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = fontSize,
                letterSpacing = (-1).sp,
                color = digitColor,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.72f),
                    offset = Offset(0f, 2.5f),
                    blurRadius = 3f
                )
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )

        // Overlay mechanical center split seam & twin brushed-steel hinge pins
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            // Dark center split gap across the digits
            drawLine(
                color = Color(0xFF05070A),
                start = Offset(2.dp.toPx(), midY),
                end = Offset(size.width - 2.dp.toPx(), midY),
                strokeWidth = 2.6.dp.toPx()
            )
            // Micro specular edge right below split gap
            drawLine(
                color = Color.White.copy(alpha = 0.14f),
                start = Offset(4.dp.toPx(), midY + 1.6.dp.toPx()),
                end = Offset(size.width - 4.dp.toPx(), midY + 1.6.dp.toPx()),
                strokeWidth = 0.8.dp.toPx()
            )
            // Left and right metallic hinge lugs
            val lugW = 5.dp.toPx()
            val lugH = 12.dp.toPx()
            drawRoundRect(
                color = Color(0xFF4C5564),
                topLeft = Offset(1.5.dp.toPx(), midY - lugH / 2f),
                size = Size(lugW, lugH),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFF4C5564),
                topLeft = Offset(size.width - lugW - 1.5.dp.toPx(), midY - lugH / 2f),
                size = Size(lugW, lugH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        // Subtle corner indicator badge (AM/PM, Day, SEC)
        Text(
            text = cornerBadge,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = PlayBookColors.TextSilver.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 6.dp)
        )
    }
}
