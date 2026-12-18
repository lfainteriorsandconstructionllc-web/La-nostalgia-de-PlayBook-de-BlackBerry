package com.lfa.bbplaybook.contacts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookTypography

@Composable
internal fun PlayBookContactMonogram(
    initials: String,
    baseColor: Color,
    size: Dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val midTint = Color(
        red = (baseColor.red * 0.75f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.75f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.75f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val darkTint = Color(
        red = (baseColor.red * 0.48f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.48f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.48f).coerceIn(0f, 1f),
        alpha = 1f
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(baseColor, midTint, darkTint)
                )
            )
            .border(1.dp, Color(0xFF8C9AAD), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Glossy top crystal reflection band
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.04f)
                    ),
                    startY = 0f,
                    endY = this.size.height * 0.46f
                ),
                size = Size(this.size.width, this.size.height * 0.46f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.48f),
                start = Offset(cornerRadius.toPx() * 0.6f, 1.2f),
                end = Offset(this.size.width - cornerRadius.toPx() * 0.6f, 1.2f),
                strokeWidth = 1.6f
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.25f),
                start = Offset(2f, this.size.height - 1f),
                end = Offset(this.size.width - 2f, this.size.height - 1f),
                strokeWidth = 2f
            )
        }
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.37f).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun PlayBookGroupTab(
    label: String,
    count: Int,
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
                .padding(horizontal = 6.dp),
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
            Text(
                text = " ($count)",
                color = if (selected) PlayBookColors.PlayBookRoyalBlue else PlayBookColors.InkMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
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
internal fun PlayBookQuickActionBevelButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    // Vibrant PlayBook OS 2.0 royal-blue metallic beveled buttons
    val topColor = if (accent) Color(0xFF53B2F2) else Color(0xFF439DE0)
    val midColor = if (accent) Color(0xFF2186D4) else PlayBookColors.PlayBookRoyalBlue
    val bottomColor = if (accent) Color(0xFF1360A3) else Color(0xFF145C99)
    val borderColor = if (pressed) Color(0xFF0A3866) else Color(0xFF0E4578)

    Box(
        modifier = modifier
            .height(38.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = 6.dp.toPx()
            val bodyTop = if (pressed) 1.2.dp.toPx() else 0f
            val bodyHeight = (size.height - if (pressed) 1.2.dp.toPx() else 2.2.dp.toPx()).coerceAtLeast(2f)

            drawRoundRect(
                color = Color(0xFF102033).copy(alpha = if (pressed) 0.18f else 0.30f),
                topLeft = Offset(0f, bodyTop + 2.dp.toPx()),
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
                    color = Color.White.copy(alpha = 0.50f),
                    start = Offset(radius, bodyTop + 1.2f),
                    end = Offset(size.width - radius, bodyTop + 1.2f),
                    strokeWidth = 1.5f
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
                .padding(horizontal = 8.dp)
                .offset(y = if (pressed) 1.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun PlayBookDetailCard(
    sectionTitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(PlayBookColors.PaperWhite)
            .border(1.dp, PlayBookColors.LightBorder, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(PlayBookColors.PaperOffWhite, PlayBookColors.SidebarSilver)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = sectionTitle,
                tint = PlayBookColors.PlayBookRoyalBlue,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = sectionTitle.uppercase(),
                style = PlayBookTypography.SectionCap,
                color = PlayBookColors.PlayBookRoyalBlue,
                fontSize = 10.sp
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PlayBookColors.LightBorder)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
internal fun PlayBookAlphabetRail(
    availableLetters: Set<Char>,
    activeLetter: Char?,
    onSelectLetter: (Char) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alphabet = remember { ('A'..'Z').toList() }
    var railHeightPx by remember { mutableIntStateOf(1) }

    fun letterForY(y: Float): Char {
        val ratio = (y / railHeightPx.coerceAtLeast(1)).coerceIn(0f, 0.999f)
        val idx = (ratio * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
        return alphabet[idx]
    }

    Column(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight()
            .background(
                Brush.horizontalGradient(listOf(PlayBookColors.ChromeToolbarTop, PlayBookColors.ChromeToolbarBottom))
            )
            .border(width = 0.5.dp, color = PlayBookColors.LightBorder)
            .onSizeChanged { railHeightPx = it.height }
            .pointerInput(alphabet) {
                detectTapGestures { offset ->
                    onSelectLetter(letterForY(offset.y))
                }
            }
            .pointerInput(alphabet) {
                detectVerticalDragGestures(
                    onDragEnd = onRelease,
                    onDragCancel = onRelease
                ) { change, _ ->
                    change.consume()
                    onSelectLetter(letterForY(change.position.y))
                }
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        alphabet.forEach { letter ->
            val hasItems = letter in availableLetters
            val isActive = letter == activeLetter
            Text(
                text = letter.toString(),
                color = when {
                    isActive -> PlayBookColors.PlayBookRoyalBlue
                    hasItems -> PlayBookColors.InkPrimary
                    else -> PlayBookColors.InkMuted.copy(alpha = 0.65f)
                },
                fontSize = if (isActive) 10.sp else 9.sp,
                fontWeight = if (isActive || hasItems) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 10.sp,
                maxLines = 1
            )
        }
    }
}
