package com.lfa.bbplaybook.messages

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookColors

@Composable
internal fun PlayBookMonogramAvatar(
    initials: String,
    baseColor: Color,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseColor,
                        Color(
                            red = (baseColor.red * 0.72f).coerceIn(0f, 1f),
                            green = (baseColor.green * 0.72f).coerceIn(0f, 1f),
                            blue = (baseColor.blue * 0.72f).coerceIn(0f, 1f),
                            alpha = 1f
                        ),
                        Color(
                            red = (baseColor.red * 0.45f).coerceIn(0f, 1f),
                            green = (baseColor.green * 0.45f).coerceIn(0f, 1f),
                            blue = (baseColor.blue * 0.45f).coerceIn(0f, 1f),
                            alpha = 1f
                        )
                    )
                )
            )
            .border(1.dp, Color(0xFF9AA7B8), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Classic PlayBook top specular glass sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.04f)
                    ),
                    startY = 0f,
                    endY = this.size.height * 0.48f
                ),
                size = Size(this.size.width, this.size.height * 0.48f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(4f, 1f),
                end = Offset(this.size.width - 4f, 1f),
                strokeWidth = 1.4f
            )
        }
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.38f).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlayBookUnreadDot(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(10.dp)) {
        if (visible) {
            // Soft royal-blue halo glow
            drawCircle(
                color = PlayBookColors.PlayBookRoyalBlue.copy(alpha = 0.22f),
                radius = size.minDimension * 0.5f
            )
            // Crisp PlayBook royal-blue core
            drawCircle(
                color = PlayBookColors.PlayBookRoyalBlue,
                radius = size.minDimension * 0.34f
            )
            // Specular pinpoint highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.72f),
                radius = size.minDimension * 0.11f,
                center = Offset(center.x - size.minDimension * 0.09f, center.y - size.minDimension * 0.09f)
            )
        }
    }
}

@Composable
internal fun PlayBookAccountTag(
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.13f))
            .border(1.dp, accentColor.copy(alpha = 0.48f), shape)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accentColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlayBookUnreadCounterBadge(
    unreadCount: Int,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(4.dp)
    val bgBrush = if (unreadCount > 0) {
        Brush.verticalGradient(listOf(Color(0xFF3E9CE6), PlayBookColors.PlayBookRoyalBlue, Color(0xFF145E9B)))
    } else {
        Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.SilverChassisMid))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(
                1.dp,
                if (unreadCount > 0) Color(0xFF12528A) else PlayBookColors.LightBorder,
                shape
            )
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (unreadCount > 0) "$unreadCount NEW" else "0 NEW",
            color = if (unreadCount > 0) Color.White else PlayBookColors.InkSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlayBookSegmentedTab(
    label: String,
    badgeCount: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, Color(0xFFEAF2FA)))
                } else {
                    Brush.verticalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
                }
            )
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = if (selected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkSecondary,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (selected) PlayBookColors.PlayBookRoyalBlue else Color(0xFFBDC7D4)
                        )
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = if (selected) Color.White else PlayBookColors.InkPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        // Bottom active royal-blue rail
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(if (selected) 2.5.dp else 1.dp)
                .background(if (selected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.LightBorder)
        )
    }
}

@Composable
internal fun PlayBookToolbarBevelButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    destructive: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val topColor = when {
        accent -> Color(0xFF4CA8EB)
        destructive -> Color(0xFFE85A4F)
        else -> Color(0xFFFAFBFD)
    }
    val midColor = when {
        accent -> PlayBookColors.PlayBookRoyalBlue
        destructive -> PlayBookColors.PlayBookRed
        else -> Color(0xFFE2E8F0)
    }
    val bottomColor = when {
        accent -> Color(0xFF145E9C)
        destructive -> Color(0xFFA2261E)
        else -> Color(0xFFC5CFD9)
    }
    val borderColor = when {
        pressed -> PlayBookColors.PlayBookRoyalBlue
        accent -> Color(0xFF0E4578)
        destructive -> Color(0xFF7B1B14)
        else -> Color(0xFF93A0B0)
    }
    val textColor = when {
        accent -> Color.White
        destructive -> Color.White
        else -> PlayBookColors.InkPrimary
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = 5.dp.toPx()
            val bodyTop = if (pressed) 1.dp.toPx() else 0f
            val bodyHeight = (size.height - if (pressed) 1.dp.toPx() else 2.dp.toPx()).coerceAtLeast(2f)

            drawRoundRect(
                color = Color(0xFF18222F).copy(alpha = if (pressed) 0.14f else 0.24f),
                topLeft = Offset(0f, bodyTop + 1.8.dp.toPx()),
                size = Size(size.width, bodyHeight),
                cornerRadius = CornerRadius(radius, radius)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (pressed) listOf(bottomColor, midColor, topColor) else listOf(topColor, midColor, bottomColor),
                    startY = bodyTop,
                    endY = bodyTop + bodyHeight
                ),
                topLeft = Offset(0f, bodyTop),
                size = Size(size.width, bodyHeight),
                cornerRadius = CornerRadius(radius, radius)
            )
            if (!pressed) {
                drawLine(
                    color = Color.White.copy(alpha = if (accent || destructive) 0.45f else 0.85f),
                    start = Offset(radius, bodyTop + 1.2f),
                    end = Offset(size.width - radius, bodyTop + 1.2f),
                    strokeWidth = 1.4f
                )
            }
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(0.5f, bodyTop + 0.5f),
                size = Size(size.width - 1f, bodyHeight - 1f),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Row(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .offset(y = if (pressed) 1.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PlayBookAttachmentBadge(
    attachment: AttachmentChip,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(5.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(PlayBookColors.PaperWhite, PlayBookColors.PaperOffWhite))
            )
            .border(1.dp, PlayBookColors.LightBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(22.dp)
                .background(PlayBookColors.PlayBookRoyalBlue)
        )
        Column {
            Text(
                text = attachment.fileName,
                color = PlayBookColors.InkPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = attachment.sizeLabel,
                color = PlayBookColors.InkSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}
