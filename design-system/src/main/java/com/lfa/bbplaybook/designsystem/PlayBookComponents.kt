package com.lfa.bbplaybook.designsystem

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PlayBookKeyStyle {
    DIGIT_GRAPHITE,
    OPERATOR_STEEL,
    FUNCTION_SLATE,
    EQUALS_CYAN,
    CLEAR_COPPER,
    MEMORY_CYAN,
    BACKSPACE_SILVER
}

@Composable
fun PlayBookDivider(
    modifier: Modifier = Modifier,
    color: Color = PlayBookColors.BevelBorder
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

@Composable
fun PlayBookStatusBar(
    activeTitle: String,
    rotationLocked: Boolean = true,
    onHomeClick: (() -> Unit)? = null,
    onClockClick: (() -> Unit)? = null,
    onRotationToggle: (() -> Unit)? = null,
    onSettingsClick: (() -> Unit)? = null,
    onSettingsDragDelta: ((Float) -> Unit)? = null,
    onSettingsDragEnd: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
    notificationCount: Int = 537,
    onNotificationsClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var timeMain by remember { mutableStateOf("11:25") }
    var timePeriod by remember { mutableStateOf("a.m.") }
    var dateText by remember { mutableStateOf("Jue 17 de dic de 2026") }
    var batteryFraction by remember { mutableFloatStateOf(0.88f) }
    var isCharging by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 88)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                batteryFraction = (level.toFloat() / scale.toFloat()).coerceIn(0.05f, 1f)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL ||
                    plugged != 0
            }
        }
        runCatching {
            val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (sticky != null) receiver.onReceive(context, sticky)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(Unit) {
        val esLocale = Locale("es", "ES")
        val timeFmt = SimpleDateFormat("h:mm", esLocale)
        val amPmFmt = SimpleDateFormat("a", esLocale)
        val dowFmt = SimpleDateFormat("EEE", esLocale)
        val dayFmt = SimpleDateFormat("d", esLocale)
        val monFmt = SimpleDateFormat("MMM", esLocale)
        val yearFmt = SimpleDateFormat("yyyy", esLocale)

        while (true) {
            val now = Date()
            timeMain = timeFmt.format(now)
            val rawAmPm = amPmFmt.format(now).lowercase(esLocale)
            timePeriod = if (rawAmPm.contains("p")) "p.m." else "a.m."
            val dow = dowFmt.format(now).replace(".", "").replaceFirstChar { it.titlecase(esLocale) }
            val mon = monFmt.format(now).replace(".", "").lowercase(esLocale)
            dateText = "$dow ${dayFmt.format(now)} de $mon de ${yearFmt.format(now)}"
            delay(15_000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(onSettingsClick, onSettingsDragDelta, onSettingsDragEnd) {
                var dragDown = 0f
                var triggered = false
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        dragDown = 0f
                        triggered = false
                        velocityTracker.resetTracking()
                        velocityTracker.addPosition(System.currentTimeMillis(), offset)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        if (onSettingsDragDelta != null) {
                            onSettingsDragDelta(dragAmount)
                        } else if (dragAmount > 0f) {
                            dragDown += dragAmount
                            if (!triggered && dragDown >= 20.dp.toPx()) {
                                triggered = true
                                onSettingsClick?.invoke()
                            }
                        }
                    },
                    onDragEnd = {
                        if (onSettingsDragEnd != null) {
                            onSettingsDragEnd(velocityTracker.calculateVelocity().y)
                        }
                    },
                    onDragCancel = {
                        onSettingsDragEnd?.invoke(0f)
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xC8262B33),
                            Color(0xD615181E),
                            Color(0xE00A0C0F)
                        )
                    )
                )
                .padding(horizontal = 14.dp)
        ) {
            // Left: Circular white ! / Home badge + notification counter (537) + yellow PlayBook envelope
            Row(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onHomeClick != null) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f))
                            .clickable(onClick = onHomeClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Home,
                            contentDescription = "Home",
                            tint = Color(0xFF101318),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onNotificationsClick?.invoke() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "!",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF121418)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clickable { onNotificationsClick?.invoke() }
                ) {
                    Text(
                        text = notificationCount.toString(),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                    // Iconic yellow PlayBook notification envelope (#F5C518)
                    Canvas(modifier = Modifier.size(width = 22.dp, height = 16.dp)) {
                        val w = size.width
                        val h = size.height
                        val cr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFFFFD84D), Color(0xFFF5C518), Color(0xFFD69A06))
                            ),
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = Color(0xFF946600),
                            cornerRadius = cr,
                            style = Stroke(width = 1.dp.toPx())
                        )
                        val flap = Path().apply {
                            moveTo(2f, 2f)
                            lineTo(w * 0.5f, h * 0.58f)
                            lineTo(w - 2f, 2f)
                        }
                        drawPath(
                            path = flap,
                            color = Color(0xFF9C6D00),
                            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                if (onHomeClick != null && activeTitle.isNotBlank()) {
                    Text(
                        text = activeTitle,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFCBD4E0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Center: Two-line PlayBook bold clock ("11:25 a.m.") + Spanish date ("Jue 17 de dic de 2026")
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(6.dp))
                    .then(if (onClockClick != null) Modifier.clickable(onClick = onClockClick) else Modifier)
                    .padding(horizontal = 10.dp, vertical = 1.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = timeMain,
                        fontSize = 16.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = timePeriod,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                }
                Text(
                    text = dateText,
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFE5E9F0),
                    maxLines = 1
                )
            }

            // Right: Minimalist white tablet orientation, Bluetooth, Wi-Fi, orange charging battery, gear Settings
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // 1-Tap Instant Rotation Button (Horizontal <-> Vertical) with generous 32x30dp touch target
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (rotationLocked) Color(0x3800A8E8) else Color(0x22FFFFFF)
                        )
                        .border(
                            width = 0.8.dp,
                            color = if (rotationLocked) PlayBookColors.PlayBookCyan.copy(alpha = 0.85f)
                            else Color.White.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onRotationToggle?.invoke() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(width = 20.dp, height = 18.dp)) {
                        val strokeColor = if (rotationLocked) PlayBookColors.PlayBookCyan else Color.White
                        val sw = 1.45.dp.toPx()
                        // Tablet outline
                        drawRoundRect(
                            color = strokeColor,
                            topLeft = Offset(1.5.dp.toPx(), 4.dp.toPx()),
                            size = Size(size.width - 5.5.dp.toPx(), size.height - 6.dp.toPx()),
                            cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx()),
                            style = Stroke(width = sw)
                        )
                        // Curved rotation arrow at top-right signifying instant 90° flip
                        drawArc(
                            color = Color.White,
                            startAngle = -115f,
                            sweepAngle = 145f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.42f, 0.5.dp.toPx()),
                            size = Size(size.width * 0.54f, size.height * 0.62f),
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        // Small arrowhead
                        val ax = size.width * 0.92f
                        val ay = size.height * 0.42f
                        drawLine(
                            color = Color.White,
                            start = Offset(ax, ay),
                            end = Offset(ax - 3.2.dp.toPx(), ay - 1.2.dp.toPx()),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(ax, ay),
                            end = Offset(ax - 0.6.dp.toPx(), ay - 3.4.dp.toPx()),
                            strokeWidth = sw,
                            cap = StrokeCap.Round
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Filled.Bluetooth,
                    contentDescription = "Bluetooth",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(18.dp)
                )

                // Live Horizontal PlayBook battery: orange + plug when charging, cyan/green/crimson proportional fill on battery
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onSettingsClick?.invoke() }
                ) {
                    Text(
                        text = "${(batteryFraction * 100f).toInt()}%",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFDCE3EC)
                    )
                    Canvas(modifier = Modifier.size(width = 28.dp, height = 15.dp)) {
                        val bodyW = size.width - 3.dp.toPx()
                        val bodyH = size.height - 2.dp.toPx()
                        val topY = 1.dp.toPx()
                        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        val fillColors = when {
                            isCharging -> listOf(Color(0xFFF58248), Color(0xFFE86A33), Color(0xFFC4511E))
                            batteryFraction <= 0.18f -> listOf(Color(0xFFF25454), Color(0xFFD93030), Color(0xFFA81D1D))
                            else -> listOf(Color(0xFF4CD6FF), Color(0xFF00A8E8), Color(0xFF0077B5))
                        }
                        val rimStrokeColor = when {
                            isCharging -> Color(0xFFF0783E)
                            batteryFraction <= 0.18f -> Color(0xFFF25454)
                            else -> Color(0xFFDCE4EE)
                        }

                        drawRoundRect(
                            brush = Brush.verticalGradient(colors = fillColors),
                            topLeft = Offset(1.5.dp.toPx(), topY + 1.5.dp.toPx()),
                            size = Size((bodyW - 3.dp.toPx()) * batteryFraction.coerceIn(0.10f, 1f), bodyH - 3.dp.toPx()),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                        drawRoundRect(
                            color = rimStrokeColor,
                            topLeft = Offset(0.5.dp.toPx(), topY),
                            size = Size(bodyW, bodyH),
                            cornerRadius = radius,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawRoundRect(
                            color = rimStrokeColor,
                            topLeft = Offset(bodyW + 1.dp.toPx(), size.height * 0.30f),
                            size = Size(2.2.dp.toPx(), size.height * 0.40f),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                        if (isCharging) {
                            val cx = bodyW * 0.48f
                            val cy = size.height * 0.50f
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(cx - 2.5.dp.toPx(), cy - 2.dp.toPx()),
                                size = Size(4.dp.toPx(), 4.dp.toPx()),
                                cornerRadius = CornerRadius(0.8.dp.toPx(), 0.8.dp.toPx())
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(cx + 1.5.dp.toPx(), cy - 1.2.dp.toPx()),
                                end = Offset(cx + 3.5.dp.toPx(), cy - 1.2.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(cx + 1.5.dp.toPx(), cy + 1.2.dp.toPx()),
                                end = Offset(cx + 3.5.dp.toPx(), cy + 1.2.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(cx - 5.dp.toPx(), cy),
                                end = Offset(cx - 2.5.dp.toPx(), cy),
                                strokeWidth = 1.1.dp.toPx()
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Ajustes",
                    tint = Color.White,
                    modifier = Modifier
                        .size(19.dp)
                        .clickable { onSettingsClick?.invoke() }
                )
            }
        }
        // Subtle 1.dp white 25% bottom hairline from real PlayBook status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.25f))
        )
    }
}

@Composable
fun PlayBookBevelKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PlayBookKeyStyle = PlayBookKeyStyle.DIGIT_GRAPHITE,
    subLabel: String? = null,
    fontSize: TextUnit = 20.sp,
    cornerRadius: Dp = 7.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val (topColor, midColor, bottomColor, textColor, highlightAlpha, borderColor, subLabelColor) = when (style) {
        // Real-Photo PlayBook Ice-White 3D Number Keys (#FFFFFF -> #E4EDF5, dark #18202A digits)
        PlayBookKeyStyle.DIGIT_GRAPHITE -> KeyPalette(
            top = Color(0xFFFFFFFF),
            mid = Color(0xFFF3F7FB),
            bottom = Color(0xFFE0EAF3),
            text = Color(0xFF18202A),
            highlightAlpha = 0.96f,
            border = Color(0xFF97A4B3),
            subLabel = Color(0xFF0086C8)
        )
        // Real-Photo PlayBook Metallic Blue-Grey Operator Keys (#C8D1DC -> #95A2B2, pure white symbols)
        PlayBookKeyStyle.OPERATOR_STEEL -> KeyPalette(
            top = Color(0xFFCDD6E0),
            mid = Color(0xFFB2BDCB),
            bottom = Color(0xFF95A2B2),
            text = Color(0xFFFFFFFF),
            highlightAlpha = 0.72f,
            border = Color(0xFF66717F),
            subLabel = Color(0xFFFFFFFF)
        )
        // Real-Photo PlayBook Vibrant Cyan Memory Keys (M+, M-, MR, MC: #00B4F0 -> #0086C8)
        PlayBookKeyStyle.MEMORY_CYAN -> KeyPalette(
            top = Color(0xFF05BAFA),
            mid = Color(0xFF00A2E5),
            bottom = Color(0xFF0084C6),
            text = Color(0xFFFFFFFF),
            highlightAlpha = 0.55f,
            border = Color(0xFF005B8C),
            subLabel = Color(0xFFD9F5FF)
        )
        // Real-Photo PlayBook Silver Backspace Key (←: #D0D7DF -> #9EA8B5, white arrow)
        PlayBookKeyStyle.BACKSPACE_SILVER -> KeyPalette(
            top = Color(0xFFD5DCE4),
            mid = Color(0xFFB8C2CE),
            bottom = Color(0xFF9EA8B5),
            text = Color(0xFFFFFFFF),
            highlightAlpha = 0.75f,
            border = Color(0xFF6B7582),
            subLabel = Color(0xFFFFFFFF)
        )
        // Satin Slate-Silver Secondary / Scientific Keys
        PlayBookKeyStyle.FUNCTION_SLATE -> KeyPalette(
            top = Color(0xFFC4CDD8),
            mid = Color(0xFFA6B2C0),
            bottom = Color(0xFF8B98A8),
            text = Color(0xFF151C24),
            highlightAlpha = 0.65f,
            border = Color(0xFF5D6775),
            subLabel = Color(0xFF0076B8)
        )
        // Real-Photo PlayBook Tall Vibrant Cyan Equals Key (=: #00B0EE -> #0076B8, pure white =)
        PlayBookKeyStyle.EQUALS_CYAN -> KeyPalette(
            top = Color(0xFF04B4F2),
            mid = Color(0xFF0096D8),
            bottom = Color(0xFF0076B8),
            text = Color(0xFFFFFFFF),
            highlightAlpha = 0.56f,
            border = Color(0xFF004F80),
            subLabel = Color(0xFFD9F4FF)
        )
        // Real-Photo PlayBook Intense Orange-Red Clear Key (C: #F25427 -> #D63B16, white bold C)
        PlayBookKeyStyle.CLEAR_COPPER -> KeyPalette(
            top = Color(0xFFF65A2B),
            mid = Color(0xFFE74A1E),
            bottom = Color(0xFFD23814),
            text = Color(0xFFFFFFFF),
            highlightAlpha = 0.52f,
            border = Color(0xFF8F2208),
            subLabel = Color(0xFFFFEAE4)
        )
    }

    val pressOffset = if (pressed) 1.5.dp else 0.dp

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusPx = cornerRadius.toPx()
            val shadowDepth = if (pressed) 0.5.dp.toPx() else 2.5.dp.toPx()
            val bodyTop = if (pressed) 1.5.dp.toPx() else 0f
            val bodyHeight = (size.height - shadowDepth - bodyTop).coerceAtLeast(2f)

            // Outer drop shadow for tactile 3D elevation
            drawRoundRect(
                color = Color(0xFF101822).copy(alpha = if (pressed) 0.20f else 0.42f),
                topLeft = Offset(0f, bodyTop + shadowDepth),
                size = Size(size.width, bodyHeight),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )

            // Metallic 3-stop bevel gradient (inverted slightly when pressed)
            val gradientColors = if (pressed) {
                listOf(bottomColor, midColor, topColor.copy(alpha = 0.90f))
            } else {
                listOf(topColor, midColor, bottomColor)
            }
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = gradientColors,
                    startY = bodyTop,
                    endY = bodyTop + bodyHeight
                ),
                topLeft = Offset(0f, bodyTop),
                size = Size(size.width, bodyHeight),
                cornerRadius = CornerRadius(radiusPx, radiusPx)
            )

            // Crisp inner 3D perimeter specular rim (matching physical molded PlayBook keys in 02 photo)
            if (!pressed) {
                val rimColor = when (style) {
                    PlayBookKeyStyle.MEMORY_CYAN, PlayBookKeyStyle.EQUALS_CYAN -> Color(0xFF7CE8FF).copy(alpha = 0.65f)
                    PlayBookKeyStyle.CLEAR_COPPER -> Color(0xFFFFAA88).copy(alpha = 0.58f)
                    else -> Color.White.copy(alpha = highlightAlpha)
                }
                drawRoundRect(
                    color = rimColor,
                    topLeft = Offset(1.5.dp.toPx(), bodyTop + 1.5.dp.toPx()),
                    size = Size(size.width - 3.dp.toPx(), bodyHeight - 3.dp.toPx()),
                    cornerRadius = CornerRadius((radiusPx - 1.dp.toPx()).coerceAtLeast(1f), (radiusPx - 1.dp.toPx()).coerceAtLeast(1f)),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Crisp outer bezel border
            drawRoundRect(
                color = if (pressed) PlayBookColors.PlayBookCyan else borderColor,
                topLeft = Offset(0.5f, bodyTop + 0.5f),
                size = Size(size.width - 1f, bodyHeight - 1f),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = if (pressed) 1.6.dp.toPx() else 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .offset(y = pressOffset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    fontSize = 9.sp,
                    color = subLabelColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            if (label == "←") {
                // Sculpted thick white PlayBook left-arrow matching 02_calculadora_playbook.jpg Row 1 Col 5
                Canvas(
                    modifier = Modifier.size(
                        width = (fontSize.value * 0.92f).coerceIn(22f, 38f).dp,
                        height = (fontSize.value * 0.62f).coerceIn(15f, 26f).dp
                    )
                ) {
                    val w = size.width
                    val h = size.height
                    val cy = h / 2f
                    val arrowPath = Path().apply {
                        moveTo(0f, cy)
                        lineTo(w * 0.42f, h * 0.10f)
                        lineTo(w * 0.42f, h * 0.34f)
                        lineTo(w, h * 0.34f)
                        lineTo(w, h * 0.66f)
                        lineTo(w * 0.42f, h * 0.66f)
                        lineTo(w * 0.42f, h * 0.90f)
                        close()
                    }
                    drawPath(path = arrowPath, color = Color.White)
                }
            } else {
                Text(
                    text = label,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

private data class KeyPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val text: Color,
    val highlightAlpha: Float,
    val border: Color,
    val subLabel: Color
)

@Composable
fun PlayBookBevelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    PlayBookBevelKey(
        label = text,
        onClick = onClick,
        style = if (accent) PlayBookKeyStyle.EQUALS_CYAN else PlayBookKeyStyle.OPERATOR_STEEL,
        fontSize = 13.sp,
        cornerRadius = 5.dp,
        modifier = modifier.height(36.dp)
    )
}

@Composable
fun PlayBookSplitPane(
    leftWeight: Float = 0.34f,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.SlateSurface)
    ) {
        Box(
            modifier = Modifier
                .weight(leftWeight)
                .fillMaxHeight()
                .background(PlayBookColors.PanelElevated)
        ) {
            leftContent()
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(PlayBookColors.BevelHighlight.copy(alpha = 0.45f))
        )
        Box(
            modifier = Modifier
                .weight(1f - leftWeight)
                .fillMaxHeight()
                .background(PlayBookColors.PanelDetail)
        ) {
            rightContent()
        }
    }
}

@Composable
fun PlayBookLightSplitPane(
    leftWeight: Float = 0.34f,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(PlayBookColors.PaperOffWhite)
    ) {
        Box(
            modifier = Modifier
                .weight(leftWeight)
                .fillMaxHeight()
                .background(PlayBookColors.SidebarSilver)
        ) {
            leftContent()
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(PlayBookColors.LightBorder)
        )
        Box(
            modifier = Modifier
                .weight(1f - leftWeight)
                .fillMaxHeight()
                .background(PlayBookColors.PaperWhite)
        ) {
            rightContent()
        }
    }
}

@Composable
fun PlayBookSilverHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PlayBookColors.ChromeToolbarTop,
                            PlayBookColors.ChromeToolbarBottom
                        )
                    )
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = PlayBookTypography.PanelTitle,
                    color = PlayBookColors.InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = PlayBookTypography.Caption,
                        color = PlayBookColors.InkSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
        }
        PlayBookDivider(color = PlayBookColors.LightBorder)
    }
}

@Composable
fun PlayBookLightTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(PlayBookColors.PaperWhite)
            .border(1.dp, PlayBookColors.LightBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = PlayBookTypography.Caption,
                color = PlayBookColors.InkMuted
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = PlayBookTypography.Body.copy(color = PlayBookColors.InkPrimary),
            cursorBrush = SolidColor(PlayBookColors.PlayBookRoyalBlue),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PlayBookAppHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF242933), Color(0xFF14181F))
                    )
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = PlayBookTypography.PanelTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = PlayBookTypography.Caption,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
        }
        PlayBookDivider()
    }
}

@Composable
fun PlayBookTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF0E1116))
            .border(1.dp, PlayBookColors.BevelBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = PlayBookTypography.Caption,
                color = PlayBookColors.TextDim
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = PlayBookTypography.Body,
            cursorBrush = SolidColor(PlayBookColors.PlayBookCyan),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun PlayBookAppId.iconVector(): ImageVector = when (this) {
    PlayBookAppId.CALCULATOR -> Icons.Filled.Calculate
    PlayBookAppId.CLOCK -> Icons.Filled.AccessTime
    PlayBookAppId.CALENDAR -> Icons.Filled.CalendarMonth
    PlayBookAppId.MESSAGES -> Icons.Filled.Mail
    PlayBookAppId.CONTACTS -> Icons.Filled.Contacts
    PlayBookAppId.NOTES -> Icons.Filled.Description
    PlayBookAppId.MEDIA -> Icons.Filled.PermMedia
    PlayBookAppId.FILES -> Icons.Filled.Folder
    PlayBookAppId.BROWSER -> Icons.Filled.Language
}

@Composable
fun PlayBookAppIcon(
    appId: PlayBookAppId,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    PlayBookBespokeIcon(
        appId = appId,
        size = size,
        modifier = modifier
    )
}
